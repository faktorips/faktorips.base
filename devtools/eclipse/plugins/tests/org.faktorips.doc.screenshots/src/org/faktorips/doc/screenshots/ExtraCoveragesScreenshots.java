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

import java.util.List;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCheckBox;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.faktorips.devtools.model.IIpsModel;
import org.faktorips.devtools.model.ipsproject.IIpsProject;
import org.faktorips.devtools.model.productcmpt.IProductCmpt;
import org.faktorips.devtools.model.productcmpt.IProductCmptLink;
import org.faktorips.devtools.model.productcmpttype.IProductCmptType;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.Creation;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Screenshot;
import org.faktorips.doc.screenshots.common.Texts;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Widgets;
import org.faktorips.doc.screenshots.common.Workbench;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial part 2, chapter "Zusatzdeckungen" / "Extra coverages"
 * (20_verwendung-von-tabellen-und-formeln/04_zusatzdeckungen.adoc, images 208 and 209): the
 * contract class and the product class of the extra coverages, their association and the two
 * coverage products.
 */
@Order(Chapters.EXTRA_COVERAGES)
class ExtraCoveragesScreenshots extends ChapterScreenshots {

    private static final String WIZARD_MESSAGES = "org.faktorips.devtools.core.ui.editors.pctype.associationwizard.Messages";
    private static final String PCTYPE_MESSAGES = "org.faktorips.devtools.core.ui.editors.pctype.Messages";
    private static final String TYPE_PAGE_MESSAGES = "org.faktorips.devtools.core.ui.wizards.policycmpttype.Messages";

    /**
     * "Starten Sie nun den Assistenten und geben auf der ersten Seite die Daten wie im Bild ein"
     * (image 208).
     */
    @Test
    @Order(1)
    void newExtraCoverage() {
        explorers.openPerspective(Workbench.JAVA_PERSPECTIVE);
        explorers.packageExplorer().show();
        explorers.node(explorers.packageExplorer(), language.projectName(), "model", language.ipsPackageName())
                .select();
        SWTBotShell wizard = dialogs.openWizardFromToolbar("org.faktorips.devtools.actions.OpenNewPcTypeWizardAction");
        fields.enter(fields.field(wizard, OBJECT_WIZARD_MESSAGES, "IpsObjectPage_labelName"),
                language.extraCoverageName());
        SWTBotCheckBox configurable = wizard.bot().checkBox(
                Texts.message(CORE_UI, TYPE_PAGE_MESSAGES, "NewPcTypePage_configuredByProductCmptType"));
        if (!configurable.isChecked()) {
            configurable.select();
        }
        waits.untilEnabled(wizard, IDialogConstants.NEXT_LABEL);
        shots.of(wizard, Images.EXTRA_COVERAGE_WIZARD);
        // "Auf der zweiten Seite geben Sie noch den Klassennamen HausratZusatzdeckungstyp ein und
        // klicken Finish."
        dialogs.next(wizard);
        fields.enter(fields.field(wizard, OBJECT_WIZARD_MESSAGES, "IpsObjectPage_labelName"),
                language.extraCoverageTypeName());
        dialogs.finish(wizard);
    }

