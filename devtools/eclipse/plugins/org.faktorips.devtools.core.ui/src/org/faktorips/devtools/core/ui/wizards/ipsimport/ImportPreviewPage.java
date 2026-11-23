/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.core.ui.wizards.ipsimport;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Path;
import org.eclipse.jface.dialogs.IMessageProvider;
import org.eclipse.jface.window.DefaultToolTip;
import org.eclipse.jface.window.ToolTip;
import org.eclipse.jface.wizard.WizardPage;
import org.eclipse.osgi.util.NLS;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.RGB;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.faktorips.devtools.abstraction.exception.IpsException;
import org.faktorips.devtools.core.IpsPlugin;
import org.faktorips.devtools.core.tableconversion.EnumImportPreview;
import org.faktorips.devtools.core.tableconversion.EnumPreviewColumn;
import org.faktorips.devtools.core.tableconversion.ITableFormat;
import org.faktorips.devtools.core.ui.IpsUIPlugin;
import org.faktorips.devtools.core.ui.TableFormatConfigurationCompositeFactory;
import org.faktorips.devtools.core.ui.UIToolkit;
import org.faktorips.devtools.core.ui.controller.fields.FieldValueChangedEvent;
import org.faktorips.devtools.core.ui.controller.fields.ValueChangeListener;
import org.faktorips.devtools.model.IIpsModel;
import org.faktorips.devtools.model.enums.IEnumAttribute;
import org.faktorips.devtools.model.enums.IEnumType;
import org.faktorips.devtools.model.ipsobject.IIpsObject;
import org.faktorips.devtools.model.ipsproject.IIpsProject;
import org.faktorips.devtools.model.tablecontents.ITableContents;
import org.faktorips.devtools.model.tablestructure.ITableStructure;
import org.faktorips.runtime.Message;
import org.faktorips.runtime.MessageList;
import org.faktorips.runtime.internal.IpsStringUtils;
import org.faktorips.util.ArgumentCheck;

/**
 * Wizard Page to show a preview of a file to be imported into an IPS object (e.g. an
 * {@link ITableContents} or an {@link IEnumType}). The page consists of a configuration area which
 * is specific to a certain {@link ITableFormat} and a preview area.
 *
 * @author Roman Grutza
 */
public class ImportPreviewPage extends WizardPage implements ValueChangeListener {

    // max number of rows to consider for preview
    public static final int MAX_NUMBER_PREVIEW_ROWS = 8;

    static final RGB ERROR_CELL_RGB = new RGB(255, 205, 205);
    // true if the input is validated and errors are displayed in the message area.
    private boolean validateInput = true;

    // display preview for this filename using the table format and structure
    private String filename;
    private ITableFormat tableFormat;
    private IIpsObject structure;
    // whether the enum literal name attribute is expected as a column; only relevant when
    // structure is an IEnumType, as it is never a column when importing into an IEnumContent
    private boolean includeLiteralName;

    private UIToolkit toolkit = new UIToolkit(null);

    // page control as defined by the wizard page class
    private Composite pageControl;
    private Group configurationGroup;
    private Group previewGroup;
    private Label rowCountLabel;
    private Table previewTable;

    private Color errorCellColor;

    // validation tooltip text per column index, keyed by the TableItem it belongs to
    private final Map<TableItem, Map<Integer, String>> cellToolTipsByItem = new HashMap<>();

    // creates configuration controls specific to a table format
    private TableFormatConfigurationCompositeFactory configCompositeFactory;

    private boolean ignoreColumnHeaderRow;

