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

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.faktorips.doc.screenshots.common.ContextMenus;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Screenshot;
import org.faktorips.doc.screenshots.common.Texts;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Widgets;
import org.faktorips.doc.screenshots.common.Workbench;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial part 4, chapter "Testfall anlegen" / "Creating a test case"
 * (40_testen-mit-faktor-ips/05_testfall.adoc): the test case in the products project, its editor
 * and the run in the test runner. The images of the context menus stay manual.
 */
@Order(Chapters.TEST_CASE)
class TestCaseScreenshots extends TestCaseChapter {

    /**
     * "legen wir unterhalb von produktdaten ein neues IPS Package test an", and the test case from
     * the test case type.
     */
    @Test
    @Order(1)
    void newTestCase() {
        explorers.openPerspective(Workbench.PRODUCT_DEFINITION_PERSPECTIVE);
        explorers
                .node(bot.viewById(Workbench.PRODUCT_EXPLORER), language.productsProjectName(),
                        language.productsSourceFolder())
                .select();
        dialogs.finish(creation.ipsPackageWizard(language.testPackageName()));

        explorers.node(bot.viewById(Workbench.PRODUCT_EXPLORER), language.productsProjectName(),
                language.productsSourceFolder(),
                language.testPackageName()).select();
        SWTBotShell wizard = dialogs
                .openWizardFromToolbar("org.faktorips.devtools.actions.OpenNewTestCaseWizardAction");
        fields.enter(Widgets.textInControl(wizard.widget, "TestCaseTypeRefControl"),
                language.testPackageName() + '.' + language.testCaseTypeName());
        fields.enter(fields.field(wizard, OBJECT_WIZARD_MESSAGES, "IpsObjectPage_labelName"), language.testCaseName());
        waits.untilEnabled(wizard, IDialogConstants.FINISH_LABEL);
        shots.of(wizard, Images.TEST_CASE_NEW);
        dialogs.finish(wizard);
    }

    /**
     * "Nun öffnet sich der Testfalleditor ... Auf der linken Seite müssen wir die Vertragsteile
     * jetzt noch durch Zuordnung von Produktbausteinen ausprägen" (2 images). Adding the root asks
     * for its product component and then whether the test attributes get the defaults of the
     * product.
     */
    @Test
    @Order(2)
    void assignRootProduct() {
        SWTBotEditor editor = openTestCase();
        SWTBotTree tree = editor.bot().tree();
        tree.setFocus();
        tree.getAllItems()[0].click();
        // "Hinzufügen" asks for the product component. Without an answer the object is in the test
        // case but has no
        // product component, which the editor reports as an error: the image shows that, with the
        // tooltip of the node.
        SWTBotShell first = add();
        dialogs.cancel(first);
        waits.forUi();
        expandAll(tree);
        SWTBotTreeItem root = tree.getAllItems()[0];
        boolean objectExists = root.getItems().length > 0;
        System.err.println("=== after cancelling the first object: it exists: " + objectExists);
        SWTBotTreeItem node = objectExists ? root.getItems()[0] : root;
        node.select();
        waits.forUi();
        Point at = syncExec(() -> {
            Rectangle bounds = node.widget.getBounds();
            return node.widget.getParent().toDisplay(bounds.x + bounds.width / 2, bounds.y + bounds.height / 2);
        });
        ContextMenus.hover(workbenchShell.getDisplay(), at, 2_000);
        Screenshot.of(editors.page(tree.widget))
                .bottomAtLastItemOf(tree.widget, 60).saveAsShown(language, Images.TEST_CASE_EDITOR);
        ContextMenus.hover(workbenchShell.getDisplay(), new Point(at.x + 400, at.y + 300), 200);
        if (objectExists) {
            // the object without a product component is removed again: adding it with its product
            // component creates
            // the mandatory coverage with it
            node.select();
            Widgets.clickToolItemWithTooltip(Texts.message(CORE_UI, TESTCASE_MESSAGES, "TestCaseSection_ButtonRemove"));
            waits.forUi();
        }
        tree.getAllItems()[0].click();
        SWTBotShell dialog = add();
        dialogs.selectInList(dialog, language.productName(false));
        // the dialog in front of the test case editor, which has the root parameter marked
        shots.inFront(dialog, editors.page(tree.widget), 100, Images.TEST_PRODUCT_SELECT);
        dialogs.ok(dialog);
        overwriteTestAttributes();
    }

