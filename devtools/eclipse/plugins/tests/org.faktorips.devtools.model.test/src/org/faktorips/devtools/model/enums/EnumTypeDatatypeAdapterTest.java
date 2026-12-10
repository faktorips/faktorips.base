/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.model.enums;

import static org.faktorips.abstracttest.MockUtil.createMocks;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import org.faktorips.datatype.ValueDatatype;
import org.faktorips.devtools.model.IInternationalString;
import org.faktorips.devtools.model.ipsproject.IIpsProject;
import org.faktorips.devtools.model.value.IValue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.MockitoSession;

public class EnumTypeDatatypeAdapterTest {

    @Mock
    private IEnumContent covariantEnumContent;

    @Mock
    private IEnumType covariantEnumType;

    @Mock
    private IEnumType covariantSuperEnumType;

    @Mock
    private IIpsProject ipsProject;

    @Mock
    private IEnumType enumType;
    @Mock
    private IEnumType enumType2;

    @Mock
    private IEnumContent enumContent;

    @Mock
    private IEnumValue enumValue;

    @Mock
    private IEnumAttribute displayNameAttribute;

    @Mock
    private IEnumAttributeValue enumAttributeValue;

    @Mock
    private IValue<IInternationalString> resultValue;

    @Mock
    private IEnumAttribute identifierAttribute;

    @Mock
    private IEnumAttributeValue identifierAttributeValue;

    @Mock
    private IValue<IInternationalString> identifierValue;

    private MockitoSession mockito;

    private EnumTypeDatatypeAdapter covariantEnumDatatype;

    private EnumTypeDatatypeAdapter covariantSuperenumDatatype;

    private EnumTypeDatatypeAdapter adapter;

    private EnumTypeDatatypeAdapter adapterWithContent;

    @BeforeEach
    public void setUp() {
        mockito = createMocks(this);
        covariantEnumDatatype = new EnumTypeDatatypeAdapter(covariantEnumType, covariantEnumContent);
        covariantSuperenumDatatype = new EnumTypeDatatypeAdapter(covariantSuperEnumType, covariantEnumContent);
        lenient().when(covariantEnumType.getIpsProject()).thenReturn(ipsProject);
        lenient().when(covariantSuperEnumType.getIpsProject()).thenReturn(ipsProject);
        lenient().when(covariantEnumType.isSubEnumTypeOrSelf(covariantEnumType, ipsProject)).thenReturn(true);
        lenient().when(covariantSuperEnumType.isSubEnumTypeOrSelf(covariantSuperEnumType, ipsProject)).thenReturn(true);
        lenient().when(covariantEnumType.isSubEnumTypeOrSelf(covariantSuperEnumType, ipsProject)).thenReturn(true);

        adapter = new EnumTypeDatatypeAdapter(enumType, null);
        adapterWithContent = new EnumTypeDatatypeAdapter(enumType, enumContent);
    }

    @AfterEach
    void tearDown() {
        mockito.finishMocking();
    }

    @Test
    public void testIsCovariantEnumTypeDatatypeAdapter_same() throws Exception {
        assertThat(covariantEnumDatatype.isCovariant(covariantEnumDatatype), is(true));
        assertThat(covariantSuperenumDatatype.isCovariant(covariantSuperenumDatatype), is(true));
    }

    @Test
    public void testIsCovariantEnumTypeDatatypeAdapter_subType() throws Exception {
        assertThat(covariantEnumDatatype.isCovariant(covariantSuperenumDatatype), is(true));
        assertThat(covariantSuperenumDatatype.isCovariant(covariantEnumDatatype), is(false));
    }

    @Test
    public void testIsCovariantEnumTypeDatatypeAdapter_otherType() throws Exception {
        assertThat(covariantSuperenumDatatype.isCovariant(mock(ValueDatatype.class)), is(false));
    }

