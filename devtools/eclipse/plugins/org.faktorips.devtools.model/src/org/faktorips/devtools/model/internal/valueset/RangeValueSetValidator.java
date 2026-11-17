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

import static org.faktorips.devtools.model.util.DatatypeUtil.isNonNull;
import static org.faktorips.devtools.model.util.DatatypeUtil.isNullValue;
import static org.faktorips.devtools.model.valueset.IRangeValueSet.MSGCODE_LBOUND_EQUAL_UBOUND_OPEN;
import static org.faktorips.devtools.model.valueset.IRangeValueSet.MSGCODE_LBOUND_GREATER_UBOUND;
import static org.faktorips.devtools.model.valueset.IRangeValueSet.MSGCODE_NOT_NUMERIC_DATATYPE;
import static org.faktorips.devtools.model.valueset.IRangeValueSet.MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE;
import static org.faktorips.devtools.model.valueset.IRangeValueSet.MSGCODE_STEP_RANGE_MISMATCH;
import static org.faktorips.devtools.model.valueset.IRangeValueSet.PROPERTY_LOWERBOUND;
import static org.faktorips.devtools.model.valueset.IRangeValueSet.PROPERTY_STEP;
import static org.faktorips.devtools.model.valueset.IRangeValueSet.PROPERTY_UPPERBOUND;
import static org.faktorips.devtools.model.valueset.IValueSet.MSGCODE_UNKNOWN_DATATYPE;

import java.text.MessageFormat;

import org.faktorips.datatype.NumericDatatype;
import org.faktorips.datatype.ValueDatatype;
import org.faktorips.devtools.model.internal.ValidationUtils;
import org.faktorips.devtools.model.valueset.IValueSetOwner;
import org.faktorips.runtime.Message;
import org.faktorips.runtime.MessageList;
import org.faktorips.runtime.ObjectProperty;

public class RangeValueSetValidator extends AbstractValueSetValidator<RangeValueSet> {

    private static final String DIFFERENCE_OF_ADJACENT_VALUES = "1"; //$NON-NLS-1$

    public RangeValueSetValidator(RangeValueSet valueSet, IValueSetOwner owner, ValueDatatype datatype) {
        super(valueSet, owner, datatype);
    }

    @Override
    public MessageList validate() {
        MessageList messages = new MessageList();

        ObjectProperty parentObjectProperty = new ObjectProperty(getOwner(), IValueSetOwner.PROPERTY_VALUE_SET);
        ObjectProperty lowerBoundProperty = new ObjectProperty(getValueSet(), PROPERTY_LOWERBOUND);
        ObjectProperty upperBoundProperty = new ObjectProperty(getValueSet(), PROPERTY_UPPERBOUND);
        ObjectProperty stepProperty = new ObjectProperty(getValueSet(), PROPERTY_STEP);

        if (getDatatype() == null) {
            String text = Messages.Range_msgUnknownDatatype;
            messages.newError(MSGCODE_UNKNOWN_DATATYPE, text, parentObjectProperty, lowerBoundProperty,
                    upperBoundProperty, stepProperty);
            return messages;
        }
        String lowerBound = getValueSet().getLowerBound();
        String upperBound = getValueSet().getUpperBound();
        String step = getValueSet().getStep();

        ValueDatatype datatypeToValidate = getDatatypeOrWrapperForPrimitivDatatype(getDatatype());

        ValidationUtils.checkParsable(datatypeToValidate, lowerBound, getValueSet(), PROPERTY_LOWERBOUND, messages);
        ValidationUtils.checkParsable(datatypeToValidate, upperBound, getValueSet(), PROPERTY_UPPERBOUND, messages);
        boolean stepParsable = ValidationUtils.checkParsable(datatypeToValidate, getValueSet().getStep(), getValueSet(),
                PROPERTY_STEP, messages);

        NumericDatatype numDatatype = getAndValidateNumericDatatype(datatypeToValidate, messages);

        if (messages.containsErrorMsg()) {
            return messages;
        }

        if (isNonNull(numDatatype, lowerBound, upperBound)) {
            validateBoundsOrder(numDatatype, lowerBound, upperBound, step, messages);
            if (messages.containsErrorMsg()) {
                return messages;
            }
        }

        if (isNullValue(numDatatype, lowerBound) && !isNullValue(numDatatype, step)) {
            String msg = Messages.RangeValueSet_msgStepWithLowerNull;
            messages.newError(MSGCODE_STEP_RANGE_MISMATCH, msg, stepProperty, lowerBoundProperty);
        }

        if (stepParsable && isNonNull(numDatatype, upperBound, lowerBound, step)) {
            String range = numDatatype.subtract(upperBound, lowerBound);
            if (!numDatatype.divisibleWithoutRemainder(range, step)) {
                String msg = MessageFormat.format(Messages.RangeValueSet_msgStepRangeMismatch,
                        lowerBound, upperBound, step);
                messages.newError(MSGCODE_STEP_RANGE_MISMATCH, msg, parentObjectProperty, lowerBoundProperty,
                        upperBoundProperty, stepProperty);
            }
        }

        return messages;
    }

