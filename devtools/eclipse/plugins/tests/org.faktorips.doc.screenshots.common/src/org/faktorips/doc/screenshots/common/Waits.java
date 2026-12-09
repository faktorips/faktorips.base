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

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import org.eclipse.swt.widgets.Shell;
import org.eclipse.swtbot.swt.finder.utils.SWTBotPreferences;
import org.eclipse.swtbot.swt.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;

/**
 * Waiting for the UI and repeating steps that the UI did not take over. All waiting times are in
 * {@link Timing}.
 */
public class Waits {

    private final Session session;

    public Waits(Session session) {
        this.session = session;
    }

    /**
     * Waits until the UI has taken over what the last step did: dependent fields, validation,
     * repaints.
     */
    public void forUi() {
        Workbench.waitForUi();
    }

    /** Waits until the workspace build and the code generation of Faktor-IPS are done. */
    public void forBuild() {
        Workbench.waitForBackgroundJobs(Timing.BUILD_TIMEOUT);
    }

    /**
     * Waits until the table has the given number of rows (a button moved entries, the UI updates
     * asynchronously).
     */
    public void forRows(SWTBotTable table, int rows) {
        session.bot().waitUntil(new DefaultCondition() {
            @Override
            public boolean test() {
                return table.rowCount() == rows;
            }

            @Override
            public String getFailureMessage() {
                return "The table has " + table.rowCount() + " rows instead of " + rows;
            }
        });
    }

    /**
     * Wizards and dialogs validate asynchronously. The screenshot must show the state in which the
     * reader can press the button, and if it never gets enabled, the tutorial step is broken.
     */
    public void untilEnabled(SWTBotShell dialog, String buttonText) {
        session.bot().waitUntil(Conditions.widgetIsEnabled(dialog.bot().button(buttonText)));
    }

    /** Waits for a dialog opened from the workbench window and returns it. */
    public SWTBotShell forDialog() {
        return forDialogOtherThan(null, "No dialog opened");
    }

    /**
     * Waits for a dialog that is neither the workbench window nor the given window (the dialog that
     * opens the dialog), activates it and returns it.
     */
    SWTBotShell forDialogOtherThan(Shell parent, String failure) {
        Shell workbench = session.workbenchShell();
        session.bot().waitUntil(new DefaultCondition() {
            @Override
            public boolean test() {
                return syncExec(() -> {
                    Shell active = workbench.getDisplay().getActiveShell();
                    return active != null && active != workbench && active != parent;
                });
            }

            @Override
            public String getFailureMessage() {
                return failure;
            }
        });
        SWTBotShell dialog = session.bot().activeShell();
        dialog.activate();
        return dialog;
    }

    /**
     * Does the step again if the UI did not take it over (dialogs and editors update dependent
     * fields asynchronously and sometimes reset a field): up to {@link Timing#FIELD_ATTEMPTS}
     * times, until it returns {@code true}. Every attempt that did not work is logged, so a step
     * that needs the retries is visible in the output of the build.
     *
     * @param failure the message of the failure if no attempt worked
     */
    public static void retry(String failure, BooleanSupplier attempt) {
        retry(() -> failure, attempt);
    }

    /** Like {@link #retry(String, BooleanSupplier)}, the message is created when it is needed. */
    public static void retry(Supplier<String> failure, BooleanSupplier attempt) {
        for (int i = 1; i <= Timing.FIELD_ATTEMPTS; i++) {
            if (attempt.getAsBoolean()) {
                return;
            }
            System.err.println("=== attempt " + i + " of " + Timing.FIELD_ATTEMPTS + " failed: " + failure.get());
        }
        throw new IllegalStateException(failure.get());
    }

    /**
     * Runs the action with a different time SWTBot waits for a widget, e.g. short to ask whether a
     * widget exists.
     */
    public static <T> T withTimeout(long timeoutMs, Supplier<T> action) {
        long before = SWTBotPreferences.TIMEOUT;
        SWTBotPreferences.TIMEOUT = timeoutMs;
        try {
            return action.get();
        } finally {
            SWTBotPreferences.TIMEOUT = before;
        }
    }
}
