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
import static org.junit.jupiter.api.Assertions.fail;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.swt.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Screenshot;
import org.faktorips.doc.screenshots.common.Texts;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Widgets;
import org.faktorips.doc.screenshots.common.Workbench;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial part 4, chapter "Testfälle durch Kopieren erzeugen" / "Creating test cases by
 * copying them" (40_testen-mit-faktor-ips/07_kopieren.adoc): the copy wizard for the test case, and
 * computing the expected values. The image of the icon (erwartete_werte_ermitteln) shows the
 * toolbar with the button in a frame.
 */
@Order(Chapters.TEST_COPY)
class CopyTestCaseScreenshots extends TestCaseChapter {

    /**
     * "Wir ersetzen HR-Kompakt durch HR-Optimal und HRD-Grunddeckung-Kompakt durch
     * HRD-Grunddeckung-Optimal" (2 images).
     */
    @Test
    @Order(1)
    void copyWithWizard() {
        explorers.openPerspective(Workbench.PRODUCT_DEFINITION_PERSPECTIVE);
        SWTBotTreeItem testPackage = explorers
                .node(bot.viewById(Workbench.PRODUCT_EXPLORER), language.productsProjectName(),
                        language.productsSourceFolder(), language.testPackageName())
                .expand();
        // the label of a test case may have more than its name
        String label = testPackage.getNodes().stream().filter(text -> text.startsWith(language.testCaseName()))
                .findFirst().orElseThrow(() -> new IllegalStateException(
                        "No test case " + language.testCaseName() + " in " + testPackage.getNodes()));
        SWTBotTreeItem item = testPackage.getNode(label);
        item.select();
        String copyAction = Texts.message(CORE_UI, "org.faktorips.devtools.core.ui.actions.Messages",
                "IpsTestCaseCopyAction_name");
        shots.contextMenu(item, 640, 420, Images.TEST_COPY_MENU, copyAction);
        item.contextMenu(copyAction).click();
        SWTBotShell wizard = waits.forDialog();
        fields.enter(fields.field(wizard, "org.faktorips.devtools.core.ui.wizards.testcasecopy.Messages",
                "TestCaseCopyDesinationPage_LabelTargetName"), copiedTestCaseName());
        // "With different components"
        wizard.bot().radio(1).click();
        waits.forUi();
        shots.of(wizard, Images.TEST_COPY_WIZARD);
        dialogs.next(wizard);

        replaceProduct(wizard, language.productName(false), language.productName(true));
        replaceProduct(wizard, language.coverageName(false), language.coverageName(true));
        // the screenshot shows the candidates for the contract, the arrow marks the new product
        showMarkedCandidate(wizard, language.productName(true));
        layout.widenTo(wizard, 900);
        // high enough for the whole structure of the test case
        layout.resizeHeightTo(wizard, 480);
        shots.of(wizard, Images.TEST_COPY_REPLACE);
        dialogs.finish(wizard);
    }

    /**
     * Selects the product in the structure of the test case and the new product in the list of the
     * candidates.
     */
    private void replaceProduct(SWTBotShell wizard, String oldProduct, String newProduct) {
        SWTBotTree structure = wizard.bot().tree();
        SWTBotTreeItem node = findNode(structure.getAllItems(), oldProduct);
        node.select();
        waits.forUi();
        SWTBotTable candidates = wizard.bot().table();
        int row = Widgets.rowStartingWith(candidates, 1, newProduct);
        candidates.click(row, 1);
        waits.forUi();
    }

    /**
     * Selects the node of the product in the tree of the wizard until the table of the candidates
     * marks that product with the arrow. The wizard sets the marker when it replaces the product,
     * which sometimes only happens when the next node is selected, so the image would show the
     * arrow at the old product.
     */
    private void showMarkedCandidate(SWTBotShell wizard, String product) {
        SWTBotTree structure = wizard.bot().tree();
        Table table = wizard.bot().table().widget;
        for (int attempt = 0; attempt < 5; attempt++) {
            findNode(structure.getAllItems(), product).select();
            waits.forUi();
            boolean marked = syncExec(() -> {
                for (TableItem item : table.getItems()) {
                    if (item.getText(1).startsWith(product)) {
                        return item.getImage(0) != null;
                    }
                }
                return false;
            });
            if (marked) {
                // the table sometimes still shows the old marker in the image, the model is right
                syncExec(() -> {
                    table.redraw();
                    table.update();
                });
                waits.forUi();
                return;
            }
            // another selection and back refreshes the candidates
            structure.getAllItems()[0].select();
            waits.forUi();
        }
        fail("The table of the candidates does not mark " + product);
    }