    /**
     * "Hierzu verwenden Sie den Assistenten zum Anlegen einer neuen Beziehung im
     * Vertragsklasseneditor."
     */
    @Test
    @Order(2)
    void association() {
        SWTBotEditor editor = editors.openContractEditor();
        Widgets.buttonInSection(workbenchShell, editors.associationsSection(),
                Texts.message(CORE_UI, PCTYPE_MESSAGES, "PolicyCmptTypeAssociationsSection_newButton")).click();
        SWTBotShell wizard = waits.forDialog();
        SWTBotText target = Widgets.textInControl(wizard.widget, "PcTypeRefControl");
        waits.forUi();
        target.setFocus();
        fields.enter(target, language.ipsPackageName() + '.' + language.extraCoverageName());
        wizard.bot().comboBox(0).setFocus();
        waits.forUi();
        waits.untilEnabled(wizard, IDialogConstants.NEXT_LABEL);
        dialogs.next(wizard);

        fields.enter(fields.field(wizard, WIZARD_MESSAGES, "PropertyPage_labelTargetRolePlural"),
                language.extraCoveragePluralName());
        dialogs.next(wizard);
        wizard.bot().radio(Texts.message(CORE_UI, WIZARD_MESSAGES, "InverseAssociationPage_labelNewInverseAssociation"))
                .click();
        dialogs.next(wizard);
        // the properties of the inverse association keep their defaults
        dialogs.next(wizard);
        // "Dieser erlaubt es Ihnen gleichzeitig auch die Beziehung auf der Produktseite mit
        // anzulegen."
        wizard.bot().radio(Texts.message(CORE_UI, WIZARD_MESSAGES, "ConfigureProductCmptTypePage_labelCreateNew"))
                .click();
        dialogs.next(wizard);
        // the product side is not changed over time, like the association to the base coverage type
        editors.deselectChangingOverTime(wizard, WIZARD_MESSAGES,
                "ConfProdCmptTypePropertyPage_changeOverTimeCheckbox");
        fields.enter(fields.field(wizard, WIZARD_MESSAGES, "ConfProdCmptTypePropertyPage_labelTargetRolePlural"),
                extraCoverageTypePluralName());
        waits.untilEnabled(wizard, IDialogConstants.FINISH_LABEL);
        dialogs.finish(wizard);
        editors.save(editor);
    }

    /**
     * "legen Sie an der Klasse HausratZusatzdeckung das abgeleitete (Getter) Attribut versSumme
     * (Money) an ..."
     */
    @Test
    @Order(3)
    void attributes() {
        String sumInsured = language.sumInsuredAttribute();
        SWTBotEditor coverage = bot.editorByTitle(language.extraCoverageName());
        coverage.show();
        editors.openPropertiesPage(coverage);
        editors.addAttribute(sumInsured, "Money", "DERIVED_ON_THE_FLY", null);
        editors.save(coverage);

        explorers.node(bot.viewById(Workbench.MODEL_EXPLORER), language.projectName(), "model",
                language.ipsPackageName(),
                language.extraCoverageTypeName() + ".ipsproductcmpttype").doubleClick();
        SWTBotEditor type = bot.editorByTitle(language.extraCoverageTypeName());
        type.show();
        editors.addProductAttribute(language.extraCoverageNameAttribute(), "String", null);
        editors.addProductAttribute(language.extraCoverageFactorAttribute(), "Decimal", null);
        editors.addProductAttribute(language.extraCoverageMaximumAttribute(), "Money", null);
        editors.save(type);
    }

    /** "implementieren wir in der Klasse HausratZusatzdeckung die Methode getVersSumme()" */
    @Test
    @Order(4)
    void sumInsuredCode() {
        String contract = language.policyCmptTypeName();
        String type = language.extraCoverageTypeName();
        String sumInsured = Widgets.capitalize(language.sumInsuredAttribute());
        String coverage = language.extraCoverageName();
        Sources.addImport(language, coverage, "org.faktorips.values.Decimal");
        Sources.addImport(language, coverage, "java.math.RoundingMode");
        // the names of the variables are those of the code in the tutorial text
        Sources.replaceUserCode(language, coverage, "public Money get" + sumInsured + "()", Template.of("""
                ${Type} ${type} = get${Type}();
                if (${type} == null) {
                    return Money.NULL;
                }
                Decimal ${factor} = ${type}.get${Factor}();
                Money ${contractSum} = get${contract}().get${SumInsured}();
                Money ${result} = ${contractSum}.multiply(${factor}, RoundingMode.HALF_UP);
                if (${result}.isNull()) {
                    return ${result};
                }
                Money ${max} = ${type}.get${Maximum}();
                if (${result}.greaterThan(${max})) {
                    return ${max};
                }
                return ${result};
                """)
                .with("Type", type)
                .with("type", language.choose("typ", "type"))
                .with("factor", language.choose("faktor", "factor"))
                .with("contractSum", language.choose("vsVertrag", "sumInsuredContract"))
                .with("result", language.choose("vs", "sumInsured"))
                .with("max", language.choose("maxVs", "maxSumInsured"))
                .with("Factor", Widgets.capitalize(language.extraCoverageFactorAttribute()))
                .with("contract", contract)
                .with("SumInsured", sumInsured)
                .with("Maximum", Widgets.capitalize(language.extraCoverageMaximumAttribute())));
        waits.forBuild();
        Sources.assertNoJavaErrors(language);
    }

