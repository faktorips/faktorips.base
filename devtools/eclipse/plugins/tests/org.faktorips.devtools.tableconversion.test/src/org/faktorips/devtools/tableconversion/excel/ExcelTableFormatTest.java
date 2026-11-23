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

import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.CoreMatchers.startsWith;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.arrayContaining;
import static org.hamcrest.Matchers.arrayWithSize;
import static org.hamcrest.Matchers.hasSize;

import java.io.File;
import java.io.FileOutputStream;
import java.util.GregorianCalendar;
import java.util.List;
import java.util.Locale;

import org.apache.poi.hssf.usermodel.HSSFCell;
import org.apache.poi.hssf.usermodel.HSSFCellStyle;
import org.apache.poi.hssf.usermodel.HSSFRow;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.Path;
import org.faktorips.devtools.core.tableconversion.EnumImportPreview;
import org.faktorips.devtools.core.tableconversion.EnumPreviewColumn;
import org.faktorips.devtools.model.enums.IEnumType;
import org.faktorips.devtools.model.ipsproject.IIpsProject;
import org.faktorips.devtools.model.tablestructure.ITableStructure;
import org.faktorips.devtools.tableconversion.AbstractTableTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class ExcelTableFormatTest extends AbstractTableTest {

    private ExcelTableFormat format;
    private IIpsProject ipsProject;
    private ITableStructure structure;
    private File file;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();

        ipsProject = initializeIpsProject("test");
        structure = createTableStructure(ipsProject);

        format = new ExcelTableFormat();
        format.setName("Excel");
        format.setDefaultExtension(".xls");
        format.addValueConverter(new BooleanValueConverter());
        format.addValueConverter(new DecimalValueConverter());
        format.addValueConverter(new DoubleValueConverter());
        format.addValueConverter(new DateValueConverter());
        format.addValueConverter(new GregorianCalendarValueConverter());
        format.addValueConverter(new IntegerValueConverter());
        format.addValueConverter(new LongValueConverter());
        format.addValueConverter(new MoneyValueConverter());
        format.addValueConverter(new StringValueConverter());

        file = new File("previewTable" + format.getDefaultExtension());
        file.delete();
    }

    @Override
    protected void tearDownExtension() throws Exception {
        file.delete();
    }

    @Test
    public void testPreview_IntegerAndLongColumns_ConvertedWithoutError() throws Exception {    
        createExcelFile();

        IPath path = new Path(file.getAbsolutePath());
        List<String[]> preview = format.getImportTablePreview(structure, path, 10, true, "NULL");

        assertThat(preview, hasSize(1));
        String[] row = preview.get(0);

        // col2 = DOUBLE, col4 = INTEGER, col5 = LONG
        assertThat(row[2], equalTo("1.79769313486231E308"));
        assertThat(row[4], equalTo("" + Integer.MAX_VALUE));
        assertThat(row[5], equalTo("922337203685477000"));

        for (String cell : row) {
            assertThat(cell, not(startsWith("Error:")));
        }
    }

    @Test
    public void testPreview_RowWithFewerCellsThanColumns_MissingCellsFilledWithNullRepresentation() throws Exception {
        createExcelFileWithShortRow();

        IPath path = new Path(file.getAbsolutePath());
        List<String[]> preview = format.getImportTablePreview(structure, path, 10, true, "NULL");

        assertThat(preview, hasSize(1));
        String[] row = preview.get(0);

        // the row itself only has cells for col0..col5; col6 (MONEY) and col7 (STRING) were never created
        assertThat(row, arrayWithSize(getColumnDatatypes().length));
        assertThat(row[6], equalTo("NULL"));
        assertThat(row[7], equalTo("NULL"));
    }

    private void createExcelFileWithShortRow() throws Exception {
        try (HSSFWorkbook wb = new HSSFWorkbook(); FileOutputStream fos = new FileOutputStream(file)) {
            HSSFSheet sheet = wb.createSheet();

            sheet.createRow(0); // header
            HSSFRow row = sheet.createRow(1);

            row.createCell(0).setCellValue(true);
            row.createCell(1).setCellValue(12.3);
            row.createCell(2).setCellValue(1.79769313486231E308);
            row.createCell(3).setCellValue(new GregorianCalendar(2001, 3, 26).getTime());
            row.createCell(4).setCellValue(Integer.MAX_VALUE);
            row.createCell(5).setCellValue(922337203685477000.0);
            // no cells created for col6 (MONEY) and col7 (STRING) -> getLastCellNum() is shorter than
            // the structure's column count

            wb.write(fos);
        }
    }

    private void createExcelFile() throws Exception {
        try (HSSFWorkbook wb = new HSSFWorkbook(); FileOutputStream fos = new FileOutputStream(file)) {
            HSSFSheet sheet = wb.createSheet();

            sheet.createRow(0); // header
            HSSFRow row = sheet.createRow(1);

            HSSFCellStyle dateStyle = wb.createCellStyle();
            dateStyle.setDataFormat((short)27);

            row.createCell(0).setCellValue(true);
            row.createCell(1).setCellValue(12.3);
            row.createCell(2).setCellValue(1.79769313486231E308);
            HSSFCell dateCell = row.createCell(3);
            dateCell.setCellValue(new GregorianCalendar(2001, 3, 26).getTime());
            dateCell.setCellStyle(dateStyle);
            row.createCell(4).setCellValue(Integer.MAX_VALUE);
            row.createCell(5).setCellValue(922337203685477000.0);
            row.createCell(6).setCellValue("123.45 EUR");
            row.createCell(7).setCellValue("plain text");

            wb.write(fos);
        }
    }

    @Test
    public void testEnumPreview_MultilingualAttributeWithTwoLanguages_OneColumnPerLanguageAndLanguageRowSkipped()
            throws Exception {
        IEnumType enumType = createMultilingualEnumTypeWithValues(ipsProject);
        createMultilingualEnumFile("[de]", "[en]");

        EnumImportPreview preview = enumPreview(enumType);

        assertThat(preview.columns(), equalTo(List.of(
                new EnumPreviewColumn(0, null),
                new EnumPreviewColumn(1, null),
                new EnumPreviewColumn(2, Locale.GERMAN),
                new EnumPreviewColumn(2, Locale.ENGLISH))));
        assertThat(preview.rows(), hasSize(1));
        assertThat(preview.rows().get(0), arrayContaining("VAL", "id", "v[de]", "v[en]"));
    }

    @Test
    public void testEnumPreview_MultilingualAttributeWithOneLanguage_LanguageRowSkipped() throws Exception {
        // a project with one language: the export does not merge the attribute header over the
        // single language column, but it still writes the language row
        IEnumType enumType = createMultilingualEnumTypeWithValues(ipsProject);
        createMultilingualEnumFile("[en]");

        EnumImportPreview preview = enumPreview(enumType);

        assertThat(preview.columns(), equalTo(List.of(
                new EnumPreviewColumn(0, null),
                new EnumPreviewColumn(1, null),
                new EnumPreviewColumn(2, Locale.ENGLISH))));
        assertThat(preview.rows(), hasSize(1));
        assertThat(preview.rows().get(0), arrayContaining("VAL", "id", "v[en]"));
    }

    @Test
    public void testEnumPreview_LanguagesInOtherOrderThanProject_ColumnsFollowTheFile() throws Exception {
        IEnumType enumType = createMultilingualEnumTypeWithValues(ipsProject);
        createMultilingualEnumFile("[en]", "[de]");

        EnumImportPreview preview = enumPreview(enumType);

        assertThat(preview.columns().get(2), equalTo(new EnumPreviewColumn(2, Locale.ENGLISH)));
        assertThat(preview.columns().get(3), equalTo(new EnumPreviewColumn(2, Locale.GERMAN)));
        assertThat(preview.rows().get(0), arrayContaining("VAL", "id", "v[en]", "v[de]"));
    }

    @Test
    public void testEnumPreview_MultilingualEnumWithoutLanguageRow_SingleHeaderRowAndLanguagesOfProject()
            throws Exception {
        IEnumType enumType = createMultilingualEnumTypeWithValues(ipsProject);
        try (HSSFWorkbook wb = new HSSFWorkbook(); FileOutputStream fos = new FileOutputStream(file)) {
            HSSFSheet sheet = wb.createSheet();
            HSSFRow header = sheet.createRow(0);
            header.createCell(0).setCellValue("LITERAL_NAME");
            header.createCell(1).setCellValue("id");
            header.createCell(2).setCellValue("description");
            header.createCell(3).setCellValue("description");
            HSSFRow data = sheet.createRow(1);
            data.createCell(0).setCellValue("VAL");
            data.createCell(1).setCellValue("id");
            data.createCell(2).setCellValue("Beschreibung");
            data.createCell(3).setCellValue("Description");
            wb.write(fos);
        }

        EnumImportPreview preview = enumPreview(enumType);

        assertThat(preview.columns().get(2), equalTo(new EnumPreviewColumn(2, Locale.GERMAN)));
        assertThat(preview.columns().get(3), equalTo(new EnumPreviewColumn(2, Locale.ENGLISH)));
        assertThat(preview.rows(), hasSize(1));
        assertThat(preview.rows().get(0), arrayContaining("VAL", "id", "Beschreibung", "Description"));
    }

    @Test
    public void testEnumPreview_MalformedLanguageTags_NoRowsButColumnsPerAttribute() throws Exception {
        IEnumType enumType = createMultilingualEnumTypeWithValues(ipsProject);
        createMultilingualEnumFile("NOT_A_LOCALE", "ALSO_INVALID");

        EnumImportPreview preview = enumPreview(enumType);

        assertThat(preview.rows(), hasSize(0));
        assertThat(preview.columns(), hasSize(3));
    }

    @Test
    public void testEnumPreview_EnumWithoutMultilingualAttribute_OneHeaderRowAndOneColumnPerAttribute()
            throws Exception {
        IEnumType enumType = createValidEnumTypeWithStringValues(ipsProject);
        try (HSSFWorkbook wb = new HSSFWorkbook(); FileOutputStream fos = new FileOutputStream(file)) {
            HSSFSheet sheet = wb.createSheet();
            sheet.createRow(0).createCell(0).setCellValue("header");
            HSSFRow data = sheet.createRow(1);
            data.createCell(0).setCellValue("L1");
            data.createCell(1).setCellValue("a");
            data.createCell(2).setCellValue("b");
            data.createCell(3).setCellValue("c");
            wb.write(fos);
        }

        EnumImportPreview preview = enumPreview(enumType);

        assertThat(preview.columns(), hasSize(4));
        assertThat(preview.rows(), hasSize(1));
        assertThat(preview.rows().get(0), arrayContaining("L1", "a", "b", "c"));
    }

    private EnumImportPreview enumPreview(IEnumType enumType) {
        return format.getImportEnumPreviewWithColumns(enumType, new Path(file.getAbsolutePath()), 10, true, "NULL",
                true);
    }

    /**
     * Writes a file in the layout of the enum export for an enum with the attributes literal name,
     * id and the multilingual description: two header rows, the names merged over both rows
     * (the description over its languages, if there are several), the language tags in the second
     * row, and one data row whose language cells contain "v" followed by the tag.
     */
    private void createMultilingualEnumFile(String... languageTags) throws Exception {
        try (HSSFWorkbook wb = new HSSFWorkbook(); FileOutputStream fos = new FileOutputStream(file)) {
            HSSFSheet sheet = wb.createSheet();
            HSSFRow header = sheet.createRow(0);
            header.createCell(0).setCellValue("LITERAL_NAME");
            header.createCell(1).setCellValue("id");
            header.createCell(2).setCellValue("description");
            sheet.addMergedRegion(new CellRangeAddress(0, 1, 0, 0));
            sheet.addMergedRegion(new CellRangeAddress(0, 1, 1, 1));
            if (languageTags.length > 1) {
                sheet.addMergedRegion(new CellRangeAddress(0, 0, 2, 2 + languageTags.length - 1));
            }
            HSSFRow languageRow = sheet.createRow(1);
            HSSFRow data = sheet.createRow(2);
            data.createCell(0).setCellValue("VAL");
            data.createCell(1).setCellValue("id");
            for (int i = 0; i < languageTags.length; i++) {
                languageRow.createCell(2 + i).setCellValue(languageTags[i]);
                data.createCell(2 + i).setCellValue("v" + languageTags[i]);
            }
            wb.write(fos);
        }
    }

    @Test
    public void testEnumPreview_RowWithOnlyEmptyCells_IsSkippedLikeInTheImport() throws Exception {
        IEnumType enumType = createValidEnumTypeWithStringValues(ipsProject);
        try (HSSFWorkbook wb = new HSSFWorkbook(); FileOutputStream fos = new FileOutputStream(file)) {
            HSSFSheet sheet = wb.createSheet();
            sheet.createRow(0).createCell(0).setCellValue("header");
            for (int i : new int[] { 1, 2, 3, 4 }) {
                HSSFRow row = sheet.createRow(i);
                for (int column = 0; column < 4; column++) {
                    if (i == 2) {
                        row.createCell(column).setCellValue(""); // exists, but is empty
                    } else {
                        row.createCell(column).setCellValue("L" + i + "_" + column);
                    }
                }
            }
            wb.write(fos);
        }

        EnumImportPreview preview = format.getImportEnumPreviewWithColumns(enumType,
                new Path(file.getAbsolutePath()), 2, true, "NULL", true);

        assertThat(preview.rows(), hasSize(2));
        assertThat(preview.rows().get(0)[0], equalTo("L1_0"));
        assertThat(preview.rows().get(1)[0], equalTo("L3_0"));
    }

    @Test
    public void testEnumPreview_MissingRowInTheMiddle_PreviewEndsLikeTheImport() throws Exception {
        IEnumType enumType = createValidEnumTypeWithStringValues(ipsProject);
        try (HSSFWorkbook wb = new HSSFWorkbook(); FileOutputStream fos = new FileOutputStream(file)) {
            HSSFSheet sheet = wb.createSheet();
            sheet.createRow(0).createCell(0).setCellValue("header");
            for (int i : new int[] { 1, 2, 4 }) { // row 3 does not exist
                HSSFRow row = sheet.createRow(i);
                row.createCell(0).setCellValue("L" + i);
                row.createCell(1).setCellValue("a");
                row.createCell(2).setCellValue("b");
                row.createCell(3).setCellValue("c");
            }
            wb.write(fos);
        }

        EnumImportPreview preview = format.getImportEnumPreviewWithColumns(enumType,
                new Path(file.getAbsolutePath()), 10, true, "NULL", true);

        assertThat(preview.rows(), hasSize(2));
    }

    @Test
    public void testEnumPreview_TrailingRowsStoredInSheetButEmpty_AreNeitherShownNorCounted() throws Exception {
        IEnumType enumType = createValidEnumTypeWithStringValues(ipsProject);
        try (HSSFWorkbook wb = new HSSFWorkbook(); FileOutputStream fos = new FileOutputStream(file)) {
            HSSFSheet sheet = wb.createSheet();
            sheet.createRow(0).createCell(0).setCellValue("header");
            for (int i : new int[] { 1, 2 }) {
                HSSFRow row = sheet.createRow(i);
                row.createCell(0).setCellValue("L" + i);
                row.createCell(1).setCellValue("a");
                row.createCell(2).setCellValue("b");
                row.createCell(3).setCellValue("c");
            }
            // Excel stores formatted or scrolled-to rows in the file although they hold no data
            sheet.createRow(3); // row without any cell
            sheet.createRow(4).createCell(0).setCellValue(""); // row with an empty cell
            sheet.createRow(5).createCell(0).setBlank(); // row with a blank cell
            wb.write(fos);
        }
        IPath path = new Path(file.getAbsolutePath());

        EnumImportPreview preview = format.getImportEnumPreviewWithColumns(enumType, path, 10, true, "NULL", true);

        assertThat(preview.rows(), hasSize(2));
    }

}
