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

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.custom.CTabItem;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.ImageLoader;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;

/**
 * A screenshot of a part of the screen, defined by the bounds of widgets.
 * <p>
 * The pixels are copied from the screen ({@link GC#copyArea(Image, int, int)}), so the screenshot
 * looks exactly like what a user sees, including the native window decorations of the operating
 * system. This needs a real, unlocked desktop session: on a Jenkins agent running as a Windows
 * service (session 0) the result is an empty image. Before copying, the window is brought to the
 * front, and afterwards the copy is checked against what the window renders of itself, so that a
 * covering window fails the test instead of ending up in the documentation.
 * <p>
 * All coordinates are display coordinates.
 */
public final class Screenshot {

    /** How often a screenshot is taken again if the screen does not show our window. */
    private static final int SAVE_ATTEMPTS = 5;

    private static final int HIGHLIGHT_WIDTH = 2;
    private static final int HIGHLIGHT_PADDING = 3;

    /**
     * The width of the frame line that Windows draws around a window, the rest of the trim is
     * invisible.
     */
    private static final int VISIBLE_BORDER = 1;

    /** Share of sampled pixels that may differ between screen copy and self-rendered control. */
    private static final double MAX_MISMATCH = 0.3;

    private Rectangle area;
    private final List<Rectangle> highlights = new ArrayList<>();
    private final Shell shell;
    /** A control in the screenshot used to check that the screen really shows our window. */
    private final Control reference;

    /**
     * The tab of the selected editor, which is put above the image: the row of tabs without the
     * other editors.
     */
    private Rectangle tabArea;

    private Screenshot(Rectangle area, Shell shell, Control reference) {
        this.area = area;
        this.shell = shell;
        this.reference = reference;
    }

    /**
     * A screenshot of a region of the screen, e.g. an open context menu. The window is not brought
     * to the front before ({@link #saveAsShown}), as that would close the menu, and the pixels are
     * not verified.
     *
     * @param area the region in display coordinates
     */
    public static Screenshot ofRegion(Shell shell, Rectangle area) {
        return new Screenshot(area, shell, null);
    }

    /**
     * A screenshot of a window including its title bar and border, but without the invisible border
     * that Windows adds around windows (see {@link #visibleBounds(Shell)}).
     */
    public static Screenshot ofShell(Shell shell) {
        return syncExec(() -> new Screenshot(visibleBounds(shell), shell, largestChild(shell)));
    }

    /**
     * The bounds of the window without its invisible border. Windows 10 and 11 make the window
     * rectangle wider than what is drawn: at the left, the right and the bottom there is a border
     * for resizing and for the shadow (7 pixels at 100 percent scaling), and the screen content
     * behind the window shines through it. Of the trim between the window rectangle and the client
     * area, only one pixel is the line that Windows draws. The title bar starts at the top edge.
     */
    private static Rectangle visibleBounds(Shell shell) {
        Rectangle bounds = shell.getBounds();
        if (!"win32".equals(SWT.getPlatform())) {
            return bounds;
        }
        Rectangle client = shell.getClientArea();
        Point origin = shell.toDisplay(client.x, client.y);
        int left = Math.max(0, origin.x - bounds.x - VISIBLE_BORDER);
        int right = Math.max(0, bounds.x + bounds.width - origin.x - client.width - VISIBLE_BORDER);
        int bottom = Math.max(0, bounds.y + bounds.height - origin.y - client.height - VISIBLE_BORDER);
        return new Rectangle(bounds.x + left, bounds.y, bounds.width - left - right, bounds.height - bottom);
    }

    /**
     * A screenshot of a control.
     */
    public static Screenshot of(Control control) {
        return syncExec(() -> new Screenshot(displayBounds(control), control.getShell(), control));
    }

    /**
     * Puts the tab of the selected editor above the screenshot of its page. The other tabs of the
     * folder are not shown, they would confuse the reader.
     */
    public Screenshot withSelectedTabOf(CTabFolder folder) {
        tabArea = syncExec(() -> {
            Rectangle tab = folder.getDisplay().map(folder, null, folder.getSelection().getBounds());
            Rectangle top = displayBounds(folder);
            return new Rectangle(tab.x, top.y, tab.width, area.y - top.y);
        });
        return this;
    }

    /** Extends the area so that it also contains the given control. */
    public Screenshot including(Control control) {
        area = area.union(syncExec(() -> displayBounds(control)));
        return this;
    }

    /** Cuts off everything right of the given control. */
    public Screenshot rightEdgeAt(Control control) {
        Rectangle bounds = syncExec(() -> displayBounds(control));
        area = new Rectangle(area.x, area.y, bounds.x + bounds.width - area.x, area.height);
        return this;
    }

