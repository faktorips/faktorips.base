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

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.custom.CTabItem;
import org.eclipse.swt.custom.StackLayout;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.TabFolder;
import org.eclipse.swt.widgets.TableItem;

/**
 * What has to be done to a window before the reader's view of it is taken: size to the page that is
 * shown, active title bar, complete repaint, and where a dialog in front of an editor goes.
 * Platform specifics (Windows) are contained here.
 */
final class ShellPresentation {

    private static final int WIZARD_PAGE_MARGIN = 20;

    private ShellPresentation() {
        // utility
    }

    /**
     * Gives the dialog the height that the page it shows needs: not less, so that nothing is cut
     * off, and not more, so that there is no empty space below the fields. The preferred size of
     * the dialog itself is no help, as it is the one of the largest page of a tabbed dialog or a
     * wizard.
     */
    static void showWholeContent(Shell shell) {
        syncExec(() -> {
            Rectangle bounds = shell.getBounds();
            Rectangle screen = shell.getDisplay().getBounds();
            int height = pageHeightOf(shell, bounds.height);
            if (height < 0) {
                height = Math.max(bounds.height, shell.computeSize(SWT.DEFAULT, SWT.DEFAULT).y);
            }
            int width = Math.min(Math.max(bounds.width, shell.computeSize(SWT.DEFAULT, SWT.DEFAULT).x), screen.width);
            height = Math.min(height, screen.height);
            if (width != bounds.width || height != bounds.height) {
                shell.setSize(width, height);
                shell.layout(true, true);
            }
        });
        Workbench.waitForUi();
    }

    /**
     * Makes Windows paint everything in the dialog. Group boxes that were created or revealed late
     * (e.g. on a tab that was only visited) have a frame in the image or not, depending on the
     * timing. After a complete repaint they never have one, so the images are the same in every
     * run. (A change of the size and back does the same, but lays out some dialogs differently.)
     */
    static void repaintCompletely(Shell shell) {
        syncExec(() -> {
            hideKeyboardCues(shell);
            Rectangle bounds = shell.getBounds();
            shell.redraw(0, 0, bounds.width, bounds.height, true);
            shell.update();
        });
        Workbench.waitForUi();
    }

    /**
     * Makes the dialog the active window, because a reader works in it and does not see the grey
     * title bar of an inactive window. Windows does not always allow it at the first attempt, so it
     * tries again and says so if the dialog stays inactive.
     */
    static void activate(Shell shell) {
        if (!SWT.getPlatform().equals("win32")) {
            syncExec(shell::forceActive);
            return;
        }
        for (int attempt = 1; attempt <= 5; attempt++) {
            if (syncExec(() -> {
                shell.forceActive();
                return shell.getDisplay().getActiveShell() == shell;
            })) {
                Workbench.waitForUi();
                return;
            }
            sleep(300);
        }
        System.err.println(
                "The dialog '" + syncExec(shell::getText) + "' is not the active window, its title bar is grey");
    }

    /**
     * The dialog below the control (the reader sees the control and the dialog that it opened),
     * within the screen.
     */
    static void placeBelow(Shell dialog, Control anchor, Control background) {
        syncExec(() -> {
            Rectangle anchorBounds = anchor.getDisplay().map(anchor.getParent(), null, anchor.getBounds());
            Rectangle bounds = dialog.getBounds();
            // the dialog stays within the editor, so that nothing but the editor is in the image
            Rectangle screen = background.getDisplay().map(background.getParent(), null, background.getBounds());
            int x = Math.max(screen.x, Math.min(anchorBounds.x + anchorBounds.width / 2 - bounds.width / 2,
                    screen.x + screen.width - bounds.width));
            int y = Math.max(screen.y, Math.min(anchorBounds.y + anchorBounds.height + 30,
                    screen.y + screen.height - bounds.height));
            dialog.setLocation(x, y);
        });
        Workbench.waitForUi();
    }

