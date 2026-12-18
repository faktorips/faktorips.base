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
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.eclipse.swt.widgets.Control;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.exceptions.WidgetNotFoundException;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.faktorips.devtools.core.IpsPlugin;
import org.faktorips.devtools.core.IpsPreferences;
import org.faktorips.devtools.model.IIpsModel;
import org.faktorips.devtools.model.productcmpt.IProductCmpt;
import org.faktorips.devtools.model.productcmpt.IProductCmptLink;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.Creation;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Screenshot;
import org.faktorips.doc.screenshots.common.Texts;
import org.faktorips.doc.screenshots.common.Timing;
import org.faktorips.doc.screenshots.common.TutorialLanguage.EnumValue;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Waits;
import org.faktorips.doc.screenshots.common.Widgets;
import org.faktorips.doc.screenshots.common.Workbench;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial chapter "Definition der Hausratprodukte" / "Definition of the home contents
 * products" (06_hausratprodukte.adoc): the second project, the product definition perspective and
 * the two products with their base coverages.
 */
@Order(Chapters.PRODUCT_DEFINITION)
class ProductDefinitionScreenshots extends ChapterScreenshots {

    /**
     * "Damit die Änderungen in der pom.xml-Datei wirksam werden ..." and the import of the project.
     * The pom.xml is changed before the import, which has the same result as the update afterwards.
     */
    @Test
    @Order(1)
    void importProductsProject() throws IOException {
        Path pom = Path.of(System.getProperty("tutorial.dir", "target/tutorial"))
                .resolve(language.productsProjectName()).resolve("pom.xml").toAbsolutePath();
        assertTrue(pom.toFile().isFile(), "The archetype did not create " + pom);
        editPom(pom);
        explorers.importMavenProject(language.productsProjectName(), null);
    }

    /** The additions to the pom.xml as the tutorial lists them. */
    private void editPom(Path pom) throws IOException {
        String text = Files.readString(pom, StandardCharsets.UTF_8);
        String modelArtifact = language.projectName();
        String plugin = """
                <plugin>
                    <groupId>org.codehaus.mojo</groupId>
                    <artifactId>build-helper-maven-plugin</artifactId>
                    <version>3.6.0</version>
                    <executions>
                        <execution>
                            <id>add-source</id>
                            <phase>generate-sources</phase>
                            <goals>
                                <goal>add-source</goal>
                            </goals>
                            <configuration>
                                <sources>
                                    <source>${project.basedir}/src/main/resources</source>
                                </sources>
                            </configuration>
                        </execution>
                    </executions>
                </plugin>
                """;
        String dependencies = """
                <dependency>
                    <groupId>org.faktorips.tutorial</groupId>
                    <artifactId>%s</artifactId>
                    <version>${project.version}</version>
                </dependency>
                <dependency>
                    <groupId>org.junit.jupiter</groupId>
                    <artifactId>junit-jupiter-engine</artifactId>
                    <version>5.11.3</version>
                    <scope>test</scope>
                </dependency>
                <dependency>
                    <groupId>org.junit.platform</groupId>
                    <artifactId>junit-platform-runner</artifactId>
                    <version>1.11.3</version>
                    <scope>test</scope>
                </dependency>
                <dependency>
                    <groupId>jakarta.xml.bind</groupId>
                    <artifactId>jakarta.xml.bind-api</artifactId>
                    <version>4.0.0</version>
                </dependency>
                """.formatted(modelArtifact);
        assertTrue(text.contains("<plugins>") && text.contains("<dependencies>"),
                "The pom.xml of the archetype has no plugins or dependencies section:\n" + text);
        text = insertAfter(text, "<plugins>", plugin.indent(8).stripTrailing());
        text = insertAfter(text, "<dependencies>", dependencies.indent(8).stripTrailing());
        Files.writeString(pom, text, StandardCharsets.UTF_8);
    }

    private static String insertAfter(String text, String marker, String insertion) {
        int index = text.indexOf(marker) + marker.length();
        return text.substring(0, index) + "\n" + insertion + text.substring(index);
    }

    /** "Öffnen Sie nun zunächst die Produktdefinitionsperspektive ..." */
    @Test
    @Order(2)
    void productDefinitionPerspective() {
        bot.closeAllEditors();
        explorers.openPerspective(Workbench.PRODUCT_DEFINITION_PERSPECTIVE);
        bot.viewById(Workbench.PRODUCT_EXPLORER).show();
    }