    /**
     * Displays a preview of the external file which optionally can be adjusted with custom
     * controls.
     *
     * @param filename The name of the file to show the preview for.
     * @param tableFormat An {@link ITableFormat} instance. If custom controls are available, they
     *            are created using this table format by looking up the {@code guiClass} extension
     *            element of the {@code org.faktorips.devtools.core.externalTableFormat} extension
     *            point.
     * @param structure The structure against which to validate the file. Is an {@link IEnumType}
     *            instance when previewing an enum, or an {@link ITableStructure} instance for table
     *            previews.
     * @param ignoreColumnHeaderRow {@code true} if the first row contains column header and should
     *            be ignored {@code false} if the to be imported content contains no column header
     *            row.
     * @param includeLiteralName {@code true} if the enum literal name attribute is expected as a
     *            column in the file (only relevant when {@code structure} is an {@link IEnumType}
     *            and the import target is that same {@link IEnumType}, not an {@code IEnumContent}
     *            referencing it).
     */
    public ImportPreviewPage(String filename, ITableFormat tableFormat, IIpsObject structure,
            boolean ignoreColumnHeaderRow, boolean includeLiteralName) {

        super(Messages.ImportPreviewPage_pageName);

        ArgumentCheck.notNull(filename);
        ArgumentCheck.notNull(tableFormat);
        ArgumentCheck.notNull(structure);

        this.filename = filename;
        this.tableFormat = tableFormat;
        this.structure = structure;
        this.ignoreColumnHeaderRow = ignoreColumnHeaderRow;
        this.includeLiteralName = includeLiteralName;

        setPageComplete(false);
    }

    @Override
    public void createControl(Composite parent) {
        validateInput = false;
        setTitle(Messages.ImportPreviewPage_pageTitle);

        pageControl = toolkit.createGridComposite(parent, 1, false, false);

        configurationGroup = toolkit.createGroup(pageControl, Messages.ImportPreviewPage_configurationGroupTitle);
        createTableFormatPropertiesControl(configurationGroup, toolkit);
        if (configurationGroup.getLayout() instanceof GridLayout) {
            final GridData layoutData = (GridData)configurationGroup.getLayoutData();
            layoutData.grabExcessVerticalSpace = false;
        }

        previewGroup = toolkit.createGroup(pageControl, Messages.ImportPreviewPage_livePreviewGroupTitle);
        createTable(previewGroup, toolkit);
        rowCountLabel = toolkit.createLabel(previewGroup, IpsStringUtils.EMPTY, SWT.NONE,
                new GridData(SWT.FILL, SWT.CENTER, true, false));
        if (previewGroup.getLayout() instanceof GridLayout) {
            final GridData layoutData = (GridData)previewGroup.getLayoutData();
            layoutData.grabExcessVerticalSpace = true;
        }

        setControl(pageControl);
        validateInput = true;
    }

    private void createTable(Composite parent, UIToolkit toolkit) {
        previewTable = toolkit.createTable(parent, SWT.BORDER);
        GridData data = new GridData(SWT.FILL, SWT.FILL, true, true);
        previewTable.setLayoutData(data);
        previewTable.setHeaderVisible(true);
        previewTable.setLinesVisible(true);
        errorCellColor = new Color(previewTable.getDisplay(), ERROR_CELL_RGB);

        new DefaultToolTip(previewTable, ToolTip.NO_RECREATE, false) {
            @Override
            protected String getText(Event event) {
                return getCellToolTipText(event);
            }
        };
    }

    /**
     * Returns the validation message of the cell under the mouse pointer, if any (see
     * {@link #cellToolTipsByItem}, populated in {@link #fillPreview()}), or {@code null} if there
     * is none.
     */
    private String getCellToolTipText(Event event) {
        TableItem item = previewTable.getItem(new Point(event.x, event.y));
        if (item == null) {
            return null;
        }
        Map<Integer, String> cellMessages = cellToolTipsByItem.get(item);
        if (cellMessages == null) {
            return null;
        }
        for (int col = 0; col < previewTable.getColumnCount(); col++) {
            if (item.getBounds(col).contains(event.x, event.y)) {
                return cellMessages.get(col);
            }
        }
        return null;
    }

    private void createTableFormatPropertiesControl(Composite parent, UIToolkit toolkit) {
        try {
            configCompositeFactory = IpsUIPlugin.getDefault().getTableFormatPropertiesControlFactory(tableFormat);

            if (configCompositeFactory != null) {
                configCompositeFactory.createPropertyComposite(parent, toolkit);
                configCompositeFactory.addValueChangedListener(this);
            }
        } catch (IpsException e) {
            IpsPlugin.logAndShowErrorDialog(e);
        }
    }