    private void validateBoundsOrder(NumericDatatype numDatatype,
            String lowerBound,
            String upperBound,
            String step,
            MessageList messages) {
        ObjectProperty parentObjectProperty = new ObjectProperty(getOwner(), IValueSetOwner.PROPERTY_VALUE_SET);
        ObjectProperty lowerBoundProperty = new ObjectProperty(getValueSet(), PROPERTY_LOWERBOUND);
        ObjectProperty upperBoundProperty = new ObjectProperty(getValueSet(), PROPERTY_UPPERBOUND);
        int lowerToUpperComparison = numDatatype.compare(lowerBound, upperBound);
        if (lowerToUpperComparison > 0) {
            String text = Messages.Range_msgLowerboundGreaterUpperbound;
            messages.newError(MSGCODE_LBOUND_GREATER_UBOUND, text, parentObjectProperty, lowerBoundProperty,
                    upperBoundProperty);
        } else if (lowerToUpperComparison == 0
                && (getValueSet().isLowerBoundOpen() || getValueSet().isUpperBoundOpen())) {
            String text = Messages.RangeValueSet_msgLowerboundEqualUpperboundOpen;
            messages.add(new Message(MSGCODE_LBOUND_EQUAL_UBOUND_OPEN, text, Message.WARNING, parentObjectProperty,
                    lowerBoundProperty, upperBoundProperty));
        } else if (lowerToUpperComparison < 0 && isEmptyBetweenOpenBounds(numDatatype, lowerBound, upperBound, step)) {
            String text = isNonNull(numDatatype, step)
                    ? MessageFormat.format(Messages.RangeValueSet_msgOpenBoundsNoDiscreteValueWithStep, lowerBound,
                            upperBound, step)
                    : MessageFormat.format(Messages.RangeValueSet_msgOpenBoundsNoDiscreteValue, lowerBound,
                            upperBound);
            messages.add(new Message(MSGCODE_OPEN_BOUNDS_NO_DISCRETE_VALUE, text, Message.WARNING,
                    parentObjectProperty, lowerBoundProperty, upperBoundProperty));
        }
    }

    private boolean isEmptyBetweenOpenBounds(NumericDatatype numDatatype,
            String lowerBound,
            String upperBound,
            String step) {
        if (!getValueSet().isLowerBoundOpen() || !getValueSet().isUpperBoundOpen()) {
            return false;
        }
        String difference = numDatatype.subtract(upperBound, lowerBound);
        if (isNonNull(numDatatype, step)) {
            return numDatatype.compare(difference, step) <= 0;
        }
        return !numDatatype.hasDecimalPlaces() && numDatatype.compare(difference, DIFFERENCE_OF_ADJACENT_VALUES) == 0;
    }

    private ValueDatatype getDatatypeOrWrapperForPrimitivDatatype(ValueDatatype datatype) {
        if (datatype.isPrimitive()) {
            // even if the basic datatype is a primitive, null is allowed for upper, lower bound and
            // step.
            return datatype.getWrapperType();
        }
        return datatype;
    }

    private NumericDatatype getAndValidateNumericDatatype(ValueDatatype datatype, MessageList list) {
        if (datatype instanceof NumericDatatype numericDatatype) {
            return numericDatatype;
        }

        String text = Messages.RangeValueSet_msgDatatypeNotNumeric;
        list.add(new Message(MSGCODE_NOT_NUMERIC_DATATYPE, text, Message.ERROR, getValueSet()));

        return null;
    }
}
