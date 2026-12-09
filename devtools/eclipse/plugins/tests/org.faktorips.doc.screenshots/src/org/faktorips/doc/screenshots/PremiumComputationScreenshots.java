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

import static org.faktorips.doc.screenshots.common.Texts.ATTRIBUTE_MESSAGES;
import static org.faktorips.doc.screenshots.common.Texts.CORE_UI;
import static org.faktorips.doc.screenshots.common.Texts.TYPE_MESSAGES;

import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Editors;
import org.faktorips.doc.screenshots.common.Texts;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Widgets;
import org.faktorips.doc.screenshots.common.Workbench;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial part 2, chapter "Implementieren der Beitragsberechnung" / "Implementing the premium
 * computation"
 * (20_verwendung-von-tabellen-und-formeln/03_implementierung-der-beitragsberechnung.adoc, images
 * 206 and 207): the premium attributes and methods of the contract and the base coverage, and their
 * implementation in the Java classes.
 */
@Order(Chapters.PREMIUM_COMPUTATION)
class PremiumComputationScreenshots extends ChapterScreenshots {

    /**
     * "Legen Sie nun die neuen Attribute in den Klassen HausratVertrag und HausratGrunddeckung an."
     */
    @Test
    @Order(1)
    void premiumAttributes() {
        explorers.openPerspective(Workbench.JAVA_PERSPECTIVE);
        SWTBotEditor contract = editors.openContractEditor();
        for (String attribute : new String[] { language.annualPremiumAttribute(), language.netPremiumAttribute(),
                grossPremiumAttribute() }) {
            editors.addAttribute(attribute, "Money", "DERIVED_BY_EXPLICIT_METHOD_CALL", null);
        }
        editors.save(contract);

        SWTBotEditor coverage = openCoverageEditor();
        editors.addAttribute(language.annualPremiumAttribute(), "Money", "DERIVED_BY_EXPLICIT_METHOD_CALL", null);
        editors.save(coverage);
    }

    /**
     * "Öffnen Sie die Klasse HausratVertrag, ... zweite Seite Verhalten ... Methoden ... Neu"
     * (image 206).
     */
    @Test
    @Order(2)
    void contractMethod() {
        SWTBotEditor contract = editors.openContractEditor();
        newMethod(contract, language.computePremiumMethod(), Images.METHOD_CONTRACT);
        editors.save(contract);
    }

    /**
     * "definieren wir die Methode berechneJahresbasisbeitrag() im Editor der HausratGrunddeckung"
     * (image 207).
     */
    @Test
    @Order(3)
    void coverageMethod() {
        SWTBotEditor coverage = openCoverageEditor();
        newMethod(coverage, language.computeAnnualBasePremiumMethod(), Images.METHOD_COVERAGE);
        editors.save(coverage);
    }

