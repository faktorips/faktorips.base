/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.model.internal.valueset;

import static org.faktorips.abstracttest.MockUtil.createMocks;
import static org.faktorips.testsupport.IpsMatchers.containsNoErrorMessage;
import static org.faktorips.testsupport.IpsMatchers.hasErrorMessage;
import static org.faktorips.testsupport.IpsMatchers.hasInvalidObject;
import static org.faktorips.testsupport.IpsMatchers.hasMessageCode;
import static org.faktorips.testsupport.IpsMatchers.hasWarningMessage;
import static org.faktorips.testsupport.IpsMatchers.lacksMessageCode;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import org.faktorips.datatype.Datatype;
import org.faktorips.datatype.NumericDatatype;
import org.faktorips.datatype.ValueDatatype;
import org.faktorips.devtools.model.ipsproject.IIpsProject;
import org.faktorips.devtools.model.valueset.IRangeValueSet;
import org.faktorips.devtools.model.valueset.IValueSet;
import org.faktorips.devtools.model.valueset.IValueSetOwner;
import org.faktorips.runtime.Message;
import org.faktorips.runtime.MessageList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoSession;

public class RangeValueSetValidatorTest {

    private static final String ANY_VALUE = "anyValue";

    @Mock
    private ValueDatatype nonNumericDatatype;

    @Mock
    private NumericDatatype datatype;

    @Mock
    private IValueSetOwner owner;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    private RangeValueSet range;

    @Mock
    private IIpsProject ipsProject;

    private MockitoSession mockito;

    @InjectMocks
    private RangeValueSetValidator rangeValueSetValidator;

    @BeforeEach
    void setUp() {
        mockito = createMocks(this);
    }

    @AfterEach
    void tearDown() {
        mockito.finishMocking();
    }

    @Test
    public void testValidate_useCorrectDatatype() throws Exception {
        when(datatype.isParsable(ANY_VALUE)).thenReturn(true);
        doReturn(ANY_VALUE).when(range).getLowerBound();
        doReturn(ANY_VALUE).when(range).getUpperBound();
        doReturn(ANY_VALUE).when(range).getStep();

        MessageList validatotList = new RangeValueSetValidator(range, owner, datatype).validate();

        assertThat(validatotList, lacksMessageCode(IValueSet.MSGCODE_VALUE_NOT_PARSABLE));
    }

    @Test
    public void testValidate_onlyNumerictDatatype() throws Exception {
        when(nonNumericDatatype.isParsable(ANY_VALUE)).thenReturn(true);
        doReturn(ANY_VALUE).when(range).getLowerBound();
        doReturn(ANY_VALUE).when(range).getUpperBound();
        doReturn(ANY_VALUE).when(range).getStep();

        MessageList validatotList = new RangeValueSetValidator(range, owner, nonNumericDatatype).validate();

        assertThat(validatotList, hasMessageCode(IRangeValueSet.MSGCODE_NOT_NUMERIC_DATATYPE));
    }

    @Test
    public void testValidate_useCorrectOwner() throws Exception {

        MessageList validatotList = new RangeValueSetValidator(range, owner, null).validate();
        Message messageByCode = validatotList.getMessageByCode(IRangeValueSet.MSGCODE_UNKNOWN_DATATYPE);

        assertThat(messageByCode, hasInvalidObject(owner));
    }

