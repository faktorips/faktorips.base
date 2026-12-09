/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.doc.screenshots.common;

import static org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable.syncExec;
import static org.faktorips.doc.screenshots.common.Texts.ATTRIBUTE_MESSAGES;
import static org.faktorips.doc.screenshots.common.Texts.CORE_UI;
import static org.faktorips.doc.screenshots.common.Texts.PARTS_MESSAGES;
import static org.faktorips.doc.screenshots.common.Texts.PRODUCT_TYPE_MESSAGES;
import static org.faktorips.doc.screenshots.common.Texts.TYPE_MESSAGES;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotButton;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.eclipse.ui.IWorkbenchPage;

/**
 * The editors of Faktor-IPS and their sections ("Attributes", "Associations", ...): opening,
 * switching the page, adding the parts of a type and saving.
 */
public class Editors {

    private final Session session;
    private final Waits waits;
    private final Dialogs dialogs;
    private final Fields fields;
    private final DialogShots shots;
    private final Explorers explorers;

    public Editors(Session session, Waits waits, Dialogs dialogs, Fields fields, DialogShots shots,
            Explorers explorers) {
        this.session = session;
        this.waits = waits;
        this.dialogs = dialogs;
        this.fields = fields;
        this.shots = shots;
        this.explorers = explorers;
    }

    // ---------------------------------------------------------------- the window of an editor

    /** The folder of the editors that has the editor of the control. */
    private static Control folder(Control inEditor) {
        return Widgets.enclosingTabFolder(inEditor, 2);
    }

    /**
     * The page of the editor of the control, for the images of a whole editor: without the row of
     * tabs, which shows the other editors that are open and would confuse the reader.
     */
    public Control page(Control inEditor) {
        return Widgets.selectedPage((CTabFolder)folder(inEditor));
    }

    /**
     * The page of the editor of the control with the tab of the editor above it, without the tabs
     * of the others.
     */
    public Screenshot withTab(Control inEditor) {
        return Screenshot.of(page(inEditor)).withSelectedTabOf((CTabFolder)folder(inEditor));
    }

    /**
     * The editor fills the window, so that there is room for a dialog in front of it (and the
     * editor is not hidden).
     */
    public void maximize(SWTBotEditor editor) {
        setPartState(editor, IWorkbenchPage.STATE_MAXIMIZED);
    }

    /** The editor has its place beside the views again. */
    public void restore(SWTBotEditor editor) {
        setPartState(editor, IWorkbenchPage.STATE_RESTORED);
    }

    private void setPartState(SWTBotEditor editor, int state) {
        syncExec(() -> editor.getReference().getPage().setPartState(editor.getReference(), state));
        waits.forUi();
    }

    /** "Save the editor": and wait for the generator. */
    public void save(SWTBotEditor editor) {
        editor.save();
        waits.forBuild();
    }

    // ---------------------------------------------------------------- pages and sections of a type

    public String attributesSection() {
        return Texts.message(CORE_UI, TYPE_MESSAGES, "AttributesSection_title");
    }

    public String associationsSection() {
        return Texts.message(CORE_UI, TYPE_MESSAGES, "AssociationsSection_title");
    }

    public String methodsSection() {
        return Texts.message(CORE_UI, TYPE_MESSAGES, "MethodsSection_title");
    }

    /** The first page of the editor of a policy component type (attributes and associations). */
    public void openPropertiesPage(SWTBotEditor editor) {
        editor.bot().cTabItem(Texts.message(CORE_UI, ATTRIBUTE_MESSAGES, "StructurePage_title")).activate();
    }

    /** "Switch to the second page Behavior" of the editor of a policy component type. */
    public void openBehaviourPage(SWTBotEditor editor) {
        editor.bot().cTabItem(Texts.message(CORE_UI, ATTRIBUTE_MESSAGES, "BehaviourPage_title")).activate();
    }

    /** Opens the editor of the contract class of the tutorial project. */
    public SWTBotEditor openContractEditor() {
        TutorialLanguage language = session.language();
        explorers.node(session.bot().viewById(Workbench.MODEL_EXPLORER), language.projectName(), "model",
                language.ipsPackageName(), language.policyCmptTypeName() + ".ipspolicycmpttype").doubleClick();
        SWTBotEditor editor = session.bot().editorByTitle(language.policyCmptTypeName());
        editor.show();
        openPropertiesPage(editor);
        return editor;
    }

    // ---------------------------------------------------------------- parts of a type

    /** "Click New... in the section ...": returns the dialog that opens. */
    public SWTBotShell newPart(String sectionTitle) {
        return newPartDialog(sectionTitle).shell();
    }

    /** Like {@link #newPart}, with the button that opened the dialog. */
    public PartDialog newPartDialog(String sectionTitle) {
        return pressPartButton(Widgets.buttonInSection(session.workbenchShell(), sectionTitle,
                Texts.message(CORE_UI, PARTS_MESSAGES, "IpsPartsComposite_buttonNew")));
    }

    /**
     * "Select the ... and click Edit...": the row of the section whose text starts with the name.
     */
    public SWTBotShell editPart(String sectionTitle, String namePrefix) {
        return editPartDialog(sectionTitle, namePrefix).shell();
    }

