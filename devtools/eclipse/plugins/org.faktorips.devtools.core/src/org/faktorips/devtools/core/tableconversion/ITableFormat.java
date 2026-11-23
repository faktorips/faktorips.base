/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.core.tableconversion;

import java.util.List;
import java.util.stream.IntStream;

import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.IProgressMonitor;
import org.faktorips.datatype.Datatype;
import org.faktorips.devtools.abstraction.exception.IpsException;
import org.faktorips.devtools.model.enums.IEnumContent;
import org.faktorips.devtools.model.enums.IEnumType;
import org.faktorips.devtools.model.enums.IEnumValueContainer;
import org.faktorips.devtools.model.tablecontents.ITableContents;
import org.faktorips.devtools.model.tablecontents.ITableRows;
import org.faktorips.devtools.model.tablestructure.ITableStructure;
import org.faktorips.runtime.MessageList;

public interface ITableFormat {

    /**
     * Prefix that can be used by {@link #getImportTablePreview} / {@link #getImportEnumPreview} to
     * mark a cell value as unparsable (e.g. because of a syntax error in the source file). The
     * actual (partial) value follows the marker so the UI can still display it, highlighted as an
     * error.
     */
    String PREVIEW_ERROR_CELL_MARKER = "IPS-PREVIEW-ERROR:"; //$NON-NLS-1$

    /**
     * Returns the human readable name of this external table format.
     */
    String getName();

    /**
     * Set the (human readable) name of this external table format. This name might be used to
     * identify this in the UI.
     *
     * @param name The name to use.
     */
    void setName(String name);

    /**
     * Set the default extension to use if a proposal for the name of the file to export ist
     * generated. If the file is, for example, an excel-file, the default-extension is ".XLS" (note
     * the included dot as first char).
     *
     * @param extension The new default-extension.
     */
    void setDefaultExtension(String extension);

    /**
     * Returns the default extension used for the proposal of a filename as export-target.
     */
    String getDefaultExtension();

    /**
     * Returns the default extension prepended with an asterisk used for filtering files with the
     * given default extension.
     */
    String getDefaultExtensionWildcard();

    /**
     * Adds a converter to transform external values to internal values (and vice versa). This
     * method also sets the table format in the given converter via its
     * {@link IValueConverter#setTableFormat(ITableFormat)} method.
     *
     * @param converter The additional converter.
     */
    void addValueConverter(IValueConverter converter);

    /**
     * Returns a string representing the given external value which can be parsed by the given data
     * type.
     *
     * @param externalValue The external representation of the value.
     * @param datatype The data type for the given external value.
     * @param messageList A list for messages to add if anything happens that should be reported to
     *            the user. If this list does not contains an error-message before you call this
     *            method and do contain an error-message after the call, the conversion failed.
     */
    String getIpsValue(Object externalValue, Datatype datatype, MessageList messageList);

    /**
     * Returns the external representation for the given string respecting the given data type.
     *
     * @param ipsValue The string-representation of a value.
     * @param datatype The data type the given string is a value for.
     * @param messageList A list for messages to add if anything happens that should be reported to
     *            the user. If this list does not contains an error-message before you call this
     *            method and do contain an error-message after the call, the conversion failed.
     */
    Object getExternalValue(String ipsValue, Datatype datatype, MessageList messageList);

    /**
     * Returns <code>true</code> if the export operation was successful, <code>false</code>
     * otherwise.
     *
     * @param contents The contents of the table to export.
     * @param filename The name of the file to export to. The file can exist already and might or
     *            might not be overwritten, the choice is up to the runnable.
     * @param nullRepresentationString The string to use to replace <code>null</code>. This value
     *            can be used for systems with no own <code>null</code>-representation (MS-Excel,
     *            for example).
     * @param exportColumnHeaderRow <code>true</code> if the header names should be exported or
     *            <code>false</code> if only the content should be exported without the header names
     * @param list A list for messages describing any problems occurred during the export. If no
     *            messages of severity ERROR are contained in this list, the export is considered
     *            successful.
     */
    boolean executeTableExport(ITableContents contents,
            IPath filename,
            String nullRepresentationString,
            boolean exportColumnHeaderRow,
            MessageList list,
            IProgressMonitor monitor);

