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

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Texts;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The chapter "Häufig gestellte Fragen" / "Frequently asked questions" (50_haeufig-gestellte-fragen,
 * 51_frequently-asked-questions): the context menu of a project with the entry to migrate it.
 */
@Order(Chapters.FAQ)
class FaqScreenshots extends ChapterScreenshots {

    /** How far below the top of the tree the project may be (the image starts 100 pixels above it). */
    private static final int MAX_DISTANCE_FROM_TOP = 100;

    /**
     * "Das Projekt wurde mit einem zu alten Archetype erstellt. Man kann Projekte in Faktor-IPS
     * einfach migrieren." The menu is only shown, the migration is not started.
     */
    @Test
    @Order(1)
    void migrateProjects() throws CoreException {
        // the chapter of the partitioning has closed the projects, but the menu of a closed project
        // has no entries to migrate it (and the tutorial shows an open project)
        IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(language.projectName());
        if (!project.isOpen()) {
            project.open(null);
        }
        waits.forBuild();
        explorers.packageExplorer().show();
        // The menu grows downwards from the project and is very high. Nodes that earlier chapters left
        // expanded push the project down, so that the menu does not fit into the window and the image
        // would end before the entry.
        for (SWTBotTreeItem node : explorers.packageExplorer().bot().tree().getAllItems()) {
            node.collapse();
        }
        waits.forUi();
        SWTBotTreeItem item = explorers.node(explorers.packageExplorer(), language.projectName());
        assertProjectNearTopOfTree(item);
        String migrate = Texts.plugin(CORE_UI, "org.faktorips.devtools.core.Migrate.label");
        shots.contextMenu(item, 750, 830, Images.MIGRATE_PROJECTS_MENU, "Faktor-IPS", migrate);
    }

    /**
     * The image shows the menu down to the entry in the submenu, which is about 800 pixels below the
     * project. If the project is lower in the tree, the image ends before the entry, so the test fails
     * instead of saving a useless image.
     */
    private static void assertProjectNearTopOfTree(SWTBotTreeItem item) {
        int distanceFromTop = UIThreadRunnable.syncExec(() -> item.widget.getBounds().y);
        if (distanceFromTop > MAX_DISTANCE_FROM_TOP) {
            throw new IllegalStateException("The project is " + distanceFromTop
                    + " pixels below the top of the tree, the menu with the entry to migrate it does not fit into "
                    + "the image (maximum " + MAX_DISTANCE_FROM_TOP + ")");
        }
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial.
     */
    enum Images implements DocImage {
        MIGRATE_PROJECTS_MENU("migrating_faktor-ips", "faq_migrating_fips");

        private final String germanName;
        private final String englishName;

        Images(String germanName, String englishName) {
            this.germanName = germanName;
            this.englishName = englishName;
        }

        @Override
        public Part part() {
            return Part.FAQ;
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