    /**
     * "Zunächst legen wir zwei IPS-Packages an, eines für die Produkte und eines für die
     * Deckungen."
     */
    @Test
    @Order(3)
    void ipsPackages() {
        for (String name : new String[] { language.productsPackage(), language.coveragesPackage() }) {
            explorers.node(bot.viewById(Workbench.PRODUCT_EXPLORER), language.productsProjectName(),
                    language.productsSourceFolder()).select();
            dialogs.finish(creation.ipsPackageWizard(name));
        }
        SWTBotView explorer = bot.viewById(Workbench.PRODUCT_EXPLORER);
        SWTBotTree tree = explorer.bot().tree();
        tree.getTreeItem(language.productsProjectName()).expand().getNode(language.productsSourceFolder()).expand();
        Screenshot.of(Workbench.tabFolderOf(explorer)).bottomAtLastItemOf(tree.widget, 10)
                .save(language, Images.PRODUCTS_PACKAGES);
    }

    /** "Als erstes legen wir jetzt das Produkt HR-Optimal an." */
    @Test
    @Order(4)
    void newProduct() {
        creation.productCmpt(language.productsPackage(), productCmptTypeName(), language.productName(true),
                Images.NEW_PRODUCT_TYPE_CHOICE, Images.NEW_PRODUCT_NAME);
    }

    /**
     * "Produktbaustein-Editor für HR-Optimal" and the error message that the coverage is missing.
     */
    @Test
    @Order(5)
    void productEditorAndProblem() {
        productEditor(true);
        Screenshot.of(editors.page(
                Widgets.siblingAfterLabel(workbenchShell, label(language.productNameAttribute()), 0)))
                .save(language, Images.PRODUCT_EDITOR);

        SWTBotView problems = bot.viewById(Workbench.PROBLEMS);
        problems.show();
        // the error is shown, not only its group
        for (SWTBotTreeItem group : problems.bot().tree().getAllItems()) {
            group.expand();
        }
        waits.forUi();
        Screenshot.of(Workbench.tabFolderOf(problems)).save(language, Images.PRODUCT_PROBLEM);
    }

    /** "legen wir nun den Grunddeckungstyp für das Produkt an" */
    @Test
    @Order(6)
    void coverage() {
        creation.productCmpt(language.coveragesPackage(), language.coverageTypeName(), language.coverageName(true),
                null, null);
    }

    /**
     * "Ziehen Sie die HRD-Grunddeckung-Optimal aus dem Explorer auf den Knoten
     * HausratGrunddeckungstyp". Drag and drop between views cannot be operated with SWTBot, so the
     * link is created in the model and the editor shows it right away.
     */
    @Test
    @Order(7)
    void linkCoverage() {
        SWTBotEditor editor = productEditor(true);
        String associationName = language.coverageTypeName();
        String target = language.coveragesPackage() + '.' + Creation.productCmptTitle(language.coverageName(true));
        // the target of the drag: the node of the association in the section Relationships
        // (dragging itself cannot be
        // operated with SWTBot, so the link is created in the model after this image)
        Control associations = Widgets.sectionByTitle(workbenchShell, Texts.message(CORE_UI,
                "org.faktorips.devtools.core.ui.editors.productcmpt.Messages", "PropertiesPage_relations"));
        SWTBotTree linkTree = new SWTBotTree(Widgets.firstTreeIn(associations));
        SWTBotTreeItem dropTarget = linkTree.getAllItems()[0];
        for (SWTBotTreeItem node : linkTree.getAllItems()) {
            if (node.getText().startsWith(associationName)) {
                dropTarget = node;
            }
        }
        dropTarget.select();
        waits.forUi();
        Screenshot.of(associations).save(language, Images.PRODUCT_LINK);
        syncExec(() -> {
            IProductCmpt product = IIpsModel.get().getIpsProject(language.productsProjectName())
                    .findProductCmpt(
                            language.productsPackage() + '.' + Creation.productCmptTitle(language.productName(true)));
            IProductCmptLink link = product.newLink(associationName);
            link.setTarget(target);
            link.setMinCardinality(1);
            link.setMaxCardinality(1);
            link.setDefaultCardinality(1);
        });
        waits.forUi();
        editors.save(editor);
    }

    /** "Geben Sie Daten für das Produkt HR-Optimal entsprechend der folgenden Tabelle ein". */
    @Test
    @Order(8)
    void dataOfOptimal() {
        enterData(true, productLabel(true), "900 EUR", "2000", "5000000");
    }

    /** "Alternativ können Sie einen Kopierassistenten verwenden ..." */
    @Test
    @Order(9)
    void copyProduct() {
        // The default "smart mode" of the wizard only copies product components of the same package
        // and
        // links to the coverage in the sibling package. The tutorial says that both are copied.
        IpsPreferences preferences = IpsPlugin.getDefault().getIpsPreferences();
        preferences.setCopyWizardMode(IpsPreferences.COPY_WIZARD_MODE_COPY);
        try {
            copyWithWizard();
        } finally {
            preferences.setCopyWizardMode(IpsPreferences.COPY_WIZARD_MODE_SMARTMODE);
        }
    }

