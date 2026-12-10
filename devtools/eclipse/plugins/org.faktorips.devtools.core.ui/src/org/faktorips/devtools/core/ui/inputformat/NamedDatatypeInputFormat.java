/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 * 
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 * 
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/
package org.faktorips.devtools.core.ui.inputformat;

import java.util.Locale;

import org.eclipse.swt.events.VerifyEvent;
import org.faktorips.datatype.NamedDatatype;
import org.faktorips.devtools.core.IpsPlugin;
import org.faktorips.devtools.core.IpsPreferences;
import org.faktorips.devtools.model.plugin.NamedDataTypeDisplay;
import org.faktorips.runtime.internal.IpsStringUtils;

public class NamedDatatypeInputFormat extends AbstractInputFormat<String> {

    private final NamedDatatype namedDatatype;

    private final IpsPreferences ipsPreferences;

    public NamedDatatypeInputFormat(NamedDatatype namedDatatype, IpsPreferences ipsPreferences) {
        super(IpsStringUtils.EMPTY, ipsPreferences.getDatatypeFormattingLocale());
        this.namedDatatype = namedDatatype;
        this.ipsPreferences = ipsPreferences;
    }

    public static NamedDatatypeInputFormat newInstance(NamedDatatype namedDatatype) {
        return new NamedDatatypeInputFormat(namedDatatype, IpsPlugin.getDefault().getIpsPreferences());
    }

    @Override
    protected String parseInternal(String stringToBeparsed) {
        String parsedAsId = parseValueId(stringToBeparsed);
        if (parsedAsId != null) {
            return parsedAsId;
        }

        String parsedAsName = parseValueName(stringToBeparsed);
        if (parsedAsName != null) {
            return parsedAsName;
        }

        if (NamedDataTypeDisplay.NAME_AND_ID.equals(ipsPreferences.getNamedDataTypeDisplay())) {
            String parsedAsNameAndId = parseValueNameAndID(stringToBeparsed);
            if (parsedAsNameAndId != null) {
                return parsedAsNameAndId;
            }
        }
        return stringToBeparsed;
    }

    protected String parseValueName(String stringToBeparsed) {
        try {
            Object value = namedDatatype.getValueByName(stringToBeparsed,
                    IpsPlugin.getDefault().getIpsPreferences().getDatatypeFormattingLocale());
            return value != null ? namedDatatype.valueToString(value)
                    : namedDatatype.hasNullObject() ? namedDatatype.getNullObjectId() : null;
            // CSOFF: IllegalCatch
        } catch (RuntimeException e) {
            // CSON: IllegalCatch
            return null;
        }
    }

    protected String parseValueId(String stringToBeparsed) {
        return namedDatatype.isParsable(stringToBeparsed) ? stringToBeparsed : null;
    }

    protected String parseValueNameAndID(String stringToBeparsed) {
        /*
         * The last bracket always contains the enum value's id, which in turn cannot contain
         * nested brackets/parentheses. It is found by a linear scan: the string must end with ")"
         * and the id starts after the last "(". This avoids the cubic runtime of a regular
         * expression on long strings that do not end with ")" (e.g. a joined list of values).
         */
        if (!stringToBeparsed.endsWith(")")) { //$NON-NLS-1$
            return null;
        }
        int openingParenthesis = stringToBeparsed.lastIndexOf('(');
        if (openingParenthesis < 0) {
            return null;
        }
        return parseValueId(stringToBeparsed.substring(openingParenthesis + 1, stringToBeparsed.length() - 1));
    }

    @Override
    protected String formatInternal(String value) {
        return IpsPlugin.getDefault().getIpsPreferences().getDatatypeFormatter().formatValue(namedDatatype, value);
    }

    @Override
    protected void verifyInternal(VerifyEvent e, String resultingText) {
        // no verify yet
    }

    @Override
    protected void initFormat(Locale locale) {
        // do nothing
    }

}
