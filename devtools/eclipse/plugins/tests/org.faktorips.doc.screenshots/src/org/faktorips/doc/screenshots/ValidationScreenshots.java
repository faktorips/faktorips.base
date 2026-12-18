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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCheckBox;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;
import org.faktorips.devtools.model.IIpsModel;
import org.faktorips.devtools.model.ipsobject.ILabel;
import org.faktorips.devtools.model.pctype.IPolicyCmptType;
import org.faktorips.devtools.model.pctype.IPolicyCmptTypeAttribute;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Texts;
import org.faktorips.doc.screenshots.common.Timing;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Waits;
import org.faktorips.doc.screenshots.common.Widgets;
import org.faktorips.doc.screenshots.common.Workbench;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial part 3 "Validierung" / "Validation" (30_validierung, images 302 to 306): the
 * validation rule of the living space that checks the value set, and the independent rule of the
 * zip code.
 */
@Order(Chapters.VALIDATION)
class ValidationScreenshots extends ChapterScreenshots {

    /**
     * "Öffnen Sie per Doppelklick auf das Attribut wohnflaeche den Dialog Attribut bearbeiten,
     * Reiter Validierungsregel".
     */
    @Test
    @Order(1)
    void valueSetRule() {
        explorers.openPerspective(Workbench.JAVA_PERSPECTIVE);
        ValidationRule rule = livingSpaceRule();
        SWTBotEditor editor = editors.openContractEditor();
        SWTBotShell dialog = editors.editPart(editors.attributesSection(), language.livingSpaceAttribute());
        Widgets.visitAllTabs(dialog.widget);
        dialog.bot().tabItem(Texts.message(CORE_UI, ATTRIBUTE_MESSAGES, "AttributeEditDialog_validationRuleTitle"))
                .activate();
        SWTBotCheckBox activate = dialog.bot()
                .checkBox(
                        Texts.message(CORE_UI, ATTRIBUTE_MESSAGES, "AttributeEditDialog_labelActivateValidationRule"));
        activate.select();
        waits.forUi();
        // only the top of the page, as in the tutorial
        shots.upTo(dialog, activate.widget, 12, Images.RULE_IN_ATTRIBUTE);

        fillRule(dialog, rule);
        shots.andOk(dialog, Images.RULE_LIVING_SPACE);
        editors.save(editor);
    }

    /**
     * "... und implementieren Sie die Methode: ersetzen Sie im markierten Bereich die
     * null-Parameter"
     */
    @Test
    @Order(2)
    void valueSetRuleCode() {
        waits.forBuild();
        ValidationRule rule = livingSpaceRule();
        String attribute = Widgets.capitalize(language.livingSpaceAttribute());
        Sources.replaceUserCode(language, language.policyCmptTypeName(), "protected boolean " + rule.name() + "(",
                Template.of("""
                        ml.add(createMessageForRule${Rule}(context, get${Attribute}(),
                            getAllowedValuesFor${Attribute}()));
                        """)
                        .with("Rule", Widgets.capitalize(rule.name()))
                        .with("Attribute", attribute));
        waits.forBuild();
        Sources.assertNoJavaErrors(language);
    }

    /**
     * "Legen Sie über den Button Neu... im Abschnitt Regeln eine weitere Regel an" (images 304,
     * 305).
     */
    @Test
    @Order(3)
    void independentRule() {
        ValidationRule rule = zipcodeRule();
        SWTBotEditor editor = editors.openContractEditor();
        editors.openBehaviourPage(editor);
        SWTBotShell dialog = editors.newPart(Texts.message(CORE_UI, ATTRIBUTE_MESSAGES, "RulesSection_title"));
        waits.forUi();
        shots.of(dialog, Images.NEW_RULE);

        fillRule(dialog, rule);
        // "Wechseln Sie auf den Reiter Geprüfte Attribute und tragen Sie das Attribut plz ein."
        dialog.bot().tabItem(Texts.message(CORE_UI, ATTRIBUTE_MESSAGES, "RuleEditDialog_attrTitle")).activate();
        waits.forUi();
        SWTBotTable attributes = dialog.bot().table();
        dialog.bot().button(Texts.message(CORE_UI, "org.faktorips.devtools.core.ui.controls.Messages",
                "EditTableControlUIBuilder_AddButtonLabel")).click();
        waits.forUi();
        // the new row is already in edit mode
        Widgets.cellEditorOf(attributes).setText(language.zipcodeAttribute());
        attributes.setFocus();
        waits.forUi();
        layout.resizeTo(dialog, 511, 520);
        shots.andOk(dialog, Images.RULE_ZIPCODE);
        editors.save(editor);
    }

