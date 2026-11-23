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

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.faktorips.datatype.Datatype;
import org.faktorips.devtools.abstraction.exception.IpsException;
import org.faktorips.devtools.core.IpsPlugin;
import org.faktorips.devtools.core.tableconversion.AbstractExternalTableFormat;
import org.faktorips.devtools.core.tableconversion.EnumImportPreview;
import org.faktorips.devtools.core.tableconversion.ITableFormat;
import org.faktorips.devtools.model.enums.IEnumAttribute;
import org.faktorips.devtools.model.enums.IEnumType;
import org.faktorips.devtools.model.enums.IEnumValueContainer;
import org.faktorips.devtools.model.tablecontents.ITableContents;
import org.faktorips.devtools.model.tablecontents.ITableRows;
import org.faktorips.devtools.model.tablestructure.ITableStructure;
import org.faktorips.devtools.tableconversion.EnumColumnLayout;
import org.faktorips.devtools.tableconversion.MultilingualEnumHelper;
import org.faktorips.runtime.MessageList;

/**
 * Table format for Microsoft's Excel.
 *
 * @author Thorsten Guenther
 */
public class ExcelTableFormat extends AbstractExternalTableFormat {

    public ExcelTableFormat() {
        putProperty(AbstractExternalTableFormat.PROPERTY_ENUM_EXPORT_AS_NAME_AND_ID, "false");
    }

    @Override
    public boolean executeTableExport(ITableContents contents,
            IPath filename,
            String nullRepresentationString,
            boolean exportColumnHeaderRow,
            MessageList list,
            IProgressMonitor monitor) {
        try {
            ExcelTableExportOperation excelTableExportOperation = new ExcelTableExportOperation(contents,
                    filename.toOSString(), this, nullRepresentationString, exportColumnHeaderRow, list);
            excelTableExportOperation.run(monitor);
            return true;
        } catch (IpsException e) {
            IpsPlugin.log(e);
            return false;
        }
    }

    @Override
    public void executeTableImport(ITableStructure structure,
            IPath filename,
            ITableRows targetGeneration,
            String nullRepresentationString,
            boolean ignoreColumnHeaderRow,
            MessageList list,
            boolean importIntoExisting) {

        ExcelTableImportOperation excelTableImportOperation = new ExcelTableImportOperation(structure,
                filename.toOSString(), targetGeneration, this, nullRepresentationString, ignoreColumnHeaderRow, list,
                importIntoExisting);
        excelTableImportOperation.run(new NullProgressMonitor());
    }

    @Override
    public boolean executeEnumExport(IEnumValueContainer valueContainer,
            IPath filename,
            String nullRepresentationString,
            boolean exportColumnHeaderRow,
            MessageList list) {

        try {
            ExcelEnumExportOperation enumExportOperation = new ExcelEnumExportOperation(valueContainer,
                    filename.toOSString(), this, nullRepresentationString, exportColumnHeaderRow, list);
            enumExportOperation.run(new NullProgressMonitor());
            return true;
        } catch (IpsException e) {
            IpsPlugin.log(e);
            return false;
        }
    }

    @Override
    public void executeEnumImport(IEnumValueContainer valueContainer,
            IPath filename,
            String nullRepresentationString,
            boolean ignoreColumnHeaderRow,
            MessageList list,
            boolean importIntoExisting) {

        ExcelEnumImportOperation enumImportOperation = new ExcelEnumImportOperation(valueContainer,
                filename.toOSString(), this, nullRepresentationString, ignoreColumnHeaderRow, list, importIntoExisting);
        enumImportOperation.run(new NullProgressMonitor());
    }

    @Override
    public boolean isValidImportSource(String source) {
        File file = new File(source);

        if (!file.canRead()) {
            return false;
        }

        FileInputStream fis = null;
        try {
            fis = new FileInputStream(file);
            WorkbookFactory.create(file);
            return true;
        } catch (IOException e) {
            return false;
        } finally {
            if (fis != null) {
                try {
                    fis.close();
                } catch (IOException e) {
                    // this is a serious problem, so report it.
                    IpsPlugin.log(e);
                }
            }
        }
    }

    @Override
    public List<String[]> getImportTablePreview(ITableStructure structure,
            IPath filename,
            int maxNumberOfRows,
            boolean ignoreColumnHeaderRow,
            String nullRepresentation) {
        try {
            Datatype[] datatypes = getDatatypes(structure);
            Sheet sheet = ExcelHelper.getWorksheetFromWorkbook(filename.toOSString(), 0);
            return readPreviewRows(sheet, ignoreColumnHeaderRow ? 1 : 0, datatypes, maxNumberOfRows,
                    nullRepresentation, false);
        } catch (IOException | IpsException e) {
            IpsPlugin.log(e);
            return Collections.emptyList();
        }
    }

    @Override
    public List<String[]> getImportEnumPreview(IEnumType structure,
            IPath filename,
            int maxNumberOfRows,
            boolean ignoreColumnHeaderRow,
            String nullRepresentation) {
        return getImportEnumPreview(structure, filename, maxNumberOfRows, ignoreColumnHeaderRow, nullRepresentation,
                true);
    }

    @Override
    public List<String[]> getImportEnumPreview(IEnumType structure,
            IPath filename,
            int maxNumberOfRows,
            boolean ignoreColumnHeaderRow,
            String nullRepresentation,
            boolean includeLiteralName) {
        return getImportEnumPreviewWithColumns(structure, filename, maxNumberOfRows, ignoreColumnHeaderRow,
                nullRepresentation, includeLiteralName).rows();
    }

