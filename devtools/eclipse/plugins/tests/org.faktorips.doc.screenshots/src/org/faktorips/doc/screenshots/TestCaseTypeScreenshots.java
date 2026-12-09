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

import static org.faktorips.doc.screenshots.common.Texts.CORE_UI;
import static org.faktorips.doc.screenshots.common.Texts.OBJECT_WIZARD_MESSAGES;

import org.eclipse.swt.widgets.Control;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Screenshot;
import org.faktorips.doc.screenshots.common.Texts;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Widgets;
import org.faktorips.doc.screenshots.common.Workbench;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial part 4, chapter "Testfalltyp für Beitragsberechnung Hausrat" / "Test case type"
 * (40_testen-mit-faktor-ips/04_testfalltyp.adoc, images root_parameter_anlegen to beziehungen): the
 * test case type of the premium computation with the contract as root parameter, its test
 * attributes and its coverages.
 */
@Order(Chapters.TEST_CASE_TYPE)
class TestCaseTypeScreenshots extends ChapterScreenshots {

    private static final String TESTTYPE_MESSAGES = "org.faktorips.devtools.core.ui.editors.testcasetype.Messages";
    private static final String PARAMETER_TYPE = "org.faktorips.devtools.model.testcasetype.TestParameterType";

    /**
     * "Wir erweitern die Package-Struktur ... um das IPS-Package test", and the test case type with
     * its name.
     */
    @Test
    @Order(1)
    void newTestCaseType() {
        explorers.packageExplorer().show();
        explorers.node(explorers.packageExplorer(), language.projectName(), "model").select();
        dialogs.finish(creation.ipsPackageWizard(language.testPackageName()));

        // image testfalltyp_anlegen: "New > Test Case Type" in the context menu of the package in
        // the Model Explorer
        SWTBotView modelExplorer = bot.viewById(Workbench.MODEL_EXPLORER);
        modelExplorer.show();
        SWTBotTreeItem testPackage = explorers.node(modelExplorer, language.projectName(), "model",
                language.testPackageName());
        shots.contextMenu(testPackage, 600, 470, Images.TEST_TYPE_MENU, language.choose("Neu", "New"),
                Texts.message(CORE_UI, "org.faktorips.devtools.core.ui.actions.Messages",
                        "NewTestCaseTypeAction_name"));
        explorers.packageExplorer().show();
        explorers.node(explorers.packageExplorer(), language.projectName(), "model", language.testPackageName())
                .select();
        SWTBotShell wizard = dialogs
                .openWizardFromToolbar("org.faktorips.devtools.actions.OpenNewTestCaseTypeWizardAction");
        fields.enter(fields.field(wizard, OBJECT_WIZARD_MESSAGES, "IpsObjectPage_labelName"),
                language.testCaseTypeName());
        dialogs.finish(wizard);
        bot.editorByTitle(language.testCaseTypeName()).show();
    }

    /**
     * "Zunächst werden wir also das Wurzelelement definieren. Dazu rufen wir mit Neu... den Wizard
     * auf" (3 images).
     */
    @Test
    @Order(2)
    void rootParameter() {
        SWTBotShell wizard = newRootParameter();
        wizard.bot()
                .radio(Texts.message(CORE_UI, TESTTYPE_MESSAGES,
                        "NewRootParamFirstWizardPage_RadioButton_TestPolicyCmptTypeParameter"))
                .click();
        // in front of the test case type, so that the reader sees where the wizard is called
        shots.inFront(wizard, testCaseTypeEditorFolder(), 10_000, Images.TEST_ROOT_PARAMETER);
        dialogs.next(wizard);

        fields.enter(Widgets.textInControl(wizard.widget, "PcTypeRefControl"), language.qualifiedPolicyCmptTypeName());
        wizard.bot()
                .comboBoxWithLabel(Texts.message(CORE_UI, TESTTYPE_MESSAGES,
                        "TestCaseTypeSection_EditFieldLabel_TestParameterType"))
                .setSelection(Texts.enumName("org.faktorips.devtools.model", PARAMETER_TYPE, "COMBINED"));
        waits.forUi();
        shots.of(wizard, Images.TEST_PARAMETER_DATATYPE);
        dialogs.next(wizard);

        wizard.bot().checkBox().select();
        shots.of(wizard, Images.TEST_PARAMETER_CARDINALITY);
        dialogs.finish(wizard);
    }