    /**
     * "Der folgende Sourcecodeausschnitt zeigt die Implementierung ..." and the method of the
     * coverage.
     */
    @Test
    @Order(4)
    void sourceCode() {
        waits.forBuild();
        String contract = language.policyCmptTypeName();
        String coverage = language.baseCoverageName();
        String computePremium = language.computePremiumMethod();
        String computeBase = language.computeAnnualBasePremiumMethod();
        String computeNet = computeNetPremiumMethod();
        String annual = language.annualPremiumAttribute();
        String net = language.netPremiumAttribute();
        String gross = grossPremiumAttribute();
        for (String type : new String[] { "org.faktorips.values.Decimal", "org.faktorips.values.Money",
                "java.math.RoundingMode" }) {
            Sources.addImport(language, contract, type);
            Sources.addImport(language, coverage, type);
        }

        Sources.implementMethod(language, contract, "public void " + computePremium + "()", Template.of("""
                ${computeBase}();
                ${computeNet}();
                Decimal ${taxFactor} = Decimal.valueOf(119, 2);
                // ${taxComment}
                ${gross} = ${net}.multiply(${taxFactor}, RoundingMode.HALF_UP);
                """)
                .with("computeBase", computeBase)
                .with("computeNet", computeNet)
                .with("taxFactor", language.choose("versSteuerFaktor", "taxMultiplier"))
                .with("taxComment", language.choose("1+Versicherungssteuersatz=1.19 (119 Prozent)",
                        "1 + 19% tax rate"))
                .with("gross", gross)
                .with("net", net));

        Sources.addMembers(language, contract, Template.of("""
                private void ${computeBase}() {
                    ${annual} = Money.euro(0, 0);
                    ${coverage} ${coverageVar} = get${coverage}();
                    ${coverageVar}.${computeBase}();
                    ${annual} = ${annual}.add(${coverageVar}.get${Annual}());
                    /*
                     * ${todo1}
                     * ${todo2}
                     */
                }

                private void ${computeNet}() {
                    if (${paymentMode} == null) {
                        ${net} = Money.NULL;
                        return;
                    }
                    if (${paymentMode} == ${annualMode}) {
                        ${net} = ${annual};
                    } else {
                        Decimal ${surchargeFactor} = Decimal.valueOf(103, 2);
                        // ${surchargeComment}
                        ${net} = ${annual}.multiply(${surchargeFactor}, RoundingMode.HALF_UP);
                    }
                    ${net} = ${net}.divide(${paymentMode}.get${PaymentsPerYear}(), RoundingMode.HALF_UP);
                }
                """)
                .with("computeBase", computeBase)
                .with("computeNet", computeNet)
                .with("annual", annual)
                .with("Annual", Widgets.capitalize(annual))
                .with("net", net)
                .with("coverage", coverage)
                .with("coverageVar", language.choose("hausratGrunddeckung", "baseCoverage"))
                .with("todo1", language.choose("TODO: wenn das Modell um Zusatzdeckungen erweitert wird, muss deren",
                        "TODO: When extra coverages are added to the model, their premium of course"))
                .with("todo2", language.choose("Beitrag an dieser Stelle natürlich auch hinzuaddiert werden",
                        "has to be added here as well."))
                .with("paymentMode", language.paymentModeAttribute())
                .with("annualMode", language.enumName() + "." + language.annualPaymentMode().literal())
                .with("PaymentsPerYear", Widgets.capitalize(language.enumIdAttribute()))
                .with("surchargeFactor", language.choose("rzFaktor", "factor"))
                .with("surchargeComment", language.choose("1+ratenzahlungszuschlag=1.03 (103 Prozent)",
                        "1 + 0.03 surcharge for non-annual payment")));

        Sources.implementMethod(language, coverage, "public void " + computeBase + "()", Template.of("""
                ${rateTable} ${table} = get${RateTableUsage}();
                ${rateTable}Row row = null;
                if (${table} != null) {
                    row = ${table}.findRow(get${contract}().get${District}());
                }
                if (row == null) {
                    ${annual} = Money.NULL;
                    return;
                }
                Money ${sumVar} = get${contract}().get${SumInsured}();
                Decimal ${rateVar} = row.get${RateColumn}();
                ${annual} = ${sumVar}.divide(1000, RoundingMode.HALF_UP).multiply(${rateVar}, RoundingMode.HALF_UP);
                """)
                .with("rateTable", language.rateTableName())
                .with("table", language.choose("tabelle", "table"))
                .with("RateTableUsage", Widgets.capitalize(language.rateTableUsage()))
                .with("contract", contract)
                .with("District", Widgets.capitalize(language.ratingDistrictAttribute()))
                .with("annual", annual)
                .with("sumVar", language.choose("vs", "si"))
                .with("SumInsured", Widgets.capitalize(language.sumInsuredAttribute()))
                .with("rateVar", language.choose("beitragssatz", "premiumRate"))
                .with("RateColumn", Widgets.capitalize(language.rateTablePremiumRateColumn())));
        Sources.assertNoJavaErrors(language);
    }

    private SWTBotEditor openCoverageEditor() {
        explorers.node(bot.viewById(Workbench.MODEL_EXPLORER), language.projectName(), "model",
                language.ipsPackageName(),
                language.baseCoverageName() + ".ipspolicycmpttype").doubleClick();
        SWTBotEditor coverage = bot.editorByTitle(language.baseCoverageName());
        coverage.show();
        return coverage;
    }

    /**
     * "Im Bereich Methoden drücken Sie auf Button Neu, geben den Namen für die Methode ein und
     * drücken OK".
     */
    private void newMethod(SWTBotEditor editor, String name, DocImage image) {
        editors.openBehaviourPage(editor);
        editors.maximize(editor);
        Editors.PartDialog part = editors.newPartDialog(editors.methodsSection());
        SWTBotShell dialog = part.shell();
        SWTBotText nameField = fields.field(dialog, TYPE_MESSAGES, "MethodEditDialog_labelName");
        fields.enter(nameField, name);
        dialogs.focusOk(dialog);
        layout.resizeTo(dialog, 520, 530);
        // in front of the editor, with frames around what the reader clicks and fills
        shots.inFront(dialog, editors.page(part.opener()), image, part.opener(), nameField.widget,
                editor.bot().cTabItem(Texts.message(CORE_UI, ATTRIBUTE_MESSAGES, "BehaviourPage_title")).widget);
        dialogs.ok(dialog);
        editors.restore(editor);
    }

    // ---------------------------------------------------------------- the names of this chapter

    /** The gross premium per payment period. */
    private String grossPremiumAttribute() {
        return language.choose("bruttobeitragZw", "grossPremiumPm");
    }

    /** The private method of the contract that computes the net premium. */
    private String computeNetPremiumMethod() {
        return language.choose("berechneNettobeitragZw", "computeNetPremiumPm");
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        METHOD_CONTRACT(Part.TABLES_AND_FORMULAS, "206methode-erstellen", "en207dialog-methodsignature"),
        METHOD_COVERAGE(Part.TABLES_AND_FORMULAS, "207methode-erstellen2", "en207create-method");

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
