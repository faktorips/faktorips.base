/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.core.ui.controller.fields;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.faktorips.abstracttest.AbstractIpsPluginTest;
import org.faktorips.devtools.core.ui.IpsUIPlugin;
import org.faktorips.devtools.core.ui.UIToolkit;
import org.faktorips.devtools.core.ui.binding.BindingContext;
import org.faktorips.devtools.core.ui.editors.productcmpt.AnyValueSetControl;
import org.faktorips.devtools.model.internal.valueset.RangeValueSet;
import org.faktorips.devtools.model.ipsproject.IIpsProject;
import org.faktorips.devtools.model.pctype.IPolicyCmptType;
import org.faktorips.devtools.model.pctype.IPolicyCmptTypeAttribute;
import org.faktorips.devtools.model.productcmpt.IConfiguredValueSet;
import org.faktorips.devtools.model.productcmpt.IProductCmpt;
import org.faktorips.devtools.model.productcmpt.IProductCmptGeneration;
import org.faktorips.devtools.model.util.XmlUtil;
import org.faktorips.devtools.model.valueset.IRangeValueSet;
import org.faktorips.devtools.model.valueset.ValueSetType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

/**
 * FIPS-16012: A range value set edited directly in the text field of the product component editor
 * must keep every edit, not only the first one.
 */
public class ConfiguredValueSetFieldTest extends AbstractIpsPluginTest {

    private static final long MAX_FLUSH_MILLIS = 2000;
    private static final int IDLE_ROUNDS_REQUIRED = 5;
    private static final long IDLE_ROUND_MILLIS = 20;

    private IProductCmpt productCmpt;
    private IPolicyCmptTypeAttribute attribute;
    private IConfiguredValueSet configuredValueSet;
    private Shell shell;
    private AnyValueSetControl control;
    private ConfiguredValueSetField field;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        IIpsProject ipsProject = newIpsProject();
        IPolicyCmptType policyCmptType = newPolicyAndProductCmptType(ipsProject, "TestPolicy", "TestProduct");
        attribute = policyCmptType.newPolicyCmptTypeAttribute();
        attribute.setName("attribute");
        attribute.setDatatype("Integer");
        attribute.setValueSetConfiguredByProduct(true);
        attribute.setValueSetType(ValueSetType.RANGE);
        ((IRangeValueSet)attribute.getValueSet()).setLowerBound("0");
        ((IRangeValueSet)attribute.getValueSet()).setUpperBound("1000");
        productCmpt = newProductCmpt(policyCmptType.findProductCmptType(ipsProject), "TestProduct");
        IProductCmptGeneration generation = productCmpt.getProductCmptGeneration(0);
        configuredValueSet = generation.newPropertyValue(attribute, IConfiguredValueSet.class);
        configuredValueSet.setValueSetType(ValueSetType.RANGE);
        ((RangeValueSet)configuredValueSet.getValueSet()).setLowerBound("0");
        ((RangeValueSet)configuredValueSet.getValueSet()).setUpperBound("100");
        productCmpt.getIpsSrcFile().save(null);

        shell = new Shell(Display.getDefault());
        control = new AnyValueSetControl(shell, new UIToolkit(null), configuredValueSet, shell);
        field = new ConfiguredValueSetField(configuredValueSet, control);
        new BindingContext().bindContent(field, configuredValueSet, IConfiguredValueSet.PROPERTY_VALUE_SET);
    }

    @Override
    @AfterEach
    public void tearDown() throws Exception {
        shell.dispose();
        super.tearDown();
    }

    @Test
    public void testEditText_RepeatedEditsWithSaveInBetween_KeepLatestValue() {
        for (int upper = 101; upper <= 104; upper++) {
            typeAndTabOut("[0 ... " + upper + "]");

            assertThat(upperBound(), is(String.valueOf(upper)));
            assertThat(control.getTextControl().getText(), is("[0 ... " + upper + "]"));

            productCmpt.getIpsSrcFile().save(null);
            flushEvents();

            assertThat(upperBound(), is(String.valueOf(upper)));
            assertThat(control.getTextControl().getText(), is("[0 ... " + upper + "]"));
        }
    }

    @Test
    public void testEditText_RepeatedEditsWithReloadInBetween_KeepLatestValue() {
        for (int upper = 101; upper <= 104; upper++) {
            typeAndTabOut("[0 ... " + upper + "]");
            Element xml = productCmpt.toXml(getDocumentBuilder().newDocument());
            XmlUtil.removeIds(xml);
            productCmpt.initFromXml(xml);
            flushEvents();

            assertThat(upperBound(), is(String.valueOf(upper)));
            assertThat(control.getTextControl().getText(), is("[0 ... " + upper + "]"));
        }
    }

    private String upperBound() {
        return ((IRangeValueSet)configuredValueSet.getValueSet()).getUpperBound();
    }

    private void typeAndTabOut(String text) {
        control.getTextControl().setText(text);
        control.getTextControl().notifyListeners(SWT.FocusOut, new Event());
        // the broadcast of edits is delayed by a user preference unless it is forced
        IpsUIPlugin.getDefault().getEditFieldChangeBroadcaster().broadcastLastEvent();
        flushEvents();
    }

    /**
     * Processes the pending UI events, including the ones posted by event handlers that are run
     * while processing, until the UI thread has been idle for a short while.
     */
    private void flushEvents() {
        Display display = Display.getDefault();
        long timeout = System.currentTimeMillis() + MAX_FLUSH_MILLIS;
        int idleRounds = 0;
        while (idleRounds < IDLE_ROUNDS_REQUIRED && System.currentTimeMillis() < timeout) {
            if (display.readAndDispatch()) {
                idleRounds = 0;
            } else {
                idleRounds++;
                try {
                    Thread.sleep(IDLE_ROUND_MILLIS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }
}
