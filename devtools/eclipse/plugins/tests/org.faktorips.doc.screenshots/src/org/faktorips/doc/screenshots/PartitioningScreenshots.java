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
import static org.faktorips.doc.screenshots.common.Texts.PARTS_MESSAGES;
import static org.faktorips.doc.screenshots.common.Texts.TYPE_MESSAGES;
import static org.faktorips.doc.screenshots.common.Texts.TYPE_WIZARD_MESSAGES;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCheckBox;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCombo;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.Creation.CompositionImages;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Screenshot;
import org.faktorips.doc.screenshots.common.Texts;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Widgets;
import org.faktorips.doc.screenshots.common.Workbench;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial part "Partitioning of models" (60_partitionierung-von-modellen /
 * 61_partitioning-of-models): a base model with the classes of all lines of business, and a model
 * of the line "home contents" that uses it. The two projects are created by the Maven archetype
 * like the projects of the first part; the only text edit is the dependency in the pom.xml,
 * everything in the models is done with the wizards and editors of Faktor-IPS.
 */
@Order(Chapters.PARTITIONING)
class PartitioningScreenshots extends ChapterScreenshots {

    private static final String PCTYPE_WIZARD_MESSAGES = "org.faktorips.devtools.core.ui.wizards.policycmpttype.Messages";
    private static final String PCTYPE_MESSAGES = "org.faktorips.devtools.core.ui.editors.pctype.Messages";
    private static final String BASE_MODEL_PACKAGE_PATH = "org/faktorips/tutorial/model";

    /**
     * "Um im Hausratmodell ... fügen wir in der pom.xml des Hausratmodells eine Maven-Abhängigkeit
     * auf das Grundmodell hinzu". The projects of the chapters before are closed first.
     */
    @Test
    @Order(1)
    void importProjects() throws IOException, CoreException {
        // the new projects are independent of the ones of the chapters before: their editors would
        // be mistaken for
        // the editors of the new types with the same name
        bot.closeAllEditors();
        for (IProject earlier : ResourcesPlugin.getWorkspace().getRoot().getProjects()) {
            earlier.close(null);
        }
        Path pom = Path.of(System.getProperty("tutorial.dir", "target/tutorial"))
                .resolve(lineModelProjectName()).resolve("pom.xml").toAbsolutePath();
        assertTrue(pom.toFile().isFile(), "The archetype did not create " + pom);
        String text = Files.readString(pom, StandardCharsets.UTF_8);
        assertTrue(text.contains("<dependencies>"), "The pom.xml of the archetype has no dependencies:\n" + text);
        int index = text.indexOf("<dependencies>") + "<dependencies>".length();
        String dependency = """
                <dependency>
                    <groupId>org.faktorips.tutorial</groupId>
                    <artifactId>%s</artifactId>
                    <version>${project.version}</version>
                </dependency>
                """.formatted(baseModelProjectName()).indent(8).stripTrailing();
        Files.writeString(pom, text.substring(0, index) + "\n" + dependency + text.substring(index),
                StandardCharsets.UTF_8);

        explorers.importMavenProject(baseModelProjectName(), null);
        explorers.importMavenProject(lineModelProjectName(), null);
    }

    /**
     * "Das Modell wird gemäß dem folgenden UML-Diagramm modelliert": the abstract contract and
     * coverage.
     */
    @Test
    @Order(2)
    void baseModel() {
        String contract = baseContractName();
        String coverage = baseCoverageSuperName();
        newType(baseModelProjectName(), contract, null, true, baseProductName(), null);
        newType(baseModelProjectName(), coverage, null, true, baseCoverageSuperTypeName(), null);

        SWTBotEditor editor = openType(baseModelProjectName(), contract);
        editors.openPropertiesPage(editor);
        creation.compositionWithInverse(coverage, "0", "*", baseCoverageRole(), baseCoverageRolePlural(),
                CompositionImages.NONE);
        editors.save(editor);
    }

