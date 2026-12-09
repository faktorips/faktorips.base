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

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Shell;

/**
 * Opens a context menu like a reader does and takes its image. SWTBot clicks the entries of a menu
 * without showing it, so the menu is opened by the window system (it stays open in a loop of its
 * own, after a click of the real mouse that gives the window the keyboard focus), the entries are
 * reached with the cursor keys, which highlights them as in the manual images, and the screen is
 * copied while the menu is open.
 */
public final class ContextMenus {

    private static final long STEP_MS = Timing.scaled(400);

    /** Pixels below the top edge of a window that are in its title bar, at 100 percent scaling. */
    private static final int TITLE_BAR_OFFSET = 12;

    private ContextMenus() {
        // utility class
    }

    /**
     * Shows the context menu of the control at the given display location, goes down the path of
     * entries (each entry of the path opens the next submenu) and takes the image of the area while
     * the last entry is highlighted. The menu is closed afterwards without invoking an entry.
     *
     * @param control the control with the context menu
     * @param location where the menu opens, in display coordinates (the top left corner of the
     *            menu)
     * @param path the texts of the entries to select, a text matches the start of the label
     *            (without mnemonic and accelerator)
     * @param area the area of the screen that is saved, in display coordinates
     * @param language the language of the tutorial
     * @param image the image to save
     */
    public static void screenshot(Control control,
            Point location,
            List<String> path,
            Rectangle area,
            TutorialLanguage language,
            DocImage image) {
        Display display = control.getDisplay();
        Menu menu = ui(display, control::getMenu);
        if (menu == null) {
            throw new IllegalStateException("The control has no context menu: " + control);
        }
        try {
            giveWindowTheKeyboardFocus(display, ui(display, control::getShell));
            ui(display, () -> {
                menu.setLocation(location);
                return null;
            });
            display.asyncExec(() -> menu.setVisible(true));
            Workbench.sleep(STEP_MS * 3);
            if (!ui(display, menu::isVisible)) {
                throw new IllegalStateException("The context menu did not open for " + image);
            }
            Menu current = menu;
            for (String entry : path) {
                // read in the UI thread; the menu loop of the window system runs it
                Menu opened = current;
                int presses = ui(display, () -> pressesTo(opened, entry));
                for (int i = 0; i < presses; i++) {
                    key(display, SWT.ARROW_DOWN);
                    Workbench.sleep(STEP_MS / 2);
                }
                Menu submenu = ui(display, () -> submenuOf(opened, entry));
                if (submenu != null) {
                    key(display, SWT.ARROW_RIGHT);
                    Workbench.sleep(STEP_MS * 2);
                    current = submenu;
                }
            }
            Workbench.sleep(STEP_MS);
            Screenshot.ofRegion(ui(display, control::getShell), area).saveNow(language, image);
        } finally {
            // one key per open menu level, a few more if the menu does not close
            for (int i = 0; i < path.size() + 4 && ui(display, menu::isVisible); i++) {
                key(display, SWT.ESC);
                Workbench.sleep(STEP_MS);
            }
        }
        if (ui(display, menu::isVisible)) {
            // the menu loop of the window system must not stay open, the next step would block
            ui(display, () -> {
                menu.setVisible(false);
                return null;
            });
            Workbench.sleep(STEP_MS);
            throw new IllegalStateException(
                    "The context menu did not close with the Escape key after the screenshot of "
                            + image + " (the keys of the test do not reach the window?)");
        }
    }

    /**
     * Runs the supplier in the UI thread and returns its result. An exception of the supplier is
     * thrown in the calling thread (SWTBot's own {@code syncExec} would hide it).
     */
    private static <T> T ui(Display display, Supplier<T> supplier) {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        display.syncExec(() -> {
            // CSOFF: IllegalCatch
            try {
                result.set(supplier.get());
            } catch (RuntimeException | Error e) {
                // handed over to the calling thread
                failure.set(e);
            }
            // CSON: IllegalCatch
        });
        if (failure.get() != null) {
            throw new IllegalStateException(failure.get().getMessage(), failure.get());
        }
        return result.get();
    }

