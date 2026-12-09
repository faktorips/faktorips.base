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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotButton;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCheckBox;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCombo;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.Creation;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Editors;
import org.faktorips.doc.screenshots.common.Screenshot;
import org.faktorips.doc.screenshots.common.Texts;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Widgets;
import org.faktorips.doc.screenshots.common.Workbench;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial part 2 "Verwendung von Tabellen und Formeln", chapter "Verwendung von Tabellen"
 * (20_verwendung-von-tabellen-und-formeln/02_verwendung-von-tabellen.adoc, images 201 to 205): the
 * table structures of the rating district and the rates, their contents and the table usage.
 */
@Order(Chapters.TABLES)
class TablesScreenshots extends ChapterScreenshots {

    private static final String STRUCTURE_MESSAGES = "org.faktorips.devtools.core.ui.editors.tablestructure.Messages";
    private static final String CONTENTS_MESSAGES = "org.faktorips.devtools.core.ui.editors.tablecontents.Messages";
    private static final String CONTENTS_WIZARD_MESSAGES = "org.faktorips.devtools.core.ui.wizards.tablecontents.Messages";
    private static final String PRODUCT_TYPE_MESSAGES = "org.faktorips.devtools.core.ui.editors.productcmpttype.Messages";

    /** "Die Tabellenstruktur nennen Sie Tarifzonentabelle und klicken Finish." */
    @Test
    @Order(1)
    void newRatingTableStructure() {
        explorers.openPerspective(Workbench.JAVA_PERSPECTIVE);
        explorers.node(explorers.packageExplorer(), language.projectName(), "model", language.ipsPackageName())
                .select();
        SWTBotShell wizard = dialogs
                .openWizardFromToolbar("org.faktorips.devtools.actions.OpenNewTableStructureWizardAction");
        fields.enter(fields.field(wizard, OBJECT_WIZARD_MESSAGES, "IpsObjectPage_labelName"), ratingTableName());
        dialogs.finish(wizard);
        bot.editorByTitle(ratingTableName()).show();
    }

    /**
     * "Als Tabellentyp wählen Sie den Typ Single Content ... Nun legen wir zunächst die Spalten der
     * Tabelle an."
     */
    @Test
    @Order(2)
    void ratingTableColumns() {
        bot.editorByTitle(ratingTableName()).show();
        SWTBotCombo type = bot
                .comboBoxWithLabel(Texts.message(CORE_UI, STRUCTURE_MESSAGES, "GeneralInfoSection_labelTableType"));
        type.setSelection(Widgets.indexOfItemContaining(type, "SINGLE"));
        waits.forUi();
        addColumn(ratingTableZipFromColumn(), "String");
        addColumn(ratingTableZipToColumn(), "String");
        addColumn(ratingTableDistrictColumn(), "String");
    }

    private void addColumn(String name, String datatype) {
        SWTBotShell dialog = editors.newPart(Texts.message(CORE_UI, STRUCTURE_MESSAGES, "ColumnsSection_title"));
        fields.enter(fields.field(dialog, STRUCTURE_MESSAGES, "ColumnEditDialog_labelName"), name);
        fields.datatype(dialog, datatype);
        dialogs.ok(dialog);
    }

    /**
     * "Legen Sie jetzt einen neuen Bereich an (Bereiche ► Neu) ... Two Column Range ... Parameter
     * Name plz".
     */
    @Test
    @Order(3)
    void ratingTableRange() {
        bot.editorByTitle(ratingTableName()).show();
        SWTBotShell dialog = editors.newPart(Texts.message(CORE_UI, STRUCTURE_MESSAGES, "RangesSection_title"));
        fields.enter(fields.field(dialog, STRUCTURE_MESSAGES, "RangeEditDialog_RangeEditDialog_parameterName"),
                ratingTableRangeName());
        // the columns are moved with the buttons between the lists: the first for "from", the third
        // for "to"
        SWTBotTable available = dialog.bot().table(0);
        available.select(Widgets.rowStartingWith(available, 0, Widgets.capitalize(ratingTableZipFromColumn())));
        dialog.bot().button(0).click();
        waits.forUi();
        available = dialog.bot().table(0);
        available.select(Widgets.rowStartingWith(available, 0, Widgets.capitalize(ratingTableZipToColumn())));
        dialog.bot().button(2).click();
        waits.forUi();
        shots.andOk(dialog, Images.TABLE_RANGE);
    }

