/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.core.ui.editors.pctype;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.CoreMatchers.sameInstance;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.Assume.assumeTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.faktorips.abstracttest.AbstractIpsPluginTest;
import org.faktorips.datatype.Datatype;
import org.faktorips.datatype.joda.LocalDateDatatype;
import org.faktorips.devtools.model.internal.pctype.PolicyCmptType;
import org.faktorips.devtools.model.ipsproject.IIpsProject;
import org.faktorips.devtools.model.pctype.IPolicyCmptTypeAttribute;
import org.faktorips.devtools.model.valueset.IEnumValueSet;
import org.faktorips.devtools.model.valueset.ValueSetType;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class AttributeEditDialogTest extends AbstractIpsPluginTest {

    private IIpsProject ipsProject;
    private IPolicyCmptTypeAttribute attribute;
    private Shell shell;
    private AttributeEditDialog dialog;

    @Override
    @Before
    public void setUp() throws Exception {
        super.setUp();
        ipsProject = newIpsProject();
        PolicyCmptType policyCmptType = newPolicyAndProductCmptType(ipsProject, "Policy", "PolicyType");
        attribute = policyCmptType.newPolicyCmptTypeAttribute("attribute");
        attribute.setDatatype(Datatype.INTEGER.getQualifiedName());
        attribute.setValueSetType(ValueSetType.UNRESTRICTED);

        shell = new Shell(Display.getCurrent());
        dialog = new AttributeEditDialog(attribute, shell);
        dialog.create();
    }

    @Override
    @After
    public void tearDown() throws Exception {
        try {
            if (dialog != null) {
                dialog.close();
            }
        } finally {
            shell.dispose();
            super.tearDown();
        }
    }

    private Control defaultValueControl() {
        return dialog.getDefaultValueField().getControl();
    }

    private void enableLocalDateDatatype() {
        setProjectProperty(ipsProject, properties -> {
            List<String> usedDatatypes = new ArrayList<>(List.of(properties.getPredefinedDatatypesUsed()));
            usedDatatypes.add(LocalDateDatatype.DATATYPE.getName());
            properties.setPredefinedDatatypesUsed(usedDatatypes.toArray(new String[0]));
        });
    }

    @Test
    public void testChangingDefaultValue_keepsDefaultValueControl() {
        Control controlBeforeChange = defaultValueControl();

        attribute.setDefaultValue("2");

        assertThat(defaultValueControl(), is(sameInstance(controlBeforeChange)));
        assertThat(controlBeforeChange.isDisposed(), is(false));
    }

    @Test
    public void testChangingDefaultValueOfMoneyAttribute_keepsDefaultValueControl() {
        attribute.setDatatype(Datatype.MONEY.getQualifiedName());
        Control controlBeforeChange = defaultValueControl();

        attribute.setDefaultValue("1.50 EUR");

        assertThat(defaultValueControl(), is(sameInstance(controlBeforeChange)));
        assertThat(controlBeforeChange.isDisposed(), is(false));
    }

    @Test
    public void testChangingUnrelatedProperty_keepsDefaultValueControl() {
        Control controlBeforeChange = defaultValueControl();

        attribute.setName("renamedAttribute");

        assertThat(defaultValueControl(), is(sameInstance(controlBeforeChange)));
    }

    @Test
    public void testChangingDatatype_recreatesDefaultValueControl() {
        Control controlBeforeChange = defaultValueControl();

        attribute.setDatatype(Datatype.STRING.getQualifiedName());

        assertThat(defaultValueControl(), is(not(sameInstance(controlBeforeChange))));
        assertThat(controlBeforeChange.isDisposed(), is(true));
    }

    @Test
    public void testChangingValueSetType_recreatesDefaultValueControl() {
        Control controlBeforeChange = defaultValueControl();

        attribute.setValueSetType(ValueSetType.ENUM);

        assertThat(defaultValueControl(), is(not(sameInstance(controlBeforeChange))));
        assertThat(controlBeforeChange.isDisposed(), is(true));
    }

    @Test
    public void testChangingDefaultValueOfLocalDateAttribute_keepsDefaultValueControl() {
        enableLocalDateDatatype();
        attribute.setDatatype(LocalDateDatatype.DATATYPE.getQualifiedName());
        assertThat(attribute.findDatatype(ipsProject), is(notNullValue()));
        Control controlBeforeChange = defaultValueControl();

        attribute.setDefaultValue("2027-01-01");

        assertThat(defaultValueControl(), is(sameInstance(controlBeforeChange)));
        assertThat(controlBeforeChange.isDisposed(), is(false));
    }

    @Test
    public void testAddingValueToEnumValueSet_keepsDefaultValueControl() {
        attribute.setValueSetType(ValueSetType.ENUM);
        ((IEnumValueSet)attribute.getValueSet()).addValue("1");
        Control controlBeforeChange = defaultValueControl();

        ((IEnumValueSet)attribute.getValueSet()).addValue("24");

        assertThat(defaultValueControl(), is(sameInstance(controlBeforeChange)));
        assertThat(controlBeforeChange.isDisposed(), is(false));
    }

    @Test
    public void testReplacingValueSetByDifferentCopy_recreatesDefaultValueControl() {
        IPolicyCmptTypeAttribute otherAttribute = attribute.getPolicyCmptType()
                .newPolicyCmptTypeAttribute("otherAttribute");
        otherAttribute.setDatatype(Datatype.INTEGER.getQualifiedName());
        otherAttribute.setValueSetType(ValueSetType.UNRESTRICTED);
        attribute.setValueSetType(ValueSetType.ENUM);
        ((IEnumValueSet)attribute.getValueSet()).addValue("1");
        Control controlBeforeChange = defaultValueControl();

        attribute.setValueSetCopy(otherAttribute.getValueSet());

        assertThat(defaultValueControl(), is(not(sameInstance(controlBeforeChange))));
        assertThat(controlBeforeChange.isDisposed(), is(true));
    }

    /**
     * Gives the default value field the focus. The tests relying on this skip themselves when the
     * environment does not grant focus to the opened shell.
     */
    private void focusDefaultValueField() {
        dialog.getShell().open();
        defaultValueControl().setFocus();
        assumeTrue("the environment grants no focus to the dialog", defaultValueControl().isFocusControl());
    }

    private Label findVisibleLabel(Composite composite) {
        for (Control child : composite.getChildren()) {
            if (child instanceof Label label && label.isVisible()) {
                return label;
            }
            if (child instanceof Composite childComposite) {
                Label found = findVisibleLabel(childComposite);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private void mouseDownOn(Control control) {
        control.notifyListeners(SWT.MouseDown, new Event());
    }

    @Test
    public void testClickOnBackground_releasesFocusOfDefaultValueField() {
        focusDefaultValueField();
        Label label = findVisibleLabel(dialog.getShell());
        assertThat(label, is(notNullValue()));

        mouseDownOn(label);

        assertThat(defaultValueControl().isFocusControl(), is(false));
    }

    @Test
    public void testClickOnInputField_keepsFocusOfDefaultValueField() {
        focusDefaultValueField();

        mouseDownOn(defaultValueControl());

        assertThat(defaultValueControl().isFocusControl(), is(true));
    }

    @Test
    public void testClickOnBackgroundOfOtherShell_keepsFocusOfDefaultValueField() {
        focusDefaultValueField();
        Shell otherShell = new Shell(Display.getCurrent());
        try {
            Label otherLabel = new Label(otherShell, SWT.NONE);

            mouseDownOn(otherLabel);

            assertThat(defaultValueControl().isFocusControl(), is(true));
        } finally {
            otherShell.dispose();
        }
    }

    @Test
    public void testClickOnBackgroundAfterClosingDialog_isIgnored() {
        Shell otherShell = new Shell(Display.getCurrent());
        try {
            Label otherLabel = new Label(otherShell, SWT.NONE);
            dialog.close();
            dialog = null;

            mouseDownOn(otherLabel);
        } finally {
            otherShell.dispose();
        }
    }
}
