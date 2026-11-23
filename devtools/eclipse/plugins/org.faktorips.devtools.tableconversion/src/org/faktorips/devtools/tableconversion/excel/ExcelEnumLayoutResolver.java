/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.tableconversion.excel;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.SequencedSet;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.faktorips.devtools.model.enums.IEnumAttribute;
import org.faktorips.devtools.tableconversion.EnumColumnLayout;
import org.faktorips.devtools.tableconversion.MultilingualEnumHelper;

/**
 * Finds out how the columns of an Excel sheet map to the attributes of an enum. This is the single
 * place that decides how many header rows a sheet has, so the import and its preview cannot
 * disagree.
 * <p>
 * An enum without multilingual attributes has one header row with the names of the attributes. If
 * it has multilingual attributes, the export writes a second header row below the names that holds
 * the language tags, for example {@code [de]} and {@code [en]}. The name of a multilingual
 * attribute in the first row is merged over the columns of its languages, if it has more than one.
 * The names of the other attributes are merged over both rows.
 * <p>
 * A sheet is read as having the second header row if
 * <ul>
 * <li>a name in the first row is merged over several columns, or</li>
 * <li>the second row contains nothing but language tags. This is also the case if the project has
 * only one language, as then nothing is merged horizontally.</li>
 * </ul>
 * Otherwise the sheet has only one header row and the languages are those of the project.
 */
final class ExcelEnumLayoutResolver {

    private static final int LOCALE_ROW = 1;

    private ExcelEnumLayoutResolver() {
        // utility class
    }

    /**
     * Resolves the layout of the given sheet.
     *
     * @param sheet the sheet to import
     * @param attributes the attributes of the enum in the order they are expected in the sheet
     * @param projectLocales the languages of the project, used if the sheet does not name its
     *            languages
     * @param hasColumnHeaderRow whether the sheet starts with column headers
     * @return the layout, or empty if the sheet says it has languages but they are malformed
     */
    static Optional<EnumColumnLayout> resolve(Sheet sheet,
            List<IEnumAttribute> attributes,
            SequencedSet<Locale> projectLocales,
            boolean hasColumnHeaderRow) {
        boolean hasMultilingualAttributes = attributes.stream().anyMatch(IEnumAttribute::isMultilingual);
        int singleHeaderRow = hasColumnHeaderRow ? 1 : 0;

        if (hasColumnHeaderRow && hasMultilingualAttributes
                && (hasHorizontallyMergedHeader(sheet) || isLocaleRow(sheet.getRow(LOCALE_ROW)))) {
            SequencedMap<Integer, SequencedMap<Integer, Locale>> localesByColumn = readLocales(sheet, attributes);
            if (localesByColumn.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(EnumColumnLayout.create(LOCALE_ROW + 1, attributes, localesByColumn, projectLocales));
        }
        return Optional.of(EnumColumnLayout.create(singleHeaderRow, attributes,
                MultilingualEnumHelper.generateLocalesByColumn(attributes, projectLocales), projectLocales));
    }

    private static boolean hasHorizontallyMergedHeader(Sheet sheet) {
        return sheet.getMergedRegions().stream().anyMatch(ExcelEnumLayoutResolver::isHorizontalHeaderRegion);
    }

    private static boolean isHorizontalHeaderRegion(CellRangeAddress region) {
        return region.getFirstRow() == 0
                && region.getLastRow() == 0
                && region.getLastColumn() > region.getFirstColumn();
    }

    /**
     * Whether the row consists of language tags only. Empty cells are ignored, because the cells
     * below the names of the other attributes are merged with the name.
     */
    private static boolean isLocaleRow(Row row) {
        if (row == null) {
            return false;
        }
        boolean hasTag = false;
        for (Cell cell : row) {
            if (cell.getCellType() == CellType.BLANK) {
                continue;
            }
            if (cell.getCellType() != CellType.STRING
                    || !MultilingualEnumHelper.isLocaleTag(cell.getStringCellValue())) {
                return false;
            }
            hasTag = true;
        }
        return hasTag;
    }

    /**
     * Reads the languages of the multilingual attributes from the language row. A multilingual
     * attribute spans the columns its name is merged over, or is a single column if its name is not
     * merged.
     *
     * @return the languages by the first column of their attribute, or empty if a column of a
     *             multilingual attribute has no valid language tag
     */
    private static SequencedMap<Integer, SequencedMap<Integer, Locale>> readLocales(Sheet sheet,
            List<IEnumAttribute> attributes) {
        Row localeRow = sheet.getRow(LOCALE_ROW);
        SequencedMap<Integer, SequencedMap<Integer, Locale>> result = new LinkedHashMap<>();
        if (localeRow == null) {
            return result;
        }
        int column = 0;
        for (IEnumAttribute attribute : attributes) {
            if (!attribute.isMultilingual()) {
                column++;
                continue;
            }
            int width = widthOfHeaderStartingAt(sheet, column);
            SequencedMap<Integer, Locale> locales = new LinkedHashMap<>();
            for (int i = column; i < column + width; i++) {
                Cell cell = localeRow.getCell(i);
                if (cell == null || cell.getCellType() != CellType.STRING
                        || !MultilingualEnumHelper.isLocaleTag(cell.getStringCellValue())) {
                    return new LinkedHashMap<>();
                }
                locales.put(i, MultilingualEnumHelper.parseLocaleTag(cell.getStringCellValue()));
            }
            result.put(column, locales);
            column += width;
        }
        return result;
    }

    private static int widthOfHeaderStartingAt(Sheet sheet, int column) {
        return sheet.getMergedRegions().stream()
                .filter(ExcelEnumLayoutResolver::isHorizontalHeaderRegion)
                .filter(region -> region.getFirstColumn() == column)
                .mapToInt(region -> region.getLastColumn() - region.getFirstColumn() + 1)
                .findFirst()
                .orElse(1);
    }

}