    @Test
    public void testCompare_shouldReturn0IfBothStringValuesAreNull() {
        EnumTypeDatatypeAdapter adapter = new EnumTypeDatatypeAdapter(enumType, null);
        assertThat(adapter.compare(null, null), is(0));
    }

    @Test
    public void testCompare_shouldReturn0IfBothEnumValuesAreNull() {
        setUpEnumValue("A", null);
        setUpEnumValue("B", null);

        assertThat(adapter.compare("A", "B"), is(0));
    }

    @Test
    public void testCompare_shouldReturnLessThan0IfFirstStringValueIsNullAndSecondNotNull() {
        IEnumValue valueB = Mockito.mock(IEnumValue.class);
        setUpEnumValue("B", valueB);

        assertThat(adapter.compare(null, "B"), is(greaterThan(0)));
    }

    @Test
    public void testCompare_shouldReturnLessThan0IfFirstEnumValueIsNullAndSecondNotNull() {
        setUpEnumValue("unresolvedA", null);
        IEnumValue valueB = Mockito.mock(IEnumValue.class);
        setUpEnumValue("B", valueB);

        assertThat(adapter.compare("unresolvedA", "B"), is(greaterThan(0)));
    }

    @Test
    public void testCompare_shouldReturnGreaterThan0IfFirstStringValueIsNotNullAndSecondIsNull() {
        IEnumValue valueA = Mockito.mock(IEnumValue.class);
        setUpEnumValue("A", valueA);

        assertThat(adapter.compare("A", null), is(lessThan(0)));
    }

    @Test
    public void testCompare_shouldReturnGreaterThan0IfFirstEnumValueIsNotNullSndSecondIsNull() {

        IEnumValue valueA = Mockito.mock(IEnumValue.class);
        setUpEnumValue("A", valueA);

        assertThat(adapter.compare("A", "unresolvedB"), is(lessThan(0)));
    }

    @Test
    public void testCompare_firstValueInEnumIsGreaterThenSecondValueInEnum() {
        IEnumValue valueA = Mockito.mock(IEnumValue.class);
        setUpEnumValueWithIndex("A", valueA, 1);

        IEnumValue valueB = Mockito.mock(IEnumValue.class);
        setUpEnumValueWithIndex("B", valueB, 2);

        EnumTypeDatatypeAdapter adapter = new EnumTypeDatatypeAdapter(enumType, null);
        assertThat(adapter.compare("A", "B"), is(lessThan(0)));
        assertThat(adapter.compare("B", "A"), is(greaterThan(0)));
    }

    @Test
    public void testCompare_sortList() {
        IEnumValue valueA = Mockito.mock(IEnumValue.class);
        IEnumValue valueB = Mockito.mock(IEnumValue.class);
        IEnumValue valueC = Mockito.mock(IEnumValue.class);

        setUpEnumValueWithIndex("A", valueA, 0);
        setUpEnumValueWithIndex("B", valueB, 1);
        setUpEnumValueWithIndex("C", valueC, 2);

        List<String> list = new ArrayList<>();
        list.add("C");
        list.add("B");
        list.add(null);
        list.add("A");

        Collections.sort(list, new TestComparator(adapter));

        assertThat(list.get(0), is("A"));
        assertThat(list.get(1), is("B"));
        assertThat(list.get(2), is("C"));
        assertThat(list.get(3), is(nullValue()));
    }

    public void initEnumContentAndType() {
        when(enumContent.getIpsProject()).thenReturn(ipsProject);
        when(enumContent.findEnumValue("testValue", ipsProject)).thenReturn(enumValue);
    }

    @Test
    public void test_getValueName_NULL() {
        assertThat(adapter.getValueName(null), is(nullValue()));

        initEnumContentAndType();
        when(enumType.findUsedAsNameInFaktorIpsUiAttribute(ipsProject)).thenReturn(displayNameAttribute);
        when(enumValue.getEnumAttributeValue(displayNameAttribute)).thenReturn(null);

        assertThat(adapterWithContent.getValueName("testValue"), is(nullValue()));
    }