    /**
     * "Der kopierte Testfall wird im Testfalleditor geöffnet": the test case with the new products.
     */
    @Test
    @Order(2)
    void copiedTestCase() {
        SWTBotEditor editor = openTestCase(copiedTestCaseName());
        maximize(editor);
        SWTBotTree structure = editor.bot().tree();
        expandAll(structure);
        // the details of the contract, like the reader sees them after the first click
        findNode(structure.getAllItems(), language.productName(true)).select();
        waits.forUi();
        // the window is only as high as the tree needs
        org.eclipse.swt.graphics.Point size = shrinkWindowToTree(structure, 280);
        Screenshot.of(editors.page(structure.widget)).save(language, Images.TEST_COPY_EDITOR);
        restoreWindow(size);
        restoreEditor(editor);
    }

    /**
     * "Wir lassen den Testfall laufen ... Ermitteln der erwarteten Werte": the computed values are
     * in the test case.
     */
    @Test
    @Order(3)
    void computeExpectedValues() {
        SWTBotEditor editor = openTestCase(copiedTestCaseName());
        String computeAction = Texts.message(CORE_UI, TESTCASE_MESSAGES,
                "TestCaseSection_Action_RunTestAndStoreExpectedResults");
        // before the run: the title of a failed run is red
        ToolItem computeItem = Widgets.toolItemWithTooltip(computeAction);
        Screenshot.of(syncExec(() -> computeItem.getParent().getParent())).highlight(computeItem)
                .save(language, Images.TEST_COPY_COMPUTE_ACTION);
        runTest();
        runTest(() -> {
            SWTBotShell question = dialogs.opens("compute expected values",
                    () -> Widgets.clickToolItemWithTooltip(computeAction));
            question.bot().button(IDialogConstants.YES_LABEL).click();
            bot.waitUntil(Conditions.shellCloses(question));
        });
        maximize(editor);
        SWTBotTree tree = editor.bot().tree();
        findNode(tree.getAllItems(), language.productName(true)).select();
        waits.forUi();
        Control details = editors.page(tree.widget);
        // only the fields of the contract, not the whole editor
        SWTBotText zipCode = Widgets.textAfterLabel(details, Widgets.capitalize(language.zipcodeAttribute()), 1);
        Control fields = syncExec(() -> {
            // up to the composite that has all the fields of the contract below it
            Control control = zipCode.widget;
            while (control.getParent() != details && control.getBounds().height < 150) {
                control = control.getParent();
            }
            return control;
        });
        Screenshot.of(fields).save(language, Images.TEST_COPY_COMPUTED);
        editors.save(editor);
        restoreEditor(editor);
    }

    // ---------------------------------------------------------------- the names of this chapter

    /** The copy of {@code language.testCaseName()} for the optimal product (chapter "Copying"). */
    private String copiedTestCaseName() {
        return language.choose("HausratTest_2", "PremiumComputationTest2");
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        TEST_COPY_MENU(Part.TESTING, "kopiere_test", "CopyTestCase"),
        TEST_COPY_WIZARD(Part.TESTING, "wizard_kopieren", "copy_testcase"),
        TEST_COPY_REPLACE(Part.TESTING, "produktbausteine_ersetzen", "replace_product_components"),
        TEST_COPY_EDITOR(Part.TESTING, "hausrattest_2", "copied_test"),
        TEST_COPY_COMPUTE_ACTION(Part.TESTING, "erwartete_werte_ermitteln", "compute_expected_values"),
        TEST_COPY_COMPUTED(Part.TESTING, "uebernommener_wert", "copied_test_computed");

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
