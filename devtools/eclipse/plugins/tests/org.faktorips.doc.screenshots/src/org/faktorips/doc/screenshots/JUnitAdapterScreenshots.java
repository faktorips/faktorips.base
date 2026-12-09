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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Set;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.ILaunch;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotMenu;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.eclipse.swtbot.swt.finder.widgets.TimeoutException;
import org.eclipse.ui.IWorkbenchPage;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Screenshot;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Workbench;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial chapter "JUnit-Adapter für Faktor-IPS Testfälle" / "JUnit adapter for Faktor-IPS
 * test cases" (08_junit-adapter.adoc): the JUnit 5 test class that runs the test cases of the
 * repository and the JUnit view with its result.
 */
@Order(Chapters.TEST_JUNIT_ADAPTER)
class JUnitAdapterScreenshots extends ChapterScreenshots {

    private static final String JUNIT_VIEW = "org.eclipse.jdt.junit.ResultView";
    private static final int RUN_ATTEMPTS = 3;

    private String className() {
        return language.choose("HausratJUnit5Test", "HomeContentsJUnit5Test");
    }

    /**
     * The code of the tutorial: an adapter that makes JUnit 5 dynamic tests of the Faktor-IPS test
     * cases.
     */
    @Test
    @Order(1)
    void createJUnit5Test() throws CoreException {
        explorers.openPerspective(Workbench.JAVA_PERSPECTIVE);
        String toc = "org/faktorips/tutorial/" + language.productsSourceFolder()
                + "/internal/faktorips-repository-toc.xml";
        String source = """
                import java.util.stream.Stream;

                import org.faktorips.runtime.ClassloaderRuntimeRepository;
                import org.faktorips.runtime.IRuntimeRepository;
                import org.faktorips.runtime.test.IpsTestSuiteJUnit5Adapter;

                import org.junit.jupiter.api.DynamicTest;
                import org.junit.jupiter.api.TestFactory;

                public class %1$s extends IpsTestSuiteJUnit5Adapter {

                    @TestFactory
                    public Stream<DynamicTest> getTests() {
                        IRuntimeRepository repository = ClassloaderRuntimeRepository.create(
                                "%2$s");

                        return createTests(repository.getIpsTest(""));
                    }
                }
                """.formatted(className(), toc);
        IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(language.productsProjectName());
        IFile file = project.getFile("src/test/java/" + className() + ".java");
        file.create(new ByteArrayInputStream(source.getBytes(StandardCharsets.UTF_8)), true, null);
        waits.forBuild();
        Sources.assertNoJavaErrors(language);
    }

    /**
     * "Führen wir die Testklassen mit dem jeweiligen JUnit-Testrunner aus, sehen wir, wie unsere
     * Faktor-IPS-Testfälle ... interpretiert werden."
     */
    @Test
    @Order(2)
    void runWithJUnit() {
        explorers.packageExplorer().show();
        SWTBotTreeItem item = explorers.node(explorers.packageExplorer(), language.productsProjectName(),
                "src/test/java",
                "(default package)", className() + ".java");
        item.select();
        SWTBotView lastView = null;
        for (int attempt = 1; attempt <= RUN_ATTEMPTS; attempt++) {
            runAsJUnit(item);
            lastView = bot.viewById(JUNIT_VIEW);
            // The header of the view (its content description) shows "Finished after n seconds"
            // when the view has seen
            // the end of the run. Sometimes it shows the name of the test class instead, and stays
            // that way: run again.
            if (headerShowsEnd(lastView, 15_000)) {
                break;
            }
            System.err.println("=== the JUnit view does not show the end of the run, its header is '"
                    + syncExec(() -> bot.viewById(JUNIT_VIEW).getViewReference().getContentDescription())
                    + "' (attempt " + attempt + " of " + RUN_ATTEMPTS + ")");
        }
        SWTBotView view = lastView;
        // the tests are results of dynamic tests: expand them and select the failed one, which
        // shows its trace
        view.show();
        SWTBotTree tree = view.bot().tree();
        SWTBotTreeItem suite = tree.getAllItems()[0].expand();
        bot.waitUntil(new DefaultCondition() {
            @Override
            public boolean test() {
                return suite.getItems().length > 0;
            }

            @Override
            public String getFailureMessage() {
                return "The JUnit view shows no tests";
            }
        });
        SWTBotTreeItem factory = suite.getItems()[0].expand();
        for (SWTBotTreeItem test : factory.getItems()) {
            if (test.getText().startsWith(language.testCaseName() + ' ')) {
                test.select();
            }
        }
        waits.forUi();
        assertTrue(headerShowsEnd(view, 1_000), "The JUnit view does not show the end of the run");
        // a view that was opened minimized has to be restored before it can be maximized
        syncExec(() -> view.getViewReference().getPage().setPartState(view.getViewReference(),
                IWorkbenchPage.STATE_RESTORED));
        view.show();
        waits.forUi();
        // not maximized: in the narrow folder of the view, the progress bar is below the numbers,
        // as in the tutorial
        Screenshot.of(Workbench.tabFolderOf(view)).bottomAtLastItemOf(view.bot().tree().widget, 60)
                .save(language, Images.TEST_JUNIT);
        syncExec(() -> view.getViewReference().getPage().setPartState(view.getViewReference(),
                IWorkbenchPage.STATE_RESTORED));
    }

    /** "Run As > JUnit Test" and waits until the launch is over. */
    private void runAsJUnit(SWTBotTreeItem item) {
        // the second attempt starts with the JUnit view in front
        explorers.packageExplorer().show();
        item.select();
        SWTBotMenu runAs = item.contextMenu("Run As");
        String junit = runAs.menuItems().stream().filter(text -> text.contains("JUnit")).findFirst()
                .orElseThrow(() -> new IllegalStateException("No JUnit launch in " + runAs.menuItems()));
        Set<ILaunch> before = Set.of(DebugPlugin.getDefault().getLaunchManager().getLaunches());
        runAs.menu(junit).click();
        waits.forUi();
        bot.waitUntil(new DefaultCondition() {
            @Override
            public boolean test() {
                for (ILaunch launch : DebugPlugin.getDefault().getLaunchManager().getLaunches()) {
                    if (!launch.isTerminated()) {
                        return false;
                    }
                }
                // a new launch has to be there, the ones of the attempts before are over (a launch
                // of the same
                // configuration may replace the old one, so the number of launches does not tell)
                return Arrays.stream(DebugPlugin.getDefault().getLaunchManager().getLaunches())
                        .anyMatch(launch -> !before.contains(launch));
            }

            @Override
            public String getFailureMessage() {
                return "The JUnit run did not finish";
            }
        }, 120_000);
        waits.forUi();
    }

    private boolean headerShowsEnd(SWTBotView view, long timeoutMillis) {
        try {
            bot.waitUntil(new DefaultCondition() {
                @Override
                public boolean test() {
                    return syncExec(() -> view.getViewReference().getContentDescription().startsWith("Finished after"));
                }

                @Override
                public String getFailureMessage() {
                    return "The JUnit view does not show the end of the run";
                }
            }, timeoutMillis);
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        TEST_JUNIT(Part.TESTING, "junit", "junit_test");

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
