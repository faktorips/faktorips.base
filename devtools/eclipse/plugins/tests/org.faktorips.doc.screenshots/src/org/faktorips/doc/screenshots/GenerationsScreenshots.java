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
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Date;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCheckBox;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotRootMenu;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.faktorips.devtools.core.IpsPlugin;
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
import org.faktorips.doc.screenshots.common.TutorialLanguage;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Waits;
import org.faktorips.doc.screenshots.common.Widgets;
import org.faktorips.doc.screenshots.common.Workbench;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial part 2, chapter "Generationen" / "Generations"
 * (20_verwendung-von-tabellen-und-formeln/04a_generationen.adoc, images 213 to 217): a new
 * generation of the product HR-Optimal, and a new coverage that is copied from an existing one and
 * assigned to that generation.
 */
@Order(Chapters.GENERATIONS)
class GenerationsScreenshots extends ChapterScreenshots {

    private static final String DEEP_COPY_MESSAGES = "org.faktorips.devtools.core.ui.wizards.deepcopy.Messages";
    private static final String ACTION_MESSAGES = "org.faktorips.devtools.core.ui.actions.Messages";

    /**
     * "Tragen Sie das Datum ein, ab dem die neue Generation gültig sein soll": the first day of the
     * month half a year after {@link TutorialLanguage#month()} (January, so July): insurers do not
     * publish new products every month. The tutorial text computes the same dates in its pom.xml.
     */
    private static final LocalDate VALID_FROM = TutorialLanguage.month().plusMonths(6).atDay(1);

    /**
     * "Öffnen Sie das Kontextmenü und wählen Sie Faktor-IPS > Neue Generation erzeugen..." (image
     * 213) and the wizard.
     */
    @Test
    @Order(1)
    void newGeneration() {
        explorers.openPerspective(Workbench.PRODUCT_DEFINITION_PERSPECTIVE);
        SWTBotTreeItem item = productNode(language.productsPackage(), language.productName(true));
        item.select();
        SWTBotRootMenu menu = item.contextMenu();
        waits.forUi();
        String prefix = Widgets.textBeforeParameter(
                Texts.message(CORE_UI, ACTION_MESSAGES, "CreateNewGenerationAction_title"));
        String entry = menu.menuItems().stream().filter(text -> text.startsWith(prefix)).findFirst()
                .orElseThrow(() -> new IllegalStateException("No '" + prefix + "...' in " + menu.menuItems()));
        // image 213 shows the menu of the product file in the Package Explorer, where the entries
        // are in a submenu
        explorers.openPerspective(Workbench.JAVA_PERSPECTIVE);
        explorers.packageExplorer().show();
        SWTBotTreeItem productFile = explorers.findNode(
                new SWTBotTreeItem[] { explorers.node(explorers.packageExplorer(), language.productsProjectName(),
                        language.productsSourceFolder()) },
                Creation.productCmptTitle(language.productName(true)) + ".ipsproduct");
        assertNotNull(productFile, "No product file of " + language.productName(true) + " in the Package Explorer");
        shots.contextMenu(productFile, 800, 800, Images.GENERATION_MENU, "Faktor-IPS", entry);
        explorers.openPerspective(Workbench.PRODUCT_DEFINITION_PERSPECTIVE);
        item = productNode(language.productsPackage(), language.productName(true));
        item.select();
        item.contextMenu(entry).click();
        SWTBotShell wizard = waits.forDialog();

        enterValidFrom(wizard);
        // "Aktivieren Sie außerdem die Checkbox Bestehende Anpassungsstufen möglichst kopieren."
        Widgets.checkBoxStartingWith(wizard.widget, Widgets.textBeforeParameter(
                Texts.message(CORE_UI, DEEP_COPY_MESSAGES, "SourcePage_labelCheckboxCopyExistingGenerations")))
                .select();
        // the contents of the tables are copied, not referenced, as the tutorial says
        SWTBotCheckBox copyTables = Widgets.checkBoxStartingWith(wizard.widget,
                Texts.message(CORE_UI, DEEP_COPY_MESSAGES, "SourcePage_labelRadioBtnCopyTableContents"));
        copyTables.select();
        waits.forUi();
        waits.untilEnabled(wizard, IDialogConstants.NEXT_LABEL);
        layout.widenTo(wizard, 1000);
        Waits.retry(() -> "The checkbox '" + copyTables.getText() + "' is not checked", () -> {
            if (!copyTables.isChecked()) {
                copyTables.click();
                waits.forUi();
            }
            return copyTables.isChecked();
        });
        shots.of(wizard, Images.GENERATION_WIZARD);
        dialogs.next(wizard);
        dialogs.finish(wizard);
    }

