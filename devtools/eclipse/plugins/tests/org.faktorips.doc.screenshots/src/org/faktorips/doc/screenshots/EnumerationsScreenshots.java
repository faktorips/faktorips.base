/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.doc.screenshots;

import static org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable.syncExec;
import static org.faktorips.doc.screenshots.common.Texts.CORE_UI;
import static org.faktorips.doc.screenshots.common.Texts.OBJECT_WIZARD_MESSAGES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Screenshot;
import org.faktorips.doc.screenshots.common.Texts;
import org.faktorips.doc.screenshots.common.TutorialLanguage.EnumValue;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Widgets;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial chapter "Aufzählungen" / "Enumerations" (05a_aufzaehlungen.adoc, images 129 to 134):
 * the payment mode becomes an enumeration type.
 */
@Order(Chapters.ENUMERATIONS)
class EnumerationsScreenshots extends ChapterScreenshots {

    private static final String ENUM_WIZARD_MESSAGES = "org.faktorips.devtools.core.ui.wizards.enumtype.Messages";
    private static final String ENUM_EDITOR_MESSAGES = "org.faktorips.devtools.core.ui.editors.enumtype.Messages";
    private static final String ENUM_VALUES_MESSAGES = "org.faktorips.devtools.core.ui.editors.enums.Messages";

    /** "Wir klicken in der oberen Leiste auf das Symbol ... Als Name geben wir Zahlweise an" */
    @Test
    @Order(1)
    void newEnumType() {
        explorers.node(explorers.packageExplorer(), language.projectName(), "model", language.ipsPackageName())
                .select();
        SWTBotShell wizard = dialogs
                .openWizardFromToolbar("org.faktorips.devtools.core.ui.wizards.enumtype.OpenNewEnumTypeWizardAction");
        waits.forUi();
        fields.enter(fields.field(wizard, OBJECT_WIZARD_MESSAGES, "IpsObjectPage_labelName"), language.enumName());
        // "Außerdem legen wir den Namen des ID-Attributs als zahlungenProJahr und des
        // Name-Attributs als bezeichnung fest."
        fields.enter(Widgets.textAfterCheckBox(wizard.widget, Texts.message(CORE_UI, ENUM_WIZARD_MESSAGES,
                "EnumTypePage_labelIdAttribute")), language.enumIdAttribute());
        fields.enter(Widgets.textAfterCheckBox(wizard.widget, Texts.message(CORE_UI, ENUM_WIZARD_MESSAGES,
                "EnumTypePage_labelNameAttribute")), enumNameAttribute());
        waits.untilEnabled(wizard, IDialogConstants.FINISH_LABEL);
        wizard.bot().button(IDialogConstants.FINISH_LABEL).setFocus();
        shots.of(wizard, Images.NEW_ENUM_TYPE);
        dialogs.finish(wizard);
        bot.editorByTitle(language.enumName()).show();
    }

    /**
     * "Doppelklick auf das Attribut öffnet den Dialog zum Ändern des Datentyps: zahlungenProJahr
     * erhält Integer".
     */
    @Test
    @Order(2)
    void enumAttributes() {
        SWTBotEditor editor = bot.editorByTitle(language.enumName());
        editor.show();
        String section = Texts.message(CORE_UI, ENUM_EDITOR_MESSAGES, "EnumAttributesSection_title");
        SWTBotShell dialog = editors.editPart(section, language.enumIdAttribute());
        Widgets.visitAllTabs(dialog.widget);
        fields.datatype(dialog, "Integer");
        dialogs.ok(dialog);
        waits.forUi();
        editor.save();

        Screenshot.of(Widgets.sectionByTitle(workbenchShell, section)).save(language, Images.ENUM_ATTRIBUTES);
    }

    /**
     * "Klicken Sie im Bereich Aufzählungswerte auf das Symbol InsertRowAfter in der Toolbar" for
     * four values.
     */
    @Test
    @Order(3)
    void enumValues() {
        SWTBotEditor editor = bot.editorByTitle(language.enumName());
        editor.show();
        String section = Texts.message(CORE_UI, ENUM_VALUES_MESSAGES, "EnumValuesSection_title");
        SWTBotTable values = Widgets.tableInSection(workbenchShell, section);
        List<String> columns = values.columns();
        int idColumn = columnIndex(columns, language.enumIdAttribute());
        int nameColumn = columnIndex(columns, enumNameAttribute());
        int literalColumn = columnIndex(columns, "LITERAL_NAME");
        assertTrue(idColumn >= 0 && nameColumn >= 0 && literalColumn >= 0, "Columns: " + columns);

        for (EnumValue value : language.enumValues()) {
            bot.toolbarButtonWithTooltip(Texts.message(CORE_UI, ENUM_VALUES_MESSAGES,
                    "EnumValuesSection_tooltipNewValue")).click();
            int last = values.rowCount() - 1;
            fields.cell(values, last, idColumn, value.id());
            fields.cell(values, last, nameColumn, value.name());
            fields.cell(values, last, literalColumn, value.literal());
        }
        editors.save(editor);

        editors.withTab(values.widget).save(language, Images.ENUM_VALUES);
    }

