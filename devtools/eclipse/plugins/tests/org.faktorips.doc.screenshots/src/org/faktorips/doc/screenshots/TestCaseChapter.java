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

import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.ILaunch;
import org.eclipse.debug.core.model.IProcess;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.eclipse.ui.IWorkbenchPage;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Screenshot;
import org.faktorips.doc.screenshots.common.Texts;
import org.faktorips.doc.screenshots.common.Timing;
import org.faktorips.doc.screenshots.common.Widgets;
import org.faktorips.doc.screenshots.common.Workbench;

/**
 * The helpers of the chapters about test cases: editing a test case and running it in the test
 * runner.
 */
abstract class TestCaseChapter extends ChapterScreenshots {

    static final String RUNNER_JOB = "IPS Testrunner";
    static final String TEST_RUNNER = "org.faktorips.devtools.core.ui.views.testRunner";
    static final String TESTCASE_MESSAGES = "org.faktorips.devtools.core.ui.editors.testcase.Messages";
    private static final int RUN_ATTEMPTS = 3;
    private static final long RUN_WAIT_MS = 45_000;

    /**
     * Runs the test with the icon in the editor, waits for the end of the run and shows the test
     * runner.
     */
    void runTest() {
        runTest(() -> Widgets
                .clickToolItemWithTooltip(
                        Texts.message(CORE_UI, TESTCASE_MESSAGES, "TestCaseSection_ToolBar_RunTest")));
    }

    /**
     * Like {@link #runTest()}, but starts the run with the given action, e.g. the icon "Ermitteln
     * der erwarteten Werte".
     */
    void runTest(Runnable start) {
        // a runner job left over from a failed attempt would block waits.forBuild() forever
        endRunnerJob();
        waits.forBuild();
        // with a compile error, the test runner only shows a warning
        Sources.assertNoJavaErrors(language);
        String finished = Widgets.textBeforeParameter(
                Texts.message(CORE_UI, "org.faktorips.devtools.core.ui.views.testrunner.Messages",
                        "IpsTestRunnerViewPart_Message_TestFinishedAfterNSeconds"))
                .trim();
        DefaultCondition runFinished = new DefaultCondition() {
            @Override
            public boolean test() {
                return syncExec(() -> hasLabelStarting(workbenchShell, finished));
            }

            @Override
            public String getFailureMessage() {
                return "The test run did not finish";
            }
        };
        // CSOFF: IllegalCatch
        for (int attempt = 1;; attempt++) {
            start.run();
            Timing.testRunStartPause();
            try {
                bot.waitUntil(runFinished, attempt < RUN_ATTEMPTS ? RUN_WAIT_MS : 120_000);
                break;
            } catch (RuntimeException e) {
                if (attempt == RUN_ATTEMPTS) {
                    // what the process of the test run printed
                    for (ILaunch launch : DebugPlugin.getDefault().getLaunchManager().getLaunches()) {
                        System.err.println("=== Launch " + launch.getLaunchConfiguration().getName() + " terminated="
                                + launch.isTerminated());
                        for (IProcess process : launch.getProcesses()) {
                            System.err.println(
                                    "=== Process " + process.getLabel() + " terminated=" + process.isTerminated());
                            System.err.println(
                                    "=== out: " + process.getStreamsProxy().getOutputStreamMonitor().getContents());
                            System.err.println(
                                    "=== err: " + process.getStreamsProxy().getErrorStreamMonitor().getContents());
                        }
                    }
                    endRunnerJob();
                    throw e;
                }
                // The view shows "Finished after n seconds" only if its update job ticks once more
                // after the end of
                // the run, so the label is sometimes missing although the run is over: run the test
                // again.
                System.err.println("=== the test runner did not show the end of the run (attempt " + attempt + " of "
                        + RUN_ATTEMPTS + "), running the test again");
                endRunnerJob();
            }
        }
        // CSON: IllegalCatch
        endRunnerJob();
        waits.forUi();
    }

    /**
     * The test runner is started in a UI job that never ends by itself, which waits.forBuild()
     * would wait for.
     */
    void endRunnerJob() {
        for (int attempt = 0; attempt < 20; attempt++) {
            boolean found = false;
            for (Job job : Job.getJobManager().find(null)) {
                if (RUNNER_JOB.equals(job.getName())) {
                    if (!found) {
                        System.err.println("=== ending the test runner job '" + RUNNER_JOB + "'");
                    }
                    found = true;
                    job.done(Status.OK_STATUS);
                }
            }
            if (!found) {
                return;
            }
            Workbench.sleep(500);
        }
    }

    static boolean hasLabelStarting(Control control, String prefix) {
        if (control instanceof Label label && label.getText().trim().startsWith(prefix)) {
            return true;
        }
        if (control instanceof Composite composite) {
            for (Control child : composite.getChildren()) {
                if (hasLabelStarting(child, prefix)) {
                    return true;
                }
            }
        }
        return false;
    }

    void maximize(SWTBotEditor editor) {
        syncExec(() -> editor.getReference().getPage().setPartState(editor.getReference(),
                IWorkbenchPage.STATE_MAXIMIZED));
        waits.forUi();
    }

    /**
     * The test runner, maximized so that it shows the test runs and the failure details next to
     * each other.
     */
    void testRunnerScreenshot(DocImage image) {
        SWTBotView runner = bot.viewById(TEST_RUNNER);
        syncExec(() -> runner.getViewReference().getPage().setPartState(runner.getViewReference(),
                IWorkbenchPage.STATE_MAXIMIZED));
        waits.forUi();
        // without the empty space below the runs
        Screenshot.of(Workbench.tabFolderOf(runner)).bottomAtLastRowOf(runner.bot().table().widget, 150)
                .save(language, image);
        syncExec(() -> runner.getViewReference().getPage().setPartState(runner.getViewReference(),
                IWorkbenchPage.STATE_RESTORED));
        waits.forUi();
    }