    /**
     * @param structure The structure for the imported table
     * @param filename The name of the file to import from.
     * @param targetGeneration The generation to insert the data into.
     * @param nullRepresentationString The string to use to replace <code>null</code>. This value
     *            can be used for systems with no own <code>null</code>-representation (MS-Excel,
     *            for example).
     * @param ignoreColumnHeaderRow <code>true</code> if the first row contains column header and
     *            should be ignored <code>false</code> if the to be imported content contains no
     *            column header row.
     * @param list A list for messages describing any problems occurred during the import. If no
     *            messages of severity ERROR are contained in this list, the import is considered
     *            successful.
     * @param importIntoExisting <code>true</code> if the import method chosen was replace or append
     *            (the file won't be saved in this case after the import).
     *
     * @throws IpsException If the file could not be imported. This can happen for instance if the
     *             file referenced by <code>filename</code> is an Excel file and one tries to import
     *             it using an <code>CSVTableFormat</code> instead of <code>ExcelTableformat</code>.
     *
     */
    void executeTableImport(ITableStructure structure,
            IPath filename,
            ITableRows targetGeneration,
            String nullRepresentationString,
            boolean ignoreColumnHeaderRow,
            MessageList list,
            boolean importIntoExisting) throws IpsException;

    /**
     * The file to import can either contain attributes of an enumeration (therefore defining a
     * structure) or enumeration values. In case of enumeration values the decision where to store
     * them is based on {@link IEnumType#isExtensible()}.
     *
     * @param valueContainer The destination of the import.
     * @param filename The name of the file to import from.
     * @param nullRepresentationString The string to use to replace <code>null</code>. This value
     *            can be used for systems with no own <code>null</code>-representation (MS-Excel,
     *            for example).
     * @param ignoreColumnHeaderRow <code>true</code> if the first row contains column header and
     *            should be ignored <code>false</code> if the to be imported content contains no
     *            column header row.
     * @param list A list for messages describing any problems occurred during the import. If no
     *            messages of severity ERROR are contained in this list, the import is considered
     *            successful.
     * @param importIntoExisting <code>true</code> if the import method chosen was replace or append
     *            (the file won't be saved in this case after the import).
     *
     * @throws IpsException If the file could not be imported. This can happen for instance if the
     *             file referenced by <code>filename</code> is an Excel file and one tries to import
     *             it using an <code>CSVTableFormat</code> instead of <code>ExcelTableformat</code>.
     *
     * @since 2.3
     *
     * @see IEnumValueContainer
     * @see IEnumType
     * @see IEnumContent
     */
    void executeEnumImport(IEnumValueContainer valueContainer,
            IPath filename,
            String nullRepresentationString,
            boolean ignoreColumnHeaderRow,
            MessageList list,
            boolean importIntoExisting) throws IpsException;

    /**
     * The file to export can either contain attributes of an enumeration (therefore defining a
     * structure) or enumeration values. In case of enumeration values the decision where to store
     * them is based on {@link IEnumType#isExtensible()}.
     *
     * @param valueContainer The destination of the export.
     * @param filename The name of the file to export from.
     * @param nullRepresentationString The string to use to replace <code>null</code>. This value
     *            can be used for systems with no own <code>null</code>-representation (MS-Excel,
     *            for example).
     * @param exportColumnHeaderRow <code>true</code> if the first row contains column header and
     *            should be ignored <code>false</code> if the to be exported content contains no
     *            column header row.
     * @param list A list for messages describing any problems occurred during the export. If no
     *            messages of severity ERROR are contained in this list, the export is considered
     *            successful.
     *
     * @since 2.3
     *
     * @see IEnumValueContainer
     * @see IEnumType
     * @see IEnumContent
     */
    boolean executeEnumExport(IEnumValueContainer valueContainer,
            IPath filename,
            String nullRepresentationString,
            boolean exportColumnHeaderRow,
            MessageList list);

    /**
     * Returns <code>true</code> if the given resource is a valid source for import,
     * <code>false</code> otherwise.
     *
     * @param source The identification of the resource to check (for example, a qualified
     *            filename).
     */
    boolean isValidImportSource(String source);

    /**
     * Retrieves a table format specific property using the given property name. Returns the
     * property value if defined, or <code>null</code> if the property could not be found.
     *
     * @param propertyName The name of the property to be retrieved.
     *
     * @throws NullPointerException if the given <code>propertyName</code> is <code>null</code>.
     */
    String getProperty(String propertyName);

    /**
     * Changes a property or defines a new property for this table format.
     *
     * @param propertyName The name of the property to be set/changed.
     * @param propertyValue The value to set for the given <code>propertyName</code>.
     */
    void setProperty(String propertyName, String propertyValue);

    /**
     * Computes a preview for the table to be imported.
     *
     * @param structure The table structure to use for the preview.
     * @param filename The filename of the file to be previewed.
     * @param maxNumberOfRows Limit the number of returned rows to maxNumberOfRows.
     * @param ignoreColumnHeaderRow <code>true</code> if the first row contains column header and
     *            should be ignored <code>false</code> if the to be imported content contains no
     *            column header row.
     * @param nullRepresentationString The string to use to replace <code>null</code>.
     *
     * @return A <code>List</code> containing a <code>String[]</code> for each row, or
     *             <code>Collections.EMPTY_LIST</code> if the preview could not be computed or the
     *             file contains no entries.
     */
    List<String[]> getImportTablePreview(ITableStructure structure,
            IPath filename,
            int maxNumberOfRows,
            boolean ignoreColumnHeaderRow,
            String nullRepresentationString);