    /**
     * The number of cursor-down keys from the state "nothing selected" (or the first entry of a
     * submenu) to the entry.
     */
    private static int pressesTo(Menu menu, String entry) {
        List<MenuItem> navigable = new ArrayList<>();
        for (MenuItem item : menu.getItems()) {
            if ((item.getStyle() & SWT.SEPARATOR) == 0 && item.isEnabled()) {
                navigable.add(item);
            }
        }
        for (int i = 0; i < navigable.size(); i++) {
            if (label(navigable.get(i)).startsWith(entry)) {
                // the first press selects the first entry of the main menu, a submenu already has
                // it selected
                return menu.getParentMenu() == null ? i + 1 : i;
            }
        }
        List<String> labels = new ArrayList<>();
        for (MenuItem item : menu.getItems()) {
            labels.add(label(item));
        }
        throw new IllegalStateException("No enabled entry '" + entry + "' in the menu, it has " + labels);
    }

    private static Menu submenuOf(Menu menu, String entry) {
        for (MenuItem item : menu.getItems()) {
            if (label(item).startsWith(entry)) {
                return item.getMenu();
            }
        }
        return null;
    }

    /** The text of an entry without the mnemonic marker and the accelerator. */
    private static String label(MenuItem item) {
        String text = item.getText();
        int tab = text.indexOf('\t');
        if (tab >= 0) {
            text = text.substring(0, tab);
        }
        return text.replace("&", "");
    }

    /**
     * On Windows, the keys that are posted to navigate the menu only reach the foreground window,
     * and the window of the test is not in front of the console of the build. A click of the real
     * mouse on the title bar makes it the foreground window. (A click on the tree item must not be
     * used: a click that Windows takes for the start of a drag moves the file onto its own folder,
     * with a dialog "Name Conflict".) Other platforms do not need it.
     */
    public static void giveWindowTheKeyboardFocus(Display display, Shell shell) {
        if (!"win32".equals(SWT.getPlatform())) {
            return;
        }
        Point titleBar = ui(display, () -> {
            Rectangle bounds = shell.getBounds();
            return new Point(bounds.x + bounds.width / 2, bounds.y + TITLE_BAR_OFFSET);
        });
        mouse(display, SWT.MouseMove, titleBar, 0);
        Workbench.sleep(STEP_MS / 2);
        click(display, titleBar, 1);
        Workbench.sleep(STEP_MS);
    }

    /**
     * Moves the real mouse pointer to the point (display coordinates) and waits for the tooltip of
     * the control below it. Windows only shows a tooltip when the pointer was moved there, a posted
     * event for the control does not do it.
     */
    public static void hover(Display display, Point at, long tooltipDelayMillis) {
        mouse(display, SWT.MouseMove, new Point(at.x - 3, at.y - 3), 0);
        Workbench.sleep(STEP_MS / 2);
        mouse(display, SWT.MouseMove, at, 0);
        Workbench.sleep(tooltipDelayMillis);
    }

    private static void mouse(Display display, int type, Point at, int button) {
        Event event = new Event();
        event.type = type;
        event.x = at.x;
        event.y = at.y;
        event.button = button;
        // moving the cursor needs the UI thread
        ui(display, () -> display.post(event));
    }

    private static void click(Display display, Point at, int button) {
        mouse(display, SWT.MouseDown, at, button);
        mouse(display, SWT.MouseUp, at, button);
    }

    private static void key(Display display, int keyCode) {
        Event down = new Event();
        down.type = SWT.KeyDown;
        down.keyCode = keyCode;
        display.post(down);
        Event up = new Event();
        up.type = SWT.KeyUp;
        up.keyCode = keyCode;
        display.post(up);
    }
}
