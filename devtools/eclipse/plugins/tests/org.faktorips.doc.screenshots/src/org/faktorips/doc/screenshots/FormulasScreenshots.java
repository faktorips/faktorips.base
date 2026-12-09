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

import static org.faktorips.doc.screenshots.common.Texts.APPLY_AND_CLOSE;
import static org.faktorips.doc.screenshots.common.Texts.CORE_UI;
import static org.faktorips.doc.screenshots.common.Texts.PRODUCT_TYPE_MESSAGES;
import static org.faktorips.doc.screenshots.common.Texts.STDBUILDER;
import static org.faktorips.doc.screenshots.common.Texts.TYPE_MESSAGES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.swt.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCombo;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotStyledText;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.Creation;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Texts;
import org.faktorips.doc.screenshots.common.TutorialLanguage;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Widgets;
import org.faktorips.doc.screenshots.common.Workbench;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial part 2, chapter "Verwendung von Formeln" / "Use of formulas"
 * (20_verwendung-von-tabellen-und-formeln/05_verwendung-von-formeln.adoc, images 210 to 212): the
 * formula signature of the extra coverage type, the formulas of the two coverages, and the code
 * that calls them.
 */
@Order(Chapters.FORMULAS)
class FormulasScreenshots extends ChapterScreenshots {

    private static final String DELTA_MESSAGES = "org.faktorips.devtools.core.ui.editors.productcmpt.deltapresentation.Messages";

    /**
     * "Klicken Sie auf der zweiten Seite im Abschnitt Methoden und Formelsignaturen auf den New
     * Button" (image 210).
     */
    @Test
    @Order(1)
    void formulaSignature() {
        explorers.openPerspective(Workbench.JAVA_PERSPECTIVE);
        explorers.node(bot.viewById(Workbench.MODEL_EXPLORER), language.projectName(), "model",
                language.ipsPackageName(),
                language.extraCoverageTypeName() + ".ipsproductcmpttype").doubleClick();
        SWTBotEditor editor = bot.editorByTitle(language.extraCoverageTypeName());
        editor.show();
        editor.bot().cTabItem(Texts.message(CORE_UI, PRODUCT_TYPE_MESSAGES, "BehaviourPage_title_behaviour"))
                .activate();
        SWTBotShell dialog = editors
                .newPart(Texts.message(CORE_UI, PRODUCT_TYPE_MESSAGES, "ProductCmptTypeMethodsSection_title"));
        dialog.bot()
                .checkBox(Texts.message(CORE_UI, PRODUCT_TYPE_MESSAGES,
                        "ProductCmptTypeMethodEditDialog_formulaCheckbox"))
                .select();
        fields.enter(fields.field(dialog, PRODUCT_TYPE_MESSAGES, "ProductCmptTypeMethodEditDialog_formulaNameLabel"),
                formulaName());
        fields.datatype(dialog, "Money");
        fields.enter(fields.field(dialog, TYPE_MESSAGES, "MethodEditDialog_labelName"),
                language.computeAnnualBasePremiumMethod());
        String[] types = { language.ipsPackageName() + '.' + language.policyCmptTypeName(),
                language.ipsPackageName() + '.' + language.extraCoverageName() };
        String[] names = { formulaContractParameter(), formulaCoverageParameter() };
        SWTBotTable parameters = dialog.bot().table();
        for (int i = 0; i < 2; i++) {
            dialog.bot().button(Texts.message(CORE_UI, TYPE_MESSAGES, "ParametersEditControl_buttonLabelAdd")).click();
            waits.forUi();
            fields.cell(parameters, i, 1, types[i]);
            fields.cell(parameters, i, 2, names[i]);
        }
        parameters.select(0);
        waits.forUi();
        shots.andOk(dialog, Images.FORMULA_SIGNATURE);
        editors.save(editor);
    }