    /**
     * "Für HausratVertrag sieht das im Dialog wie folgt aus": the supertype is the contract of the
     * base model.
     */
    @Test
    @Order(3)
    void inheritance() {
        explorers.openPerspective(Workbench.JAVA_PERSPECTIVE);
        newType(lineModelProjectName(), language.policyCmptTypeName(), baseContractName(), false,
                language.productName(), Images.PARTITION_INHERITANCE);
        newType(lineModelProjectName(), language.baseCoverageName(), baseCoverageSuperName(), false,
                language.coverageTypeName(), null);
        // the extra coverage of the UML diagram "Hausratmodell" inherits from the coverage as well
        newType(lineModelProjectName(), language.extraCoverageName(), baseCoverageSuperName(), false,
                language.extraCoverageTypeName(), null);
    }

    /**
     * The composition between the contract and the coverage of the line: a relation of its own, as
     * in the tutorial.
     */
    @Test
    @Order(4)
    void lineAssociation() {
        SWTBotEditor editor = openType(lineModelProjectName(), language.policyCmptTypeName());
        editors.openPropertiesPage(editor);
        creation.compositionWithInverse(language.baseCoverageName(), "1", "1", language.baseCoverageName(), null,
                CompositionImages.NONE);
        creation.compositionWithInverse(language.extraCoverageName(), "0", "*", language.extraCoverageName(),
                language.extraCoveragePluralName(), CompositionImages.NONE);
        editors.save(editor);
    }

    /**
     * "Um die Beziehung Vertrag–Deckung als abgeleitete Vereinigung zu markieren, ... haken Sie die
     * Checkbox an".
     */
    @Test
    @Order(5)
    void derivedUnion() {
        SWTBotEditor editor = openType(baseModelProjectName(), baseContractName());
        editors.openPropertiesPage(editor);
        SWTBotShell dialog = editors.editPart(editors.associationsSection(), baseCoverageRole());
        SWTBotCheckBox derivedUnion = dialog.bot()
                .checkBox(Texts.message(CORE_UI, PCTYPE_MESSAGES, "AssociationDerivedUnionGroup_labelIsDerivedUnion"));
        derivedUnion.select();
        waits.forUi();
        dialogs.focusOk(dialog);
        // only the line that the reader has to check
        Screenshot.ofShell(dialog.widget)
                .highlight(derivedUnion.widget)
                .save(language, Images.PARTITION_DERIVED_UNION);
        dialogs.ok(dialog);
        editors.save(editor);
        waits.forBuild();
        // The merge tool of the code generator (JMerge) cannot turn methods that were generated
        // with a body into
        // abstract ones: the getters of the association keep their bodies (FIPS-6252). The tutorial
        // says so, and the
        // bodies are removed by hand.
        int corrected = Sources.removeBodiesOfAbstractMethods(baseModelProjectName(), BASE_MODEL_PACKAGE_PATH,
                baseContractName())
                + Sources.removeBodiesOfAbstractMethods(baseModelProjectName(), BASE_MODEL_PACKAGE_PATH,
                        baseCoverageSuperName());
        assertTrue(corrected == 3, "Expected the three methods that the derived union makes abstract, corrected "
                + corrected);
        waits.forBuild();
    }

    /**
     * "Daraufhin markieren Sie die Beziehungen im Hausratmodell als Teilmenge dieser abgeleiteten
     * Vereinigung."
     */
    @Test
    @Order(6)
    void subsetOfDerivedUnion() {
        waits.forBuild();
        SWTBotEditor editor = openType(lineModelProjectName(), language.policyCmptTypeName());
        editors.openPropertiesPage(editor);
        markAsSubset(language.baseCoverageName(), true);
        markAsSubset(language.extraCoverageName(), false);
        editors.save(editor);
    }

