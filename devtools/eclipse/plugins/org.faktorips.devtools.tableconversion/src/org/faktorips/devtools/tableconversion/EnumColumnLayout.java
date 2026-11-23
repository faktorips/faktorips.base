/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.tableconversion;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.SequencedMap;
import java.util.SequencedSet;

import org.faktorips.devtools.core.tableconversion.EnumPreviewColumn;
import org.faktorips.devtools.model.enums.IEnumAttribute;

/**
 * Describes how the columns of an external file map to the attributes of an enum: how many header
 * rows the file has and which column holds which attribute and, for multilingual attributes, which
 * language.
 * <p>
 * The layout depends on the enum, the project's languages and on the file itself, because the
 * languages of a multilingual attribute are written to the header of the file. The import and the
 * preview of the import use the same layout, so the preview shows what the import will do.
 */
public final class EnumColumnLayout {

    private final int headerRows;
    private final SequencedMap<Integer, SequencedMap<Integer, Locale>> localesByColumn;
    private final List<EnumPreviewColumn> columns;

    private EnumColumnLayout(int headerRows,
            SequencedMap<Integer, SequencedMap<Integer, Locale>> localesByColumn,
            List<EnumPreviewColumn> columns) {
        this.headerRows = headerRows;
        this.localesByColumn = localesByColumn;
        this.columns = columns;
    }

    /**
     * Creates the layout for the given attributes.
     *
     * @param headerRows the number of rows at the top of the file that hold no data
     * @param attributes the attributes of the enum in the order they are expected in the file
     * @param localesByColumn for every multilingual attribute whose languages are known, the first
     *            column of the attribute mapped to the columns and languages of that attribute. A
     *            multilingual attribute missing from the map has one column for every language in
     *            {@code projectLocales}.
     * @param projectLocales the languages supported by the project
     */
    public static EnumColumnLayout create(int headerRows,
            List<IEnumAttribute> attributes,
            SequencedMap<Integer, SequencedMap<Integer, Locale>> localesByColumn,
            SequencedSet<Locale> projectLocales) {
        List<EnumPreviewColumn> columns = new ArrayList<>();
        int nextColumn = 0;
        for (int attributeIndex = 0; attributeIndex < attributes.size(); attributeIndex++) {
            if (attributes.get(attributeIndex).isMultilingual()) {
                SequencedMap<Integer, Locale> attributeLocales = localesByColumn.get(nextColumn);
                Collection<Locale> locales = attributeLocales != null ? attributeLocales.values() : projectLocales;
                for (Locale locale : locales) {
                    columns.add(new EnumPreviewColumn(attributeIndex, locale));
                }
                nextColumn += locales.size();
            } else {
                columns.add(new EnumPreviewColumn(attributeIndex, null));
                nextColumn++;
            }
        }
        return new EnumColumnLayout(headerRows, localesByColumn, List.copyOf(columns));
    }

    /**
     * The number of rows at the top of the file that hold no data, i.e. the number of rows to skip
     * when reading values.
     */
    public int getHeaderRows() {
        return headerRows;
    }

    /**
     * The languages of the multilingual attributes whose languages could be determined, by the
     * first column of the attribute and the columns of the attribute.
     */
    public SequencedMap<Integer, SequencedMap<Integer, Locale>> getLocalesByColumn() {
        return localesByColumn;
    }

    /**
     * The columns of the file, in the order of the file.
     */
    public List<EnumPreviewColumn> getColumns() {
        return columns;
    }

}