    /**
     * "legen auf der rechten Seite mit Neu... ein neues Testattribut an" and the choice of the
     * attributes.
     */
    @Test
    @Order(3)
    void testAttributes() {
        SWTBotEditor editor = bot.editorByTitle(language.testCaseTypeName());
        editor.show();
        // wide enough for the whole editor with its buttons behind the dialog
        editors.maximize(editor);
        selectInStructure(editor, language.policyCmptTypeName());
        Widgets.buttonInSection(workbenchShell,
                Texts.message(CORE_UI, TESTTYPE_MESSAGES, "TestCaseTypeEditor_SectionTitle_Details"),
                Texts.message(CORE_UI, TESTTYPE_MESSAGES, "TestCaseTypeSection_Button_AddAttribute")).click();
        SWTBotShell wizard = waits.forDialog();
        shots.inFront(wizard, editors.page(editor.bot().tree().widget), 10_000,
                Images.TEST_ATTRIBUTE_NEW);
        dialogs.next(wizard);
        SWTBotTable attributes = wizard.bot().table();
        attributes.select(attributeRow(attributes, language.netPremiumAttribute()),
                attributeRow(attributes, language.sumInsuredAttribute()),
                attributeRow(attributes, language.zipcodeAttribute()),
                attributeRow(attributes, language.paymentModeAttribute()));
        layout.resizeHeightTo(wizard, 445);
        shots.of(wizard, Images.TEST_ATTRIBUTE_SELECT);
        dialogs.finish(wizard);
        // wide enough for the structure and the attributes
        editors.maximize(editor);
        Screenshot.of(editors.page(editor.bot().tree().widget)).save(language, Images.TEST_TYPE_ATTRIBUTES);
        editors.restore(editor);
        editors.save(editor);
    }

    private org.eclipse.swt.widgets.Control testCaseTypeEditorFolder() {
        return editors.page(bot.editorByTitle(language.testCaseTypeName()).bot().tree().widget);
    }

    /** The row of the attribute; derived attributes are shown as "/ name : type". */
    private static int attributeRow(SWTBotTable table, String attribute) {
        for (int row = 0; row < table.rowCount(); row++) {
            if (table.cell(row, 0).replaceFirst("^/ ", "").startsWith(attribute + " ")) {
                return row;
            }
        }
        throw new IllegalStateException("No attribute " + attribute);
    }

    /**
     * "Wir nehmen die Vertragsteilklassen HausratGrunddeckung und HausratZusatzdeckung in den
     * Testfalltyp auf" (2 images).
     */
    @Test
    @Order(4)
    void childParameters() {
        SWTBotEditor editor = bot.editorByTitle(language.testCaseTypeName());
        editor.show();
        newChildParameter(editor, language.baseCoverageName(), language.baseCoverageName(), "1", "1",
                Images.TEST_CHILD_PARAMETER);
        // the association is named like its target role, the test parameter is named in the plural
        // like in the tutorial
        newChildParameter(editor, language.extraCoverageName(), language.extraCoveragePluralName(), "0", "*", null);
        selectInStructure(editor, language.policyCmptTypeName());
        // only the structure of the test case type with its buttons, not the details on the right
        Control structure = Widgets.sectionByTitle(editors.page(editor.bot().tree().widget),
                Texts.message(CORE_UI, "org.faktorips.devtools.core.ui.editors.testcasetype.Messages",
                        "TestCaseTypeEditor_SectionTitle_Structure"));
        Screenshot.of(structure).bottomAtLastItemOf(Widgets.firstTreeIn(structure), 120)
                .save(language, Images.TEST_TYPE_RELATIONS);
        editors.save(editor);
    }