    /**
     * "Markieren Sie den Baustein HRD-Fahrraddiebstahl, Kontextmenü Faktor-IPS > Kopiere
     * Produkt..." (image 216).
     */
    @Test
    @Order(2)
    void copyCoverage() {
        SWTBotTreeItem item = productNode(language.coveragesPackage(), language.extraCoverageProductNames().get(0));
        item.select();
        item.contextMenu(Texts.message(CORE_UI, ACTION_MESSAGES, "IpsDeepCopyAction_name")).click();
        SWTBotShell wizard = waits.forDialog();
        enterValidFrom(wizard);
        fields.enter(fields.field(wizard, DEEP_COPY_MESSAGES, "ReferenceAndPreviewPage_labelSearchPattern"),
                language.extraCoverageProductNames().get(0).replaceFirst("^HRD-", ""));
        fields.enter(fields.field(wizard, DEEP_COPY_MESSAGES, "ReferenceAndPreviewPage_labelReplacePattern"),
                waterBedProductName().replaceFirst("^HRD-", ""));
        // the copy belongs into the package of the coverages, not into the package of the first
        // coverage
        SWTBotText targetPackage = Widgets.textInControl(wizard.widget, "IpsPckFragmentRefControl");
        targetPackage.setText("");
        waits.forUi();
        fields.enter(targetPackage, language.coveragesPackage());
        waits.forUi();
        // the preview tree needs room for its rows, the rest of the page is shown as it fits
        layout.resizeTo(wizard, 986, 800);
        shots.of(wizard, Images.COPY_PRODUCT_WIZARD);
        dialogs.next(wizard);
        dialogs.finish(wizard);
    }

    /** "Öffnen Sie den neuen Baustein HRD-Wasserbett und passen Sie die Werte an." */
    @Test
    @Order(3)
    void waterBedValues() {
        String name = waterBedProductName();
        SWTBotEditor editor = openEditor(language.coveragesPackage(), generationTitle(name));
        SWTBotText label = Widgets.textAfterLabel(workbenchShell,
                Widgets.capitalize(language.extraCoverageNameAttribute()), 1);
        label.setText(waterBedLabel());
        fields.inEditorReformatted(
                Widgets.textAfterLabel(workbenchShell, Widgets.capitalize(language.extraCoverageFactorAttribute()), 1),
                label, language.number("0.02"));
        fields.inEditorReformatted(
                Widgets.textAfterLabel(workbenchShell, Widgets.capitalize(language.extraCoverageMaximumAttribute()), 1),
                label, "5000 EUR");
        editors.save(editor);
    }