    /** The column headers start with a capital letter. */
    private static int columnIndex(List<String> columns, String attribute) {
        for (int i = 0; i < columns.size(); i++) {
            if (columns.get(i).equalsIgnoreCase(attribute)) {
                return i;
            }
        }
        return -1;
    }

    /** "wählen Sie als Datentyp die Aufzählung Zahlweise statt Integer". */
    @Test
    @Order(4)
    void enumAsDatatype() {
        SWTBotEditor editor = editors.openContractEditor();
        SWTBotShell dialog = editors.editPart(editors.attributesSection(), language.paymentModeAttribute());
        Widgets.visitAllTabs(dialog.widget);
        layout.fitToContent(dialog);
        // the reader picks the enumeration in the dialog of the Browse button, which is in the
        // image
        String browse = Texts.message(CORE_UI, "org.faktorips.devtools.core.ui.controls.Messages",
                "DatatypeRefControl_title");
        SWTBotShell selection = dialogs.opensFrom(dialog, "select the data type",
                () -> dialog.bot().button(browse).click());
        assertEquals(Texts.message(CORE_UI, "org.faktorips.devtools.core.ui.Messages", "DatatypeSelectionDialog_title"),
                selection.getText(), "The dialog of the Browse button");
        SWTBotTable choices = selection.bot().table();
        choices.select(language.enumName());
        // the selection dialog inside of the dialog of the attribute, as the window system places
        // it
        layout.resizeTo(selection, 420, 420);
        layout.centerOver(selection, dialog);
        // the entry is in sight, not only selected (after the resize, which scrolls the list)
        syncExec(() -> choices.widget.showSelection());
        waits.forUi();
        Screenshot.ofShell(dialog.widget).saveAsShown(language, Images.ENUM_AS_DATATYPE);
        dialogs.ok(selection);
        String datatype = Widgets.textInControl(dialog.widget, "DatatypeRefControl").getText();
        assertTrue(datatype.endsWith(language.enumName()), "The dialog has the data type '" + datatype + "'");
        dialogs.focusOk(dialog);
        dialogs.ok(dialog);
        editors.save(editor);
        Sources.rebuild(language);
        waits.forBuild();

        SWTBotTable attributes = Widgets.tableInSection(workbenchShell, editors.attributesSection());
        attributesOfContract(attributes.widget).save(language, Images.CONTRACT_ATTRIBUTES_WITH_ENUM);
    }

    /**
     * The setter that was changed by hand in chapter 03 still has the parameter type Integer and
     * does not compile anymore. As the generator has created the setter with the enumeration in the
     * meantime, the handwritten one is removed.
     */
    @Test
    @Order(5)
    void removeHandwrittenSetter() {
        String setter = "set" + Widgets.capitalize(language.paymentModeAttribute());
        Sources.removeMethod(language, language.policyCmptTypeName(), "public void " + setter + "(Integer newValue)");
        waits.forBuild();
        Sources.assertNoJavaErrors(language);
    }

    /**
     * "Öffnen Sie anschließend HausratVertrag. Dort wird die Zahlweise nun mit der Bezeichnung
     * angezeigt."
     */
    @Test
    @Order(6)
    void contractWithEnum() {
        editors.openContractEditor();
        // the contract editor shows the payment mode with the label of the enumeration
        attributesOfContract(Widgets.sectionByTitle(workbenchShell, editors.attributesSection()))
                .save(language, Images.CONTRACT_WITH_ENUM);
    }

    /**
     * The left part of the contract editor: the page from its heading to the end of the attributes,
     * without the associations on the right.
     */
    private static Screenshot attributesOfContract(Control inAttributesSection) {
        Control page = Widgets.selectedPage(Widgets.enclosingTabFolder(inAttributesSection, 1));
        Control section = Widgets.enclosingSection(inAttributesSection);
        return Screenshot.of(page).rightEdgeAt(section).bottomAtEdgeOf(section);
    }

    // ---------------------------------------------------------------- the names of this chapter

    /** The name attribute of the enumeration type. */
    private String enumNameAttribute() {
        return language.choose("bezeichnung", "name");
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        NEW_ENUM_TYPE(Part.MODELING, "129enum-anlegen", "en128-new-enumeration-type"),
        ENUM_ATTRIBUTES(Part.MODELING, "134enum-attribute-zahlweise", "en134enum-attributes-payment-mode"),
        ENUM_VALUES(Part.MODELING, "130enum-werte", "en129enum-values"),
        ENUM_AS_DATATYPE(Part.MODELING, "131zahlweise-datentyp", "en130-select-enumeration-datatype"),
        CONTRACT_ATTRIBUTES_WITH_ENUM(Part.MODELING, "133attribute-zahlweise", "en133attributes-payment-mode"),
        CONTRACT_WITH_ENUM(Part.MODELING, "132produkt-zahlweise", "en131product-payment-mode");

        private final Part part;
        private final String germanName;
        private final String englishName;

        Images(Part part, String germanName, String englishName) {
            this.part = part;
            this.germanName = germanName;
            this.englishName = englishName;
        }

        @Override
        public Part part() {
            return part;
        }

        @Override
        public String germanName() {
            return germanName;
        }

        @Override
        public String englishName() {
            return englishName;
        }
    }
}