    /**
     * "Jetzt legen Sie noch einen neuen UniqueKey an (Indices ► Neu) ... dem UniqueKey ordnen Sie
     * den Bereich zu".
     */
    @Test
    @Order(4)
    void ratingTableUniqueKey() {
        SWTBotEditor editor = bot.editorByTitle(ratingTableName());
        editor.show();
        SWTBotShell dialog = editors.newPart(Texts.message(CORE_UI, STRUCTURE_MESSAGES, "IndicesSection_title"));
        // the range is not a column, but the key is made of the range: it is moved from the
        // available to the key items
        SWTBotTable available = dialog.bot().table(0);
        // the range is listed with the names of its columns, "plzVon-plzBis", after the columns
        available.select(Widgets.rowStartingWith(available, 0,
                ratingTableZipFromColumn() + '-' + ratingTableZipToColumn()));
        dialog.bot().button(0).click();
        waits.forRows(dialog.bot().table(1), 1);
        dialogs.ok(dialog);
        editors.save(editor);

        Control section = Widgets.sectionByTitle(workbenchShell,
                Texts.message(CORE_UI, STRUCTURE_MESSAGES, "ColumnsSection_title"));
        Screenshot.of(editors.page(section)).save(language, Images.TABLE_STRUCTURE);
        // the editor of the table content has the same title
        editor.close();
    }

    /**
     * "Nun ermitteln wir die Tarifzonen anhand der Postleitzahl aus der gerade angelegten Tabelle
     * wie folgt"
     */
    @Test
    @Order(5)
    void ratingDistrictFromTable() {
        String table = ratingTableName();
        Sources.addImport(language, language.policyCmptTypeName(), "org.faktorips.runtime.IRuntimeRepository");
        Sources.replaceUserCode(language, language.policyCmptTypeName(),
                "public String get" + Widgets.capitalize(language.ratingDistrictAttribute()) + "()", Template.of("""
                        if (${zipcode} == null) {
                            return null;
                        }
                        IRuntimeRepository repository = get${Product}().getRepository();
                        ${Table} table = ${Table}.getInstance(repository);
                        ${Table}Row row = table.findRow(${zipcode});
                        if (row == null) {
                            return "I";
                        }
                        return row.get${District}();
                        """)
                        .with("zipcode", language.zipcodeAttribute())
                        .with("Product", language.productName())
                        .with("Table", table)
                        .with("District", Widgets.capitalize(ratingTableDistrictColumn())));
        waits.forBuild();
        Sources.assertNoJavaErrors(language);
    }

    /**
     * "Zur Strukturierung fügen Sie noch ein neues IPS Package tabellen in dem Projekt
     * Hausratprodukte ein."
     */
    @Test
    @Order(6)
    void tablesPackage() {
        explorers.openPerspective(Workbench.PRODUCT_DEFINITION_PERSPECTIVE);
        explorers
                .node(bot.viewById(Workbench.PRODUCT_EXPLORER), language.productsProjectName(),
                        language.productsSourceFolder())
                .select();
        dialogs.finish(creation.ipsPackageWizard(tablesPackageName()));
    }

    /**
     * "Danach markieren Sie das neue Package und klicken in der Toolbar ... Wählen Sie die
     * Tarifzonentabelle als Struktur aus."
     */
    @Test
    @Order(7)
    void ratingTableContents() {
        explorers.node(bot.viewById(Workbench.PRODUCT_EXPLORER), language.productsProjectName(),
                language.productsSourceFolder(),
                tablesPackageName()).select();
        SWTBotShell wizard = dialogs
                .openWizardFromToolbar("org.faktorips.devtools.actions.OpenNewTableContentsWizardAction");
        dialogs.selectInList(wizard, ratingTableName());
        fields.enter(fields.field(wizard, CONTENTS_WIZARD_MESSAGES, "TableContentsPage_label_name"), ratingTableName());
        dialogs.next(wizard);
        dialogs.finish(wizard);

        SWTBotEditor editor = bot.editorByTitle(ratingTableName());
        editor.show();
        SWTBotTable rows = Widgets.visibleTableWithColumns(workbenchShell, ratingTableColumnCount());
        List<RatingDistrictRow> data = ratingTableRows();
        for (int i = 0; i < data.size(); i++) {
            // a new table content starts with one empty row
            if (i >= rows.rowCount()) {
                Widgets.clickToolItemWithTooltip(Texts.message(CORE_UI, CONTENTS_MESSAGES, "NewRowAction_Tooltip"));
            }
            RatingDistrictRow row = data.get(i);
            fields.cell(rows, i, 0, row.zipcodeFrom());
            fields.cell(rows, i, 1, row.zipcodeTo());
            fields.cell(rows, i, 2, row.district());
        }
        editors.save(editor);
    }

