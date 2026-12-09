/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.doc.screenshots.common;

import static org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable.syncExec;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCombo;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.WorkbenchException;
import org.eclipse.ui.dialogs.PreferencesUtil;

/**
 * Views, perspectives and projects of the workbench: where the reader finds things and how projects
 * get there.
 */
public class Explorers {

    private static final String BUILDER_PAGE = "org.faktorips.devtools.core.ui.propertyPages.BuilderSetPropertyPage";

    private final Session session;
    private final Waits waits;
    private final DialogShots shots;

    public Explorers(Session session, Waits waits, DialogShots shots) {
        this.session = session;
        this.waits = waits;
        this.shots = shots;
    }

    public SWTBotView packageExplorer() {
        return session.bot().viewById(Workbench.PACKAGE_EXPLORER);
    }

    public SWTBotView productExplorer() {
        return session.bot().viewById(Workbench.PRODUCT_EXPLORER);
    }

    /** The node of a tree of a view: the nodes of the path are expanded. */
    public SWTBotTreeItem node(SWTBotView view, String... path) {
        view.show();
        SWTBotTree tree = view.bot().tree();
        SWTBotTreeItem item = tree.getTreeItem(path[0]);
        for (int i = 1; i < path.length; i++) {
            item = item.expand().getNode(path[i]);
        }
        return item;
    }

    /**
     * The first node whose text contains the given text, searching depth first and expanding the nodes on the
     * way.
     *
     * @return the node, or {@code null} if there is none
     */
    public SWTBotTreeItem findNode(SWTBotTreeItem[] items, String text) {
        for (SWTBotTreeItem item : items) {
            if (item.getText().contains(text)) {
                return item;
            }
            item.expand();
            SWTBotTreeItem found = findNode(item.getItems(), text);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /** "Open the perspective ...": the window shows the perspective with the given id. */
    public void openPerspective(String perspectiveId) {
        syncExec(() -> {
            try {
                PlatformUI.getWorkbench().showPerspective(perspectiveId,
                        PlatformUI.getWorkbench().getActiveWorkbenchWindow());
            } catch (WorkbenchException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /**
     * "File > Import > Maven > Existing Maven Projects": imports the project that the archetype
     * generated.
     *
     * @param image the screenshot of the import dialog, or {@code null}
     */
    public void importMavenProject(String projectName, DocImage image) {
        Path projectDir = Path.of(System.getProperty("tutorial.dir", "target/tutorial")).resolve(projectName)
                .toAbsolutePath();
        assertTrue(projectDir.resolve("pom.xml").toFile().isFile(),
                "The archetype did not create " + projectDir + ", see the Maven output");

        new SWTBotShell(session.workbenchShell()).activate();
        session.bot().menu("File").menu("Import...").click();
        SWTBotShell importShell = session.bot().shell("Import");
        importShell.activate();
        importShell.bot().tree().expandNode("Maven").select("Existing Maven Projects");
        importShell.bot().button(IDialogConstants.NEXT_LABEL).click();

        SWTBotCombo rootDirectory = importShell.bot().comboBoxWithLabel("Root Directory:");
        rootDirectory.setText(projectDir.toString());
        importShell.bot().button("Refresh").click();
        SWTBotTree projects = importShell.bot().tree();
        session.bot().waitUntil(new DefaultCondition() {
            @Override
            public boolean test() {
                return projects.rowCount() > 0 && projects.getAllItems()[0].isChecked();
            }

            @Override
            public String getFailureMessage() {
                return "m2e did not find the pom.xml in " + projectDir;
            }
        }, Timing.MAVEN_PROJECT_SEARCH_TIMEOUT_MS);
        waits.untilEnabled(importShell, IDialogConstants.FINISH_LABEL);
        // like a reader who just typed the path: caret at the end, no selected text
        syncExec(() -> rootDirectory.widget.setSelection(new Point(Integer.MAX_VALUE, Integer.MAX_VALUE)));
        if (image != null) {
            shots.of(importShell, image);
        }

        importShell.bot().button(IDialogConstants.FINISH_LABEL).click();
        session.bot().waitUntil(Conditions.shellCloses(importShell), Timing.IMPORT_TIMEOUT_MS);
        waits.forBuild();

        IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(projectName);
        assertTrue(project.isOpen(), "Project " + projectName + " was not imported");
    }

    /**
     * "Context menu > Properties > Faktor-IPS Code Generator of the project": opens the property
     * page of the generator. The page is opened the way the menu entry does, because the entry does
     * not open the dialog under the test harness (nothing happens).
     */
    public SWTBotShell openBuilderPropertyPage(String projectName) {
        IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(projectName);
        session.workbenchShell().getDisplay().asyncExec(() -> PreferencesUtil
                .createPropertyDialogOn(session.workbenchShell(), project, BUILDER_PAGE, null, null).open());
        return waits.forDialog();
    }
}