    /** Like {@link #editPart}, with the button that opened the dialog. */
    public PartDialog editPartDialog(String sectionTitle, String namePrefix) {
        SWTBotTable table = Widgets.tableInSection(session.workbenchShell(), sectionTitle);
        table.select(Widgets.rowStartingWith(table, 0, namePrefix));
        return pressPartButton(Widgets.buttonInSection(session.workbenchShell(), sectionTitle,
                Texts.message(CORE_UI, PARTS_MESSAGES, "IpsPartsComposite_buttonEdit")));
    }

    private PartDialog pressPartButton(SWTBotButton button) {
        Button opener = button.widget;
        button.click();
        return new PartDialog(waits.forDialog(), opener);
    }

    /** "Make sure that the checkbox 'May change in adjustments' is not set." */
    public void deselectChangingOverTime(SWTBotShell dialog, String messagesClass, String key) {
        Widgets.checkBoxStartingWith(dialog.widget,
                Widgets.textBeforeParameter(Texts.message(CORE_UI, messagesClass, key))).deselect();
    }

    /**
     * "Click New... in the section Attributes of a product component type and enter name and data
     * type".
     */
    public void addProductAttribute(String name, String datatype, DocImage image) {
        SWTBotShell dialog = newPart(attributesSection());
        Widgets.visitAllTabs(dialog.widget);
        fields.nameAndDatatype(dialog, fields.field(dialog, PRODUCT_TYPE_MESSAGES, "AttributeEditDialog_nameLabel"),
                name, datatype);
        if (image != null) {
            dialogs.focusOk(dialog);
            shots.of(dialog, image);
        }
        dialogs.ok(dialog);
    }

    /**
     * "Click New... in the section Attributes and enter name and data type": adds an attribute to
     * the policy component type that is open in the front editor.
     *
     * @param attributeType the name of the constant of the attribute type (e.g.
     *            {@code DERIVED_ON_THE_FLY}), or {@code null} for a changeable attribute
     * @param rangeMinimum the minimum of the range of allowed values, or {@code null} for no range
     */
    public void addAttribute(String name, String datatype, String attributeType, String rangeMinimum) {
        SWTBotShell dialog = newPart(attributesSection());
        fields.nameAndDatatype(dialog, fields.field(dialog, ATTRIBUTE_MESSAGES, "AttributeEditDialog_labelName"), name,
                datatype);
        if (attributeType != null) {
            dialog.bot()
                    .comboBoxWithLabel(Texts.message(CORE_UI, ATTRIBUTE_MESSAGES, "AttributeEditDialog_labelAttrType"))
                    .setSelection(Texts.enumName("org.faktorips.devtools.model",
                            "org.faktorips.devtools.model.pctype.AttributeType", attributeType));
        }
        if (rangeMinimum != null) {
            // "Allowable values range from min=0 to unlimited. The value range is defined on the
            // second dialog page."
            openValueSetTab(dialog);
            chooseValueSetType(dialog, "RANGE");
            SWTBotText lowerBound = dialog.bot().textWithLabel(Texts.message(CORE_UI,
                    "org.faktorips.devtools.core.ui.controls.Messages", "RangeEditControl_labelMinimum"));
            lowerBound.setText(rangeMinimum);
            waits.forUi();
            assertTrue(lowerBound.getText().startsWith(rangeMinimum.substring(0, 1)),
                    "range minimum: " + lowerBound.getText());
        }
        // OK settles the data type field, which clears combos; GTK sometimes crashes the JVM when
        // it is still busy
        waits.forUi();
        dialogs.ok(dialog);
    }

    /** "Switch to the second tab page": the value set of the attribute. */
    public void openValueSetTab(SWTBotShell attributeDialog) {
        attributeDialog.bot().tabItem(Texts.message(CORE_UI, ATTRIBUTE_MESSAGES, "AttributeEditDialog_valuesetTitle"))
                .activate();
    }

    /**
     * "Change the type of the value set to ...": the name of the constant of the value set type,
     * e.g. ENUM or RANGE.
     */
    public void chooseValueSetType(SWTBotShell attributeDialog, String valueSetType) {
        attributeDialog.bot().comboBox(0).setSelection(Texts.enumName("org.faktorips.devtools.model",
                "org.faktorips.devtools.model.valueset.ValueSetType", valueSetType));
        waits.forUi();
    }

    // ---------------------------------------------------------------- product components

    /** "Open the product component with a double click in the Product Definition Explorer." */
    public SWTBotEditor openProductCmpt(String ipsPackage, String name) {
        String title = Creation.productCmptTitle(name);
        productCmptNode(ipsPackage, title).doubleClick();
        SWTBotEditor editor = session.bot().editorByTitle(title);
        editor.show();
        return editor;
    }

    /**
     * "Open the product component with a double click" for a product component that opens a dialog
     * ("differences were found, fix them?"). The dialog blocks the double click until it is closed,
     * so the click happens in a thread of its own.
     */
    public SWTBotShell openProductCmptWithDialog(String ipsPackage, String name) {
        SWTBotTreeItem item = productCmptNode(ipsPackage, Creation.productCmptTitle(name));
        return dialogs.opens("open " + name, item::doubleClick);
    }

    private SWTBotTreeItem productCmptNode(String ipsPackage, String title) {
        TutorialLanguage language = session.language();
        return explorers.node(explorers.productExplorer(), language.productsProjectName(),
                language.productsSourceFolder(), ipsPackage, title);
    }

    /**
     * The dialog that opened for a section of an editor, and the button "New..." or "Edit..." that
     * opened it, which the images frame.
     */
    public record PartDialog(SWTBotShell shell, Button opener) {
        // data only
    }
}