    /** "Faktor-IPS hat die Methode pruefePlz() generiert, deren Rumpf wir nun implementieren." */
    @Test
    @Order(4)
    void independentRuleCode() {
        waits.forBuild();
        String rule = zipcodeRule().name();
        String zipcode = language.zipcodeAttribute();
        Sources.replaceUserCode(language, language.policyCmptTypeName(), "protected boolean " + rule + "(",
                Template.of("""
                        if (${zipcode} != null && !${zipcode}.matches("\\\\d{5}")) {
                            ml.add(createMessageForRule${Rule}(context, ${zipcode}));
                        }
                        return CONTINUE_VALIDATION;
                        """)
                        .with("zipcode", zipcode)
                        .with("Rule", Widgets.capitalize(rule)));
        waits.forBuild();
        Sources.assertNoJavaErrors(language);
    }

    /**
     * "Fügen Sie die Abhängigkeit in der pom.xml des Projekts Hausratprodukte hinzu": the artifact
     * faktorips-testsupport with the Hamcrest matchers for the tests of the rules.
     */
    @Test
    @Order(5)
    void testsupportDependency() throws IOException, CoreException {
        Path pom = Path.of(System.getProperty("tutorial.dir", "target/tutorial"))
                .resolve(language.productsProjectName()).resolve("pom.xml").toAbsolutePath();
        String text = Files.readString(pom, StandardCharsets.UTF_8);
        String dependency = """
                <dependency>
                    <groupId>org.faktorips</groupId>
                    <artifactId>faktorips-testsupport</artifactId>
                    <version>${faktorips.version}</version>
                    <scope>test</scope>
                </dependency>
                """.indent(8).stripTrailing();
        int index = text.indexOf("<dependencies>") + "<dependencies>".length();
        Files.writeString(pom, text.substring(0, index) + "\n" + dependency + text.substring(index),
                StandardCharsets.UTF_8);
        ResourcesPlugin.getWorkspace().getRoot().getProject(language.productsProjectName()).getFile("pom.xml")
                .refreshLocal(IResource.DEPTH_ZERO, null);
    }

    /**
     * "Auf dem Reiter Validierungsregel aktivieren Sie die Option Generische Validierung ... Label
     * Versicherungssumme" (306).
     */
    @Test
    @Order(6)
    void genericValidation() {
        SWTBotEditor editor = editors.openContractEditor();
        SWTBotShell dialog = editors.editPart(editors.attributesSection(), language.sumInsuredAttribute());
        Widgets.visitAllTabs(dialog.widget);
        dialog.bot().tabItem(Texts.message(CORE_UI, ATTRIBUTE_MESSAGES, "AttributeEditDialog_validationRuleTitle"))
                .activate();
        dialog.bot().checkBox(Texts.message(CORE_UI, ATTRIBUTE_MESSAGES, "AttributeEditDialog_labelGenericValidation"))
                .select();
        waits.forUi();
        shots.upTo(dialog, dialog.bot()
                .checkBox(Texts.message(CORE_UI, ATTRIBUTE_MESSAGES,
                        "AttributeEditDialog_labelGenericValidation")).widget,
                12, Images.GENERIC_VALIDATION);
        dialogs.ok(dialog);
        // "tragen Sie im Bereich Labels das Label Versicherungssumme ein": the label table of the
        // dialog does not
        // keep what SWTBot types into it, so the label is set in the model
        UIThreadRunnable.syncExec(() -> {
            IPolicyCmptType type = IIpsModel.get().getIpsProject(language.projectName())
                    .findPolicyCmptType(language.qualifiedPolicyCmptTypeName());
            IPolicyCmptTypeAttribute attribute = type.getPolicyCmptTypeAttribute(language.sumInsuredAttribute());
            // a second label of the same language makes the identifiers of the attribute not
            // unique, and the
            // error dialog of Faktor-IPS then blocks the end of the test run
            ILabel label = attribute.getLabels().stream()
                    .filter(existing -> language.locale().equals(existing.getLocale())).findFirst()
                    .orElseGet(() -> {
                        ILabel created = attribute.newLabel();
                        created.setLocale(language.locale());
                        return created;
                    });
            label.setValue(sumInsuredLabel());
        });
        editors.save(editor);
    }