    @Test
    public void test_valueToString_returnsIdentifierId_notPath() {
        when(enumContent.getIpsProject()).thenReturn(ipsProject);
        when(enumType.findIdentiferAttribute(ipsProject)).thenReturn(identifierAttribute);
        when(enumValue.getEnumAttributeValue(identifierAttribute)).thenReturn(identifierAttributeValue);
        doReturn(identifierValue).when(identifierAttributeValue).getValue();
        when(identifierValue.getDefaultLocalizedContent(ipsProject)).thenReturn("testValue");
        // simulates the real IEnumValue#toString(), which returns the element's path, not its ID
        lenient().when(enumValue.toString()).thenReturn("model/enums/testEnumType/testValue");

        assertThat(adapterWithContent.valueToString(enumValue), is("testValue"));
    }

    @Test
    public void test_valueToString_noIdentifierAttribute_returnsNull() {
        when(enumContent.getIpsProject()).thenReturn(ipsProject);
        when(enumType.findIdentiferAttribute(ipsProject)).thenReturn(null);

        assertThat(adapterWithContent.valueToString(enumValue), is(nullValue()));
    }

    @Test
    public void test_valueToString_identifierAttributeValueHasNullValue_returnsNull() {
        when(enumContent.getIpsProject()).thenReturn(ipsProject);
        when(enumType.findIdentiferAttribute(ipsProject)).thenReturn(identifierAttribute);
        when(enumValue.getEnumAttributeValue(identifierAttribute)).thenReturn(identifierAttributeValue);
        doReturn(null).when(identifierAttributeValue).getValue();

        assertThat(adapterWithContent.valueToString(enumValue), is(nullValue()));
    }

    @Test
    public void test_valueToString_noEnumAttributeValueForIdentifier_returnsNull() {
        when(enumContent.getIpsProject()).thenReturn(ipsProject);
        when(enumType.findIdentiferAttribute(ipsProject)).thenReturn(identifierAttribute);
        when(enumValue.getEnumAttributeValue(identifierAttribute)).thenReturn(null);

        assertThat(adapterWithContent.valueToString(enumValue), is(nullValue()));
    }

    @Test
    public void test_valueToString_null_returnsEmptyString() {
        assertThat(adapter.valueToString(null), is(""));
    }

    @Test
    public void test_valueToString_nonEnumValue_returnsToString() {
        assertThat(adapter.valueToString("plainValue"), is("plainValue"));
    }

    @Test
    public void test_valueToString_cachesIdentifierAttribute() {
        when(enumContent.getIpsProject()).thenReturn(ipsProject);
        when(enumType.findIdentiferAttribute(ipsProject)).thenReturn(identifierAttribute);
        when(identifierAttribute.findIsIdentifier(ipsProject)).thenReturn(true);
        when(enumValue.getEnumAttributeValue(identifierAttribute)).thenReturn(identifierAttributeValue);
        doReturn(identifierValue).when(identifierAttributeValue).getValue();
        when(identifierValue.getDefaultLocalizedContent(ipsProject)).thenReturn("testValue");

        adapterWithContent.valueToString(enumValue);
        adapterWithContent.valueToString(enumValue);

        verify(enumType, times(1)).findIdentiferAttribute(ipsProject);
    }

    @Test
    public void test_valueToString_reLooksUpIdentifierAttribute_whenNoLongerIdentifier() {
        when(enumContent.getIpsProject()).thenReturn(ipsProject);
        when(enumType.findIdentiferAttribute(ipsProject)).thenReturn(identifierAttribute);
        when(identifierAttribute.findIsIdentifier(ipsProject)).thenReturn(false);
        when(enumValue.getEnumAttributeValue(identifierAttribute)).thenReturn(identifierAttributeValue);
        doReturn(identifierValue).when(identifierAttributeValue).getValue();
        when(identifierValue.getDefaultLocalizedContent(ipsProject)).thenReturn("testValue");

        adapterWithContent.valueToString(enumValue);
        adapterWithContent.valueToString(enumValue);

        verify(enumType, times(2)).findIdentiferAttribute(ipsProject);
    }

