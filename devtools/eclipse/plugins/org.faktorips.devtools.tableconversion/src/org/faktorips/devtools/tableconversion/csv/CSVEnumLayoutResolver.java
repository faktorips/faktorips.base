/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.tableconversion.csv;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.SequencedMap;
import java.util.SequencedSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.faktorips.devtools.model.enums.IEnumAttribute;
import org.faktorips.devtools.tableconversion.EnumColumnLayout;
import org.faktorips.devtools.tableconversion.MultilingualEnumHelper;

/**
 * Finds out how the columns of a CSV file map to the attributes of an enum. The import and its
 * preview use this to agree on the columns.
 * <p>
 * A CSV file has a single header line. The export writes the name of a multilingual attribute once
 * per language with the language tag appended, for example {@code description[de]} and
 * {@code description[en]}. If no header cell has a language tag, or the file has no header line,
 * the languages are those of the project.
 */
final class CSVEnumLayoutResolver {

    private static final Pattern LOCALE_HEADER_PATTERN = Pattern
            .compile("(.+)\\[([A-Za-z]{2,}(?:[-_][A-Za-z0-9]+)?)\\]"); //$NON-NLS-1$

    private CSVEnumLayoutResolver() {
        // utility class
    }

    /**
     * Resolves the layout of a CSV file.
     *
     * @param headerLine the header line of the file, or {@code null} if the file has none
     * @param attributes the attributes of the enum in the order they are expected in the file
     * @param projectLocales the languages of the project, used if the header does not name the
     *            languages
     * @param hasColumnHeaderRow whether the file starts with a header line
     */
    static EnumColumnLayout resolve(String[] headerLine,
            List<IEnumAttribute> attributes,
            SequencedSet<Locale> projectLocales,
            boolean hasColumnHeaderRow) {
        SequencedMap<Integer, SequencedMap<Integer, Locale>> localesByColumn = hasColumnHeaderRow
                ? parseLocaleHeaders(headerLine, attributes, projectLocales)
                : MultilingualEnumHelper.generateLocalesByColumn(attributes, projectLocales);
        return EnumColumnLayout.create(hasColumnHeaderRow ? 1 : 0, attributes, localesByColumn, projectLocales);
    }

    // CSOFF: CyclomaticComplexity
    private static SequencedMap<Integer, SequencedMap<Integer, Locale>> parseLocaleHeaders(
            String[] headerLine,
            List<IEnumAttribute> attributes,
            SequencedSet<Locale> projectLocales) {
        if (headerLine == null || !hasLocaleHeaders(headerLine)) {
            return MultilingualEnumHelper.generateLocalesByColumn(attributes, projectLocales);
        }

        LinkedHashMap<Integer, SequencedMap<Integer, Locale>> localesByColumn = new LinkedHashMap<>();
        int columnIndex = 0;
        int attrIndex = 0;
        while (columnIndex < headerLine.length && attrIndex < attributes.size()) {
            IEnumAttribute attribute = attributes.get(attrIndex);
            if (attribute.isMultilingual()) {
                LinkedHashMap<Integer, Locale> localeColumns = new LinkedHashMap<>();
                int firstColumn = columnIndex;
                while (columnIndex < headerLine.length) {
                    Matcher matcher = LOCALE_HEADER_PATTERN.matcher(headerLine[columnIndex]);
                    if (matcher.matches() && matcher.group(1).trim().equals(attribute.getName())) {
                        String localeTag = matcher.group(2).replace('_', '-');
                        localeColumns.put(columnIndex, Locale.forLanguageTag(localeTag));
                        columnIndex++;
                    } else {
                        break;
                    }
                }
                if (!localeColumns.isEmpty()) {
                    localesByColumn.put(firstColumn, localeColumns);
                }
            } else {
                columnIndex++;
            }
            attrIndex++;
        }
        return localesByColumn;
    }
    // CSON: CyclomaticComplexity

    private static boolean hasLocaleHeaders(String[] headerLine) {
        for (String header : headerLine) {
            if (LOCALE_HEADER_PATTERN.matcher(header).matches()) {
                return true;
            }
        }
        return false;
    }

}