    /** "Der Tabelleninhalt kann in dem Editor erfasst werden. Die Projektstruktur ..." */
    @Test
    @Order(8)
    void projectStructure() {
        SWTBotView explorer = bot.viewById(Workbench.PRODUCT_EXPLORER);
        SWTBotTreeItem source = explorers.node(explorer, language.productsProjectName(),
                language.productsSourceFolder());
        source.getNode(tablesPackageName()).expand();
        source.getNode(language.coveragesPackage()).expand();
        source.getNode(language.productsPackage()).expand();
        SWTBotTree tree = explorer.bot().tree();
        Screenshot.of(Workbench.tabFolderOf(explorer)).bottomAtLastItemOf(tree.widget, 10)
                .save(language, Images.TABLE_PROJECT_STRUCTURE);
    }

    /**
     * "Legen Sie hierfür eine Tabellenstruktur TariftabelleHausrat mit den beiden Spalten ...
     * Multiple Contents".
     */
    @Test
    @Order(9)
    void rateTableStructure() {
        explorers.openPerspective(Workbench.JAVA_PERSPECTIVE);
        explorers.node(explorers.packageExplorer(), language.projectName(), "model", language.ipsPackageName())
                .select();
        SWTBotShell wizard = dialogs
                .openWizardFromToolbar("org.faktorips.devtools.actions.OpenNewTableStructureWizardAction");
        fields.enter(fields.field(wizard, OBJECT_WIZARD_MESSAGES, "IpsObjectPage_labelName"), language.rateTableName());
        dialogs.finish(wizard);

        SWTBotEditor editor = bot.editorByTitle(language.rateTableName());
        editor.show();
        // the table type of a new table structure is "multiple contents"
        assertTrue(
                bot.comboBoxWithLabel(Texts.message(CORE_UI, STRUCTURE_MESSAGES, "GeneralInfoSection_labelTableType"))
                        .getText().contains("MULTIPLE"));
        addColumn(rateTableDistrictColumn(), "String");
        addColumn(language.rateTablePremiumRateColumn(), "Decimal");
        SWTBotShell dialog = editors.newPart(Texts.message(CORE_UI, STRUCTURE_MESSAGES, "IndicesSection_title"));
        SWTBotTable available = dialog.bot().table(0);
        available.select(Widgets.rowStartingWith(available, 0, rateTableDistrictColumn()));
        dialog.bot().button(0).click();
        waits.forRows(dialog.bot().table(1), 1);
        dialogs.ok(dialog);
        editors.save(editor);
        editor.close();
    }

    /**
     * "Erzeugen Sie nun für die Produkte HR-Optimal und HR-Kompakt jeweils einen Tabelleninhalt"
     */
    @Test
    @Order(10)
    void rateTableContents() {
        explorers.openPerspective(Workbench.PRODUCT_DEFINITION_PERSPECTIVE);
        for (boolean optimal : new boolean[] { true, false }) {
            explorers.node(bot.viewById(Workbench.PRODUCT_EXPLORER), language.productsProjectName(),
                    language.productsSourceFolder(), tablesPackageName()).select();
            SWTBotShell wizard = dialogs.openWizardFromToolbar(
                    "org.faktorips.devtools.actions.OpenNewTableContentsWizardAction");
            dialogs.selectInList(wizard, language.rateTableName());
            String name = Creation.productCmptTitle(rateTableContentName(optimal));
            fields.enter(fields.field(wizard, CONTENTS_WIZARD_MESSAGES, "TableContentsPage_label_name"), name);
            dialogs.next(wizard);
            dialogs.finish(wizard);

            SWTBotEditor editor = bot.editorByTitle(name);
            editor.show();
            SWTBotTable rows = Widgets.visibleTableWithColumns(workbenchShell, rateTableColumnCount());
            String[] districts = { "I", "II", "III", "IV", "V", "VI" };
            String[] rates = rates(optimal);
            for (int i = 0; i < districts.length; i++) {
                // a new table content starts with one empty row
                if (i >= rows.rowCount()) {
                    Widgets.clickToolItemWithTooltip(Texts.message(CORE_UI, CONTENTS_MESSAGES, "NewRowAction_Tooltip"));
                }
                fields.cell(rows, i, 0, districts[i]);
                fields.cell(rows, i, 1, rates[i]);
            }
            editors.save(editor);
            editor.close();
        }
    }