    /**
     * "Beim Öffnen erscheint zunächst ein Dialog, in dem angezeigt wird, dass es im Modell eine
     * neue Formel gibt" (image 211).
     */
    @Test
    @Order(2)
    void fixDifferences() {
        // "Setzen Sie die Property formulaCompiling für das Projekt der Produkte auf Subclass"
        useCompiledFormulas();
        waits.forBuild();
        explorers.openPerspective(Workbench.PRODUCT_DEFINITION_PERSPECTIVE);
        // the product is still open from the earlier chapters: it checks the model when it is
        // opened
        String title = Creation.productCmptTitle(language.extraCoverageProductNames().get(0));
        bot.editors().stream().filter(editor -> editor.getTitle().equals(title)).forEach(SWTBotEditor::close);
        SWTBotShell dialog = editors.openProductCmptWithDialog(language.coveragesPackage(),
                language.extraCoverageProductNames().get(0));
        waits.untilEnabled(dialog, Texts.message(CORE_UI, DELTA_MESSAGES, "ProductCmptDeltaDialog_fix"));
        shots.of(dialog, Images.FIX_DIFFERENCES);
        dialog.bot().button(Texts.message(CORE_UI, DELTA_MESSAGES, "ProductCmptDeltaDialog_fix")).click();
        bot.waitUntil(Conditions.shellCloses(dialog));
        waits.forBuild();
    }

    /**
     * "Klicken Sie auf den Button neben dem Formelfeld ... deckung.versSumme*0.1" (image 212), and
     * the overvoltage.
     */
    @Test
    @Order(3)
    void formulas() {
        String sumInsured = language.sumInsuredAttribute();
        String coverage = formulaCoverageParameter();
        String[] formulas = { coverage + '.' + sumInsured + "*0.1",
                "10EUR + " + coverage + '.' + sumInsured + " * 0.03" };
        for (int i = 0; i < 2; i++) {
            String name = language.extraCoverageProductNames().get(i);
            if (i > 0) {
                // the same dialog as above for the second coverage
                SWTBotShell fix = editors.openProductCmptWithDialog(language.coveragesPackage(), name);
                fix.bot().button(Texts.message(CORE_UI, DELTA_MESSAGES, "ProductCmptDeltaDialog_fix")).click();
                bot.waitUntil(Conditions.shellCloses(fix));
            }
            SWTBotEditor editor = bot.editorByTitle(Creation.productCmptTitle(name));
            editor.show();
            Widgets.buttonAfterLabel(workbenchShell, Widgets.capitalize(formulaName()), 1).click();
            SWTBotShell dialog = waits.forDialog();
            SWTBotStyledText formula = dialog.bot().styledText();
            formula.setText(formulas[i]);
            waits.forUi();
            if (i == 0) {
                shots.of(dialog, Images.FORMULA_EDIT);
            }
            dialogs.ok(dialog);
            editors.save(editor);
        }
        waterBedFormula();
    }

    /**
     * The water bed of the new generation was copied before the formula existed in the model:
     * opening it asks to fix the differences, and its formula must be filled (a flat premium of
     * 12.99 EUR).
     */
    private void waterBedFormula() {
        String name = language.choose("HRD-Wasserbett", "WaterBed");
        String title = name + " " + TutorialLanguage.month().plusMonths(6);
        SWTBotShell fix = dialogs.opens("open " + name, () -> explorers.node(bot.viewById(Workbench.PRODUCT_EXPLORER),
                language.productsProjectName(), language.productsSourceFolder(), language.coveragesPackage(), title)
                .doubleClick());
        fix.bot().button(Texts.message(CORE_UI, DELTA_MESSAGES, "ProductCmptDeltaDialog_fix")).click();
        bot.waitUntil(Conditions.shellCloses(fix));
        SWTBotEditor editor = bot.editorByTitle(title);
        editor.show();
        Widgets.buttonAfterLabel(workbenchShell, Widgets.capitalize(formulaName()), 1).click();
        SWTBotShell dialog = waits.forDialog();
        dialog.bot().styledText().setText("12.99EUR");
        waits.forUi();
        dialogs.ok(dialog);
        editors.save(editor);
    }