    /** Cuts off everything below the given control and a margin. */
    public Screenshot bottomBelow(Control control, int margin) {
        Rectangle bounds = syncExec(() -> displayBounds(control));
        return bottomAt(bounds.y + bounds.height + margin);
    }

    /** Cuts off everything below the lower edge of the given control. */
    public Screenshot bottomAtEdgeOf(Control control) {
        Rectangle bounds = syncExec(() -> displayBounds(control));
        return bottomAt(bounds.y + bounds.height);
    }

    /**
     * A dialog in front of the editor it belongs to: the image shows the dialog and the part of the
     * background control from its top left corner to a margin right of and below the dialog. Has to
     * be saved with {@link #saveAsShown}, as saving it with {@link #save} would bring the
     * background in front of the dialog.
     */
    public Screenshot inFrontOf(Control background, int margin) {
        Rectangle back = syncExec(() -> displayBounds(background));
        int right = Math.max(area.x + area.width, Math.min(back.x + back.width, area.x + area.width + margin));
        int bottom = Math.max(area.y + area.height, Math.min(back.y + back.height, area.y + area.height + margin));
        int left = Math.min(area.x, back.x);
        int top = Math.min(area.y, back.y);
        area = new Rectangle(left, top, right - left, bottom - top);
        return this;
    }

    /** Cuts off everything below the given display y coordinate. */
    public Screenshot bottomAt(int y) {
        area = new Rectangle(area.x, area.y, area.width, Math.max(1, y - area.y));
        return this;
    }

    /** Cuts off the empty space below the last row of the table, leaving a small margin. */
    public Screenshot bottomAtLastRowOf(Table table, int margin) {
        int lastRowBottom = syncExec(() -> {
            Rectangle tableBounds = displayBounds(table);
            int count = table.getItemCount();
            if (count == 0) {
                return tableBounds.y + table.getHeaderHeight();
            }
            Rectangle itemBounds = table.getItem(count - 1).getBounds();
            return table.toDisplay(0, itemBounds.y + itemBounds.height).y;
        });
        return bottomAt(Math.min(lastRowBottom + margin, area.y + area.height));
    }

    /**
     * Cuts off the empty space below the last visible item of the tree, leaving a small margin.
     */
    public Screenshot bottomAtLastItemOf(Tree tree, int margin) {
        int lastItemBottom = syncExec(() -> {
            TreeItem last = lastVisibleItem(tree.getItems());
            Rectangle treeBounds = displayBounds(tree);
            if (last == null) {
                return treeBounds.y + tree.getHeaderHeight();
            }
            Rectangle itemBounds = last.getBounds();
            return tree.toDisplay(0, itemBounds.y + itemBounds.height).y;
        });
        return bottomAt(Math.min(lastItemBottom + margin, area.y + area.height));
    }

    /**
     * Draws a red frame around the given controls, like the manually created tutorial images do to
     * point out what the reader has to fill in. Several controls in one call get one common frame.
     */
    public Screenshot highlight(Control... controls) {
        highlights.add(syncExec(() -> {
            Rectangle union = displayBounds(controls[0]);
            for (Control control : controls) {
                union = union.union(displayBounds(control));
            }
            return union;
        }));
        return this;
    }

    /** Draws a red frame around a node of a tree. */
    public Screenshot highlight(TreeItem item) {
        highlights.add(syncExec(() -> item.getDisplay().map(item.getParent(), null, item.getBounds())));
        return this;
    }

    /** Draws a red frame around a row of a table. */
    public Screenshot highlight(TableItem item) {
        highlights.add(syncExec(() -> item.getDisplay().map(item.getParent(), null, item.getBounds())));
        return this;
    }

    /** Draws a red frame around the tab of a tab folder, e.g. the page of an editor. */
    public Screenshot highlight(CTabItem item) {
        highlights.add(syncExec(() -> item.getDisplay().map(item.getParent(), null, item.getBounds())));
        return this;
    }

    /**
     * Draws a red frame around a button of a toolbar, to point out which one the reader has to
     * click.
     */
    public Screenshot highlight(ToolItem item) {
        highlights.add(syncExec(
                () -> item.getDisplay().map(item.getParent(), null, item.getBounds())));
        return this;
    }