    /**
     * "Öffnen Sie die Klasse HausratGrunddeckungstyp. Auf der zweiten Seite Verhalten ...
     * Verwendete Tabellen"
     */
    @Test
    @Order(11)
    void tableUsage() {
        explorers.openPerspective(Workbench.JAVA_PERSPECTIVE);
        explorers.node(bot.viewById(Workbench.MODEL_EXPLORER), language.projectName(), "model",
                language.ipsPackageName(),
                language.coverageTypeName() + ".ipsproductcmpttype").doubleClick();
        SWTBotEditor editor = bot.editorByTitle(language.coverageTypeName());
        editor.show();
        editor.bot().cTabItem(Texts.message(CORE_UI, PRODUCT_TYPE_MESSAGES, "BehaviourPage_title_behaviour"))
                .activate();
        editors.maximize(editor);
        Editors.PartDialog part = editors.newPartDialog(
                Texts.message(CORE_UI, PRODUCT_TYPE_MESSAGES, "TableStructureUsageSection_title"));
        SWTBotShell dialog = part.shell();
        SWTBotText role = fields.field(dialog, PRODUCT_TYPE_MESSAGES, "TblsStructureUsageEditDialog_rolenameLabel");
        fields.enter(role, language.rateTableUsage());
        SWTBotCheckBox required = dialog.bot().checkBox(0);
        required.select();
        SWTBotButton add = dialog.bot()
                .button(Texts.message(CORE_UI, PRODUCT_TYPE_MESSAGES, "TblsStructureUsageEditDialog_addButton"));
        add.click();
        SWTBotShell structures = waits.forDialog();
        dialogs.selectInList(structures, language.rateTableName());
        dialogs.ok(structures);
        dialogs.focusOk(dialog);
        // in front of the editor, so that the reader sees where to start, with frames around what
        // is to be done
        syncExec(() -> dialog.widget.layout(true, true));
        shots.inFront(dialog, editors.page(part.opener()), Images.TABLE_USAGE, part.opener(),
                role.widget, required.widget, add.widget, firstRow(dialog.bot().table().widget),
                editor.bot().cTabItem(
                        Texts.message(CORE_UI, PRODUCT_TYPE_MESSAGES, "BehaviourPage_title_behaviour")).widget);
        dialogs.ok(dialog);
        editors.restore(editor);
        editors.save(editor);
    }

    /**
     * "Öffnen Sie zunächst HRD-Grunddeckung-Kompakt ... In dem Abschnitt Tabellen und
     * Berechnungsvorschriften ..."
     */
    @Test
    @Order(12)
    void assignTableContents() {
        explorers.openPerspective(Workbench.PRODUCT_DEFINITION_PERSPECTIVE);
        // "Analog verfahren Sie für HR-Optimal."
        for (boolean optimal : new boolean[] { false, true }) {
            SWTBotShell fixDialog = editors.openProductCmptWithDialog(language.coveragesPackage(),
                    language.coverageName(optimal));
            // "Den Dialog, der Sie darauf hinweist, dass die Tariftabelle noch nicht zugeordnet
            // ist, bestätigen Sie mit Fix"
            fixDialog.bot().button(Texts.message(CORE_UI,
                    "org.faktorips.devtools.core.ui.editors.productcmpt.deltapresentation.Messages",
                    "ProductCmptDeltaDialog_fix")).click();
            bot.waitUntil(Conditions.shellCloses(fixDialog));
            waits.forUi();
            SWTBotEditor editor = bot.editorByTitle(Creation.productCmptTitle(language.coverageName(optimal)));
            editor.show();
            if (optimal) {
                assignRateTable(true);
            } else {
                assignRateTableWithDialog(editor);
            }
            editors.save(editor);
        }
    }

    private static TableItem firstRow(Table table) {
        return syncExec(() -> table.getItem(0));
    }

