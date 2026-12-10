/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 * 
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 * 
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.core.ui.inputformat.parse;

import static org.faktorips.abstracttest.MockUtil.createMocks;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.util.Arrays;

import org.faktorips.datatype.ValueDatatype;
import org.faktorips.devtools.core.IpsPlugin;
import org.faktorips.devtools.core.ui.IpsUIPlugin;
import org.faktorips.devtools.core.ui.inputformat.DefaultInputFormat;
import org.faktorips.devtools.core.ui.inputformat.IntegerNumberFormat;
import org.faktorips.devtools.model.IIpsModel;
import org.faktorips.devtools.model.internal.productcmpt.ConfiguredValueSet;
import org.faktorips.devtools.model.internal.valueset.EnumValueSet;
import org.faktorips.devtools.model.ipsobject.IIpsObject;
import org.faktorips.devtools.model.ipsproject.IIpsProject;
import org.faktorips.devtools.model.valueset.IEnumValueSet;
import org.faktorips.devtools.model.valueset.IValueSet;
import org.faktorips.devtools.model.valueset.ValueSetType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoSession;

public class EnumValueSetFormatTest {


    @Mock
    private IIpsObject ipsObject;

    @Mock
    private IIpsProject ipsProject;

    @Mock
    private IIpsModel ipsModel;

    @Mock
    private IpsUIPlugin uiPlugin;

    @Mock
    private ConfiguredValueSet configValueSet;

    @Mock
    private ValueDatatype datatype;

    private MockitoSession mockito;

    private IEnumValueSet enumValueSet;

    private AbstractValueSetFormat enumVSFormat;

    @BeforeEach
    public void setUp() throws Exception {
        mockito = createMocks(this);
        enumVSFormat = new EnumValueSetFormat(configValueSet, uiPlugin);
        enumValueSet = new EnumValueSet(configValueSet, "");

        lenient().when(uiPlugin.getInputFormat(Mockito.any(ValueDatatype.class), Mockito.any(IIpsProject.class))).thenReturn(
                new DefaultInputFormat(null));
        lenient().when(configValueSet.findValueDatatype(ipsProject)).thenReturn(datatype);
        lenient().when(configValueSet.getIpsProject()).thenReturn(ipsProject);
        lenient().when(configValueSet.getIpsModel()).thenReturn(ipsModel);
        lenient().when(configValueSet.getIpsObject()).thenReturn(ipsObject);
        lenient().when(configValueSet.getValueSet()).thenReturn(enumValueSet);
    }

    @AfterEach
    void tearDown() {
        mockito.finishMocking();
    }

    @Test
    public void testParseInternalNewEnumValueSet() throws Exception {
        IValueSet valueSet = enumVSFormat.parse("test | test2");
        enumValueSet.addValue("test | test1");
        IEnumValueSet enumVS = (IEnumValueSet)valueSet;

        assertThat(valueSet, is(notNullValue()));
        assertThat(valueSet instanceof EnumValueSet, is(true));
        assertThat(enumVS.getParent(), is(configValueSet));
        assertThat(enumVS.getValuesAsList().size(), is(2));
        assertThat(enumVS.getValue(0), is("test"));
        assertThat(enumVS.getValue(1), is("test2"));
    }

    @Test
    public void testParseInternalOldEnumValueSet() throws Exception {
        enumValueSet.addValue("test");
        enumValueSet.addValue("test1");
        IEnumValueSet enumVS = (IEnumValueSet)enumVSFormat.parse("test | test1");

        assertThat(enumVSFormat.parse("test | test1"), is(notNullValue()));
        assertThat(enumVSFormat.parse("test | test1") instanceof EnumValueSet, is(true));
        assertThat(enumVS.getParent(), is(configValueSet));
        assertThat(("").equals(enumVSFormat.parse("test | test1").getId()), is(true));
        assertThat(enumVS.getValuesAsList().size(), is(2));
        assertThat(enumVS.getValue(0), is("test"));
        assertThat(enumVS.getValue(1), is("test1"));
    }

    @Test
    public void testParseInternal_ReturnValueBlankIfTextBlank() throws Exception {
        enumValueSet.addValue("test");
        enumValueSet.addValue("test1");
        IEnumValueSet enumVS = (IEnumValueSet)enumVSFormat.parse("");

        assertThat(enumVSFormat.parse(""), is(notNullValue()));
        assertThat(enumVSFormat.parse("") instanceof EnumValueSet, is(true));
        assertThat(enumVS.getParent(), is(configValueSet));
        assertThat(enumVS.getValuesAsList().size(), is(1));
        assertThat(enumVS.getValuesAsList().get(0), is(""));
    }

    @Test
    public void testParseInternal_ReturnEmptyValueListIfInvalidText() throws Exception {
        when(uiPlugin.getInputFormat(Mockito.any(ValueDatatype.class), Mockito.any(IIpsProject.class))).thenReturn(
                IntegerNumberFormat.newInstance(null));
        enumValueSet.addValue("test");
        enumValueSet.addValue("test1");
        IEnumValueSet enumVS = (IEnumValueSet)enumVSFormat.parse("");

        assertThat(enumVSFormat.parse(""), is(notNullValue()));
        assertThat(enumVSFormat.parse("") instanceof EnumValueSet, is(true));
        assertThat(enumVS.getParent(), is(configValueSet));
        assertThat(enumVS.getValuesAsList().size(), is(0));
    }

