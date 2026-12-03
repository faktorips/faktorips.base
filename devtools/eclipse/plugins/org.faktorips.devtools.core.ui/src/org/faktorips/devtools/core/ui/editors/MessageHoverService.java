/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.core.ui.editors;

import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MouseEvent;
import org.eclipse.swt.events.MouseTrackListener;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.graphics.Region;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.faktorips.devtools.abstraction.exception.IpsException;
import org.faktorips.devtools.core.IpsPlugin;
import org.faktorips.runtime.Message;
import org.faktorips.runtime.MessageList;

public abstract class MessageHoverService {

    private Hover hover;
    private MouseTrackListener mouseTrackListener;
    private final Control viewerControl;

    public MessageHoverService(Control viewerControl) {
        this.viewerControl = viewerControl;
        mouseTrackListener = new HoverServiceMouseTrackListener();
        viewerControl.addMouseTrackListener(mouseTrackListener);
        viewerControl.addDisposeListener($ -> dispose());
    }

    /**
     * Disposes the service ( and the hover if it is currently showing).
     */
    public void dispose() {
        if (hover != null) {
            hover.setVisible(false);
            hover.dispose();
            hover = null;
        }
        if (mouseTrackListener != null && viewerControl != null && !viewerControl.isDisposed()) {
            viewerControl.removeMouseTrackListener(mouseTrackListener);
            mouseTrackListener = null;
        }
    }

    /**
     * Returns the messages that for the given element.
     */
    protected abstract MessageList getMessagesFor(Object element) throws IpsException;

    /**
     * Returns the Element of user-data represented by the control at the given position
     *
     * @param point The position on the screen the element has to be returned from
     * @return The element at the given position or <code>null</code> if no element is there.
     */
    protected abstract Object getElementAt(Point point);

    /**
     * Returns the remaining space between the right edge of the given monitor area and the right
     * edge of a hover starting at <code>shellX</code> with the given width. A negative value means
     * the hover does not fit and by how many pixels it overflows.
     */
    static int computeOverflow(Rectangle monitorArea, int shellX, int hoverWidth) {
        return monitorArea.x + monitorArea.width - shellX - hoverWidth;
    }

    /**
     * @param point The position on the screen the bounds for the representation of the user-data is
     *            requested.
     * @return The bounds for the representation of the user-data (first column if columns are
     *             supported by the control) or <code>null</code> if no user-data is found at the
     *             given position.
     */
    protected abstract Rectangle getBoundsAt(Point point);

    private class HoverServiceMouseTrackListener implements MouseTrackListener {
        @Override
        public void mouseEnter(MouseEvent e) {
            // Nothing to do
        }

        @Override
        public void mouseExit(MouseEvent e) {
            if (hover != null) {
                hover.setVisible(false);
                hover.dispose();
                hover = null;
            }
        }

        @Override
        public void mouseHover(MouseEvent e) {
            Point point = new Point(e.x, e.y);
            Object element = getElementAt(point);

            if (element == null) {
                hideHover();
                return;
            }

            Rectangle itemBounds = getBoundsAt(point);

            MessageList list;
            try {
                list = getMessagesFor(element);
            } catch (IpsException coreE) {
                IpsPlugin.log(coreE);
                list = new MessageList();
            }
            if (list.getSeverity() == Message.NONE) {
                hideHover();
                return;
            }
            showHover(itemBounds, list.getText());
        }

        private void showHover(Rectangle itemBounds, String text) {
            if (hover == null) {
                hover = new Hover(viewerControl.getShell());
            }
            Point hoverPos = viewerControl.toDisplay(itemBounds.x, itemBounds.y);

            hover.setText(text);
            hover.setLocation(hoverPos);

            // fix the position if hover couldn't be displayed completely on the monitor
            Point extent = hover.getExtent();
            Rectangle monitorArea = getMonitorArea();
            int correctedPos = computeOverflow(monitorArea, hover.getShellX(hoverPos), extent.x);
            if (correctedPos < 0) {
                hoverPos.x = hoverPos.x + correctedPos - hover.getDefaultOffsetOfArrow();
                hover.setVisible(false);
                hover.dispose();
                hover = new Hover(viewerControl.getShell(), -1 * correctedPos + hover.getDefaultOffsetOfArrow()
                        + hover.getDefaultOffsetOfArrow());
                hover.setText(text);
                hover.setLocation(hoverPos);
            }

            hover.setVisible(true);

        }