    @Test
    public void testValidate_EqualBoundsWithLowerOpen_Warning() {
        when(datatype.isParsable(ANY_VALUE)).thenReturn(true);
        when(datatype.isParsable(null)).thenReturn(true);
        when(datatype.compare(ANY_VALUE, ANY_VALUE)).thenReturn(0);
        doReturn(ANY_VALUE).when(range).getLowerBound();
        doReturn(ANY_VALUE).when(range).getUpperBound();
        doReturn(null).when(range).getStep();
        doReturn(true).when(range).isLowerBoundOpen();

        MessageList messageList = new RangeValueSetValidator(range, owner, datatype).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_LBOUND_EQUAL_UBOUND_OPEN));
        assertThat(messageList, containsNoErrorMessage());
    }

    @Test
    public void testValidate_EqualBoundsWithUpperOpen_Warning() {
        when(datatype.isParsable(ANY_VALUE)).thenReturn(true);
        when(datatype.isParsable(null)).thenReturn(true);
        when(datatype.compare(ANY_VALUE, ANY_VALUE)).thenReturn(0);
        doReturn(ANY_VALUE).when(range).getLowerBound();
        doReturn(ANY_VALUE).when(range).getUpperBound();
        doReturn(null).when(range).getStep();
        doReturn(false).when(range).isLowerBoundOpen();
        doReturn(true).when(range).isUpperBoundOpen();

        MessageList messageList = new RangeValueSetValidator(range, owner, datatype).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_LBOUND_EQUAL_UBOUND_OPEN));
        assertThat(messageList, containsNoErrorMessage());
    }

    @Test
    public void testValidate_EqualBoundsWithBothOpen_Warning() {
        when(datatype.isParsable(ANY_VALUE)).thenReturn(true);
        when(datatype.isParsable(null)).thenReturn(true);
        when(datatype.compare(ANY_VALUE, ANY_VALUE)).thenReturn(0);
        doReturn(ANY_VALUE).when(range).getLowerBound();
        doReturn(ANY_VALUE).when(range).getUpperBound();
        doReturn(null).when(range).getStep();
        doReturn(true).when(range).isLowerBoundOpen();

        MessageList messageList = new RangeValueSetValidator(range, owner, datatype).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_LBOUND_EQUAL_UBOUND_OPEN));
        assertThat(messageList, containsNoErrorMessage());
    }

    @Test
    public void testValidate_EqualBoundsWithBothClosed_NoError() {
        when(datatype.isParsable(ANY_VALUE)).thenReturn(true);
        when(datatype.isParsable(null)).thenReturn(true);
        when(datatype.compare(ANY_VALUE, ANY_VALUE)).thenReturn(0);
        doReturn(ANY_VALUE).when(range).getLowerBound();
        doReturn(ANY_VALUE).when(range).getUpperBound();
        doReturn(null).when(range).getStep();
        doReturn(false).when(range).isLowerBoundOpen();
        doReturn(false).when(range).isUpperBoundOpen();

        MessageList messageList = new RangeValueSetValidator(range, owner, datatype).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_LBOUND_EQUAL_UBOUND_OPEN));
    }

    @Test
    public void testValidate_NullLowerBoundWithOpen_NoError() {
        when(datatype.isParsable(ANY_VALUE)).thenReturn(true);
        when(datatype.isParsable(null)).thenReturn(true);
        doReturn(null).when(range).getLowerBound();
        doReturn(ANY_VALUE).when(range).getUpperBound();
        doReturn(null).when(range).getStep();

        MessageList messageList = new RangeValueSetValidator(range, owner, datatype).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_LBOUND_EQUAL_UBOUND_OPEN));
    }

    @Test
    public void testValidate_DifferentBoundsWithOpen_NoError() {
        String lowerValue = "lower";
        String upperValue = "upper";
        when(datatype.isParsable(lowerValue)).thenReturn(true);
        when(datatype.isParsable(upperValue)).thenReturn(true);
        when(datatype.isParsable(null)).thenReturn(true);
        when(datatype.compare(lowerValue, upperValue)).thenReturn(-1);
        doReturn(lowerValue).when(range).getLowerBound();
        doReturn(upperValue).when(range).getUpperBound();
        doReturn(null).when(range).getStep();

        MessageList messageList = new RangeValueSetValidator(range, owner, datatype).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_LBOUND_EQUAL_UBOUND_OPEN));
    }

    @Test
    public void testValidate_LowerBoundGreaterUpperBound_Error() {
        String lowerValue = "lower";
        String upperValue = "upper";
        when(datatype.isParsable(lowerValue)).thenReturn(true);
        when(datatype.isParsable(upperValue)).thenReturn(true);
        when(datatype.isParsable(null)).thenReturn(true);
        when(datatype.compare(lowerValue, upperValue)).thenReturn(1);
        doReturn(lowerValue).when(range).getLowerBound();
        doReturn(upperValue).when(range).getUpperBound();
        doReturn(null).when(range).getStep();

        MessageList messageList = new RangeValueSetValidator(range, owner, datatype).validate();

        assertThat(messageList, hasMessageCode(IRangeValueSet.MSGCODE_LBOUND_GREATER_UBOUND));
    }

    @Test
    public void testValidate_BothOpenWithAdjacentValues_Warning() {
        stubBoundsWithDifference("lower", "upper", "1", 0);
        doReturn(true).when(range).isLowerBoundOpen();
        doReturn(true).when(range).isUpperBoundOpen();

        MessageList messageList = new RangeValueSetValidator(range, owner, datatype).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
        assertThat(messageList, containsNoErrorMessage());
    }

    @Test
    public void testValidate_BothOpenWithValueBetween_NoWarning() {
        stubBoundsWithDifference("lower", "upper", "2", 1);
        doReturn(true).when(range).isLowerBoundOpen();
        doReturn(true).when(range).isUpperBoundOpen();

        MessageList messageList = new RangeValueSetValidator(range, owner, datatype).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_OnlyLowerOpenWithAdjacentValues_NoWarning() {
        stubBounds("lower", "upper");
        doReturn(true).when(range).isLowerBoundOpen();

        MessageList messageList = new RangeValueSetValidator(range, owner, datatype).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_OnlyUpperOpenWithAdjacentValues_NoWarning() {
        stubBounds("lower", "upper");
        lenient().doReturn(true).when(range).isUpperBoundOpen();

        MessageList messageList = new RangeValueSetValidator(range, owner, datatype).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_BothClosedWithAdjacentValues_NoWarning() {
        stubBounds("lower", "upper");

        MessageList messageList = new RangeValueSetValidator(range, owner, datatype).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_BothOpenWithDecimalPlaces_NoWarning() {
        stubBounds("lower", "upper");
        when(datatype.hasDecimalPlaces()).thenReturn(true);
        doReturn(true).when(range).isLowerBoundOpen();
        doReturn(true).when(range).isUpperBoundOpen();

        MessageList messageList = new RangeValueSetValidator(range, owner, datatype).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_IntegerBothOpenWithAdjacentValues_Warning() {
        stubRealBounds("22", "23", null, true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.INTEGER).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
        assertThat(messageList, containsNoErrorMessage());
    }

    @Test
    public void testValidate_IntegerNegativeBoundsBothOpenWithAdjacentValues_Warning() {
        stubRealBounds("-1", "0", null, true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.INTEGER).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_LongBothOpenWithAdjacentValues_Warning() {
        stubRealBounds("22", "23", null, true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.LONG).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_PrimitiveIntBothOpenWithAdjacentValues_Warning() {
        stubRealBounds("22", "23", null, true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.PRIMITIVE_INT).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_IntegerBothOpenWithTwoValuesApart_NoWarning() {
        stubRealBounds("22", "24", null, true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.INTEGER).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_IntegerLowerOpenOnlyWithAdjacentValues_NoWarning() {
        stubRealBounds("22", "23", null, true, false);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.INTEGER).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_IntegerBothClosedWithAdjacentValues_NoWarning() {
        stubRealBounds("22", "23", null, false, false);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.INTEGER).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_DecimalBothOpenWithAdjacentWholeNumbers_NoWarning() {
        stubRealBounds("22", "23", null, true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.DECIMAL).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_IntegerEqualBoundsBothOpen_Warning() {
        stubRealBounds("22", "22", null, true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.INTEGER).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_LBOUND_EQUAL_UBOUND_OPEN));
        assertThat(messageList, containsNoErrorMessage());
    }

    @Test
    public void testValidate_DecimalEqualBoundsBothOpen_Warning() {
        stubRealBounds("22", "22", null, true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.DECIMAL).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_LBOUND_EQUAL_UBOUND_OPEN));
        assertThat(messageList, containsNoErrorMessage());
    }

    @Test
    public void testValidate_IntegerBothOpenWithAdjacentValuesAndStepTwo_WarningAndStepError() {
        stubRealBounds("22", "23", "2", true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.INTEGER).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
        assertThat(messageList, hasErrorMessage(IRangeValueSet.MSGCODE_STEP_RANGE_MISMATCH));
    }

    @Test
    public void testValidate_IntegerBothOpenWithAdjacentValues_WarningPointsToBounds() {
        stubRealBounds("22", "23", null, true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.INTEGER).validate();

        Message warning = messageList.getMessageByCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE);
        assertThat(warning, hasInvalidObject(range, IRangeValueSet.PROPERTY_LOWERBOUND));
        assertThat(warning, hasInvalidObject(range, IRangeValueSet.PROPERTY_UPPERBOUND));
    }

    @Test
    public void testValidate_IntegerBothOpenWithAdjacentValues_WarningTextNamesBounds() {
        stubRealBounds("22", "23", null, true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.INTEGER).validate();

        Message warning = messageList.getMessageByCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE);
        assertThat(warning.getText(), allOf(containsString("22"), containsString("23")));
    }

    @Test
    public void testValidate_LongEqualBoundsBothOpen_Warning() {
        stubRealBounds("22", "22", null, true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.LONG).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_LBOUND_EQUAL_UBOUND_OPEN));
        assertThat(messageList, containsNoErrorMessage());
    }

    @Test
    public void testValidate_BigDecimalEqualBoundsWithDifferentScaleBothOpen_Warning() {
        stubRealBounds("22", "22.0", null, true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.BIG_DECIMAL).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_LBOUND_EQUAL_UBOUND_OPEN));
        assertThat(messageList, containsNoErrorMessage());
    }

    @Test
    public void testValidate_IntegerEqualBoundsBothOpenWithStep_WarningOnly() {
        stubRealBounds("22", "22", "2", true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.INTEGER).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_LBOUND_EQUAL_UBOUND_OPEN));
        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_STEP_RANGE_MISMATCH));
        assertThat(messageList, containsNoErrorMessage());
    }

    @Test
    public void testValidate_IntegerEqualBoundsBothOpenWithStepZero_WarningAndStepError() {
        stubRealBounds("22", "22", "0", true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.INTEGER).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_LBOUND_EQUAL_UBOUND_OPEN));
        assertThat(messageList, hasErrorMessage(IRangeValueSet.MSGCODE_STEP_RANGE_MISMATCH));
    }

    @Test
    public void testValidate_MoneyEqualBoundsBothOpen_Warning() {
        stubRealBounds("22EUR", "22EUR", null, true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.MONEY).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_LBOUND_EQUAL_UBOUND_OPEN));
        assertThat(messageList, containsNoErrorMessage());
    }

    @Test
    public void testValidate_MoneyBothOpenWithAdjacentWholeAmounts_NoWarning() {
        stubRealBounds("22EUR", "23EUR", null, true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.MONEY).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_IntegerBothOpenWithStepAndNoValueBetween_Warning() {
        stubRealBounds("10", "12", "2", true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.INTEGER).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
        assertThat(messageList, containsNoErrorMessage());
    }

    @Test
    public void testValidate_IntegerBothOpenWithStepAndValueBetween_NoWarning() {
        stubRealBounds("10", "14", "2", true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.INTEGER).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_IntegerLowerOpenOnlyWithStepAndNoValueBetween_NoWarning() {
        stubRealBounds("10", "12", "2", true, false);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.INTEGER).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_IntegerUpperOpenOnlyWithStepAndNoValueBetween_NoWarning() {
        stubRealBounds("10", "12", "2", false, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.INTEGER).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_IntegerBothClosedWithStepAndNoValueBetween_NoWarning() {
        stubRealBounds("10", "12", "2", false, false);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.INTEGER).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_IntegerBothOpenWithStepNotMatchingRange_ErrorWithoutOpenBoundsWarning() {
        stubRealBounds("10", "13", "2", true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.INTEGER).validate();

        assertThat(messageList, hasErrorMessage(IRangeValueSet.MSGCODE_STEP_RANGE_MISMATCH));
        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_DecimalBothOpenWithStepAndNoValueBetween_Warning() {
        stubRealBounds("1.0", "1.5", "0.5", true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.DECIMAL).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
        assertThat(messageList, containsNoErrorMessage());
    }

    @Test
    public void testValidate_MoneyBothOpenWithStepAndNoValueBetween_Warning() {
        stubRealBounds("10EUR", "12EUR", "2EUR", true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.MONEY).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
        assertThat(messageList, containsNoErrorMessage());
    }

    @Test
    public void testValidate_DoubleBothOpenWithStepAndNoValueBetween_Warning() {
        stubRealBounds("10.0", "12.0", "2.0", true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.DOUBLE).validate();

        assertThat(messageList, hasWarningMessage(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
        assertThat(messageList, containsNoErrorMessage());
    }

    @Test
    public void testValidate_DoubleBothOpenWithStepAndValueBetween_NoWarning() {
        stubRealBounds("10.0", "14.0", "2.0", true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.DOUBLE).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    @Test
    public void testValidate_DoubleBothOpenWithAdjacentValuesWithoutStep_NoWarning() {
        stubRealBounds("10.0", "11.0", null, true, true);

        MessageList messageList = new RangeValueSetValidator(range, owner, Datatype.DOUBLE).validate();

        assertThat(messageList, lacksMessageCode(IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE));
    }

    private void stubBounds(String lowerValue, String upperValue) {
        when(datatype.isParsable(lowerValue)).thenReturn(true);
        when(datatype.isParsable(upperValue)).thenReturn(true);
        when(datatype.isParsable(null)).thenReturn(true);
        when(datatype.compare(lowerValue, upperValue)).thenReturn(-1);
        doReturn(lowerValue).when(range).getLowerBound();
        doReturn(upperValue).when(range).getUpperBound();
        doReturn(null).when(range).getStep();
    }

    private void stubBoundsWithDifference(String lowerValue, String upperValue, String difference, int comparison) {
        stubBounds(lowerValue, upperValue);
        when(datatype.subtract(upperValue, lowerValue)).thenReturn(difference);
        when(datatype.compare(difference, "1")).thenReturn(comparison);
    }

    private void stubRealBounds(String lowerValue,
            String upperValue,
            String step,
            boolean lowerOpen,
            boolean upperOpen) {
        doReturn(lowerValue).when(range).getLowerBound();
        doReturn(upperValue).when(range).getUpperBound();
        doReturn(step).when(range).getStep();
        doReturn(lowerOpen).when(range).isLowerBoundOpen();
        lenient().doReturn(upperOpen).when(range).isUpperBoundOpen();
    }

}