    /**
     * Saves the screenshot as
     * {@code <docscreenshots.output>/tutorial/<images folder>/<image name>.png}, the layout of the
     * images in the tutorial repository.
     *
     * @return the written file, or {@code null} if the tutorial in this language has no such image
     *             (the step is still done, see {@link TutorialLanguage#GERMAN_ONLY})
     */
    public Path save(TutorialLanguage language, DocImage image) {
        if (!language.hasImage(image)) {
            return null;
        }
        Path file = imageFile(language, image);
        createDirectories(file);
        for (int attempt = 1;; attempt++) {
            syncExec(() -> Workbench.bringToFront(shell));
            waitForPaint();
            try {
                captureOnUiThread(file);
                return file;
            } catch (IllegalStateException e) {
                // e.g. the screen does not show our window (covered, locked, display asleep): try
                // again, then fail
                if (attempt == SAVE_ATTEMPTS) {
                    throw e;
                }
                System.err.println("=== attempt " + attempt + " of " + SAVE_ATTEMPTS + " to save " + file.getFileName()
                        + " failed, trying again: " + e.getMessage());
                Timing.retryPause();
            }
        }
    }

    /** Like {@link #save}, but takes the screen as it is: no window is brought to the front. */
    public Path saveAsShown(TutorialLanguage language, DocImage image) {
        if (!language.hasImage(image)) {
            return null;
        }
        waitForPaint();
        return saveTo(imageFile(language, image));
    }

    /**
     * Like {@link #saveAsShown}, but takes the screen immediately: for an open menu, which a modal
     * loop of the window system keeps open and which must not be disturbed by dispatching events.
     */
    public Path saveNow(TutorialLanguage language, DocImage image) {
        if (!language.hasImage(image)) {
            return null;
        }
        return saveTo(imageFile(language, image));
    }

    private static Path imageFile(TutorialLanguage language, DocImage image) {
        return outputDirectory().resolve("tutorial").resolve(language.imagesFolder(image))
                .resolve(language.imageName(image) + ".png");
    }

    /**
     * Saves the screenshot to the given file, without bringing the window to the front or verifying
     * the pixels. For diagnosing a failed step (SWTBot's own error screenshot is empty on some
     * systems).
     */
    public Path saveTo(Path file) {
        createDirectories(file);
        captureOnUiThread(file);
        return file;
    }

    /**
     * Takes the screenshot in the UI thread. An exception in a {@code syncExec} runnable does not
     * reach the thread that called it, it ends up as "Unhandled event loop exception" in the
     * Eclipse log, so a failed screenshot (e.g. the screen does not show our window) would not fail
     * the step and no image would be written. The exception is therefore handed over to the calling
     * thread.
     */
    private void captureOnUiThread(Path file) {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        syncExec(() -> {
            // CSOFF: IllegalCatch
            try {
                capture(file);
            } catch (RuntimeException | Error e) {
                // handed over to the calling thread, see above
                failure.set(e);
            }
            // CSON: IllegalCatch
        });
        Throwable thrown = failure.get();
        if (thrown != null) {
            throw new IllegalStateException(thrown.getMessage(), thrown);
        }
    }