    /**
     * {@inheritDoc}
     * <p>
     * The header rows and the languages of multilingual attributes are read from the sheet in the
     * same way as {@link ExcelEnumImportOperation} does, so the preview shows what the import will
     * create.
     */
    @Override
    public EnumImportPreview getImportEnumPreviewWithColumns(IEnumType structure,
            IPath filename,
            int maxNumberOfRows,
            boolean ignoreColumnHeaderRow,
            String nullRepresentation,
            boolean includeLiteralName) {
        try {
            Sheet sheet = ExcelHelper.getWorksheetFromWorkbook(filename.toOSString(), 0);
            List<IEnumAttribute> attributes = structure.getEnumAttributesIncludeSupertypeCopies(includeLiteralName);
            Optional<EnumColumnLayout> layout = ExcelEnumLayoutResolver.resolve(sheet, attributes,
                    MultilingualEnumHelper.getSupportedLocales(structure.getIpsProject()), ignoreColumnHeaderRow);
            if (layout.isEmpty()) {
                return new EnumImportPreview(ITableFormat.oneColumnPerAttribute(structure, includeLiteralName),
                        Collections.emptyList());
            }
            Datatype[] attributeDatatypes = getDatatypes(structure, includeLiteralName);
            Datatype[] columnDatatypes = layout.get().getColumns().stream()
                    .map(column -> attributeDatatypes[column.attributeIndex()])
                    .toArray(Datatype[]::new);
            List<String[]> rows = readPreviewRows(sheet, layout.get().getHeaderRows(), columnDatatypes,
                    maxNumberOfRows, nullRepresentation, true);
            return new EnumImportPreview(layout.get().getColumns(), rows);
        } catch (IOException | IpsException e) {
            IpsPlugin.log(e);
            return new EnumImportPreview(ITableFormat.oneColumnPerAttribute(structure, includeLiteralName),
                    Collections.emptyList());
        }
    }

    /**
     * Decides whether an existing row of the sheet is shown in the preview and counted.
     * <p>
     * A row without any cell holds no data and is never read. A row whose cells are all empty is
     * only skipped if {@code skipBlankRows} is set. This is the case for enums, because
     * {@link ExcelEnumImportOperation} ignores such rows. The table import creates a row of empty
     * values for it, so the table preview has to show it as well.
     */
    private boolean isRowToRead(Row row, boolean skipBlankRows) {
        if (row.getLastCellNum() <= 0) {
            return false;
        }
        return !skipBlankRows || !isRowBlank(row);
    }

    private boolean isRowBlank(Row row) {
        for (int i = 0; i < row.getLastCellNum(); i++) {
            Cell cell = row.getCell(i);
            if (cell != null && cell.getCellType() != CellType.BLANK && !cell.toString().isBlank()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Reads the rows below the header rows of the sheet. Each returned row has one entry per
     * datatype, i.e. one entry per column of the sheet that is expected to hold a value.
     */
    private List<String[]> readPreviewRows(Sheet sheet,
            int headerRows,
            Datatype[] datatypes,
            int maxNumberOfRows,
            String nullRepresentation,
            boolean skipBlankRows) {
        List<String[]> result = new ArrayList<>();
        MessageList ml = new MessageList();

        // Like the imports, only the end of the data stops the loop: POI returns null for a row
        // that is not stored in the sheet at all. Rows that are stored but not read (see
        // isRowToRead), e.g. a row whose content was cleared in Excel, are skipped and the rows
        // below them are still shown.
        for (int i = headerRows; result.size() < maxNumberOfRows; i++) {
            Row sheetRow = sheet.getRow(i);
            if (sheetRow == null) {
                break;
            }
            if (isRowToRead(sheetRow, skipBlankRows)) {
                String[] convertedLine = new String[datatypes.length];
                for (int j = 0; j < datatypes.length; j++) {
                    Cell cell = sheetRow.getCell(j);
                    String cellString = readCell(cell, datatypes[j], ml, nullRepresentation);
                    convertedLine[j] = cellString;
                }

                result.add(convertedLine);
            }
        }

        return result;
    }

    // TODO FIPS-7992: code duplication in AbstractExcelImportOperation
    private String readCell(Cell cell, Datatype datatype, MessageList messageList, String nullRepresentation) {
        if (cell == null) {
            return nullRepresentation;
        }
        if (cell.getCellType() == CellType.NUMERIC) {
            if (DateUtil.isCellDateFormatted(cell)) {
                return getIpsValue(cell.getDateCellValue(), datatype, messageList);
            }
            return getIpsValue(roundNumericCellValue(cell.getNumericCellValue()), datatype, messageList);
        } else if (cell.getCellType() == CellType.BOOLEAN) {
            return getIpsValue(Boolean.valueOf(cell.getBooleanCellValue()), datatype, messageList);
        } else {
            String value = cell.getStringCellValue();
            if (nullRepresentation.equals(value)) {
                return nullRepresentation;
            }
            return getIpsValue(value, datatype, messageList);
        }
    }

    private BigDecimal roundNumericCellValue(double numericCellValue) {
        BigDecimal bigDecimal = new BigDecimal(numericCellValue, new MathContext(15, RoundingMode.HALF_UP));
        BigDecimal formattedBigDecimal = bigDecimal.stripTrailingZeros();
        if (formattedBigDecimal.scale() < 0) {
            formattedBigDecimal = formattedBigDecimal.setScale(0);
        }
        return formattedBigDecimal;
    }
}
