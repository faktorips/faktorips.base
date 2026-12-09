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

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Texts;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Waits;
import org.faktorips.doc.screenshots.common.Widgets;
import org.faktorips.doc.screenshots.common.Workbench;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial part 4, chapter "Sonderfall: Testen von abgeleiteten Attributen" / "Special case:
 * testing derived attributes" (40_testen-mit-faktor-ips/06_abgeleitete-attribute.adoc): a test case
 * type with a test attribute that is not based on an attribute of the contract, and a test case for
 * it.
 */
@Order(Chapters.TEST_DERIVED_ATTRIBUTE)
class DerivedAttributeScreenshots extends TestCaseChapter {

    private static final String TESTTYPE_MESSAGES = "org.faktorips.devtools.core.ui.editors.testcasetype.Messages";
    private static final String PARAMETER_TYPE = "org.faktorips.devtools.model.testcasetype.TestParameterType";

    /**
     * "Wir erstellen nun wie bereits beschrieben einen neuen Testfalltypen", with the contract as
     * combined parameter.
     */
    @Test
    @Order(1)
    void newTestCaseType() {
        explorers.openPerspective(Workbench.JAVA_PERSPECTIVE);
        explorers.packageExplorer().show();
        explorers.node(explorers.packageExplorer(), language.projectName(), "model", language.testPackageName())
                .select();
        SWTBotShell wizard = dialogs
                .openWizardFromToolbar("org.faktorips.devtools.actions.OpenNewTestCaseTypeWizardAction");
        fields.enter(fields.field(wizard, OBJECT_WIZARD_MESSAGES, "IpsObjectPage_labelName"),
                derivedTestCaseTypeName());
        dialogs.finish(wizard);
        SWTBotEditor editor = bot.editorByTitle(derivedTestCaseTypeName());
        editor.show();

        editor.bot().tree().getAllItems()[0].select();
        waits.forUi();
        Widgets.buttonInSection(workbenchShell,
                Texts.message(CORE_UI, TESTTYPE_MESSAGES, "TestCaseTypeEditor_SectionTitle_Structure"),
                Texts.message(CORE_UI, TESTTYPE_MESSAGES, "TestCaseTypeSection_Button_NewRootParameter")).click();
        SWTBotShell parameterWizard = waits.forDialog();
        wizard = parameterWizard;
        wizard.bot()
                .radio(Texts.message(CORE_UI, TESTTYPE_MESSAGES,
                        "NewRootParamFirstWizardPage_RadioButton_TestPolicyCmptTypeParameter"))
                .click();
        dialogs.next(wizard);
        fields.enter(Widgets.textInControl(wizard.widget, "PcTypeRefControl"), language.qualifiedPolicyCmptTypeName());
        wizard.bot()
                .comboBoxWithLabel(Texts.message(CORE_UI, TESTTYPE_MESSAGES,
                        "TestCaseTypeSection_EditFieldLabel_TestParameterType"))
                .setSelection(Texts.enumName("org.faktorips.devtools.model", PARAMETER_TYPE, "COMBINED"));
        waits.forUi();
        dialogs.next(wizard);
        waits.forUi();
        // the page resets the checkbox when it is shown
        Waits.retry("The checkbox 'requires product component' stays off", () -> {
            parameterWizard.bot().checkBox().select();
            waits.forUi();
            return parameterWizard.bot().checkBox().isChecked();
        });
        dialogs.finish(wizard);
    }