    @Override
    public void dispose() {
        super.dispose();
        if (configCompositeFactory != null) {
            configCompositeFactory.removeValueChangedListener(this);
        }
        if (errorCellColor != null) {
            errorCellColor.dispose();
        }
        cellToolTipsByItem.clear();
    }

    // CSOFF: CyclomaticComplexity
    private void fillPreview() {
        previewTable.removeAll();
        cellToolTipsByItem.clear();
        showRowCount(0, false);

        if (filename == null || tableFormat == null) {
            return;
        }

        String nullRepresentation = ((IpsObjectImportWizard)getWizard()).getNullRepresentation();
        List<String[]> preview = Collections.emptyList();
        // the columns of an enum are only known after the file has been read, because a
        // multilingual attribute has one column per language in the file
        List<EnumPreviewColumn> enumColumns = Collections.emptyList();
        if (structure instanceof ITableStructure tableStructure) {
            preview = tableFormat.getImportTablePreview(tableStructure, new Path(filename),
                    MAX_NUMBER_PREVIEW_ROWS + 1, ignoreColumnHeaderRow, nullRepresentation);
        } else if (structure instanceof IEnumType enumType) {
            EnumImportPreview enumPreview = tableFormat.getImportEnumPreviewWithColumns(enumType, new Path(filename),
                    MAX_NUMBER_PREVIEW_ROWS + 1, ignoreColumnHeaderRow, nullRepresentation, includeLiteralName);
            preview = enumPreview.rows();
            enumColumns = enumPreview.columns();
        }

        // one row more than shown is requested to find out whether the file has more rows
        boolean moreRows = preview.size() > MAX_NUMBER_PREVIEW_ROWS;
        if (moreRows) {
            preview = preview.subList(0, MAX_NUMBER_PREVIEW_ROWS);
        }

        handleNumberOfTableColumnsChanged(enumColumns);
        TableColumn[] columns = previewTable.getColumns();
        int columnCount = columns.length;

        // set column header text
        for (int i = 0; i < columnCount; i++) {
            if (structure instanceof ITableStructure tableStructure) {
                String columnName = IIpsModel.get().getMultiLanguageSupport()
                        .getLocalizedLabel(tableStructure.getColumn(i));
                columns[i].setText(columnName);
            } else if (structure instanceof IEnumType type) {
                columns[i].setText(getEnumColumnHeader(type, enumColumns.get(i)));
            }
        }

        Set<Integer> uniqueIdentifierColumns = (structure instanceof IEnumType enumType)
                ? findUniqueIdentifierColumns(enumType, enumColumns)
                : Set.of();

        // only a row with more columns than expected is unrecoverably broken (the file structure
        // itself is ambiguous); rows with broken/missing cells still import with those cells as
        // shown and can be corrected afterwards in the editor, so they are a warning, not a
        // blocking error
        boolean hasTooManyColumns = false;
        boolean hasInvalidValues = false;
        for (String[] row : preview) {
            TableItem item = new TableItem(previewTable, SWT.LEAD);
            Map<Integer, String> cellToolTips = new HashMap<>();
            for (int col = 0; col < Math.min(columnCount, row.length); col++) {
                if (row[col] != null && row[col].startsWith(ITableFormat.PREVIEW_ERROR_CELL_MARKER)) {
                    item.setText(col, row[col].substring(ITableFormat.PREVIEW_ERROR_CELL_MARKER.length()));
                    item.setBackground(col, errorCellColor);
                    cellToolTips.put(col, Messages.ImportPreviewPage_brokenCellTooltip);
                    hasInvalidValues = true;
                } else {
                    // a value converter may return null (e.g. for an empty date cell), but
                    // TableItem#setText does not accept null
                    item.setText(col, row[col] == null ? IpsStringUtils.EMPTY : row[col]);
                    if (uniqueIdentifierColumns.contains(col)
                            && (row[col] == null || row[col].isEmpty() || row[col].equals(nullRepresentation))) {
                        item.setBackground(col, errorCellColor);
                        cellToolTips.put(col, Messages.ImportPreviewPage_emptyUniqueIdentifierTooltip);
                        hasInvalidValues = true;
                    }
                }
            }

            if (row.length > columnCount) {
                for (int col = 0; col < columnCount; col++) {
                    item.setBackground(col, errorCellColor);
                }
                hasTooManyColumns = true;
            } else if (row.length < columnCount) {
                for (int col = row.length; col < columnCount; col++) {
                    item.setBackground(col, errorCellColor);
                    cellToolTips.put(col, Messages.ImportPreviewPage_brokenCellTooltip);
                }
                hasInvalidValues = true;
            }
            cellToolTipsByItem.put(item, cellToolTips);
        }

        showRowCount(previewTable.getItemCount(), moreRows);

        if (previewTable.getItemCount() <= 0 && previewTable.getColumnCount() > 0) {
            String warningMsg = NLS.bind(Messages.ImportPreviewPage_warnFileInvalid, filename);
            setMessage(warningMsg, IStatus.WARNING);
        } else if (hasTooManyColumns) {
            setErrorMessage(NLS.bind(Messages.ImportPreviewPage_validationWarningInvalidFile, filename));
            setPageComplete(false);
        } else if (hasInvalidValues) {
            setMessage(Messages.ImportPreviewPage_invalidValuesFound, IMessageProvider.WARNING);
        }

        refreshColumnWidths();
        pageControl.layout();
    }
    // CSON: CyclomaticComplexity