        /**
         * Returns the client area (without task bar) of the monitor the viewer control is shown on.
         */
        private Rectangle getMonitorArea() {
            return viewerControl.getMonitor().getClientArea();
        }

        private void hideHover() {
            if (hover != null) {
                hover.setVisible(false);
                hover.dispose();
                hover = null;
            }
        }

    }

    /**
     * An info Hover to display a message at a given display relative position.
     */
    class Hover {

        /**
         * This info hover's shell.
         */
        private Shell fHoverShell;

        /**
         * The info hover text.
         */
        private String fText = ""; //$NON-NLS-1$

        private Shell parentShell;

        /**
         * Distance of info hover arrow from left side.
         */
        private int hd = 10;
        /**
         * Width of info hover arrow.
         */
        private int hw = 8;
        /**
         * Height of info hover arrow.
         */
        private int hh = 10;
        /**
         * Margin around info hover text.
         */
        private int labelMargin = 2;

        private int defaultOffsetOfArrow = hd + hw / 2;

        Hover(Shell shell, int arrowOffset) {
            hd = arrowOffset;
            createHover(shell);
        }

        Hover(Shell shell) {
            createHover(shell);
        }

        private void createHover(final Shell shell) {
            parentShell = shell;
            final Display display = shell.getDisplay();
            fHoverShell = new Shell(shell, SWT.NO_TRIM | SWT.ON_TOP | SWT.NO_FOCUS);
            fHoverShell.setForeground(display.getSystemColor(SWT.COLOR_INFO_FOREGROUND));
            fHoverShell.setBackground(display.getSystemColor(SWT.COLOR_INFO_BACKGROUND));
            fHoverShell.addPaintListener(pe -> {
                pe.gc.drawText(fText, labelMargin, labelMargin);

                // if (!fgCarbon)
                pe.gc.drawPolygon(getPolygon(true));
            });
        }

        int[] getPolygon(boolean border) {
            Point e = getExtent();
            if (border) {
                return new int[] { 0, 0, e.x - 1, 0, e.x - 1, e.y - 1, hd + hw, e.y - 1, hd + hw / 2, e.y + hh - 1, hd,
                        e.y - 1, 0, e.y - 1, 0, 0 };
            } else {
                return new int[] { 0, 0, e.x, 0, e.x, e.y, hd + hw, e.y, hd + hw / 2, e.y + hh, hd, e.y, 0, e.y, 0, 0 };
            }
        }

        void dispose() {
            if (!fHoverShell.isDisposed()) {
                fHoverShell.getRegion().dispose();
                fHoverShell.dispose();
            }
        }

        void setVisible(boolean visible) {
            if (fHoverShell.isDisposed()) {
                return;
            }
            if (visible) {
                if (!fHoverShell.isVisible()) {
                    fHoverShell.setVisible(true);
                }
            } else {
                if (fHoverShell.isVisible()) {
                    fHoverShell.setVisible(false);
                }
            }
        }

        void setText(String t) {
            String text = t == null ? "" : t; //$NON-NLS-1$
            if (!text.equals(fText)) {
                Point oldSize = getExtent();
                fText = text;
                fHoverShell.redraw();
                Point newSize = getExtent();
                if (!oldSize.equals(newSize)) {
                    Region region = new Region();
                    region.add(getPolygon(false));
                    fHoverShell.setRegion(region);
                }
            }
        }

        boolean isVisible() {
            return fHoverShell.isVisible();
        }

        void setLocation(Point position) {
            int height = getExtent().y;
            fHoverShell.setLocation(getShellX(position), position.y - height - 5);
        }

        /**
         * Returns the x coordinate the hover shell gets for the given display relative position.
         */
        int getShellX(Point position) {
            return position.x + (10 + hw / 2);
        }

        Point getExtent() {
            GC gc = new GC(fHoverShell);
            Point e = gc.textExtent(fText, SWT.DRAW_DELIMITER | SWT.DRAW_TAB);
            gc.dispose();
            e.x += labelMargin * 2;
            e.y += labelMargin * 2;
            return e;
        }

        /**
         * Returns the default offset of the arrow.
         */
        public int getDefaultOffsetOfArrow() {
            return defaultOffsetOfArrow;
        }
    }

}