    /**
     * "Danach fügen wir mit Hinzufügen weitere Objekte hinzu ... und prägen zwei mal
     * HausratZusatzdeckung aus".
     */
    @Test
    @Order(3)
    void extraCoverages() {
        SWTBotTree tree = openTestCase().bot().tree();
        tree.setFocus();
        findNode(tree.getAllItems(), language.extraCoveragePluralName()).select();
        SWTBotShell dialog = add();
        SWTBotTable products = dialog.bot().table();
        int[] rows = language.extraCoverageProductNames().stream()
                .mapToInt(name -> Widgets.rowStartingWith(products, 0, name)).toArray();
        products.select(rows);
        dialogs.ok(dialog);
        waits.forUi();
    }

    /** "Danach vervollständigen wir den Testfall gemäß folgender Tabelle". */
    @Test
    @Order(4)
    void values() {
        SWTBotEditor editor = openTestCase();
        maximize(editor);
        SWTBotTree tree = editor.bot().tree();
        Control details = editors.page(tree.widget);
        SWTBotTreeItem contract = findNode(tree.getAllItems(), language.productName(false));
        contract.select();
        waits.forUi();
        fields.enter(Widgets.textAfterLabel(details, Widgets.capitalize(language.zipcodeAttribute()), 1), "81673");
        fields.enter(Widgets.textAfterLabel(details, Widgets.capitalize(language.sumInsuredAttribute()), 1),
                "60000 EUR");
        fields.enter(Widgets.textAfterLabel(details, Widgets.capitalize(language.paymentModeAttribute()), 1),
                language.annualPaymentMode().name());
        fields.enter(Widgets.textAfterLabel(details, Widgets.capitalize(language.netPremiumAttribute()), 1), "196 EUR");
        // the window is only as high as the tree needs
        org.eclipse.swt.graphics.Point size = shrinkWindowToTree(tree, 200);
        Screenshot.of(details).save(language, Images.TEST_CASE_RECORDED);
        restoreWindow(size);
        editors.save(editor);
        restoreEditor(editor);
    }

    /**
     * "Nun starten wir die Ausführung des Testfalls mit dem Icon Test ausführen ... der Test
     * schlägt fehl".
     */
    @Test
    @Order(5)
    void runFails() {
        openTestCase();
        runTest();
        testRunnerScreenshot(Images.TEST_RUN_FAILED);
    }

    /**
     * "Holen wir dies also nach": executeBusinessLogic() and executeAsserts(...); the test is
     * green.
     */
    @Test
    @Order(6)
    void implementAsserts() {
        String testClass = language.testPackageName() + '.' + language.testCaseTypeName();
        Sources.replaceUserCode(language, testClass, "public void executeBusinessLogic()", Template.of("""
                ${input}.${compute}();
                """).with("input", language.testInputField()).with("compute", language.computePremiumMethod()));
        Sources.replaceUserCode(language, testClass, "public void executeAsserts(", assertsTemplate(false));
        waits.forBuild();
        Sources.assertNoJavaErrors(language);
        SWTBotEditor editor = openTestCase();
        expandAll(editor.bot().tree());
        runTest();
        editorWithRunnerScreenshot(editor, Images.TEST_RUN_SUCCEEDED);
    }