    @Test
    public void test_getValueByName_thenValueToString_roundTripsToId() {
        when(enumContent.getIpsProject()).thenReturn(ipsProject);
        when(enumContent.findAggregatedEnumValues()).thenReturn(List.of(enumValue));
        when(enumType.findUsedAsNameInFaktorIpsUiAttribute(ipsProject)).thenReturn(displayNameAttribute);
        when(enumValue.getEnumAttributeValue(displayNameAttribute)).thenReturn(enumAttributeValue);
        doReturn(resultValue).when(enumAttributeValue).getValue();
        when(resultValue.getDefaultLocalizedContent(ipsProject)).thenReturn("theDisplayName");

        when(enumType.findIdentiferAttribute(ipsProject)).thenReturn(identifierAttribute);
        when(enumValue.getEnumAttributeValue(identifierAttribute)).thenReturn(identifierAttributeValue);
        doReturn(identifierValue).when(identifierAttributeValue).getValue();
        when(identifierValue.getDefaultLocalizedContent(ipsProject)).thenReturn("testValue");

        Object value = adapterWithContent.getValueByName("theDisplayName");
        assertThat(adapterWithContent.valueToString(value), is("testValue"));
    }

    @Test
    public void test_getValueByName_resolvesNameAttributeOnlyOnce() {
        IEnumValue otherValue = mock(IEnumValue.class);
        when(enumContent.getIpsProject()).thenReturn(ipsProject);
        when(enumContent.findAggregatedEnumValues()).thenReturn(List.of(otherValue, enumValue));
        when(enumType.findIdentiferAttribute(ipsProject)).thenReturn(identifierAttribute);
        when(enumValue.getEnumAttributeValue(identifierAttribute)).thenReturn(identifierAttributeValue);
        when(enumType.findUsedAsNameInFaktorIpsUiAttribute(ipsProject)).thenReturn(displayNameAttribute);
        when(enumValue.getEnumAttributeValue(displayNameAttribute)).thenReturn(enumAttributeValue);
        doReturn(resultValue).when(enumAttributeValue).getValue();
        when(resultValue.getDefaultLocalizedContent(ipsProject)).thenReturn("theDisplayName");

        Object value = adapterWithContent.getValueByName("theDisplayName");

        assertThat(value, is(enumValue));
        verify(enumType, times(1)).findUsedAsNameInFaktorIpsUiAttribute(ipsProject);
        verify(displayNameAttribute, never()).findIsUsedAsNameInFaktorIpsUi(ipsProject);
    }

    @Test
    public void test_getValueByName_duplicateNames_firstInAggregatedOrderWins() {
        IEnumValue otherValue = mock(IEnumValue.class);
        IEnumAttributeValue otherAttributeValue = mock(IEnumAttributeValue.class);
        @SuppressWarnings("unchecked")
        IValue<IInternationalString> otherResultValue = mock(IValue.class);
        when(enumContent.getIpsProject()).thenReturn(ipsProject);
        when(enumContent.findAggregatedEnumValues()).thenReturn(List.of(enumValue, otherValue));
        when(enumType.findIdentiferAttribute(ipsProject)).thenReturn(identifierAttribute);
        when(enumValue.getEnumAttributeValue(identifierAttribute)).thenReturn(identifierAttributeValue);
        lenient().when(otherValue.getEnumAttributeValue(identifierAttribute)).thenReturn(identifierAttributeValue);
        when(enumType.findUsedAsNameInFaktorIpsUiAttribute(ipsProject)).thenReturn(displayNameAttribute);
        when(enumValue.getEnumAttributeValue(displayNameAttribute)).thenReturn(enumAttributeValue);
        doReturn(resultValue).when(enumAttributeValue).getValue();
        when(resultValue.getDefaultLocalizedContent(ipsProject)).thenReturn("sameName");
        lenient().when(otherValue.getEnumAttributeValue(displayNameAttribute)).thenReturn(otherAttributeValue);
        lenient().doReturn(otherResultValue).when(otherAttributeValue).getValue();
        lenient().when(otherResultValue.getDefaultLocalizedContent(ipsProject)).thenReturn("sameName");

        assertThat(adapterWithContent.getValueByName("sameName"), is(enumValue));
    }