    /**
     * "Legen Sie in der Modellklasse HausratZusatzdeckung die Methode berechneJahresbasisbeitrag
     * mit dem Rückgabewert Money an"
     */
    @Test
    @Order(4)
    void coverageMethod() {
        explorers.openPerspective(Workbench.JAVA_PERSPECTIVE);
        explorers.node(bot.viewById(Workbench.MODEL_EXPLORER), language.projectName(), "model",
                language.ipsPackageName(),
                language.extraCoverageName() + ".ipspolicycmpttype").doubleClick();
        SWTBotEditor editor = bot.editorByTitle(language.extraCoverageName());
        editor.show();
        editors.openBehaviourPage(editor);
        SWTBotShell dialog = editors.newPart(editors.methodsSection());
        fields.datatype(dialog, "Money");
        fields.enter(fields.field(dialog, TYPE_MESSAGES, "MethodEditDialog_labelName"),
                language.computeAnnualBasePremiumMethod());
        dialogs.ok(dialog);
        editors.save(editor);
    }

    /**
     * "Öffnen Sie nun die Java-Klasse HausratZusatzdeckung und implementieren Sie die Methode" and
     * the contract.
     */
    @Test
    @Order(5)
    void sourceCode() {
        waits.forBuild();
        String method = language.computeAnnualBasePremiumMethod();
        String type = language.extraCoverageTypeName();
        String extra = language.extraCoverageName();
        String contract = language.policyCmptTypeName();
        String premium = language.annualPremiumAttribute();
        Sources.implementMethod(language, extra, "public Money " + method + "()", Template.of("""
                return get${Type}().${method}(get${contract}(), this);
                """)
                .with("Type", type)
                .with("method", method)
                .with("contract", contract));
        Sources.addImport(language, contract, "java.util.List");
        Sources.replaceComment(language, contract, "private void " + method + "()", Template.of("""
                // iterate over the extra coverages and add their premium
                for (${Extra} coverage : get${Extras}()) {
                    ${premium} = ${premium}.add(coverage.${method}());
                }
                """)
                .with("Extra", extra)
                .with("Extras", language.extraCoveragePluralName())
                .with("premium", premium)
                .with("method", method));
        waits.forBuild();
        Sources.assertNoJavaErrors(language);
    }

    /**
     * "Setzen Sie die Property formulaCompiling für das Projekt der Produkte auf Subclass": the
     * formulas are compiled to Java classes, so that the test runner can run them without the
     * Groovy extension.
     */
    private void useCompiledFormulas() {
        SWTBotShell dialog = explorers.openBuilderPropertyPage(language.productsProjectName());
        // CSOFF: IllegalCatch
        try {
            chooseSubclassAndClose(dialog);
        } catch (RuntimeException | AssertionError e) {
            // a modal dialog that stays open blocks all following steps
            dialogs.cancel(dialog);
            throw e;
        }
        // CSON: IllegalCatch
    }

    private void chooseSubclassAndClose(SWTBotShell dialog) {
        SWTBotTable properties = dialog.bot().table();
        String label = Texts.plugin(STDBUILDER, "formulaCompilingLabel");
        int row = properties.indexOf(label);
        assertTrue(row >= 0, "No property '" + label + "'");
        SWTBotCombo editor = fields.cellEditorCombo(dialog, properties, row, 1, "Subclass");
        editor.setSelection("Subclass");
        // leaving the cell applies the value
        properties.click(row, 0);
        waits.forUi();
        assertEquals("Subclass", properties.cell(row, 1));
        dialog.bot().button(APPLY_AND_CLOSE).click();
        bot.waitUntil(Conditions.shellCloses(dialog));
    }

    // ---------------------------------------------------------------- the names of this chapter

    /** The name of the formula of the extra coverages (the premium). */
    private String formulaName() {
        return language.annualPremiumAttribute();
    }

    private String formulaContractParameter() {
        return language.choose("vertrag", "contract");
    }

    private String formulaCoverageParameter() {
        return language.choose("deckung", "coverage");
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        FORMULA_SIGNATURE(Part.TABLES_AND_FORMULAS, "210methode-formelsignatur", "en210dialog-formula"),
        FIX_DIFFERENCES(Part.TABLES_AND_FORMULAS, "211unterschiede-beheben", "en211fix-differences"),
        FORMULA_EDIT(Part.TABLES_AND_FORMULAS, "212Formel-bearbeiten", "en212create_formula");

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