    /** The association is a subset of the derived union of the base model; only the first one is in the images. */
    private void markAsSubset(String association, boolean withImage) {
        SWTBotShell dialog = editors.editPart(editors.associationsSection(), association);
        SWTBotCheckBox subset = dialog.bot().checkBox(
                Texts.message(CORE_UI, PCTYPE_MESSAGES,
                        "AssociationDerivedUnionGroup_labelDefinesSubsetOfDerivedUnion"));
        subset.select();
        waits.forUi();
        SWTBotCombo candidates = dialog.bot().comboBoxWithLabel(
                Texts.message(CORE_UI, PCTYPE_MESSAGES, "AssociationDerivedUnionGroup_labelSubsetTextField"));
        assertTrue(Arrays.asList(candidates.items()).contains(baseCoverageRole()),
                () -> "The derived union " + baseCoverageRole() + " is not offered, only "
                        + Arrays.toString(candidates.items()));
        candidates.setSelection(baseCoverageRole());
        waits.forUi();
        dialogs.focusOk(dialog);
        if (withImage) {
            // the checkbox and the selection of the derived union
            Screenshot.ofShell(dialog.widget)
                    .highlight(subset.widget, candidates.widget)
                    .save(language, Images.PARTITION_DERIVED_UNION_SUBSET);
        }
        dialogs.ok(dialog);
    }

    /** "Konkrete und Abstrakte Methode in Deckung anlegen" (2 images). */
    @Test
    @Order(7)
    void coverageMethods() {
        SWTBotEditor editor = openType(baseModelProjectName(), baseCoverageSuperName());
        editors.openBehaviourPage(editor);

        SWTBotShell concrete = editors.newPart(editors.methodsSection());
        fields.enter(fields.field(concrete, TYPE_MESSAGES, "MethodEditDialog_labelName"),
                language.computeAnnualBasePremiumMethod());
        dialogs.focusOk(concrete);
        layout.resizeTo(concrete, 520, 530);
        shots.andOk(concrete, Images.PARTITION_METHOD_CONCRETE);

        SWTBotShell abstractMethod = editors.newPart(editors.methodsSection());
        fields.enter(fields.field(abstractMethod, TYPE_MESSAGES, "MethodEditDialog_labelName"),
                language.computeAnnualBasePremiumMethod() + "Internal");
        fields.datatype(abstractMethod, "Money");
        SWTBotCheckBox isAbstract = abstractMethod.bot()
                .checkBox(Texts.message(CORE_UI, TYPE_MESSAGES, "MethodEditDialog_labelAbstract"));
        isAbstract.select();
        waits.forUi();
        dialogs.focusOk(abstractMethod);
        // the checkbox and the result type, which becomes abstract with it
        layout.resizeTo(abstractMethod, 520, 530);
        Screenshot.ofShell(abstractMethod.widget)
                .highlight(isAbstract.widget, Widgets.textInControl(abstractMethod.widget, "DatatypeRefControl").widget)
                .save(language, Images.PARTITION_METHOD_ABSTRACT);
        dialogs.ok(abstractMethod);
        editors.save(editor);
    }

    /**
     * The coverage of the line of business has to implement the abstract method of the base model,
     * otherwise the generated class does not compile: "Überschreiben..." in the section Methoden of
     * the page Verhalten. The abstract method is already selected in the dialog.
     */
    @Test
    @Order(8)
    void implementAbstractMethod() {
        // "In den spartenspezifischen Deckungsklassen": both coverages of the line
        implementAbstractMethod(language.baseCoverageName());
        implementAbstractMethod(language.extraCoverageName());
    }

    private void implementAbstractMethod(String coverage) {
        SWTBotEditor editor = openType(lineModelProjectName(), coverage);
        editors.openBehaviourPage(editor);
        Widgets.buttonInSection(workbenchShell, editors.methodsSection(),
                Texts.message(CORE_UI, PARTS_MESSAGES, "IpsPartsComposite_override")).click();
        SWTBotShell dialog = waits.forDialog();
        dialogs.ok(dialog);
        editors.save(editor);
        waits.forBuild();
    }

    // ---------------------------------------------------------------- helpers

