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

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.ICSVParser;
import com.opencsv.exceptions.CsvValidationException;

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
import org.faktorips.devtools.tableconversion.AbstractTableExportOperation;
import org.faktorips.devtools.tableconversion.EnumColumnLayout;
import org.faktorips.devtools.tableconversion.MultilingualEnumHelper;
import org.faktorips.runtime.MessageList;

/**
 * Table format for comma separated values (CSV).
 */
public class CSVTableFormat extends AbstractExternalTableFormat {

    // property constants following the JavaBeans standard
    public static final String PROPERTY_FIELD_DELIMITER = "fieldDelimiter"; //$NON-NLS-1$
    public static final String PROPERTY_DATE_FORMAT = "dateFormat"; //$NON-NLS-1$
    public static final String PROPERTY_DECIMAL_SEPARATOR_CHAR = "decimalFormat"; //$NON-NLS-1$
    public static final String PROPERTY_DECIMAL_GROUPING_CHAR = "decimalSeparatorChar"; //$NON-NLS-1$

    public CSVTableFormat() {
        // initialize table format specific properties
        putProperty(PROPERTY_FIELD_DELIMITER, ","); //$NON-NLS-1$
        putProperty(PROPERTY_DECIMAL_SEPARATOR_CHAR, "."); //$NON-NLS-1$
        putProperty(AbstractExternalTableFormat.PROPERTY_ENUM_EXPORT_AS_NAME_AND_ID, "false"); //$NON-NLS-1$

        Locale locale = IpsPlugin.getDefault().getUsedLanguagePackLocale();
        if (locale.equals(Locale.GERMAN)) {
            putProperty(PROPERTY_DATE_FORMAT, "dd.MM.yyyy"); //$NON-NLS-1$
        } else {
            putProperty(PROPERTY_DATE_FORMAT, "yyyy-MM-dd"); //$NON-NLS-1$
        }
    }

    @Override
    public boolean executeTableExport(ITableContents contents,
            IPath filename,
            String nullRepresentationString,
            boolean exportColumnHeaderRow,
            MessageList list,
            IProgressMonitor monitor) {
        try {
            CSVTableExportOperation tableExportOperation = new CSVTableExportOperation(contents, filename.toOSString(),
                    this, nullRepresentationString, exportColumnHeaderRow, list);
            tableExportOperation.run(new NullProgressMonitor());
            return true;
            // CSOFF: IllegalCatch
        } catch (Exception e) {
            IpsPlugin.log(e);
            return false;
        }
        // CSON: IllegalCatch
    }

    @Override
    public void executeTableImport(ITableStructure structure,
            IPath filename,
            ITableRows targetGeneration,
            String nullRepresentationString,
            boolean ignoreColumnHeaderRow,
            MessageList list,
            boolean importIntoExisting) {

        CSVTableImportOperation tableImportOperation = new CSVTableImportOperation(structure, filename.toOSString(),
                targetGeneration, this, nullRepresentationString, ignoreColumnHeaderRow, list, importIntoExisting);
        tableImportOperation.run(new NullProgressMonitor());
    }

    @Override
    public void executeEnumImport(IEnumValueContainer valueContainer,
            IPath filename,
            String nullRepresentationString,
            boolean ignoreColumnHeaderRow,
            MessageList list,
            boolean importIntoExisting) {

        CSVEnumImportOperation enumImportOperation = new CSVEnumImportOperation(valueContainer, filename.toOSString(),
                this, nullRepresentationString, ignoreColumnHeaderRow, list);
        enumImportOperation.run(new NullProgressMonitor());
    }

    @Override
    public boolean executeEnumExport(IEnumValueContainer valueContainer,
            IPath filename,
            String nullRepresentationString,
            boolean exportColumnHeaderRow,
            MessageList list) {

        try {
            AbstractTableExportOperation enumExportOperation = new CSVEnumExportOperation(valueContainer,
                    filename.toOSString(), this, nullRepresentationString, exportColumnHeaderRow, list);
            enumExportOperation.run(new NullProgressMonitor());
            return true;
            // CSOFF: IllegalCatch
        } catch (Exception e) {
            IpsPlugin.log(e);
            return false;
        }
        // CSON: IllegalCatch
    }