    @Test
    public void test_getValueByName_valueWithoutIdentifier_isIgnored() {
        IEnumValue valueWithoutId = mock(IEnumValue.class);
        when(enumContent.getIpsProject()).thenReturn(ipsProject);
        when(enumContent.findAggregatedEnumValues()).thenReturn(List.of(valueWithoutId, enumValue));
        when(enumType.findIdentiferAttribute(ipsProject)).thenReturn(identifierAttribute);
        when(valueWithoutId.getEnumAttributeValue(identifierAttribute)).thenReturn(null);
        when(enumValue.getEnumAttributeValue(identifierAttribute)).thenReturn(identifierAttributeValue);
        when(enumType.findUsedAsNameInFaktorIpsUiAttribute(ipsProject)).thenReturn(displayNameAttribute);
        when(enumValue.getEnumAttributeValue(displayNameAttribute)).thenReturn(enumAttributeValue);
        doReturn(resultValue).when(enumAttributeValue).getValue();
        when(resultValue.getDefaultLocalizedContent(ipsProject)).thenReturn("sameName");

        assertThat(adapterWithContent.getValueByName("sameName"), is(enumValue));
        verify(valueWithoutId, never()).getEnumAttributeValue(displayNameAttribute);
    }

    @Test
    public void test_getValueByName_unknownName() {
        when(enumContent.getIpsProject()).thenReturn(ipsProject);
        when(enumContent.findAggregatedEnumValues()).thenReturn(List.of(enumValue));
        when(enumType.findIdentiferAttribute(ipsProject)).thenReturn(identifierAttribute);
        when(enumValue.getEnumAttributeValue(identifierAttribute)).thenReturn(identifierAttributeValue);
        when(enumType.findUsedAsNameInFaktorIpsUiAttribute(ipsProject)).thenReturn(displayNameAttribute);
        when(enumValue.getEnumAttributeValue(displayNameAttribute)).thenReturn(enumAttributeValue);
        doReturn(resultValue).when(enumAttributeValue).getValue();
        when(resultValue.getDefaultLocalizedContent(ipsProject)).thenReturn("theDisplayName");

        assertThat(adapterWithContent.getValueByName("unknown"), is(nullValue()));
    }

    @Test
    public void test_getValue() {
        initEnumContentAndType();
        assertThat(adapterWithContent.getValue("testValue"), is(enumValue));
    }

    @Test
    public void test_getValue_Null() {
        initEnumContentAndType();
        when(enumContent.findEnumValue("testValue", ipsProject)).thenReturn(null);
        assertThat(adapterWithContent.getValue("testValue"), is(nullValue()));
    }

    @Test
    public void test_getAllValueIds_EnumContentNotNull_ResultContainsNull() {
        List<String> list = new ArrayList<>();
        list.add("result1");
        list.add("result2");

        when(enumContent.getIpsProject()).thenReturn(ipsProject);
        when(enumContent.findAllIdentifierAttributeValues(ipsProject)).thenReturn(list);
        String[] result = adapterWithContent.getAllValueIds(true);

        assertThat(result.length, is(3));
        assertThat(result[0], is("result1"));
    }