    /**
     * "Mit dem Button Ordner-Symbol öffnet sich der Dialog Auswahl Tabelleninhalt": the dialog in
     * front of the editor with the product name entered, the selected table contents, and frames
     * around what the reader clicks.
     */
    private SWTBotText assignRateTableWithDialog(SWTBotEditor editor) {
        editors.maximize(editor);
        SWTBotText name = Widgets.textAfterLabel(workbenchShell, language.choose("Bezeichnung", "Name"), 1);
        fields.enter(name, language.coverageName(false));
        SWTBotText content = Widgets.textInControl(workbenchShell, "TableContentsUsageRefControl");
        SWTBotButton browse = Widgets.buttonInControl(workbenchShell, "TableContentsUsageRefControl");
        SWTBotShell selection = dialogs.opens("select the table contents", browse::click);
        dialogs.selectInList(selection, Creation.productCmptTitle(rateTableContentName(false)));
        layout.resizeTo(selection, 540, 330);
        Control background = editors.page(content.widget);
        shots.inFront(selection, background, Images.TABLE_ASSIGN, browse.widget,
                firstRow(selection.bot().table().widget));
        dialogs.ok(selection);
        editors.restore(editor);
        // leaving the field applies the value
        name.setFocus();
        waits.forUi();
        return content;
    }

    private SWTBotText assignRateTable(boolean optimal) {
        SWTBotText content = Widgets.textInControl(workbenchShell, "TableContentsUsageRefControl");
        fields.enter(content, tablesPackageName() + '.' + Creation.productCmptTitle(rateTableContentName(optimal)));
        // leaving the field applies the value
        Widgets.textAfterLabel(workbenchShell, Widgets.capitalize(language.coverageTypeAttribute()), 1).setFocus();
        waits.forUi();
        return content;
    }

    // ---------------------------------------------------------------- the names of this chapter

    /** The IPS package of the table contents in the product definition project. */
    private String tablesPackageName() {
        return language.choose("tabellen", "tables");
    }

    /** The table structure that maps the zip code to the rating district (chapter "Tables"). */
    private String ratingTableName() {
        return language.choose("Tarifzonentabelle", "RatingDistrictTable");
    }

    private String ratingTableZipFromColumn() {
        return language.choose("plzVon", "zipcodeFrom");
    }

    private String ratingTableZipToColumn() {
        return language.choose("plzBis", "zipcodeTo");
    }

    private String ratingTableDistrictColumn() {
        return language.choose("tarifzone", "ratingDistrict");
    }

    /** The number of columns of the rating district table. */
    private int ratingTableColumnCount() {
        return 3;
    }

    /** The parameter name of the zip code range of the rating district table. */
    private String ratingTableRangeName() {
        return language.choose("plz", "zipcode");
    }

    /** The rows of the rating district table. */
    private List<RatingDistrictRow> ratingTableRows() {
        return List.of(new RatingDistrictRow("17235", "17237", "II"), new RatingDistrictRow("30159", "45549", "III"),
                new RatingDistrictRow("59174", "59199", "IV"), new RatingDistrictRow("47051", "47279", "V"),
                new RatingDistrictRow("63065", "63075", "VI"));
    }

    private String rateTableDistrictColumn() {
        return language.choose("tarifzone", "ratingDistrict");
    }

    /** The number of columns of the rate table. */
    private int rateTableColumnCount() {
        return 2;
    }

    /** The name of the content of the rate table of the product (without the effective date). */
    private String rateTableContentName(boolean optimal) {
        return language.choose("Tariftabelle ", "RateTable ")
                + (optimal ? "Optimal" : language.choose("Kompakt", "Compact"));
    }

    /** The rates of the rating districts I to VI of the product. */
    private String[] rates(boolean optimal) {
        String[] rates = optimal ? new String[] { "0.80", "1.00", "1.44", "1.70", "2.00", "2.20" }
                : new String[] { "0.60", "0.80", "1.21", "1.50", "1.80", "2.00" };
        return Arrays.stream(rates).map(language::number).toArray(String[]::new);
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        TABLE_RANGE(Part.TABLES_AND_FORMULAS, "201tarifzonentabelle", "en201create-table-structure"),
        TABLE_STRUCTURE(Part.TABLES_AND_FORMULAS, "202tarifzonentabelle-struktur", "en202ratingDistrictTable"),
        TABLE_PROJECT_STRUCTURE(Part.TABLES_AND_FORMULAS, "203projektstruktur",
                "en203projectstructure-productdefinition"),
        TABLE_USAGE(Part.TABLES_AND_FORMULAS, "204tabellenverwaltung", "en204table-usage"),
        TABLE_ASSIGN(Part.TABLES_AND_FORMULAS, "205waehle-tariftabelle", "en206assign-table");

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

    /** A row of the rating district table. */
    record RatingDistrictRow(String zipcodeFrom, String zipcodeTo, String district) {
    }
}