    /**
     * Tells how many rows are shown. The preview shows only the first rows of the file; if the
     * file has more rows, this is stated. Shows nothing if there are no rows.
     */
    private void showRowCount(int shownRows, boolean moreRows) {
        if (rowCountLabel == null) {
            return;
        }
        if (shownRows <= 0) {
            rowCountLabel.setText(IpsStringUtils.EMPTY);
        } else if (moreRows) {
            rowCountLabel.setText(NLS.bind(Messages.ImportPreviewPage_firstRowsShown,
                    Integer.valueOf(MAX_NUMBER_PREVIEW_ROWS)));
        } else if (shownRows == 1) {
            rowCountLabel.setText(Messages.ImportPreviewPage_oneRowShown);
        } else {
            rowCountLabel.setText(NLS.bind(Messages.ImportPreviewPage_rowsShown, Integer.valueOf(shownRows)));
        }
    }

    /**
     * Returns the header of a column of an enum preview: the label of the attribute, followed by
     * the language for the columns of a multilingual attribute.
     */
    private String getEnumColumnHeader(IEnumType enumType, EnumPreviewColumn column) {
        IEnumAttribute attribute = enumType.getEnumAttributesIncludeSupertypeCopies(includeLiteralName)
                .get(column.attributeIndex());
        String label = IIpsModel.get().getMultiLanguageSupport().getLocalizedLabel(attribute);
        Locale locale = column.locale();
        return locale == null ? label : label + " [" + locale.toLanguageTag() + "]"; //$NON-NLS-1$ //$NON-NLS-2$
    }

    /**
     * Returns the indices of the preview columns that belong to an enum attribute that is used as a
     * unique identifier (see {@link IEnumAttribute#findIsUnique(IIpsProject)}), taking inherited
     * attributes into account. An empty value in one of these columns must be flagged, as it would
     * otherwise silently break the enum's identity.
     */
    private Set<Integer> findUniqueIdentifierColumns(IEnumType enumType, List<EnumPreviewColumn> enumColumns) {
        IIpsProject ipsProject = enumType.getIpsProject();
        List<IEnumAttribute> attributes = enumType.getEnumAttributesIncludeSupertypeCopies(includeLiteralName);
        Set<Integer> uniqueIdentifierColumns = new HashSet<>();
        for (int col = 0; col < enumColumns.size(); col++) {
            if (attributes.get(enumColumns.get(col).attributeIndex()).findIsUnique(ipsProject)) {
                uniqueIdentifierColumns.add(col);
            }
        }
        return uniqueIdentifierColumns;
    }

