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

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swtbot.swt.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Workbench;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial chapter "Zugriff auf Produktinformationen zur Laufzeit" / "Access to product
 * information at runtime" (07_produktinformationen.adoc): the source folder and the JUnit test case
 * in the product project.
 */
@Order(Chapters.RUNTIME_ACCESS)
class RuntimeAccessScreenshots extends ChapterScreenshots {

    /**
     * "Legen Sie hierzu zunächst im Projekt Hausratprodukte den Java Sourcefolder src/test/java
     * an."
     */
    @Test
    @Order(1)
    void testSourceFolder() {
        explorers.openPerspective(Workbench.JAVA_PERSPECTIVE);
        SWTBotTreeItem project = explorers.node(explorers.packageExplorer(), language.productsProjectName());
        project.select();
        project.contextMenu("Build Path").menu("New Source Folder...").click();
        SWTBotShell dialog = waits.forDialog();
        dialog.bot().textWithLabel("Folder name:").setText("src/test/java");
        dialogs.finish(dialog);
    }

    /** "legen einen JUnit Testfall an ... Als Namen für die Testfallklasse TutorialTest ..." */
    @Test
    @Order(2)
    void newJUnitTest() {
        explorers.node(explorers.packageExplorer(), language.productsProjectName(), "src/test/java").select();
        bot.toolbarDropDownButtonWithTooltip("New Java Class").menuItem("JUnit Test Case").click();
        SWTBotShell wizard = waits.forDialog();
        wizard.bot().radio("New JUnit Jupiter test").click();
        fields.enter(wizard.bot().textWithLabel("Name:"), "TutorialTest");
        wizard.bot().checkBox("@BeforeEach setUp()").select();
        waits.untilEnabled(wizard, IDialogConstants.FINISH_LABEL);
        wizard.bot().button(IDialogConstants.FINISH_LABEL).setFocus();
        shots.of(wizard, Images.NEW_JUNIT_TEST);
        wizard.bot().button(IDialogConstants.FINISH_LABEL).click();
        // "Beim Beenden des Wizards werden wir gefragt, ob wir die JUnit Library zum Build Path
        // hinzufügen wollen"
        waits.forUi();
        if (!wizard.widget.isDisposed()
                && syncExec(() -> wizard.widget.getDisplay().getActiveShell() != wizard.widget)) {
            bot.activeShell().bot().button(IDialogConstants.OK_LABEL).click();
        }
        bot.waitUntil(Conditions.shellCloses(wizard));
        waits.forBuild();
        bot.editorByTitle("TutorialTest.java");
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        NEW_JUNIT_TEST(Part.MODELING, "128junit-anlegen", "en127create-junit");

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
