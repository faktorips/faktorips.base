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

import org.eclipse.swt.widgets.Shell;
import org.eclipse.swtbot.eclipse.finder.SWTWorkbenchBot;
import org.eclipse.swtbot.swt.finder.junit5.SWTBotJunit5Extension;
import org.eclipse.swtbot.swt.finder.utils.SWTBotPreferences;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestInstance.Lifecycle;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * Base class of the chapters of the tutorial. A chapter continues where the previous chapter ended,
 * so all chapters run in one workbench, ordered by {@code @Order} on the class
 * ({@code junit-platform.properties}), and their steps by {@code @Order} on the methods.
 * <p>
 * The steps a reader does in the tutorial ("open the wizard in the toolbar", "click Finish", "edit
 * the attribute", "save the editor", ...) are the methods of the helpers that this class provides,
 * grouped by what they work with, so a chapter reads like the text of the tutorial:
 * <ul>
 * <li>{@link #waits}: waiting for the UI, the build, a dialog; repeating a step</li>
 * <li>{@link #dialogs}: opening, operating and closing dialogs and wizards; {@link #layout}: their
 * size and place; {@link #shots}: their images</li>
 * <li>{@link #fields}: entering values into fields and cells</li>
 * <li>{@link #editors}: the editors of Faktor-IPS, their pages and sections</li>
 * <li>{@link #explorers}: views, perspectives, projects</li>
 * <li>{@link #creation}: the wizards that create the things of the tutorial</li>
 * </ul>
 * If a step fails, the widgets of all open windows are printed to find out what the step could not
 * find.
 */
@ExtendWith({ SWTBotJunit5Extension.class, Snapshots.class })
@TestInstance(Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public abstract class ChapterScreenshots {

    @RegisterExtension
    public static final WidgetDumpOnFailure DUMP = new WidgetDumpOnFailure();

    private static boolean workbenchPrepared;

    // CSOFF: VisibilityModifier (the fixture of a chapter, used by all steps of its subclasses)
    public final TutorialLanguage language = TutorialLanguage.current();
    public SWTWorkbenchBot bot;
    public Shell workbenchShell;

    public Waits waits;
    public Dialogs dialogs;
    public DialogLayout layout;
    public DialogShots shots;
    public Fields fields;
    public Explorers explorers;
    public Editors editors;
    public Creation creation;
    // CSON: VisibilityModifier

    @BeforeAll
    public void prepareChapter() {
        SWTBotPreferences.TIMEOUT = Timing.UI_TIMEOUT_MS;
        bot = new SWTWorkbenchBot();
        if (!workbenchPrepared) {
            Workbench.prepare();
            workbenchPrepared = true;
        }
        Snapshots.restoreIfRequested(getClass());
        workbenchShell = Workbench.workbenchShell();
        createHelpers(new Session(bot, workbenchShell, language));
        waits.forBuild();
    }

    private void createHelpers(Session session) {
        waits = new Waits(session);
        dialogs = new Dialogs(session, waits);
        layout = new DialogLayout(waits);
        shots = new DialogShots(session, waits, dialogs, layout);
        fields = new Fields(session, waits);
        explorers = new Explorers(session, waits, shots);
        editors = new Editors(session, waits, dialogs, fields, shots, explorers);
        creation = new Creation(session, waits, dialogs, fields, shots, layout, editors, explorers);
    }
}