    private void handleNumberOfTableColumnsChanged(List<EnumPreviewColumn> enumColumns) {
        int previewTableColumnCount = previewTable.getColumnCount();

        int requestedColumns = 1;

        if (structure instanceof ITableStructure tableStructure) {
            requestedColumns = tableStructure.getNumOfColumns();
        } else if (structure instanceof IEnumType) {
            requestedColumns = enumColumns.size();
        }
        if (requestedColumns < previewTableColumnCount) {
            // delete unnecessary columns in preview table
            for (int i = requestedColumns; i < previewTableColumnCount; i++) {
                previewTable.getColumn(i).dispose();
            }
        }
        if (requestedColumns > previewTableColumnCount) {
            // need to create new columns
            for (int i = previewTableColumnCount; i < requestedColumns; i++) {
                new TableColumn(previewTable, SWT.LEFT);
            }
        }
    }

    @Override
    public void valueChanged(FieldValueChangedEvent e) {
        if (validateInput) {
            // don't validate during control creating!
            validatePage();
        }
        updatePageComplete();
        fillPreview();
    }

    protected void updatePageComplete() {
        if (getErrorMessage() != null) {
            setPageComplete(false);
            if (previewTable != null) {
                previewTable.removeAll();
                showRowCount(0, false);
            }
            return;
        }
        setPageComplete(true);
    }

    private void refreshColumnWidths() {
        int tableWidth = previewTable.getSize().x;
        int columnCount = previewTable.getColumnCount();
        int widthPerColumn = (tableWidth - 2) / ((columnCount == 0) ? 1 : columnCount);

        for (int i = 0; i < columnCount; i++) {
            previewTable.getColumn(i).setWidth(widthPerColumn);
        }
        pageControl.layout(true);
    }

    @Override
    public void setVisible(boolean visible) {
        super.setVisible(visible);
        if (visible) {
            fillPreview();
        }
    }

    public void validatePage() {
        setMessage("", IMessageProvider.NONE); //$NON-NLS-1$
        setErrorMessage(null);
        if (!tableFormat.isValidImportSource(filename)) {
            String msg = NLS.bind(Messages.ImportPreviewPage_validationWarningInvalidFile, filename);
            setErrorMessage(msg);
        }

        if (configCompositeFactory != null) {
            MessageList ml = configCompositeFactory.validate();
            if (ml.containsErrorMsg()) {
                setErrorMessage(ml.getFirstMessage(Message.ERROR).getText());
            }
        }

        updatePageComplete();
    }

    /**
     * Reinitializes the contents of this page.
     *
     * @param filename The name of the file to show the preview for.
     * @param tableFormat An {@link ITableFormat} instance. If custom controls are available, they
     *            are created using this table format by looking up the {@code guiClass} extension
     *            element of the {@code org.faktorips.devtools.core.externalTableFormat} extension
     *            point.
     * @param structure The structure against which to validate the file. Is an {@link IEnumType}
     *            instance when previewing an enum, or an {@link ITableStructure} instance for table
     *            previews.
     * @param ignoreColumnHeaderRow {@code true} if the first row contains column header and should
     *            be ignored {@code false} if the to be imported content contains no column header
     *            row.
     * @param includeLiteralName {@code true} if the enum literal name attribute is expected as a
     *            column in the file (only relevant when {@code structure} is an {@link IEnumType}
     *            and the import target is that same {@link IEnumType}, not an {@code IEnumContent}
     *            referencing it).
     */
    public void reinit(String filename,
            ITableFormat tableFormat,
            IIpsObject structure,
            boolean ignoreColumnHeaderRow,
            boolean includeLiteralName) {
        ArgumentCheck.notNull(filename);
        ArgumentCheck.notNull(tableFormat);
        ArgumentCheck.notNull(structure);

        this.filename = filename;
        this.tableFormat = tableFormat;
        this.structure = structure;
        this.ignoreColumnHeaderRow = ignoreColumnHeaderRow;
        this.includeLiteralName = includeLiteralName;
    }
}