    /**
     * The zip code as input, and the "Neues Attribut, welches in diesem Testfalltyp ... hinzugefügt
     * wird" (3 images).
     */
    @Test
    @Order(2)
    void testAttributes() {
        SWTBotEditor editor = bot.editorByTitle(derivedTestCaseTypeName());
        editor.show();
        selectContract(editor);
        SWTBotShell wizard = newTestAttribute();
        dialogs.next(wizard);
        SWTBotTable attributes = wizard.bot().table();
        attributes.select(Widgets.rowStartingWith(attributes, 0, language.zipcodeAttribute() + " "));
        dialogs.finish(wizard);

        selectContract(editor);
        wizard = newTestAttribute();
        wizard.bot().radio(1).click();
        waits.forUi();
        shots.inFront(wizard, editors.page(editor.bot().tree().widget), 10_000,
                Images.TEST_DERIVED_KIND);
        dialogs.next(wizard);
        fields.enter(fields.field(wizard, TESTTYPE_MESSAGES, "TestAttributeDefinitionWizardPage_testLabelTestAttrName"),
                expectedDistrictTestAttribute());
        wizard.bot()
                .comboBoxWithLabel(Texts.message(CORE_UI, TESTTYPE_MESSAGES,
                        "TestCaseTypeSection_EditFieldLabel_TestParameterType"))
                .setSelection(Texts.enumName("org.faktorips.devtools.model", PARAMETER_TYPE, "EXPECTED_RESULT"));
        fields.datatype(wizard, "String");
        waits.forUi();
        shots.of(wizard, Images.TEST_DERIVED_ATTRIBUTE);
        dialogs.finish(wizard);
        editors.save(editor);
    }

    /**
     * "Mit getExtensionAttributeValue(...) auf die im Testfalltypen definierte, erwartete
     * Tarifzone."
     */
    @Test
    @Order(3)
    void implementAsserts() {
        String testClass = language.testPackageName() + '.' + derivedTestCaseTypeName();
        waits.forBuild();
        String constant = "TESTATTR_" + upperSnakeCase(language.policyCmptTypeName()) + '_'
                + upperSnakeCase(expectedDistrictTestAttribute());
        Sources.replaceUserCode(language, testClass, "public void executeBusinessLogic()",
                "// " + derivedTestNothingToDo());
        Sources.replaceUserCode(language, testClass, "public void executeAsserts(", Template.of("""
                String expectedValue = (String)getExtensionAttributeValue(
                        ${expected}, ${constant});

                String actualValue = ${input}.${getter}();
                assertEquals(expectedValue, actualValue, result, "${object}", ${constant});
                """).with("expected", language.testExpectedField()).with("input", language.testInputField())
                .with("constant", constant)
                .with("getter", "get" + Widgets.capitalize(language.ratingDistrictAttribute()))
                .with("object", language.testObjectName()));
        waits.forBuild();
        Sources.assertNoJavaErrors(language);
    }

    /**
     * "Zur Überprüfung legen wir einen Testfall an ... Dem HausratVertrag ordnen wir noch ein
     * Hausratprodukt zu".
     */
    @Test
    @Order(4)
    void newTestCase() {
        explorers.openPerspective(Workbench.PRODUCT_DEFINITION_PERSPECTIVE);
        explorers.node(bot.viewById(Workbench.PRODUCT_EXPLORER), language.productsProjectName(),
                language.productsSourceFolder(),
                language.testPackageName()).select();
        SWTBotShell wizard = dialogs
                .openWizardFromToolbar("org.faktorips.devtools.actions.OpenNewTestCaseWizardAction");
        fields.enter(Widgets.textInControl(wizard.widget, "TestCaseTypeRefControl"),
                language.testPackageName() + '.' + derivedTestCaseTypeName());
        fields.enter(fields.field(wizard, OBJECT_WIZARD_MESSAGES, "IpsObjectPage_labelName"), derivedTestCaseName());
        waits.untilEnabled(wizard, IDialogConstants.FINISH_LABEL);
        dialogs.finish(wizard);

        SWTBotEditor editor = openTestCase(derivedTestCaseName());
        SWTBotTree tree = editor.bot().tree();
        tree.setFocus();
        tree.getAllItems()[0].click();
        SWTBotShell dialog = add();
        dialogs.selectInList(dialog, language.productName(false));
        dialogs.ok(dialog);
        overwriteTestAttributes();
        maximize(editor);
        SWTBotTreeItem contract = findNode(tree.getAllItems(), language.productName(false));
        contract.select();
        waits.forUi();
        Control details = editors.page(tree.widget);
        fields.enter(Widgets.textAfterLabel(details, Widgets.capitalize(language.zipcodeAttribute()), 1),
                derivedTestZipCode());
        fields.enter(Widgets.textAfterLabel(details, Widgets.capitalize(expectedDistrictTestAttribute()), 1),
                derivedTestDistrict());
        editors.save(editor);
        restoreEditor(editor);
    }