    /**
     * The wizard "New policy component type" with an optional supertype, and the second page for
     * the product component type. The type is created in the model folder of the project.
     */
    private void newType(String project,
            String name,
            String supertype,
            boolean isAbstract,
            String productName,
            DocImage image) {
        explorers.packageExplorer().show();
        explorers.node(explorers.packageExplorer(), project, "model").select();
        SWTBotShell wizard = dialogs.openWizardFromToolbar("org.faktorips.devtools.actions.OpenNewPcTypeWizardAction");
        fields.enter(fields.field(wizard, OBJECT_WIZARD_MESSAGES, "IpsObjectPage_labelName"), name);
        if (supertype != null) {
            SWTBotText supertypeField = Widgets.textInControl(wizard.widget, "PcTypeRefControl");
            supertypeField.setFocus();
            fields.enter(supertypeField, supertype);
            wizard.bot().textWithLabel(Texts.message(CORE_UI, OBJECT_WIZARD_MESSAGES, "IpsObjectPage_labelName"))
                    .setFocus();
        }
        // a type without a supertype is configurable by product components only if the box is
        // checked; the
        // second page for the product component type needs it
        SWTBotCheckBox configurable = wizard.bot().checkBox(
                Texts.message(CORE_UI, PCTYPE_WIZARD_MESSAGES, "NewPcTypePage_configuredByProductCmptType"));
        if (!configurable.isChecked()) {
            configurable.select();
        }
        if (isAbstract) {
            wizard.bot().checkBox(Texts.message(CORE_UI, TYPE_WIZARD_MESSAGES, "NewTypePage_check_abstract")).select();
        }
        waits.forUi();
        waits.untilEnabled(wizard, IDialogConstants.NEXT_LABEL);
        if (image != null) {
            shots.of(wizard, image);
        }
        dialogs.next(wizard);
        fields.enter(fields.field(wizard, OBJECT_WIZARD_MESSAGES, "IpsObjectPage_labelName"), productName);
        dialogs.finish(wizard);
        waits.forBuild();
    }

    private SWTBotEditor openType(String project, String type) {
        SWTBotTreeItem root = explorers.node(bot.viewById(Workbench.MODEL_EXPLORER), project, "model");
        SWTBotTreeItem item = TestCaseChapter.findNode(new SWTBotTreeItem[] { root }, type + ".ipspolicycmpttype");
        if (item == null) {
            TestCaseChapter.dumpTree(project, new SWTBotTreeItem[] { root }, "");
        }
        assertNotNull(item, "No " + type + " in the model explorer");
        item.doubleClick();
        SWTBotEditor editor = bot.editorByTitle(type);
        editor.show();
        return editor;
    }

    // ---------------------------------------------------------------- the names of this chapter

    /** The model project that all lines of business have in common. */
    private String baseModelProjectName() {
        return language.choose("Grundmodell", "BaseModel");
    }

    /** The model project of the line of business "home contents", it uses the base model. */
    private String lineModelProjectName() {
        return language.choose("HausratSparte", "HomeLine");
    }

    /** The abstract contract class of the base model. */
    private String baseContractName() {
        return language.choose("Vertrag", "Contract");
    }

    /** The abstract coverage class of the base model. */
    private String baseCoverageSuperName() {
        return language.choose("Deckung", "Coverage");
    }

    /** The product class that configures the contract of the base model. */
    private String baseProductName() {
        return language.choose("Produkt", "Product");
    }

    /** The product class that configures the coverage of the base model. */
    private String baseCoverageSuperTypeName() {
        return language.choose("Deckungstyp", "CoverageType");
    }

    /** The role of the coverages in the contract of the base model. */
    private String baseCoverageRole() {
        return language.choose("Deckung", "Coverage");
    }

    private String baseCoverageRolePlural() {
        return language.choose("Deckungen", "Coverages");
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        PARTITION_INHERITANCE(Part.PARTITIONING, "vererbung-hr-vertrag_de", "vererbung-hr-vertrag_en"),
        PARTITION_DERIVED_UNION(Part.PARTITIONING, "derived-union-definieren_de", "derived-union-definieren_en"),
        PARTITION_DERIVED_UNION_SUBSET(Part.PARTITIONING, "derived-union-definieren2_de",
                "derived-union-definieren2_en"),
        PARTITION_METHOD_CONCRETE(Part.PARTITIONING, "methode1-deckung_de", "methode1-deckung_en"),
        PARTITION_METHOD_ABSTRACT(Part.PARTITIONING, "methode2-deckung_de", "methode2-deckung_en");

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