    /**
     * Computes a preview for the enumeration to be imported and returns <code>List</code>
     * containing a <code>String[]</code> for each row, or <code>Collections.EMPTY_LIST</code> if
     * the preview could not be computed or the file contains no entries.
     *
     * @param structure The enumeration type to use (derive data types) for the preview.
     * @param filename The filename of the file to be previewed.
     * @param maxNumberOfRows Limit the number of returned rows to maxNumberOfRows.
     * @param ignoreColumnHeaderRow <code>true</code> if the first row contains column header and
     *            should be ignored <code>false</code> if the to be imported content contains no
     *            column header row.
     * @param nullRepresentationString The string to use to replace <code>null</code>.
     */
    List<String[]> getImportEnumPreview(IEnumType structure,
            IPath filename,
            int maxNumberOfRows,
            boolean ignoreColumnHeaderRow,
            String nullRepresentationString);

    /**
     * Computes a preview for the enumeration to be imported and returns <code>List</code>
     * containing a <code>String[]</code> for each row, or <code>Collections.EMPTY_LIST</code> if
     * the preview could not be computed or the file contains no entries.
     *
     * @param structure The enumeration type to use (derive data types) for the preview.
     * @param filename The filename of the file to be previewed.
     * @param maxNumberOfRows Limit the number of returned rows to maxNumberOfRows.
     * @param ignoreColumnHeaderRow <code>true</code> if the first row contains column header and
     *            should be ignored <code>false</code> if the to be imported content contains no
     *            column header row.
     * @param nullRepresentationString The string to use to replace <code>null</code>.
     * @param includeLiteralName <code>true</code> if the enumeration's literal name attribute is
     *            expected as a column in the file to be imported (only relevant when importing
     *            directly into an {@link IEnumType}, not into a separate
     *            {@code IEnumContent}), <code>false</code> otherwise.
     */
    default List<String[]> getImportEnumPreview(IEnumType structure,
            IPath filename,
            int maxNumberOfRows,
            boolean ignoreColumnHeaderRow,
            String nullRepresentationString,
            boolean includeLiteralName) {
        return getImportEnumPreview(structure, filename, maxNumberOfRows, ignoreColumnHeaderRow,
                nullRepresentationString);
    }

    /**
     * Computes a preview for the enumeration to be imported, like
     * {@link #getImportEnumPreview(IEnumType, IPath, int, boolean, String, boolean)}, and also
     * returns the columns of the preview. The columns are needed because a multilingual enum
     * attribute is represented by one column per language, so the number of columns in the file
     * depends on the file and the enum.
     * <p>
     * The default implementation assumes one column per enum attribute. Formats that support
     * multilingual attributes override this method.
     *
     * @param structure The enumeration type to use (derive data types) for the preview.
     * @param filename The filename of the file to be previewed.
     * @param maxNumberOfRows Limit the number of returned rows to maxNumberOfRows.
     * @param ignoreColumnHeaderRow <code>true</code> if the first row(s) contain column headers and
     *            should be ignored <code>false</code> if the to be imported content contains no
     *            column header row.
     * @param nullRepresentationString The string to use to replace <code>null</code>.
     * @param includeLiteralName <code>true</code> if the enumeration's literal name attribute is
     *            expected as a column in the file to be imported (only relevant when importing
     *            directly into an {@link IEnumType}, not into a separate {@code IEnumContent}),
     *            <code>false</code> otherwise.
     * @return the columns the file is expected to have and its rows. If the preview cannot be
     *             computed, the rows are empty but the columns are still returned.
     */
    default EnumImportPreview getImportEnumPreviewWithColumns(IEnumType structure,
            IPath filename,
            int maxNumberOfRows,
            boolean ignoreColumnHeaderRow,
            String nullRepresentationString,
            boolean includeLiteralName) {
        List<String[]> rows = getImportEnumPreview(structure, filename, maxNumberOfRows, ignoreColumnHeaderRow,
                nullRepresentationString, includeLiteralName);
        return new EnumImportPreview(oneColumnPerAttribute(structure, includeLiteralName), rows);
    }

    /**
     * Returns one {@link EnumPreviewColumn} per enum attribute of the given enum type, none of them
     * with a locale.
     */
    static List<EnumPreviewColumn> oneColumnPerAttribute(IEnumType structure, boolean includeLiteralName) {
        int attributeCount = structure.getEnumAttributesCountIncludeSupertypeCopies(includeLiteralName);
        return IntStream.range(0, attributeCount)
                .mapToObj(i -> new EnumPreviewColumn(i, null))
                .toList();
    }

}