    /**
     * "Mit Neu... die Beziehung anlegen: als Typ Eingabe, die Kardinalität, und Benötigt
     * Produktbaustein".
     */
    private void newChildParameter(SWTBotEditor editor,
            String association,
            String name,
            String min,
            String max,
            DocImage image) {
        selectInStructure(editor, language.policyCmptTypeName());
        Widgets.buttonInSection(workbenchShell,
                Texts.message(CORE_UI, TESTTYPE_MESSAGES, "TestCaseTypeEditor_SectionTitle_Structure"),
                Texts.message(CORE_UI, TESTTYPE_MESSAGES, "TestCaseTypeSection_Button_NewRootParameter")).click();
        SWTBotShell wizard = waits.forDialog();
        fields.enter(Widgets.textInControl(wizard.widget, "AssociationRefControl"), association);
        fields.enter(Widgets.textAfterLabel(wizard.widget, Texts.message(CORE_UI, TESTTYPE_MESSAGES,
                "TestCaseTypeSection_EditFieldLabel_Name"), 1), name);
        // the wizard creates the parameter asynchronously and checks the page again when a field
        // changes: change the type
        // away and back, so that the check happens after the parameter exists
        waits.forUi();
        String type = Texts.message(CORE_UI, TESTTYPE_MESSAGES, "TestCaseTypeSection_EditFieldLabel_TestParameterType");
        wizard.bot().comboBoxWithLabel(type)
                .setSelection(Texts.enumName("org.faktorips.devtools.model", PARAMETER_TYPE, "EXPECTED_RESULT"));
        waits.forUi();
        wizard.bot().comboBoxWithLabel(type)
                .setSelection(Texts.enumName("org.faktorips.devtools.model", PARAMETER_TYPE, "INPUT"));
        waits.forUi();
        if (image != null) {
            shots.of(wizard, image);
        }
        // the cardinality and the product component are on the second page
        dialogs.next(wizard);
        fields.enter(Widgets.textAfterLabel(wizard.widget, Texts.message(CORE_UI, TESTTYPE_MESSAGES,
                "TestCaseTypeSection_EditFieldLabel_MinInstances"), 1), min);
        fields.enter(Widgets.textAfterLabel(wizard.widget, Texts.message(CORE_UI, TESTTYPE_MESSAGES,
                "TestCaseTypeSection_EditFieldLabel_MaxInstances"), 1), max);
        wizard.bot().checkBox().select();
        waits.forUi();
        dialogs.finish(wizard);
    }

    private SWTBotShell newRootParameter() {
        // the button is enabled when the root of the structure is selected
        bot.editorByTitle(language.testCaseTypeName()).bot().tree().getAllItems()[0].select();
        waits.forUi();
        Widgets.buttonInSection(workbenchShell,
                Texts.message(CORE_UI, TESTTYPE_MESSAGES, "TestCaseTypeEditor_SectionTitle_Structure"),
                Texts.message(CORE_UI, TESTTYPE_MESSAGES, "TestCaseTypeSection_Button_NewRootParameter")).click();
        return waits.forDialog();
    }

    private void selectInStructure(SWTBotEditor editor, String parameter) {
        SWTBotTreeItem root = editor.bot().tree().getAllItems()[0].expand();
        // the nodes show more than the name of the parameter, e.g. the type
        String node = root.getNodes().stream().filter(text -> text.contains(parameter)).findFirst()
                .orElseThrow(() -> new IllegalStateException("No parameter " + parameter + " in " + root.getNodes()));
        root.getNode(node).select();
        waits.forUi();
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        TEST_TYPE_MENU(Part.TESTING, "testfalltyp_anlegen", "create_test_case_type"),
        TEST_ROOT_PARAMETER(Part.TESTING, "root_parameter_anlegen", "creating_root_parameter"),
        TEST_PARAMETER_DATATYPE(Part.TESTING, "datentyp_definieren", "define_datatype"),
        TEST_PARAMETER_CARDINALITY(Part.TESTING, "kardinalitaet_festlegen", "define_cardinality"),
        TEST_ATTRIBUTE_NEW(Part.TESTING, "testattribut_anlegen", "create_test_attribute"),
        TEST_ATTRIBUTE_SELECT(Part.TESTING, "testattribut_auswaehlen", "select_test_attribute"),
        TEST_TYPE_ATTRIBUTES(Part.TESTING, "testtypeditor_testattribute", "test_case_editor_with_attributes"),
        TEST_CHILD_PARAMETER(Part.TESTING, "kindparameter", "home_base_coverage"),
        TEST_TYPE_RELATIONS(Part.TESTING, "beziehungen", "test_case_editor_with_relationships");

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