    private void copyWithWizard() {
        SWTBotTreeItem item = explorers.node(bot.viewById(Workbench.PRODUCT_EXPLORER), language.productsProjectName(),
                language.productsSourceFolder(), language.productsPackage(),
                Creation.productCmptTitle(language.productName(true)));
        item.select();
        item.contextMenu(Texts.message(CORE_UI, "org.faktorips.devtools.core.ui.actions.Messages",
                "IpsDeepCopyAction_name")).click();
        SWTBotShell wizard = waits.forDialog();
        String deepCopy = "org.faktorips.devtools.core.ui.wizards.deepcopy.Messages";
        // "geben Sie bei Suchen nach Optimal und bei Ersetzen durch Kompakt ein"
        fields.enter(fields.field(wizard, deepCopy, "ReferenceAndPreviewPage_labelSearchPattern"),
                language.productName(true).replaceFirst("^.*-", ""));
        fields.enter(fields.field(wizard, deepCopy, "ReferenceAndPreviewPage_labelReplacePattern"),
                language.productName(false).replaceFirst("^.*-", ""));
        // the target package has to be entered once, otherwise the copy is created in the source
        // folder
        SWTBotText targetPackage = Widgets.textInControl(wizard.widget, "IpsPckFragmentRefControl");
        targetPackage.setText("");
        waits.forUi();
        fields.enter(targetPackage, language.productsPackage());
        // the structure of the product: the used coverage is copied as well
        checkAll(wizard.bot().tree().getAllItems());
        dialogs.next(wizard);
        dialogs.finish(wizard);
    }

    private static void checkAll(SWTBotTreeItem[] items) {
        for (SWTBotTreeItem item : items) {
            item.check();
            checkAll(item.expand().getItems());
        }
    }

    /** "Geben Sie Daten für das Produkt HR-Kompakt entsprechend der nachfolgenden Tabelle ein". */
    @Test
    @Order(10)
    void dataOfCompact() {
        editors.openProductCmpt(language.productsPackage(), language.productName(false));
        enterData(false, productLabel(false), "600 EUR", "1000", "2000000");
        SWTBotEditor editor = productEditor(false);
        Widgets.buttonAfterLabel(workbenchShell, label(language.paymentModeAttribute()), 1).click();
        SWTBotShell dialog = waits.forDialog();
        List<EnumValue> modes = language.enumValues();
        // the allowed payment modes of the compact product are bi-annually and annually
        SWTBotTable selected = tableWithRow(dialog, modes.get(0).name());
        selected.select(Widgets.rowStartingWith(selected, 1, modes.get(0).name()),
                Widgets.rowStartingWith(selected, 1, modes.get(1).name()));
        dialog.bot().button("<").click();
        waits.forRows(selected, 2);
        dialogs.ok(dialog);
        editors.save(editor);
    }

    /** "Im Produktdefinitions-Explorer sollten Sie folgendes sehen." */
    @Test
    @Order(11)
    void explorer() {
        SWTBotView explorer = bot.viewById(Workbench.PRODUCT_EXPLORER);
        explorer.show();
        SWTBotTree tree = explorer.bot().tree();
        SWTBotTreeItem source = tree.getTreeItem(language.productsProjectName()).expand()
                .getNode(language.productsSourceFolder()).expand();
        source.getNode(language.coveragesPackage()).expand();
        source.getNode(language.productsPackage()).expand();
        // both products and both coverages exist
        assertEquals(2, source.getNode(language.coveragesPackage()).getItems().length);
        assertEquals(2, source.getNode(language.productsPackage()).getItems().length);
        Screenshot.of(Workbench.tabFolderOf(explorer)).bottomAtLastItemOf(tree.widget, 10).save(language,
                Images.PRODUCT_EXPLORER);
    }

    // ---------------------------------------------------------------- the editor of a product
    // component

    private SWTBotEditor productEditor(boolean optimal) {
        SWTBotEditor editor = bot.editorByTitle(Creation.productCmptTitle(language.productName(optimal)));
        editor.show();
        return editor;
    }

    /**
     * The label of an attribute in the product editor: the attribute name with a capital letter.
     */
    private static String label(String attribute) {
        return Widgets.capitalize(attribute);
    }