    /** "Machen wir die Gegenprobe und ändern das erwartete Ergebnis". */
    @Test
    @Order(7)
    void wrongExpectedValue() {
        SWTBotEditor editor = openTestCase();
        SWTBotTree tree = editor.bot().tree();
        findNode(tree.getAllItems(), language.productName(false)).select();
        waits.forUi();
        fields.enter(Widgets.textAfterLabel(editors.page(tree.widget),
                Widgets.capitalize(language.netPremiumAttribute()), 1), "200 EUR");
        editors.save(editor);
        runTest();
        testRunnerScreenshot(Images.TEST_RUN_FAILED_2);
    }

    /**
     * "Hierzu können wir den assert*-Statements eine Referenz auf das Attribut aus der Definition
     * des Testfalltyps mitgeben".
     */
    @Test
    @Order(8)
    void markFailingAttribute() {
        String testClass = language.testPackageName() + '.' + language.testCaseTypeName();
        Sources.replaceUserCode(language, testClass, "public void executeAsserts(", assertsTemplate(true));
        waits.forBuild();
        Sources.assertNoJavaErrors(language);
        SWTBotEditor editor = openTestCase();
        // the tree is prepared before the run: the editor shows the result (red title) only until
        // the next click in it
        editor.show();
        expandAll(editor.bot().tree());
        // maximizing the editor or any other change of its part ends the display of the result in
        // its title, so the
        // window is made wider instead, and the editor is the active part during the run and
        // afterwards
        org.eclipse.swt.graphics.Point size = widenWindowToScreen();
        runTest();
        Screenshot.of(editors.page(editor.bot().tree().widget))
                .bottomAtLastItemOf(editor.bot().tree().widget, 200).save(language, Images.TEST_FAILURE_HIGHLIGHT);
        restoreWindow(size);
    }

    /**
     * The test case is correct again, for the chapters that run it (the JUnit adapter shows only
     * green runs).
     */
    @Test
    @Order(9)
    void restoreExpectedValue() {
        SWTBotEditor editor = openTestCase();
        SWTBotTree tree = editor.bot().tree();
        findNode(tree.getAllItems(), language.productName(false)).select();
        waits.forUi();
        fields.enter(Widgets.textAfterLabel(editors.page(tree.widget),
                Widgets.capitalize(language.netPremiumAttribute()), 1), "196 EUR");
        editors.save(editor);
        runTest();
    }

    private Template assertsTemplate(boolean withReference) {
        String getter = "get" + Widgets.capitalize(language.netPremiumAttribute()) + "()";
        Template template = withReference ? Template.of("""
                assertEquals(${expected}.${getter},
                        ${input}.${getter},
                        result,
                        "${object}",
                        ${type}.PROPERTY_${property});
                """).with("object", language.testObjectName()).with("type", language.policyCmptTypeName())
                .with("property", language.netPremiumAttribute().toUpperCase())
                : Template.of("""
                        assertEquals(${expected}.${getter},
                                ${input}.${getter},
                                result);
                        """);
        return template.with("expected", language.testExpectedField()).with("input", language.testInputField())
                .with("getter", getter);
    }

    private SWTBotEditor openTestCase() {
        SWTBotEditor editor = bot.editorByTitle(language.testCaseName());
        editor.show();
        return editor;
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        TEST_CASE_NEW(Part.TESTING, "testfall_anlegen", "create_test_case"),
        TEST_CASE_EDITOR(Part.TESTING, "testfalleditor_fehler", "test_case_editor"),
        TEST_PRODUCT_SELECT(Part.TESTING, "auswahl_produktbaustein", "select_product_component"),
        TEST_CASE_RECORDED(Part.TESTING, "testfall_erfasst", "test_case_with_details"),
        TEST_RUN_FAILED(Part.TESTING, "test_fehlgeschlagen", "test_case_runner_fail"),
        TEST_RUN_SUCCEEDED(Part.TESTING, "test_erfolgreich", "test_case_runner_success"),
        TEST_RUN_FAILED_2(Part.TESTING, "test_fehlgeschlagen_2", "test_case_fail"),
        TEST_FAILURE_HIGHLIGHT(Part.TESTING, "markierung_fehler", "test_case_fail_highlight");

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