    /** A frame around something that the dialog covers would be a frame around nothing. */
    static boolean hiddenByDialog(Shell dialog, Object frame) {
        return syncExec(() -> {
            Control parent;
            Rectangle bounds;
            if (frame instanceof Control control) {
                parent = control.getParent();
                bounds = control.getBounds();
                if (control.getShell() == dialog) {
                    return false;
                }
            } else if (frame instanceof TableItem item) {
                parent = item.getParent();
                bounds = item.getBounds();
            } else if (frame instanceof CTabItem item) {
                parent = item.getParent();
                bounds = item.getBounds();
            } else {
                return false;
            }
            if (parent.getShell() == dialog) {
                return false;
            }
            Rectangle shown = parent.getDisplay().map(parent, null, bounds);
            return dialog.getBounds().contains(shown.x + shown.width / 2, shown.y + shown.height / 2);
        });
    }

    /**
     * Hides the keyboard cues of Windows: the underlined mnemonics and the dotted focus rectangles
     * appear as soon as a key was pressed in the process, for example by the navigation in a
     * context menu, and then depend on what ran before. A reader who works with the mouse does not
     * see them.
     */
    private static void hideKeyboardCues(Shell shell) {
        if (!SWT.getPlatform().equals("win32")) {
            return;
        }
        // CSOFF: IllegalCatch
        try {
            Class<?> os = Class.forName("org.eclipse.swt.internal.win32.OS", true, Display.class.getClassLoader());
            long handle = (Long)Control.class.getField("handle").get(shell);
            // WM_UPDATEUISTATE, UIS_SET (1) for UISF_HIDEFOCUS | UISF_HIDEACCEL (1 | 2) in the high
            // word
            os.getMethod("SendMessage", long.class, int.class, long.class, long.class).invoke(null, handle, 0x128,
                    1L | (3L << 16), 0L);
        } catch (ReflectiveOperationException | RuntimeException e) {
            System.err.println("Cannot hide the keyboard cues of Windows: " + e);
        }
        // CSON: IllegalCatch
    }

    /**
     * The height of the dialog when the page that is shown has exactly the room it needs, or -1 if
     * the dialog has no pages.
     */
    private static int pageHeightOf(Shell shell, int currentHeight) {
        Composite container = pageContainer(shell);
        if (container == null) {
            return -1;
        }
        Control page = shownPage(container);
        if (page == null) {
            return -1;
        }
        int room = container.getClientArea().height;
        int needed = page.computeSize(container.getClientArea().width, SWT.DEFAULT).y;
        if (container.getLayout() != null
                && container.getLayout().getClass().getName().contains("PageContainerFillLayout")) {
            // the preferred height of a page misses the margin of the wizard page
            needed += WIZARD_PAGE_MARGIN;
        }
        return currentHeight - (room - needed);
    }

    private static Control shownPage(Composite container) {
        if (container instanceof TabFolder folder) {
            return folder.getSelectionIndex() < 0 ? null : folder.getItem(folder.getSelectionIndex()).getControl();
        }
        if (container instanceof CTabFolder folder) {
            return folder.getSelection() == null ? null : folder.getSelection().getControl();
        }
        if (container.getLayout() instanceof StackLayout stack) {
            return stack.topControl;
        }
        // the page container of a wizard dialog: the page that is visible
        Control page = null;
        for (Control child : container.getChildren()) {
            if (child.isVisible()) {
                page = child;
            }
        }
        return page;
    }

    /**
     * The first tab folder or wizard page container (a composite that stacks its pages) in the
     * dialog.
     */
    private static Composite pageContainer(Control control) {
        if (!control.isVisible()) {
            return null;
        }
        if (control instanceof TabFolder folder) {
            return folder;
        }
        if (control instanceof CTabFolder folder && !(control.getShell().getParent() == null
                && control.getShell().getText().contains(" - "))) {
            return folder;
        }
        if (control instanceof Composite composite) {
            if (stacksPages(composite)) {
                return composite;
            }
            for (Control child : composite.getChildren()) {
                Composite found = pageContainer(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static boolean stacksPages(Composite composite) {
        return composite.getLayout() instanceof StackLayout || composite.getLayout() != null
                && composite.getLayout().getClass().getName().contains("PageContainerFillLayout");
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
