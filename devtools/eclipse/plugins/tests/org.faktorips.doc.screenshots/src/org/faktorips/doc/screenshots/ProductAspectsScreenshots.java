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

import org.eclipse.swt.widgets.Control;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCheckBox;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Screenshot;
import org.faktorips.doc.screenshots.common.Texts;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Widgets;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial chapter "Aufnahme von Produktaspekten ins Modell" / "Adding Product Aspects to the
 * Model" (05_produktaspekte.adoc, images 115 to 121): the product component type that configures
 * the contract, and what the contract needs for that.
 */
@Order(Chapters.PRODUCT_ASPECTS)
class ProductAspectsScreenshots extends ChapterScreenshots {

    private static final String PCTYPE_MESSAGES = ATTRIBUTE_MESSAGES;
    private static final String PRODUCT_TYPE_MESSAGES = "org.faktorips.devtools.core.ui.editors.productcmpttype.Messages";

    /** "Klicken Sie auf den Button ... geben Sie den Namen ein und im Feld Vertragsklasse ..." */
    @Test
    @Order(1)
    void newProductType() {
        creation.productCmptType(language.productName(), language.qualifiedPolicyCmptTypeName());

        SWTBotEditor editor = bot.editorByTitle(language.productName());
        editor.show();
        SWTBotTable attributes = Widgets.tableInSection(workbenchShell, editors.attributesSection());
        Screenshot.of(editors.page(attributes.widget)).save(language, Images.PRODUCT_TYPE_EDITOR);
    }

    /** "Legen Sie ein neues String Attribut mit dem Namen produktname an" */
    @Test
    @Order(2)
    void productAttribute() {
        SWTBotEditor editor = bot.editorByTitle(language.productName());
        editor.show();
        editors.addProductAttribute(language.productNameAttribute(), "String", Images.PRODUCT_ATTRIBUTE_DIALOG);
        editor.save();
    }

    /**
     * "... hat der Wizard in den Abschnitt Allgemeine Informationen eingetragen, dass
     * HausratVertrag konfiguriert wird"
     */
    @Test
    @Order(3)
    void contractIsConfigurable() {
        SWTBotEditor contract = editors.openContractEditor();
        // wide enough for the whole section
        editors.maximize(contract);
        Control section = Widgets.sectionByTitle(workbenchShell,
                Texts.message(CORE_UI, PCTYPE_MESSAGES, "GeneralInfoSection_title"));
        // the product component type that configures the contract is framed
        Screenshot.of(section).rightEdgeAt(editors.page(section))
                .highlight(Widgets.textInControl(section, "ProductCmptType2RefControl").widget)
                .save(language, Images.CONTRACT_CONFIGURED_INFO);
        editors.restore(contract);
    }

    /**
     * "Öffnen Sie den Dialog zum Bearbeiten des Attributs zahlweise ... Checkbox anhaken" and the
     * same for the other two.
     */
    @Test
    @Order(4)
    void configureContractAttributes() {
        SWTBotEditor editor = editors.openContractEditor();
        configureAttribute(language.paymentModeAttribute(), Images.PAYMENT_MODE_CONFIGURED);
        configureAttribute(language.livingSpaceAttribute(), null);
        configureAttribute(language.sumInsuredAttribute(), null);
        editors.save(editor);
    }

    private void configureAttribute(String attributeName, DocImage image) {
        SWTBotShell dialog = editors.editPart(editors.attributesSection(), attributeName);
        Widgets.visitAllTabs(dialog.widget);

        SWTBotCheckBox configured = dialog.bot().checkBox(Texts.message(CORE_UI, ATTRIBUTE_MESSAGES,
                "AttributeEditDialog_ValueSetConfiguredByProduct"));
        configured.select();
        // "Beachten Sie, dass die Checkbox May change in Adjustments nicht gesetzt ist."
        editors.deselectChangingOverTime(dialog, ATTRIBUTE_MESSAGES, "AttributeEditDialog_changeOverTimeCheckbox");
        waits.forUi();
        if (image != null) {
            // the line that the reader has to check is framed
            layout.fitToContent(dialog);
            Screenshot.ofShell(dialog.widget).highlight(configured.widget).save(language, image);
        }
        dialogs.ok(dialog);
    }