    private static void createDirectories(Path file) {
        try {
            Files.createDirectories(Objects.requireNonNull(file.getParent(), "no directory in " + file));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static Path outputDirectory() {
        return Path.of(System.getProperty("docscreenshots.output", "target/doc-screenshots"));
    }

    /**
     * Gives asynchronous UI updates (validation messages, enabled states, repaints of the window
     * system) the chance to finish, otherwise e.g. a just typed text may be missing in the image.
     */
    private static void waitForPaint() {
        for (int i = 0; i < 3; i++) {
            Workbench.sleep(Timing.PAINT_INTERVAL_MS);
            syncExec(() -> {
                Display display = Display.getCurrent();
                boolean dispatched = true;
                while (dispatched) {
                    dispatched = display.readAndDispatch();
                }
                display.update();
            });
        }
    }

    private void capture(Path file) {
        Display display = Display.getCurrent();
        Rectangle clipped = area.intersection(display.getBounds());
        Image image = new Image(display, clipped.width,
                clipped.height);
        try {
            GC gc = new GC(display);
            try {
                gc.copyArea(image, clipped.x, clipped.y);
            } finally {
                gc.dispose();
            }
            verifyShowsOurWindow(display, image, clipped, file);
            drawHighlights(display, image, clipped);
            Image withTab = tabArea == null ? null : putTabAbove(display, image);
            ImageLoader loader = new ImageLoader();
            loader.data = new ImageData[] { (withTab == null ? image : withTab).getImageData() };
            loader.save(file.toString(), SWT.IMAGE_PNG);
            if (withTab != null) {
                withTab.dispose();
            }
        } finally {
            image.dispose();
        }
    }

    private Image putTabAbove(Display display, Image page) {
        Image tab = new Image(display, tabArea.width, tabArea.height);
        GC gc = new GC(display);
        try {
            gc.copyArea(tab, tabArea.x, tabArea.y);
        } finally {
            gc.dispose();
        }
        Image result = new Image(display, page.getBounds().width, page.getBounds().height + tabArea.height);
        ImageData tabData = tab.getImageData();
        Color background = new Color(display, tabData.palette.getRGB(tabData.getPixel(0, 0)));
        GC target = new GC(result);
        try {
            target.setBackground(background);
            target.fillRectangle(0, 0, result.getBounds().width, tabArea.height);
            target.drawImage(tab, 0, 0);
            target.drawImage(page, 0, tabArea.height);
        } finally {
            target.dispose();
            background.dispose();
            tab.dispose();
        }
        return result;
    }

    /**
     * The pixels come from the screen, so another window in front of ours (or a hidden desktop)
     * would silently end up in the documentation. Compare the screen copy with the image the
     * reference control renders of itself and fail if they don't match. Can be switched off with
     * {@code -Ddocscreenshots.verify=false}.
     */
    private void verifyShowsOurWindow(Display display, Image screen, Rectangle clipped, Path file) {
        if (reference == null || !Boolean.parseBoolean(System.getProperty("docscreenshots.verify", "true"))) {
            return;
        }
        Rectangle referenceBounds = displayBounds(reference);
        Rectangle compared = referenceBounds.intersection(clipped);
        if (compared.isEmpty() || referenceBounds.width == 0 || referenceBounds.height == 0) {
            return;
        }
        Image rendered = new Image(display, referenceBounds.width, referenceBounds.height);
        try {
            GC gc = new GC(rendered);
            boolean printed;
            try {
                printed = reference.print(gc);
            } finally {
                gc.dispose();
            }
            if (!printed) {
                // Control.print is not supported here, nothing to compare with
                return;
            }
            double mismatch = mismatch(screen.getImageData(), clipped, rendered.getImageData(), referenceBounds,
                    compared);
            if (mismatch > MAX_MISMATCH) {
                throw new IllegalStateException(String.format(
                        "%s: the screen does not show the test window (%.0f%% of the pixels differ). "
                                + "Is another window in front of it, the desktop locked or the screen saver active?",
                        file.getFileName(), 100 * mismatch));
            }
        } finally {
            rendered.dispose();
        }
    }

    private static double mismatch(ImageData screen,
            Rectangle screenBounds,
            ImageData rendered,
            Rectangle renderedBounds,
            Rectangle compared) {
        int step = Math.max(1, Math.min(compared.width, compared.height) / 40);
        int samples = 0;
        int different = 0;
        for (int y = compared.y; y < compared.y + compared.height; y += step) {
            for (int x = compared.x; x < compared.x + compared.width; x += step) {
                RGB a = screen.palette.getRGB(screen.getPixel(x - screenBounds.x, y - screenBounds.y));
                RGB b = rendered.palette.getRGB(rendered.getPixel(x - renderedBounds.x, y - renderedBounds.y));
                samples++;
                if (Math.abs(a.red - b.red) + Math.abs(a.green - b.green) + Math.abs(a.blue - b.blue) > 60) {
                    different++;
                }
            }
        }
        return samples == 0 ? 0 : (double)different / samples;
    }

    private static Control largestChild(Shell shell) {
        Control largest = null;
        for (Control child : shell.getChildren()) {
            Rectangle bounds = child.getBounds();
            if (child.isVisible() && (largest == null
                    || bounds.width * bounds.height > largest.getBounds().width * largest.getBounds().height)) {
                largest = child;
            }
        }
        return largest;
    }

    private void drawHighlights(Display display, Image image, Rectangle clipped) {
        if (highlights.isEmpty()) {
            return;
        }
        GC gc = new GC(image);
        Color red = new Color(display, 230, 0, 0);
        try {
            gc.setForeground(red);
            gc.setLineWidth(HIGHLIGHT_WIDTH);
            for (Rectangle highlight : highlights) {
                gc.drawRectangle(highlight.x - clipped.x - HIGHLIGHT_PADDING,
                        highlight.y - clipped.y - HIGHLIGHT_PADDING,
                        highlight.width + 2 * HIGHLIGHT_PADDING,
                        highlight.height + 2 * HIGHLIGHT_PADDING);
            }
        } finally {
            red.dispose();
            gc.dispose();
        }
    }

    private static Rectangle displayBounds(Control control) {
        if (control instanceof Shell shell) {
            return shell.getBounds();
        }
        return control.getDisplay().map(control.getParent(), null, control.getBounds());
    }

    private static TreeItem lastVisibleItem(TreeItem[] items) {
        if (items.length == 0) {
            return null;
        }
        TreeItem last = items[items.length - 1];
        if (last.getExpanded()) {
            TreeItem lastChild = lastVisibleItem(last.getItems());
            if (lastChild != null) {
                return lastChild;
            }
        }
        return last;
    }
}