    @Override
    public boolean isValidImportSource(String source) {
        File file = new File(source);

        if (!file.canRead()) {
            return false;
        }

        CSVReader reader = null;
        try {
            reader = new CSVReader(new FileReader(file, StandardCharsets.UTF_8));
            return hasConstantNumberOfFieldsPerLine(reader);
        } catch (IOException | CsvValidationException e) {
            return false;
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException e) {
                    // this is a serious problem, so report it.
                    IpsPlugin.log(e);
                }
            }
        }
    }

    /**
     * Examines if the number of fields stays the same throughout the whole file. Empty lines are
     * omitted.
     */
    private boolean hasConstantNumberOfFieldsPerLine(CSVReader reader) throws IOException, CsvValidationException {
        String[] row = reader.readNext();
        int expectedNumberOfFields = row.length;
        while ((row = reader.readNext()) != null) {
            if (isEmptyRow(row)) {
                // Handle empty lines as being valid. They can be skipped without information loss
                // appearing somewhere in the in the file. In case a CSV file ends with a newline,
                // which is totally reasonable, the file would be unintentionally marked as invalid
                // when not handling it here.
                continue;
            }

            if (expectedNumberOfFields != row.length) {
                return false;
            }
        }
        return true;
    }

    private boolean isEmptyRow(String[] row) {
        return row.length == 1 && row[0].length() == 0;
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<String[]> getImportTablePreview(ITableStructure structure,
            IPath filename,
            int maxNumberOfRows,
            boolean ignoreColumnHeaderRow,
            String nullRepresentation) {
        try {
            return getPreviewInternal(getDatatypes(structure), filename, maxNumberOfRows, ignoreColumnHeaderRow,
                    nullRepresentation);
        } catch (IpsException e) {
            IpsPlugin.log(e);
            return Collections.EMPTY_LIST;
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
     * The languages of multilingual attributes are read from the header line in the same way as
     * {@link CSVEnumImportOperation} does, so the preview shows what the import will create.
     */
    @Override
    public EnumImportPreview getImportEnumPreviewWithColumns(IEnumType structure,
            IPath filename,
            int maxNumberOfRows,
            boolean ignoreColumnHeaderRow,
            String nullRepresentation,
            boolean includeLiteralName) {
        try {
            List<IEnumAttribute> attributes = structure.getEnumAttributesIncludeSupertypeCopies(includeLiteralName);
            String[] headerLine = ignoreColumnHeaderRow ? readHeaderLine(filename) : null;
            EnumColumnLayout layout = CSVEnumLayoutResolver.resolve(headerLine, attributes,
                    MultilingualEnumHelper.getSupportedLocales(structure.getIpsProject()), ignoreColumnHeaderRow);
            Datatype[] attributeDatatypes = getDatatypes(structure, includeLiteralName);
            Datatype[] columnDatatypes = layout.getColumns().stream()
                    .map(column -> attributeDatatypes[column.attributeIndex()])
                    .toArray(Datatype[]::new);
            List<String[]> rows = getPreviewInternal(columnDatatypes, filename, maxNumberOfRows,
                    ignoreColumnHeaderRow, nullRepresentation);
            return new EnumImportPreview(layout.getColumns(), rows);
        } catch (IpsException e) {
            IpsPlugin.log(e);
            return new EnumImportPreview(ITableFormat.oneColumnPerAttribute(structure, includeLiteralName),
                    Collections.emptyList());
        }
    }

    /**
     * Returns the cells of the first line of the file, or {@code null} if it cannot be read or
     * parsed. A file whose header cannot be read is treated like a file without language tags.
     */
    private String[] readHeaderLine(IPath filename) {
        try (BufferedReader reader = new BufferedReader(
                new FileReader(filename.toOSString(), StandardCharsets.UTF_8))) {
            String rawLine = reader.readLine();
            return rawLine == null ? null : createPreviewParser().parseLine(rawLine);
        } catch (IOException e) {
            IpsPlugin.log(e);
            return null;
        }
    }

    private ICSVParser createPreviewParser() {
        char fieldDelimiter = ',';
        if (getProperty(PROPERTY_FIELD_DELIMITER).length() == 1) {
            fieldDelimiter = getProperty(PROPERTY_FIELD_DELIMITER).charAt(0);
        }
        return new CSVParserBuilder().withSeparator(fieldDelimiter).build();
    }

    // CSOFF: CyclomaticComplexity
    @SuppressWarnings("unchecked")
    private List<String[]> getPreviewInternal(Datatype[] datatypes,
            IPath filename,
            int maxNumberOfRows,
            boolean ignoreColumnHeaderRow,
            String nullRepresentation) {

        if (datatypes == null || filename == null) {
            return Collections.EMPTY_LIST;
        }

        List<String[]> result = new ArrayList<>();
        MessageList ml = new MessageList();
        // Every physical line is parsed on its own (instead of using a single CSVReader for the
        // whole file) so that a malformed line (e.g. an unterminated quote) only affects that one
        // line instead of swallowing the rest of the file while searching for a closing quote.
        // Trade-off: an embedded newline is no longer recognized as one logical record.
        //  each of its physical lines is instead reported as a broken cell.
        ICSVParser parser = createPreviewParser();
        try (BufferedReader reader = new BufferedReader(
                new FileReader(filename.toOSString(), StandardCharsets.UTF_8))) {

            String rawLine = (ignoreColumnHeaderRow) ? reader.readLine() : null;
            // like the import, ignore empty lines: they are neither shown nor do they count towards
            // the maximum number of rows
            while (result.size() < maxNumberOfRows && (rawLine = reader.readLine()) != null) {
                String[] line;
                try {
                    line = parser.parseLine(rawLine);
                } catch (IOException e) {
                    IpsPlugin.log(e);
                    result.add(CSVErrorRowBuilder.buildErrorRow(rawLine, parser, datatypes.length));
                    continue;
                }
                if (isEmptyRow(line)) {
                    continue;
                }
                String[] convertedLine = new String[line.length];
                for (int i = 0; i < Math.min(line.length, datatypes.length); i++) {
                    if (nullRepresentation.equals(line[i])) {
                        convertedLine[i] = nullRepresentation;
                    } else {
                        convertedLine[i] = getIpsValue(line[i], datatypes[i], ml);
                    }
                }
                for (int i = datatypes.length; i < line.length; i++) {
                    convertedLine[i] = line[i];
                }

                result.add(convertedLine);
            }
        } catch (IOException e) {
            // serious problem, report
            IpsPlugin.log(e);
        }
        return result;
    }
    // CSON: CyclomaticComplexity

}