    @Test
    public void test_getAllValueIds_EnumContentNotNull() {

        List<String> list = new ArrayList<>();
        list.add("result1");

        when(enumContent.getIpsProject()).thenReturn(ipsProject);
        when(enumContent.findAllIdentifierAttributeValues(ipsProject)).thenReturn(list);

        String[] result = adapterWithContent.getAllValueIds(false);
        assertThat(result.length, is(1));
        assertThat(result[0], is("result1"));
    }

    private static class TestComparator implements Comparator<String> {

        private final EnumTypeDatatypeAdapter enumDatatypeAdapter;

        public TestComparator(EnumTypeDatatypeAdapter enumDatatypeAdapter) {
            this.enumDatatypeAdapter = enumDatatypeAdapter;
        }

        @Override
        public int compare(String enumValue1, String enumValue2) {

            return enumDatatypeAdapter.compare(enumValue1, enumValue2);
        }
    }

    private void setUpEnumValue(String enumName, IEnumValue value) {
        lenient().when(enumType.findEnumValue(enumName, null)).thenReturn(value);
    }

    private void setUpEnumValueWithIndex(String enumName, IEnumValue value, int index) {
        setUpEnumValue(enumName, value);
        lenient().when(enumType.getIndexOfEnumValue(value)).thenReturn(index);
    }

    @Test
    public void testEquals() {
        EnumTypeDatatypeAdapter adapter1 = new EnumTypeDatatypeAdapter(enumType, enumContent);
        EnumTypeDatatypeAdapter adapter2 = new EnumTypeDatatypeAdapter(enumType, enumContent);

        assertReflexiveEqual(adapter1, adapter2);
    }

    @Test
    public void testEquals_nullContent() {
        EnumTypeDatatypeAdapter adapter1 = new EnumTypeDatatypeAdapter(enumType, enumContent);
        EnumTypeDatatypeAdapter adapter2 = new EnumTypeDatatypeAdapter(enumType, null);

        assertReflexiveUnequal(adapter1, adapter2);
    }

    @Test
    public void testEquals_bothNullContents() {
        EnumTypeDatatypeAdapter adapter1 = new EnumTypeDatatypeAdapter(enumType, null);
        EnumTypeDatatypeAdapter adapter2 = new EnumTypeDatatypeAdapter(enumType, null);

        assertReflexiveEqual(adapter1, adapter2);
    }

    @Test
    public void testEquals_differentEnumTypes() {
        EnumTypeDatatypeAdapter adapter1 = new EnumTypeDatatypeAdapter(enumType, null);
        EnumTypeDatatypeAdapter adapter2 = new EnumTypeDatatypeAdapter(enumType2, null);

        assertReflexiveUnequal(adapter1, adapter2);
    }

    @Test
    public void testEquals_differentEnumTypes_sameContents() {
        EnumTypeDatatypeAdapter adapter1 = new EnumTypeDatatypeAdapter(enumType, enumContent);
        EnumTypeDatatypeAdapter adapter2 = new EnumTypeDatatypeAdapter(enumType2, enumContent);

        assertReflexiveUnequal(adapter1, adapter2);
    }

    @Test
    public void testEquals_differentEnumTypes_nullContent() {
        EnumTypeDatatypeAdapter adapter1 = new EnumTypeDatatypeAdapter(enumType, null);
        EnumTypeDatatypeAdapter adapter2 = new EnumTypeDatatypeAdapter(enumType2, enumContent);

        assertReflexiveUnequal(adapter1, adapter2);
    }

    private void assertReflexiveEqual(EnumTypeDatatypeAdapter adapter1, EnumTypeDatatypeAdapter adapter2) {
        assertThat(adapter1.equals(adapter2), is(true));
        assertThat(adapter2.equals(adapter1), is(true));
    }

    private void assertReflexiveUnequal(EnumTypeDatatypeAdapter adapter1, EnumTypeDatatypeAdapter adapter2) {
        assertThat(adapter1.equals(adapter2), is(false));
        assertThat(adapter2.equals(adapter1), is(false));
    }

}
