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

import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;

/**
 * The size and place of dialogs. A dialog has the size of its content when the reader sees it,
 * which is not always right; here the steps of a chapter correct it.
 */
public class DialogLayout {

    private final Waits waits;

    /**
     * The dialog whose size was set by hand ({@link #resizeTo}), which must not be given the size
     * of its content.
     */
    private Shell fixedSize;

    public DialogLayout(Waits waits) {
        this.waits = waits;
    }

    /**
     * Sets the size of a dialog (the reader's dialog has the size of its content, which is not
     * always right).
     */
    public void resizeTo(SWTBotShell dialog, int width, int height) {
        fixedSize = dialog.widget;
        syncExec(() -> {
            dialog.widget.setSize(width, height);
            dialog.widget.layout(true, true);
        });
        waits.forUi();
    }

    /**
     * Sets the height of a dialog and keeps its width, for a dialog whose pages are higher than
     * their content.
     */
    public void resizeHeightTo(SWTBotShell dialog, int height) {
        int width = syncExec(() -> dialog.widget.getSize().x);
        resizeTo(dialog, width, height);
    }

    /**
     * Makes a dialog at least that wide, for pages whose layout needs more room than the dialog
     * got.
     */
    public void widenTo(SWTBotShell dialog, int width) {
        syncExec(() -> {
            Shell shell = dialog.widget;
            Rectangle bounds = shell.getBounds();
            if (bounds.width < width) {
                shell.setSize(width, bounds.height);
                shell.layout(true, true);
            }
        });
        waits.forUi();
    }

    /**
     * Puts a dialog into the middle of another one, like the window system does it for a dialog of
     * a dialog.
     */
    public void centerOver(SWTBotShell dialog, SWTBotShell parent) {
        syncExec(() -> {
            Rectangle outer = parent.widget.getBounds();
            Rectangle inner = dialog.widget.getBounds();
            dialog.widget.setLocation(outer.x + (outer.width - inner.width) / 2,
                    outer.y + (outer.height - inner.height) / 2);
        });
        waits.forUi();
    }

    /**
     * A dialog that is smaller than its content (the layout needs more room than the dialog got) is
     * enlarged, and a dialog with empty space below its page is made smaller. A dialog whose size
     * was set by {@link #resizeTo} keeps it.
     */
    public void fitToContent(SWTBotShell dialog) {
        fit(dialog.widget);
    }

    void fit(Shell shell) {
        if (shell != fixedSize) {
            ShellPresentation.showWholeContent(shell);
        }
    }
}
