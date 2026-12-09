/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.doc.screenshots.common;

import static org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable.syncExec;

import java.lang.reflect.Method;
import java.nio.file.Path;

import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.swt.widgets.Widget;
import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * Prints the widget tree of all open windows when a step fails: class, text and tooltip of every
 * widget. That is what is needed to fix a lookup after a UI text or layout changed.
 */
public final class WidgetDumpOnFailure implements AfterTestExecutionCallback {
    // CSOFF: IllegalCatch (the diagnostics must never hide the failure of the step)

    @Override
    public void afterTestExecution(ExtensionContext context) {
        if (context.getExecutionException().isEmpty()) {
            return;
        }
        Throwable failure = context.getExecutionException().get();
        System.err.println("=== Step " + context.getDisplayName() + " failed: " + failure);
        StackTraceElement[] trace = failure.getStackTrace();
        for (int i = 0; i < Math.min(trace.length, 8); i++) {
            System.err.println("===     at " + trace[i]);
        }
        System.err.println("=== Step " + context.getDisplayName() + " failed, open windows:");
        System.err.println(syncExec(WidgetDumpOnFailure::dumpAll));
        saveScreenshots(context.getDisplayName());
        try {
            closeOpenDialogs();
        } catch (RuntimeException e) {
            // the failure of the step is what matters
            System.err.println("=== the dialogs could not be closed: " + e);
        }
    }

    /**
     * A failed step can leave dialogs open. They would block every following step (a modal dialog),
     * so the failure of one step would fail all steps after it.
     */
    private static void closeOpenDialogs() {
        for (int attempt = 0; attempt < 5; attempt++) {
            boolean closed = syncExec(() -> {
                Shell[] shells = Display.getCurrent().getShells();
                // the last shell is the one in front: a dialog on top of a dialog
                for (int i = shells.length - 1; i >= 0; i--) {
                    Shell shell = shells[i];
                    if (!shell.isDisposed() && shell.isVisible() && shell.getParent() instanceof Shell) {
                        System.err.println(
                                "=== closing the dialog '" + shell.getText() + "' that the failed step left open");
                        shell.close();
                        return true;
                    }
                }
                return false;
            });
            if (!closed) {
                return;
            }
            Workbench.sleep(Timing.SETTLE_MS);
        }
    }

    private static void saveScreenshots(String step) {
        Path dir = Path.of(System.getProperty("org.eclipse.swtbot.screenshots.dir", "target/error-screenshots"));
        int i = 0;
        for (Shell shell : syncExec(() -> Display.getCurrent().getShells())) {
            try {
                Screenshot.ofShell(shell).saveTo(dir.resolve(step.replaceAll("\\W", "") + "-window" + i++ + ".png"));
            } catch (RuntimeException e) {
                System.err.println("No screenshot of " + shell + ": " + e);
            }
        }
    }

    public static String dumpAll() {
        StringBuilder out = new StringBuilder();
        for (Shell shell : Display.getCurrent().getShells()) {
            if (!shell.isDisposed() && shell.isVisible()) {
                dump(shell, 0, out);
            }
        }
        return out.toString();
    }

    private static void dump(Widget widget, int depth, StringBuilder out) {
        out.append("  ".repeat(depth)).append(widget.getClass().getSimpleName());
        append(out, widget, "getText");
        append(out, widget, "getToolTipText");
        out.append('\n');
        if (widget instanceof ToolBar toolBar) {
            for (ToolItem item : toolBar.getItems()) {
                dump(item, depth + 1, out);
            }
        }
        if (widget instanceof Composite composite) {
            for (Control child : composite.getChildren()) {
                dump(child, depth + 1, out);
            }
        }
    }

    private static void append(StringBuilder out, Widget widget, String getter) {
        try {
            Method method = widget.getClass().getMethod(getter);
            Object value = method.invoke(widget);
            if (value instanceof String text && !text.isEmpty()) {
                out.append(' ').append(getter.substring(3)).append("='").append(text.replace('\n', ' ')).append('\'');
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // widget without that property
        }
    }
    // CSON: IllegalCatch
}