    private static boolean isEditable(SWTBotText text) {
        return UIThreadRunnable.syncExec(() -> text.widget.getEditable() && text.widget.getEnabled());
    }

    /** "Name, Code, Schweregrad und Meldungstext" of a rule dialog. */
    private void fillRule(SWTBotShell dialog, ValidationRule rule) {
        fields.enter(
                Widgets.textAfterLabel(dialog.widget,
                        Texts.message(CORE_UI, ATTRIBUTE_MESSAGES, "RuleEditDialog_labelName"), 1),
                rule.name());
        // the code is derived from the name unless the check box is cleared
        SWTBotCheckBox derived = dialog.bot().checkBox(
                Texts.message(CORE_UI, ATTRIBUTE_MESSAGES, "RuleEditDialog_MessageCodeDerivedFromName_CheckboxLabel"));
        if (derived.isChecked()) {
            derived.deselect();
        }
        SWTBotText code = Widgets.textAfterLabel(dialog.widget,
                Texts.message(CORE_UI, ATTRIBUTE_MESSAGES, "RuleEditDialog_labelCode"), 1);
        Waits.retry("The field of the code stays read-only", () -> {
            if (isEditable(code)) {
                return true;
            }
            Timing.retryPause();
            return false;
        });
        fields.enter(code, rule.code());
        fields.enter(dialog.bot().textInGroup(Texts.message(CORE_UI, ATTRIBUTE_MESSAGES, "RuleEditDialog_groupText")),
                rule.message());
    }

    // ---------------------------------------------------------------- the names of this chapter

    /** The rule that checks the living space against its value set. */
    private ValidationRule livingSpaceRule() {
        return language.choose(
                new ValidationRule("pruefeWohnflaeche", "HRV-WOHNFLAECHE",
                        "Die Wohnfläche {wohnflaeche} liegt nicht im erlaubten Bereich {erlaubterBereich}."),
                new ValidationRule("checkLivingSpace", "HC-LIVINGSPACE",
                        "The living space {livingSpace} is not within the permitted range {permittedRange}."));
    }

    /** The rule that checks that the zip code has five digits. */
    private ValidationRule zipcodeRule() {
        return language.choose(
                new ValidationRule("pruefePlz", "HRV-PLZ",
                        "Die Postleitzahl {plz} muss aus genau fünf Ziffern bestehen."),
                new ValidationRule("checkZipcode", "HC-ZIPCODE",
                        "The zip code {zipcode} must consist of exactly five digits."));
    }

    /** The label of the sum insured that the messages of the generic validation use. */
    private String sumInsuredLabel() {
        return language.choose("Versicherungssumme", "Sum Insured");
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        RULE_IN_ATTRIBUTE(Part.VALIDATION, "302regel-im-attributdialog", "302rule-in-attribute-dialog"),
        RULE_LIVING_SPACE(Part.VALIDATION, "303regel-wohnflaeche", "303rule-living-space"),
        NEW_RULE(Part.VALIDATION, "304neue-validierungsregel", "304new-validation-rule"),
        RULE_ZIPCODE(Part.VALIDATION, "305regel-plz", "305rule-zipcode"),
        GENERIC_VALIDATION(Part.VALIDATION, "306generische-validierung", "306generic-validation");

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

    /** A validation rule of the contract. */
    record ValidationRule(String name, String code, String message) {
    }
}
