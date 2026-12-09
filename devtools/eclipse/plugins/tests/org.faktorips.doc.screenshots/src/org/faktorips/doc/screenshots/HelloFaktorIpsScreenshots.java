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
import static org.faktorips.doc.screenshots.common.Texts.IPS_PACKAGE_WIZARD_MESSAGES;
import static org.faktorips.doc.screenshots.common.Texts.OBJECT_WIZARD_MESSAGES;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Screenshot;
import org.faktorips.doc.screenshots.common.Texts;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Workbench;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial chapter "Hello Faktor-IPS" (10_modellierung-und-produktkonfiguration/02 and
 * 11_modeling-and-productconfiguration/02 in faktorips.tutorial.asciidoc), step by step as a reader
 * would do it. Every step that has an image in the tutorial saves a screenshot.
 * <p>
 * The steps build on each other, so they run in order on one shared workbench. If a step is no
 * longer possible (e.g. a button was renamed or a wizard fails), the test fails - so the same test
 * also guards the tutorial against UI regressions on machines where nobody looks at the images.
 */
@Order(Chapters.HELLO_FAKTOR_IPS)
class HelloFaktorIpsScreenshots extends ChapterScreenshots {

    /** "... sollten Sie bei geöffneter Java-Perspektive in der Toolbar folgende Symbole sehen" */
    @Test
    @Order(1)
    void toolbarIcons() {
        CTabFolder folder = Workbench.tabFolderOf(explorers.packageExplorer());
        int tabRowBottom = syncExec(() -> folder.toDisplay(0, folder.getTabHeight() + 2).y);

        // The tool bar of the Faktor-IPS actions ends the interesting part of the window
        ToolItem newPcTypeButton = bot.toolbarButtonWithTooltip(
                Texts.plugin(CORE_UI, "org.faktorips.devtools.actions.OpenNewPcTypeWizardAction.tooltip")).widget;
        ToolBar faktorIpsToolBar = syncExec(newPcTypeButton::getParent);

        Screenshot.ofShell(workbenchShell)
                .rightEdgeAt(faktorIpsToolBar)
                .bottomAt(tabRowBottom)
                .save(language, Images.TOOLBAR_ICONS);
    }

    /** "File ► Import ► Maven ► Existing Maven Projects" */
    @Test
    @Order(2)
    void importMavenProject() {
        explorers.importMavenProject(language.projectName(), Images.IMPORT_MAVEN);
    }

    /**
     * "Wechseln Sie zunächst in den Modell-Explorer von Faktor-IPS direkt neben dem
     * Package-Explorer."
     */
    @Test
    @Order(3)
    void modelExplorer() {
        SWTBotView modelExplorer = bot.viewById(Workbench.MODEL_EXPLORER);
        modelExplorer.show();
        SWTBotTree tree = modelExplorer.bot().tree();
        tree.getTreeItem(language.projectName()).expand();

        Screenshot.ofShell(workbenchShell)
                .rightEdgeAt(Workbench.tabFolderOf(modelExplorer))
                .bottomAtLastItemOf(tree.widget, 10)
                .save(language, Images.MODEL_EXPLORER);
    }

    /** "Alternativ können Sie IPS Packages über den Button in der Toolbar anlegen." */
    @Test
    @Order(4)
    void newIpsPackage() {
        explorers.node(bot.viewById(Workbench.MODEL_EXPLORER), language.projectName(), "model").select();

        SWTBotShell wizard = creation.ipsPackageWizard(language.ipsPackageName());
        String nameLabel = Texts.message(CORE_UI, IPS_PACKAGE_WIZARD_MESSAGES, "IpsPackagePage_labelName");
        Screenshot.ofShell(wizard.widget)
                .highlight(wizard.bot().label(nameLabel).widget,
                        fields.field(wizard, IPS_PACKAGE_WIZARD_MESSAGES, "IpsPackagePage_labelName").widget)
                .highlight(wizard.bot().button(IDialogConstants.FINISH_LABEL).widget)
                .save(language, Images.NEW_IPS_PACKAGE);
        dialogs.finish(wizard);
    }

    /**
     * "Markieren Sie dazu das neu angelegte Package im Package Explorer und drücken auf den Button
     * ..."
     */
    @Test
    @Order(5)
    void newPolicyCmptType() {
        explorers.node(explorers.packageExplorer(), language.projectName(), "model", language.ipsPackageName())
                .select();

        SWTBotShell wizard = dialogs.openWizardFromToolbar("org.faktorips.devtools.actions.OpenNewPcTypeWizardAction");
        fields.enter(fields.field(wizard, OBJECT_WIZARD_MESSAGES, "IpsObjectPage_labelName"),
                language.policyCmptTypeName());
        waits.untilEnabled(wizard, IDialogConstants.FINISH_LABEL);
        shots.of(wizard, Images.NEW_POLICY_CMPT_TYPE);
        dialogs.finish(wizard);
    }

    /** "Weiterhin hat der Codegenerator von Faktor-IPS bereits zwei Java-Sourcefiles erzeugt" */
    @Test
    @Order(6)
    void generatedClasses() {
        SWTBotView packageExplorer = explorers.packageExplorer();
        packageExplorer.show();
        SWTBotTree tree = packageExplorer.bot().tree();
        SWTBotTreeItem javaPackage = tree.getTreeItem(language.projectName()).expand()
                .expandNode("src/main/java").expandNode(language.javaPackageName());
        // the generated classes are the regression check of this step
        javaPackage.getNode(language.policyCmptTypeName() + "Builder.java");
        javaPackage.getNode(language.policyCmptTypeName() + ".java").select();

        Screenshot.of(Workbench.tabFolderOf(packageExplorer))
                .bottomAtLastItemOf(tree.widget, 10)
                .save(language, Images.GENERATED_CLASSES);
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        TOOLBAR_ICONS(Part.MODELING, "101icons", "en101icons"),
        IMPORT_MAVEN(Part.MODELING, "102import-maven", "en102import-maven"),
        MODEL_EXPLORER(Part.MODELING, "103overview", "en103model-explorer-view"),
        NEW_IPS_PACKAGE(Part.MODELING, "104ips-package", "en104new-ips-package"),
        NEW_POLICY_CMPT_TYPE(Part.MODELING, "105vertragsteil-anlegen", "en105policy-component"),
        GENERATED_CLASSES(Part.MODELING, "106overview2", "en106generated-classes");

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