    /**
     * The test case editor above the test runner, as the reader sees the result of a run: the
     * colour of the title and the bar of the runner. Nothing is maximized, so that both are in the
     * image.
     */
    void editorWithRunnerScreenshot(SWTBotEditor editor, DocImage image) {
        SWTBotView runner = bot.viewById(TEST_RUNNER);
        // the title of the editor shows the result only while the editor is the active part (the
        // editor resets it when
        // it is refreshed), so neither the runner nor the editor is activated here: the run only
        // made the runner visible
        // the tree is expanded before the run, a click now would end the display of the result in
        // the title
        Screenshot.of(editors.page(editor.bot().tree().widget))
                .including(Workbench.tabFolderOf(runner)).save(language, image);
    }

    void restoreEditor(SWTBotEditor editor) {
        syncExec(() -> editor.getReference().getPage().setPartState(editor.getReference(),
                IWorkbenchPage.STATE_RESTORED));
        waits.forUi();
    }

    /**
     * Makes the window lower so that the tree of a maximized test case editor has no empty space
     * below its last node: the reader sees a test case with all its nodes and no white lower half.
     *
     * @return the size that the window had, for
     *             {@link #restoreWindow(org.eclipse.swt.graphics.Point)}
     */
    org.eclipse.swt.graphics.Point shrinkWindowToTree(SWTBotTree tree, int margin) {
        org.eclipse.swt.graphics.Point old = syncExec(() -> workbenchShell.getSize());
        int excess = syncExec(() -> {
            org.eclipse.swt.widgets.TreeItem last = lastVisibleNode(tree.widget.getItems());
            if (last == null) {
                return 0;
            }
            org.eclipse.swt.graphics.Rectangle bounds = last.getBounds();
            return tree.widget.getClientArea().height - (bounds.y + bounds.height) - margin;
        });
        if (excess > 0) {
            syncExec(() -> workbenchShell.setSize(old.x, old.y - excess));
            waits.forUi();
        }
        return old;
    }

    /**
     * Makes the window as wide as the screen, so that the editor has room without being maximized:
     * maximizing the editor ends the display of the test result in its title.
     *
     * @return the size that the window had, for
     *             {@link #restoreWindow(org.eclipse.swt.graphics.Point)}
     */
    org.eclipse.swt.graphics.Point widenWindowToScreen() {
        org.eclipse.swt.graphics.Point old = syncExec(() -> workbenchShell.getSize());
        syncExec(() -> workbenchShell.setSize(
                Math.max(old.x, Math.min(workbenchShell.getDisplay().getBounds().width, 1800)),
                old.y));
        waits.forUi();
        return old;
    }

    void restoreWindow(org.eclipse.swt.graphics.Point size) {
        syncExec(() -> workbenchShell.setSize(size.x, size.y));
        waits.forUi();
    }

    private static org.eclipse.swt.widgets.TreeItem lastVisibleNode(org.eclipse.swt.widgets.TreeItem[] items) {
        if (items.length == 0) {
            return null;
        }
        org.eclipse.swt.widgets.TreeItem last = items[items.length - 1];
        if (last.getExpanded() && last.getItemCount() > 0) {
            org.eclipse.swt.widgets.TreeItem inside = lastVisibleNode(last.getItems());
            return inside != null ? inside : last;
        }
        return last;
    }

    /** Shows all nodes of the tree, as the reader sees the test data structure of a test case. */
    void expandAll(SWTBotTree tree) {
        for (SWTBotTreeItem item : tree.getAllItems()) {
            expandAll(item);
        }
        waits.forUi();
    }

    private static void expandAll(SWTBotTreeItem item) {
        item.expand();
        for (SWTBotTreeItem child : item.getItems()) {
            expandAll(child);
        }
    }

    static SWTBotTreeItem findNode(SWTBotTreeItem[] items, String text) {
        for (SWTBotTreeItem item : items) {
            if (item.getText().contains(text)) {
                return item;
            }
            item.expand();
            for (SWTBotTreeItem child : item.getItems()) {
                SWTBotTreeItem found = findNode(new SWTBotTreeItem[] { child }, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * "Hinzufügen": asks for the product component and does not return until that is answered (and
     * the next question).
     */
    SWTBotShell add() {
        return dialogs.opens("add",
                () -> Widgets.clickToolItemWithTooltip(
                        Texts.message(CORE_UI, TESTCASE_MESSAGES, "TestCaseSection_ButtonAdd")));
    }

    /**
     * "Wollen Sie die Testattribute mit den Vorbelegungswerten aus dem Produktbaustein
     * überschreiben?": Yes.
     */
    void overwriteTestAttributes() {
        SWTBotShell question = waits.forDialog();
        question.bot().button(IDialogConstants.YES_LABEL).click();
        bot.waitUntil(Conditions.shellCloses(question));
        waits.forUi();
    }

    static void dumpTree(String title, SWTBotTreeItem[] items, String indentation) {
        if (indentation.isEmpty()) {
            System.err.println("=== tree: " + title);
        }
        for (SWTBotTreeItem item : items) {
            System.err.println("=== " + indentation + item.getText());
            dumpTree(title, item.getItems(), indentation + "  ");
        }
    }

    SWTBotEditor openTestCase(String name) {
        SWTBotEditor editor = bot.editorByTitle(name);
        editor.show();
        return editor;
    }
}