    /**
     * "Ordnen Sie die Deckung der neuen Generation HR-Optimal zu ... Art der Beziehung
     * Obligatorisch" (image 217).
     */
    @Test
    @Order(4)
    void assignWaterBed() {
        String title = generationTitle(language.productName(true));
        SWTBotEditor editor = openEditor(language.productsPackage(), title);
        UIThreadRunnable.syncExec(() -> {
            IIpsProject project = IIpsModel.get().getIpsProject(language.productsProjectName());
            IProductCmpt product = project.findProductCmpt(language.productsPackage() + '.' + title);
            IProductCmptType productType = project
                    .findProductCmptType(language.ipsPackageName() + '.' + language.productName());
            String association = productType.getProductCmptTypeAssociations().stream()
                    .filter(a -> a.getTarget().endsWith(language.extraCoverageTypeName())).findFirst().get().getName();
            IProductCmptLink link = product.newLink(association);
            link.setTarget(language.coveragesPackage() + '.' + generationTitle(waterBedProductName()));
            link.setMinCardinality(1);
            link.setMaxCardinality(1);
            link.setDefaultCardinality(1);
        });
        waits.forUi();
        editors.save(editor);
        Control links = Widgets.sectionByTitle(workbenchShell, Texts.message(CORE_UI,
                "org.faktorips.devtools.core.ui.editors.productcmpt.Messages", "PropertiesPage_relations"));
        SWTBotTree tree = editor.bot().tree();
        SWTBotTreeItem[] groups = tree.getAllItems();
        SWTBotTreeItem coverages = groups[groups.length - 1].expand();
        coverages.getNode(coverages.getItems().length - 1).select();
        waits.forUi();
        // wide enough for the names of the products
        editors.maximize(editor);
        Screenshot.of(links).save(language, Images.GENERATION_LINKS);
        editors.restore(editor);
    }

    /** The title of the product component that is valid from the date of the new generation. */
    private String generationTitle(String name) {
        return name + " " + YearMonth.from(VALID_FROM);
    }

    /** "Open the product component with a double click in the Product Definition Explorer." */
    private SWTBotEditor openEditor(String ipsPackage, String title) {
        explorers.node(bot.viewById(Workbench.PRODUCT_EXPLORER), language.productsProjectName(),
                language.productsSourceFolder(),
                ipsPackage, title).doubleClick();
        SWTBotEditor editor = bot.editorByTitle(title);
        editor.show();
        return editor;
    }

    private SWTBotTreeItem productNode(String ipsPackage, String name) {
        return explorers.node(bot.viewById(Workbench.PRODUCT_EXPLORER), language.productsProjectName(),
                language.productsSourceFolder(), ipsPackage, Creation.productCmptTitle(name));
    }

    /** "Das Feld Gültig ab:" of the wizards. */
    private void enterValidFrom(SWTBotShell wizard) {
        String date = IpsPlugin.getDefault().getIpsPreferences().getDateFormat()
                .format(Date.from(VALID_FROM.atStartOfDay(ZoneId.systemDefault()).toInstant()));
        SWTBotText validFrom = Widgets.textAfterLabel(wizard.widget,
                Texts.message(CORE_UI, DEEP_COPY_MESSAGES, "ReferenceAndPreviewPage_labelValidFrom"), 1);
        fields.enter(validFrom, date);
    }

    // ---------------------------------------------------------------- the names of this chapter

    /**
     * The name of the water bed coverage product (without the effective date), copied from the
     * bicycle theft.
     */
    private String waterBedProductName() {
        return language.choose("HRD-Wasserbett", "WaterBed");
    }

    /** The name (the first attribute) of the water bed coverage. */
    private String waterBedLabel() {
        return language.choose("Wasserbett", "Water Bed");
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        GENERATION_MENU(Part.TABLES_AND_FORMULAS, "213generation-kontextmenue", "en213-generation-context-menu"),
        GENERATION_WIZARD(Part.TABLES_AND_FORMULAS, "214generation-zusammenstellen", "en214-generation-configure"),
        COPY_PRODUCT_WIZARD(Part.TABLES_AND_FORMULAS, "216produkt-kopieren-wasserbett", "en216-copy-product-waterbed"),
        GENERATION_LINKS(Part.TABLES_AND_FORMULAS, "217wasserbett-zuordnung", "en217-waterbed-assignment");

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
