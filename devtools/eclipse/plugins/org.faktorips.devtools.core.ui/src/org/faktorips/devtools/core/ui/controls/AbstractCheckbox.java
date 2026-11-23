/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.core.ui.controls;

import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Layout;
import org.eclipse.swt.widgets.Listener;
import org.faktorips.devtools.core.ui.UIToolkit;
import org.faktorips.devtools.core.ui.controller.fields.ButtonField;

public abstract class AbstractCheckbox extends ControlComposite {

    /** The minimum height of a check box. */
    private static final int MIN_HEIGHT = 20;

    /** The space added to the height of the font of the label, above and below together. */
    private static final int VERTICAL_PADDING = 8;

    private Button button;
    private boolean invertValue = false;
    private int checkboxHeight;

    /**
     * Use {@link Button} and {@link ButtonField} instead. {@link ButtonField} also allows inverting
     * the checked state of a check box.
     *
     * @deprecated as of FIPS 3.11
     */
    @Deprecated
    protected AbstractCheckbox(Composite parent, UIToolkit toolkit, int checkboxStyle, boolean invertValue) {
        this(parent, toolkit, checkboxStyle);
        this.invertValue = invertValue;
    }

    protected AbstractCheckbox(Composite parent, UIToolkit toolkit, int checkboxStyle) {
        super(parent, SWT.NONE);
        GridData data = new GridData(SWT.CENTER | GridData.FILL_HORIZONTAL);
        setLayoutData(data);
        if (toolkit.getFormToolkit() != null) {
            button = toolkit.getFormToolkit().createButton(this, null, checkboxStyle);
            toolkit.getFormToolkit().adapt(this);
        } else {
            button = new Button(this, checkboxStyle);
        }
        /*
         * The height follows the font of the label, so the label is not cut off if a bigger font is
         * used and no space is wasted if the font is small.
         */
        checkboxHeight = Math.max(MIN_HEIGHT, getFontHeight(button) + VERTICAL_PADDING);
        data.heightHint = checkboxHeight;
        setLayout(new CenteredButtonLayout());
    }

    private static int getFontHeight(Button button) {
        GC gc = new GC(button);
        try {
            return gc.getFontMetrics().getHeight();
        } finally {
            gc.dispose();
        }
    }

    public Button getButton() {
        return button;
    }

    public boolean isChecked() {
        if (invertValue) {
            return !button.getSelection();
        }
        return button.getSelection();
    }

    public void setChecked(boolean checked) {
        if (invertValue) {
            button.setSelection(!checked);
            return;
        }
        button.setSelection(checked);
    }

    public void setText(String s) {
        button.setText(s);
    }

    @Override
    public void setToolTipText(String string) {
        super.setToolTipText(string);
        button.setToolTipText(string);
    }

    public String getText() {
        return button.getText();
    }

    @Override
    public void addListener(int eventType, Listener listener) {
        super.addListener(eventType, listener);
        if (eventType != SWT.Paint && eventType != SWT.Dispose && eventType != SWT.ZoomChanged) {
            listenToControl(button, eventType);
        }
    }

    @Override
    public boolean getEnabled() {
        return !button.isDisposed() && button.getEnabled();
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        button.setEnabled(enabled);
    }

    /**
     * Puts the button in the middle of the check box, at its full height and the full width of the
     * check box.
     * <p>
     * Depending on the theme a button is much higher than its label (about 40 pixels for a label
     * of 17 pixels). A check box is only as high as its label needs, so the button is higher than
     * the check box, and its label has to be in the middle of the check box and not at its top
     * which is what a {@link org.eclipse.swt.layout.GridLayout} does: the overflow is cut off at
     * the bottom only and with it half of the label.
     */
    private class CenteredButtonLayout extends Layout {

        @Override
        protected Point computeSize(Composite composite, int wHint, int hHint, boolean flushCache) {
            Point buttonSize = button.computeSize(wHint, SWT.DEFAULT, flushCache);
            return new Point(buttonSize.x, checkboxHeight);
        }

        @Override
        protected void layout(Composite composite, boolean flushCache) {
            Rectangle area = composite.getClientArea();
            int buttonHeight = button.computeSize(area.width, SWT.DEFAULT, flushCache).y;
            button.setBounds(0, (area.height - buttonHeight) / 2, area.width, buttonHeight);
        }
    }

}