    /** "legen Sie zwei Produktbausteine ... an und geben im Editor deren Eigenschaften ein" */
    @Test
    @Order(5)
    void coverageProducts() {
        explorers.openPerspective(Workbench.PRODUCT_DEFINITION_PERSPECTIVE);
        List<String> labels = extraCoverageLabels();
        String[] factors = { language.number("0.01"), language.number("0.05") };
        String[] maximums = { "3000 EUR", null };
        for (int i = 0; i < 2; i++) {
            String name = language.extraCoverageProductNames().get(i);
            creation.productCmpt(language.coveragesPackage(), language.extraCoverageTypeName(), name, null, null);
            SWTBotEditor editor = bot.editorByTitle(Creation.productCmptTitle(name));
            editor.show();
            SWTBotText label = Widgets.textAfterLabel(workbenchShell,
                    Widgets.capitalize(language.extraCoverageNameAttribute()), 1);
            label.setText(labels.get(i));
            fields.inEditorReformatted(Widgets.textAfterLabel(workbenchShell,
                    Widgets.capitalize(language.extraCoverageFactorAttribute()), 1), label, factors[i]);
            if (maximums[i] != null) {
                fields.inEditorReformatted(
                        Widgets.textAfterLabel(workbenchShell,
                                Widgets.capitalize(language.extraCoverageMaximumAttribute()), 1),
                        label,
                        maximums[i]);
            }
            editors.save(editor);
        }
    }

    /** "Nun müssen die neuen Deckungen noch den Produkten zugeordnet werden." (image 209) */
    @Test
    @Order(6)
    void assignCoverages() {
        for (boolean optimal : new boolean[] { false, true }) {
            SWTBotEditor editor = bot.editorByTitle(Creation.productCmptTitle(language.productName(optimal)));
            editor.show();
            UIThreadRunnable.syncExec(() -> {
                IIpsProject project = IIpsModel.get().getIpsProject(language.productsProjectName());
                IProductCmpt product = project.findProductCmpt(
                        language.productsPackage() + '.' + Creation.productCmptTitle(language.productName(optimal)));
                IProductCmptType productType = project.findProductCmptType(
                        language.ipsPackageName() + '.' + language.productName());
                String association = productType.getProductCmptTypeAssociations().stream()
                        .filter(a -> a.getTarget().endsWith(language.extraCoverageTypeName())).findFirst().get()
                        .getName();
                for (String coverage : language.extraCoverageProductNames()) {
                    IProductCmptLink link = product.newLink(association);
                    link.setTarget(language.coveragesPackage() + '.' + Creation.productCmptTitle(coverage));
                    link.setMinCardinality(optimal ? 1 : 0);
                    link.setMaxCardinality(1);
                    link.setDefaultCardinality(optimal ? 1 : 0);
                }
            });
            waits.forUi();
            editors.save(editor);
            if (optimal) {
                Control links = Widgets.sectionByTitle(workbenchShell, Texts.message(CORE_UI,
                        "org.faktorips.devtools.core.ui.editors.productcmpt.Messages", "PropertiesPage_relations"));
                SWTBotTree tree = editor.bot().tree();
                tree.expandNode(tree.getAllItems()[1].getText());
                tree.getAllItems()[1].getNode(1).select();
                waits.forUi();
                // wide enough for the names of the products
                editors.maximize(editor);
                Screenshot.of(links).save(language, Images.EXTRA_COVERAGE_LINKS);
                editors.restore(editor);
            }
        }
    }

    // ---------------------------------------------------------------- the names of this chapter

    /** The plural of the role name of the extra coverage types. */
    private String extraCoverageTypePluralName() {
        return language.extraCoverageTypeName() + language.choose("en", "s");
    }

    /** The names (the first attribute) of the two extra coverages. */
    private List<String> extraCoverageLabels() {
        return language.choose(List.of("Fahrraddiebstahl", "Überspannungsschutz"),
                List.of("Bicycle Theft", "Overvoltage Damage"));
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        EXTRA_COVERAGE_WIZARD(Part.TABLES_AND_FORMULAS, "208hausrat-zusatzdeckung", "en208create-HomeExtraCoverage"),
        EXTRA_COVERAGE_LINKS(Part.TABLES_AND_FORMULAS, "209beziehung-zusatzdeckungen", "en209association-editor");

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