    @Test
    public void testParseInternal_ReturnValueNullIfTextNullPresentation() throws Exception {
        enumValueSet.addValue("test");
        enumValueSet.addValue("test1");
        IEnumValueSet enumVS = (IEnumValueSet)enumVSFormat.parse(IpsPlugin.getDefault().getIpsPreferences()
                .getNullPresentation());

        assertThat(enumVSFormat.parse(IpsPlugin.getDefault().getIpsPreferences().getNullPresentation()), is(notNullValue()));
        assertThat(enumVSFormat
                .parse(IpsPlugin.getDefault().getIpsPreferences().getNullPresentation()) instanceof EnumValueSet, is(true));
        assertThat(enumVS.getParent(), is(configValueSet));
        assertThat(enumVS.getValuesAsList().size(), is(1));
        assertThat(enumVS.getValue(0), is(nullValue()));
    }

    @Test
    public void testParseInternal_() throws Exception {
        enumValueSet.addValue("test");
        enumValueSet.addValue("test1");
        IEnumValueSet enumVS = (IEnumValueSet)enumVSFormat.parse(IpsPlugin.getDefault().getIpsPreferences()
                .getNullPresentation());

        assertThat(enumVSFormat.parse(IpsPlugin.getDefault().getIpsPreferences().getNullPresentation()), is(notNullValue()));
        assertThat(enumVSFormat
                .parse(IpsPlugin.getDefault().getIpsPreferences().getNullPresentation()) instanceof EnumValueSet, is(true));
        assertThat(enumVS.getParent(), is(configValueSet));
        assertThat(enumVS.getValuesAsList().size(), is(1));
        assertThat(enumVS.getValue(0), is(nullValue()));
    }

    @Test
    public void testFormatInternal_EmptyStringInFront() {
        enumValueSet.addValue("");
        enumValueSet.addValue("A");
        enumValueSet.addValue("B");

        String formatted = ((EnumValueSetFormat)enumVSFormat).formatInternal(enumValueSet);

        assertThat(formatted, is(" | A | B"));
    }

    @Test
    public void testFormatInternal_EmptyStringInMiddle() {
        enumValueSet.addValue("A");
        enumValueSet.addValue("");
        enumValueSet.addValue("B");

        String formatted = ((EnumValueSetFormat)enumVSFormat).formatInternal(enumValueSet);

        assertThat(formatted, is("A |  | B"));
    }

    @Test
    public void testFormatInternal_EmptyStringOnEnd() {
        enumValueSet.addValue("A");
        enumValueSet.addValue("B");
        enumValueSet.addValue("");

        String formatted = ((EnumValueSetFormat)enumVSFormat).formatInternal(enumValueSet);

        assertThat(formatted, is("A | B | "));
    }

    @Test
    public void testFormatInternal_EnumValueSet_Empty() {
        String formatted = ((EnumValueSetFormat)enumVSFormat).formatInternal(enumValueSet);

        assertThat(formatted, is("{}"));
    }

    @Test
    public void testIsResponsibleFor_ReturnTrueIfOnlyEnumValeSetTypeIsAllowed() {
        when(configValueSet.getAllowedValueSetTypes(ipsProject)).thenReturn(Arrays.asList(ValueSetType.ENUM));

        assertThat(enumVSFormat.isResponsibleFor("test | test1"), is(true));
    }

    @Test
    public void testIsResponsibleFor_ReturnTrueIfEnumValeSetTypeIsAllowedAndTextLooksLikeEnum() {
        when(configValueSet.getAllowedValueSetTypes(ipsProject)).thenReturn(
                Arrays.asList(ValueSetType.ENUM, ValueSetType.UNRESTRICTED));

        assertThat(enumVSFormat.isResponsibleFor("test | test1"), is(true));
    }

    @Test
    public void testIsResponsibleFor_ReturnTrueIfEnumValeSetTypeIsAllowedAndTextLooksLikeEnum_EmptyString() {
        when(configValueSet.getAllowedValueSetTypes(ipsProject)).thenReturn(
                Arrays.asList(ValueSetType.ENUM, ValueSetType.UNRESTRICTED));

        assertThat(enumVSFormat.isResponsibleFor(""), is(true));
    }

    @Test
    public void testIsResponsibleFor_NonEmptyText_DoesNotParseText() {
        when(configValueSet.getAllowedValueSetTypes(ipsProject)).thenReturn(
                Arrays.asList(ValueSetType.ENUM, ValueSetType.UNRESTRICTED));

        assertThat(enumVSFormat.isResponsibleFor("test | test1 | <null>"), is(true));

        // the (possibly very long) text must not be parsed, so no input format is even needed
        Mockito.verify(uiPlugin, Mockito.never()).getInputFormat(Mockito.any(ValueDatatype.class),
                Mockito.any(IIpsProject.class));
    }
}