    /**
     * The values of the table in the chapter: name, proposed sum insured per sqm, the default
     * payment mode (annually) and the upper bounds of the living space and the sum insured.
     */
    private void enterData(boolean optimal,
            String productName,
            String sumPerSqm,
            String maxLivingSpace,
            String maxSumInsured) {
        SWTBotEditor editor = productEditor(optimal);
        SWTBotText name = Widgets.textAfterLabel(workbenchShell, label(language.productNameAttribute()), 1);
        name.setText(productName);
        fields.inEditor(Widgets.textAfterLabel(workbenchShell, label(language.proposedSumInsuredPerSqmAttribute()), 1),
                name, sumPerSqm);

        // the default of the payment mode is chosen from a drop-down list
        Widgets.buttonAfterLabel(workbenchShell, label(language.paymentModeAttribute()), 3).click();
        SWTBotTable choices = dropDownTable();
        choices.doubleClick(Widgets.rowStartingWith(choices, 0, language.annualPaymentMode().name()), 0);
        waits.forUi();

        setRange(label(language.livingSpaceAttribute()), null, maxLivingSpace);
        // the copy of the compact product already has the minimum of the optimal product
        setRange(label(language.sumInsuredAttribute()), optimal ? "10000" : null, maxSumInsured);
        editors.save(editor);
    }

    /**
     * Sets the bounds of a range with the dialog behind the "..." button, a bound that is
     * {@code null} stays. Every bound is set in its own visit of the dialog, as the dialog of a
     * money range drops the maximum when the minimum is set in the same visit.
     */
    private void setRange(String attribute, String minimum, String maximum) {
        setBound(attribute, 0, minimum);
        setBound(attribute, 1, maximum);
        String shown = Widgets.textAfterLabel(workbenchShell, attribute, 1).getText();
        assertTrue(!shown.endsWith("... *]") && shown.contains("..."), "The range of " + attribute + " is " + shown);
    }

    private void setBound(String attribute, int textIndex, String value) {
        if (value == null) {
            return;
        }
        String before = Widgets.textAfterLabel(workbenchShell, attribute, 1).getText();
        Waits.retry("The bound " + textIndex + " of " + attribute + " could not be set", () -> {
            Widgets.buttonAfterLabel(workbenchShell, attribute, 1).click();
            SWTBotShell dialog = waits.forDialog();
            dialog.bot().text(textIndex).setText(value);
            waits.forUi();
            dialogs.ok(dialog);
            return !before.equals(Widgets.textAfterLabel(workbenchShell, attribute, 1).getText());
        });
    }

    /** The table of the drop-down list that opens below the button of a field. */
    private SWTBotTable dropDownTable() {
        waits.forUi();
        return Waits.withTimeout(Timing.SETTLE_MS, () -> {
            for (SWTBotShell shell : bot.shells()) {
                try {
                    return shell.bot().table();
                } catch (WidgetNotFoundException e) {
                    // not the drop-down
                }
            }
            throw new IllegalStateException("No drop-down list is open");
        });
    }

    /** The table of the dialog that has a row for the given payment mode. */
    private SWTBotTable tableWithRow(SWTBotShell dialog, String prefix) {
        for (int i = 0; i < 2; i++) {
            SWTBotTable table = dialog.bot().table(i);
            for (int row = 0; row < table.rowCount(); row++) {
                if (table.cell(row, 1).startsWith(prefix)) {
                    return table;
                }
            }
        }
        throw new IllegalStateException("No table has a row for '" + prefix + "'");
    }

    // ---------------------------------------------------------------- the names of this chapter

    /**
     * The product component type that configures the contract: same as
     * {@code language.productName()}.
     */
    private String productCmptTypeName() {
        return language.productName();
    }

    /** The value of the attribute "product name" of the product: what the tutorial table says. */
    private String productLabel(boolean optimal) {
        return optimal ? language.choose("Hausrat Optimal", "Home Contents Optimal")
                : language.choose("Hausrat Kompakt", "Home Contents Compact");
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        PRODUCTS_PACKAGES(Part.MODELING, "IPSpackage", "IPSpackage"),
        NEW_PRODUCT_TYPE_CHOICE(Part.MODELING, "122produkt-anlegen", "en122choose-productcomponent"),
        NEW_PRODUCT_NAME(Part.MODELING, "123produkt-definieren", "en123create-product-component"),
        PRODUCT_EDITOR(Part.MODELING, "124HR-produkt", "en124product-component-error"),
        PRODUCT_PROBLEM(Part.MODELING, "125problems2", "en125product-problem"),
        PRODUCT_LINK(Part.MODELING, "126beziehung-ziehen", "en126assign-coverage-type"),
        PRODUCT_EXPLORER(Part.MODELING, "127produktdefintions-view", "en126productdefinition-explorer");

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
