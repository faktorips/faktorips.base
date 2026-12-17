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

import java.util.List;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.custom.CTabItem;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;

/**
 * The images of dialogs and context menus as the reader sees them. Every image first brings the
 * dialog into the state of the reader's screen (see {@link ShellPresentation}).
 */
public class DialogShots {

    private final Session session;
    private final Waits waits;
    private final Dialogs dialogs;
    private final DialogLayout layout;

    public DialogShots(Session session, Waits waits, Dialogs dialogs, DialogLayout layout) {
        this.session = session;
        this.waits = waits;
        this.dialogs = dialogs;
        this.layout = layout;
    }

    /** The screenshot of the dialog as the reader sees it. */
    public void of(SWTBotShell dialog, DocImage image) {
        prepare(dialog);
        Screenshot.ofShell(dialog.widget).save(session.language(), image);
    }

    /** The screenshot of the dialog as the reader sees it, then "Click OK". */
    public void andOk(SWTBotShell dialog, DocImage image) {
        of(dialog, image);
        dialogs.ok(dialog);
    }

    /** The screenshot of the dialog, if there is an image for it. */
    public void ofIfPresent(SWTBotShell dialog, DocImage image) {
        if (image != null) {
            of(dialog, image);
        }
    }

    /**
     * The upper part of the dialog down to a control, for the images that show only the first lines
     * of a page.
     */
    public void upTo(SWTBotShell dialog, Control lastControl, int margin, DocImage image) {
        prepare(dialog);
        Screenshot.ofShell(dialog.widget).bottomBelow(lastControl, margin).save(session.language(), image);
    }

    /**
     * The screenshot of a dialog in front of the editor or view it belongs to, so that the reader
     * sees where to start: the part of the background control from its top left corner to a margin
     * right of and below the dialog.
     */
    public void inFront(SWTBotShell dialog, Control background, int margin, DocImage image) {
        prepare(dialog);
        Screenshot.ofShell(dialog.widget).inFrontOf(background, margin).saveAsShown(session.language(), image);
    }

    /**
     * Like {@link #inFront(SWTBotShell, Control, int, DocImage)}, with red frames around what the
     * reader has to click or fill: each of the controls and the OK button get a frame of their own,
     * the items (rows, tabs) too.
     *
     * @param frames {@link Control}s, {@link TableItem}s or {@link CTabItem}s
     */
    public void inFront(SWTBotShell dialog, Control background, DocImage image, Object... frames) {
        layout.fit(dialog.widget);
        if (frames.length > 0 && frames[0] instanceof Control anchor
                && syncExec(() -> anchor.getShell() != dialog.widget)) {
            ShellPresentation.placeBelow(dialog.widget, anchor, background);
        }
        ShellPresentation.activate(dialog.widget);
        ShellPresentation.repaintCompletely(dialog.widget);
        Screenshot shot = Screenshot.ofShell(dialog.widget).inFrontOf(background, 10_000);
        for (Object frame : frames) {
            if (frame == null || ShellPresentation.hiddenByDialog(dialog.widget, frame)) {
                continue;
            }
            highlight(shot, frame);
        }
        if (frames.length > 0) {
            shot.highlight(dialog.bot().button(IDialogConstants.OK_LABEL).widget);
        }
        shot.saveAsShown(session.language(), image);
    }

    private static void highlight(Screenshot shot, Object frame) {
        if (frame instanceof Control control) {
            shot.highlight(control);
        } else if (frame instanceof TableItem item) {
            shot.highlight(item);
        } else if (frame instanceof CTabItem item) {
            shot.highlight(item);
        } else {
            throw new IllegalArgumentException("Cannot frame " + frame);
        }
    }

    /**
     * The image of the context menu of a tree item, with the entries of the path highlighted (see
     * {@link ContextMenus}). The area starts at the left edge of the tree, a little above the item,
     * and is as wide and as high as given; the menu opens at the label of the item.
     *
     * @param width the width of the area in pixels, from the left edge of the tree to the right
     *            edge of the last submenu
     * @param height the height of the area in pixels, from a little above the item to the bottom of
     *            the menu
     * @param path the entries to select, see {@link ContextMenus#screenshot}
     */
    public void contextMenu(SWTBotTreeItem item, int width, int height, DocImage image, String... path) {
        item.select();
        waits.forUi();
        Tree tree = syncExec(() -> item.widget.getParent());
        // The menu grows downwards from the item. An item low in the view pushes the menu below the
        // window, where
        // the screen shows whatever lies behind it. So the item moves up, just below its parent
        // folder.
        syncExec(() -> {
            TreeItem parent = item.widget.getParentItem();
            tree.setTopItem(parent == null ? item.widget : parent);
        });
        waits.forUi();
        Rectangle[] geometry = syncExec(() -> {
            Rectangle bounds = item.widget.getBounds();
            Rectangle treeArea = tree.getClientArea();
            Point label = tree.toDisplay(bounds.x + bounds.width / 2, bounds.y + bounds.height / 2);
            Point treeOrigin = tree.toDisplay(0, 0);
            return new Rectangle[] { new Rectangle(label.x, label.y, 0, 0),
                    new Rectangle(treeOrigin.x, treeOrigin.y, treeArea.width, treeArea.height) };
        });
        Point location = new Point(geometry[0].x, geometry[0].y);
        Rectangle area = new Rectangle(geometry[1].x, Math.max(geometry[1].y, location.y - 100), width, height);
        // never beyond the bottom of the window: below it the image would show what lies behind
        // (the console)
        Rectangle window = syncExec(() -> {
            Shell shell = tree.getShell();
            return shell.getDisplay().map(shell, null, shell.getClientArea());
        });
        area.height = Math.min(area.height, window.y + window.height - area.y);
        ContextMenus.screenshot(tree, location, List.of(path), area, session.language(), image);
    }

    private void prepare(SWTBotShell dialog) {
        layout.fit(dialog.widget);
        ShellPresentation.activate(dialog.widget);
        ShellPresentation.repaintCompletely(dialog.widget);
    }
}
