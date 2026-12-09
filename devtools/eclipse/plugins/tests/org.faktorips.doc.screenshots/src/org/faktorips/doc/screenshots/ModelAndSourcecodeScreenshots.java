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
import static org.faktorips.doc.screenshots.common.Texts.STDBUILDER;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Screenshot;
import org.faktorips.doc.screenshots.common.Texts;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Widgets;
import org.faktorips.doc.screenshots.common.Workbench;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial chapter "Arbeiten mit Modell und Sourcecode" / "Working with model and source code"
 * (03_modell-und-sourcecode.adoc, images 107 to 110). It continues with the project of
 * {@link HelloFaktorIpsScreenshots}.
 */
@Order(Chapters.MODEL_AND_SOURCECODE)
class ModelAndSourcecodeScreenshots extends ChapterScreenshots {

    /**
     * "... klicken Sie auf den Button Neu... im Abschnitt Attribute. Es öffnet sich der folgende
     * Dialog"
     */
    @Test
    @Order(1)
    void newAttributeDialog() {
        SWTBotEditor editor = editors.openContractEditor();
        SWTBotShell dialog = editors.newPart(editors.attributesSection());
        fields.nameAndDatatype(dialog, fields.field(dialog, ATTRIBUTE_MESSAGES, "AttributeEditDialog_labelName"),
                language.paymentModeAttribute(), "Integer");
        waits.untilEnabled(dialog, IDialogConstants.OK_LABEL);
        shots.andOk(dialog, Images.NEW_ATTRIBUTE);
        editor.save();
    }

    /**
     * "Die Aktivierung/Deaktivierung der Generierung der Published-Interfaces erfolgt über das
     * Kontextmenü > Eigenschaften > Faktor-IPS Code Generator des entsprechenden Projekts"
     */
    @Test
    @Order(2)
    void publishedInterfacesProperty() {
        SWTBotShell dialog = explorers.openBuilderPropertyPage(language.projectName());

        SWTBotTable properties = dialog.bot().table();
        String label = Texts.plugin(STDBUILDER, "generatePublishedInterfacesLabel");
        int row = properties.indexOf(label);
        assertTrue(row >= 0, "No property '" + label + "'");
        // the value is a combo with true and false: the image shows the editor open
        fields.cellEditorCombo(dialog, properties, row, 1, "false");

        shots.of(dialog, Images.PUBLISHED_INTERFACES);
        dialogs.cancel(dialog);
    }

    /**
     * "Wechseln Sie auf die zweite Tabseite ... Ändern Sie hierzu den Typ auf Aufzählung ...
     * Default Value auf 0"
     */
    @Test
    @Order(3)
    void valueSetOfAttribute() {
        SWTBotEditor editor = editors.openContractEditor();
        SWTBotShell dialog = editors.editPart(editors.attributesSection(), language.paymentModeAttribute());
        editors.openValueSetTab(dialog);
        editors.chooseValueSetType(dialog, "ENUM");
        for (String value : new String[] { "1", "2", "4", "12" }) {
            dialog.bot().button(Texts.message(CORE_UI, "org.faktorips.devtools.core.ui.controls.Messages",
                    "EditTableControlUIBuilder_AddButtonLabel")).click();
            SWTBotTable values = dialog.bot().table();
            int last = values.rowCount() - 1;
            values.click(last, 1);
            Widgets.cellEditorOf(values).setText(value);
            // leaving the cell applies the value
            dialog.bot().comboBox(0).setFocus();
        }
        waits.forUi();
        // the image shows the values, the default value 0 (which is no member and gets a warning)
        // comes after it
        shots.of(dialog, Images.ATTRIBUTE_VALUE_SET);
        fields.field(dialog, ATTRIBUTE_MESSAGES, "AttributeEditDialog_labelDefaultValue").setText("0");
        waits.forUi();
        dialogs.ok(dialog);
        editors.save(editor);
    }

    /** "Im Problems-View von Eclipse wird nun die gleiche Warnung wie im Dialog angezeigt." */
    @Test
    @Order(4)
    void problemsView() {
        SWTBotView problems = bot.viewById(Workbench.PROBLEMS);
        problems.show();
        SWTBotTree tree = problems.bot().tree();
        bot.waitUntil(new DefaultCondition() {
            @Override
            public boolean test() {
                return tree.rowCount() > 0;
            }

            @Override
            public String getFailureMessage() {
                return "The Problems view shows no warning";
            }
        });
        tree.getAllItems()[0].expand();
        waits.forUi();

        Screenshot.of(Workbench.tabFolderOf(problems)).save(language, Images.PROBLEMS_VIEW);
    }

    /**
     * "Fügen Sie jeweils die Zeile System.out.println in die Getter- und Setter-Methode ein, und
     * ergänzen bei der Methode setZahlweise() mit NOT" - the line in the getter is removed again
     * when the class is generated, so only the setter keeps its change.
     */
    @Test
    @Order(6)
    void handwrittenSetter() {
        String setter = "set" + Widgets.capitalize(language.paymentModeAttribute());
        Sources.insertIntoGeneratedMethod(language, language.policyCmptTypeName(),
                "public void " + setter + "(Integer newValue)", "System.out.println(\"" + setter + "\");");
        waits.forBuild();
        Sources.assertNoJavaErrors(language);
    }

    /** "Löschen Sie die 0 als Vorbelegungswert und speichern Sie die Vertragsklasse." */
    @Test
    @Order(5)
    void removeDefaultValue() {
        SWTBotEditor editor = editors.openContractEditor();
        SWTBotShell dialog = editors.editPart(editors.attributesSection(), language.paymentModeAttribute());
        editors.openValueSetTab(dialog);
        fields.field(dialog, ATTRIBUTE_MESSAGES, "AttributeEditDialog_labelDefaultValue").setText("");
        dialogs.ok(dialog);
        editors.save(editor);
        SWTBotTree problems = bot.viewById(Workbench.PROBLEMS).bot().tree();
        bot.waitUntil(new DefaultCondition() {
            @Override
            public boolean test() {
                return problems.rowCount() == 0;
            }

            @Override
            public String getFailureMessage() {
                return "The warning is still shown after removing the default value";
            }
        });
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        NEW_ATTRIBUTE(Part.MODELING, "107zahlweise", "en107dialog-new-attribute"),
        PUBLISHED_INTERFACES(Part.MODELING, "108published-interfaces", "en108generation-published-interfaces"),
        ATTRIBUTE_VALUE_SET(Part.MODELING, "109vorbelegungswerte", "en109define-values-for-attribute"),
        PROBLEMS_VIEW(Part.MODELING, "110problems", "en110problem-view");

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