    /**
     * "Nach der Ausführung des Tests bestätigt uns der grüne Balken die Korrektheit des Testfalls."
     */
    @Test
    @Order(5)
    void run() {
        SWTBotEditor editor = openTestCase(derivedTestCaseName());
        SWTBotTree tree = editor.bot().tree();
        // the tree is prepared before the run: the title is green only until the next click in the
        // editor
        expandAll(tree);
        editor.show();
        // maximizing ends the display of the result in the title, so the window is made wider
        // instead; the editor is the
        // active part during the run and afterwards
        org.eclipse.swt.graphics.Point size = widenWindowToScreen();
        runTest();
        editors.withTab(tree.widget).bottomAtLastItemOf(tree.widget, 200).save(language, Images.TEST_DERIVED_CASE);
        restoreWindow(size);
    }

    private SWTBotShell newTestAttribute() {
        Widgets.buttonInSection(workbenchShell,
                Texts.message(CORE_UI, TESTTYPE_MESSAGES, "TestCaseTypeEditor_SectionTitle_Details"),
                Texts.message(CORE_UI, TESTTYPE_MESSAGES, "TestCaseTypeSection_Button_AddAttribute")).click();
        return waits.forDialog();
    }

    private void selectContract(SWTBotEditor editor) {
        SWTBotTreeItem root = editor.bot().tree().getAllItems()[0].expand();
        String node = root.getNodes().stream().filter(text -> text.contains(language.policyCmptTypeName())).findFirst()
                .orElseThrow(() -> new IllegalStateException("No parameter in " + root.getNodes()));
        root.getNode(node).select();
        waits.forUi();
    }

    /**
     * HomeContract to HOME_CONTRACT, the way the generator writes the constants of test attributes.
     */
    private static String upperSnakeCase(String name) {
        return name.replaceAll("([a-z0-9])([A-Z])", "$1_$2").toUpperCase();
    }

    // ---------------------------------------------------------------- the names of this chapter

    /**
     * The test case type for the derived attribute that has no member variable (chapter "Derived
     * attributes").
     */
    private String derivedTestCaseTypeName() {
        return language.choose("ErmittlungTarifzoneTest", "RatingDistrictTest");
    }

    /** The test case of {@link #derivedTestCaseTypeName()}. */
    private String derivedTestCaseName() {
        return language.choose("ErmittleTarifzoneTest_1", "RatingDistrictTest_1");
    }

    /**
     * The expected result of {@link #derivedTestCaseTypeName()}, a test attribute without policy
     * component attribute.
     */
    private String expectedDistrictTestAttribute() {
        return language.choose("tarifzone", "expectedDistrict");
    }

    /**
     * The zip code of the test case of the derived attribute, and the rating district the table has
     * for it.
     */
    private String derivedTestZipCode() {
        return "63066";
    }

    /** The comment of executeBusinessLogic(): the getter computes the attribute. */
    private String derivedTestNothingToDo() {
        return language.choose("nichts zu tun (die zu testende Logik wird durch getter-Aufruf ausgeführt)",
                "nothing to do (the logic under test is executed by calling the getter)");
    }

    private String derivedTestDistrict() {
        return "VI";
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        TEST_DERIVED_KIND(Part.TESTING, "testfall_ohne_vertragsteilklasse", "ratingdistricttest_attribute"),
        TEST_DERIVED_ATTRIBUTE(Part.TESTING, "testattribut_tarifzone", "expected_district"),
        TEST_DERIVED_CASE(Part.TESTING, "testfall_tarifzone", "RatingDistrictTest_result");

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