    /** "Definieren wir nun noch die Produktseite des Modells für die Grunddeckung." */
    @Test
    @Order(5)
    void coverageType() {
        creation.productCmptType(language.coverageTypeName(), language.qualifiedBaseCoverageName());

        SWTBotEditor editor = bot.editorByTitle(language.coverageTypeName());
        editor.show();
        editors.addProductAttribute(language.coverageTypeAttribute(), "String", null);
        editor.save();

        // the policy side shows that it is configured now
        SWTBotEditor coverage = bot.editorByTitle(language.baseCoverageName());
        coverage.show();
        editors.maximize(coverage);
        Control section = Widgets.sectionByTitle(workbenchShell,
                Texts.message(CORE_UI, PCTYPE_MESSAGES, "GeneralInfoSection_title"));
        // "Konfigurierbar" and the product component type are framed
        Screenshot.of(section).rightEdgeAt(editors.page(section)).highlight(Widgets.checkBoxStartingWith(section,
                Texts.message(CORE_UI, PCTYPE_MESSAGES, "GeneralInfoSection_labelProduct")).widget)
                .highlight(Widgets.textInControl(section, "ProductCmptType2RefControl").widget)
                .save(language, Images.COVERAGE_CONFIGURED_INFO);
        editors.restore(coverage);
    }

    /**
     * "Definieren wir die Beziehung zwischen HausratProdukt und HausratGrunddeckungstyp in
     * Faktor-IPS."
     */
    @Test
    @Order(6)
    void productAssociation() {
        SWTBotEditor editor = bot.editorByTitle(language.productName());
        editor.show();
        SWTBotShell dialog = editors.newPart(editors.associationsSection());
        Widgets.visitAllTabs(dialog.widget);

        SWTBotText target = Widgets.textInControl(dialog.widget, "RefControl");
        waits.forUi();
        target.setFocus();
        fields.enter(target, language.ipsPackageName() + '.' + language.coverageTypeName());
        dialog.bot().comboBoxWithLabel(Texts.message(CORE_UI, PRODUCT_TYPE_MESSAGES, "AssociationEditDialog_typeLabel"))
                .setSelection(Texts.enumName("org.faktorips.devtools.model",
                        "org.faktorips.devtools.model.type.AssociationType", "AGGREGATION"));
        editors.deselectChangingOverTime(dialog, PRODUCT_TYPE_MESSAGES, "AssociationEditDialog_changeOverTimeCheckbox");
        fields.enter(fields.field(dialog, PRODUCT_TYPE_MESSAGES, "AssociationEditDialog_roleSingularLabel"),
                language.coverageTypeName());
        fields.enter(fields.field(dialog, PRODUCT_TYPE_MESSAGES, "AssociationEditDialog_minCardLabel"), "1");
        fields.enter(fields.field(dialog, PRODUCT_TYPE_MESSAGES, "AssociationEditDialog_maxCardLabel"), "1");
        dialogs.focusOk(dialog);

        shots.andOk(dialog, Images.PRODUCT_ASSOCIATION_DIALOG);
        editor.save();
    }

    /**
     * "... fügen wir zunächst ein neues Attribut vorschlagVersSummeProQm vom Typ Money zur Klasse
     * HausratProdukt hinzu"
     */
    @Test
    @Order(7)
    void proposedSumInsuredPerSqm() {
        SWTBotEditor editor = bot.editorByTitle(language.productName());
        editor.show();
        editors.addProductAttribute(language.proposedSumInsuredPerSqmAttribute(), "Money", null);
        editors.save(editor);
    }

    /**
     * "Passen Sie den Sourcecode in der Klasse HausratVertrag wie folgt an" - the proposal now
     * comes from the product.
     */
    @Test
    @Order(8)
    void proposedSumInsuredFromProduct() {
        Sources.replaceUserCode(language, language.policyCmptTypeName(),
                "public Money get" + Widgets.capitalize(language.proposedSumInsuredAttribute()) + "()", Template.of("""
                        ${Product} prod = get${Product}();
                        if (prod == null) {
                            return Money.NULL;
                        }
                        return prod.get${PerSqm}().multiply(${livingSpace});
                        """)
                        .with("Product", language.productName())
                        .with("PerSqm", Widgets.capitalize(language.proposedSumInsuredPerSqmAttribute()))
                        .with("livingSpace", language.livingSpaceAttribute()));
        waits.forBuild();
        Sources.assertNoJavaErrors(language);
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        PRODUCT_TYPE_EDITOR(Part.MODELING, "115hausratprodukt", "en116editor-product-classes"),
        PRODUCT_ATTRIBUTE_DIALOG(Part.MODELING, "116hausratprodukt-attribute", "en117edit-attribute"),
        CONTRACT_CONFIGURED_INFO(Part.MODELING, "118vertrag-mit-produkt", "en118home-contract-information"),
        PAYMENT_MODE_CONFIGURED(Part.MODELING, "119zahlweise-attribut", "en119edit-attribute-payment-methode"),
        COVERAGE_CONFIGURED_INFO(Part.MODELING, "120grunddeckung", "en120HomeBaseCoverage"),
        PRODUCT_ASSOCIATION_DIALOG(Part.MODELING, "121grunddeckungstypen-beziehung",
                "en121relationship-product-classes");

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
