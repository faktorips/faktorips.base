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

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.core.resources.IWorkspaceDescription;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.osgi.service.prefs.BackingStoreException;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.WorkbenchException;
import org.faktorips.devtools.core.ui.IpsUIPlugin;

/**
 * Brings the workbench into the state a tutorial reader starts with and helps waiting for it.
 */
public final class Workbench {

    public static final String JAVA_PERSPECTIVE = "org.eclipse.jdt.ui.JavaPerspective";
    public static final String PACKAGE_EXPLORER = "org.eclipse.jdt.ui.PackageExplorer";
    public static final String PROBLEMS = "org.eclipse.ui.views.ProblemView";
    public static final String PRODUCT_EXPLORER = "org.faktorips.devtools.core.ui.views.productDefinitionExplorer";
    public static final String PRODUCT_DEFINITION_PERSPECTIVE = "org.faktorips.devtools.core.productDefinitionPerspective";
    public static final String MODEL_EXPLORER = "org.faktorips.devtools.core.ui.views.modelExplorer";

    /**
     * How often in a row (every {@link Timing#JOB_POLL_INTERVAL_MS}) no job may be active for the
     * UI to be idle.
     */
    private static final int UI_IDLE_CHECKS = 3;

    // win32 constants for SetWindowPos
    private static final long HWND_TOPMOST = -1;
    private static final long HWND_NOTOPMOST = -2;
    private static final int SWP_NOSIZE = 0x0001;
    private static final int SWP_NOMOVE = 0x0002;
    private static final int SWP_SHOWWINDOW = 0x0040;

    private Workbench() {
        // utility
    }

    /**
     * Closes the welcome page, opens and resets the Java perspective (that is where the tutorial
     * starts), gives the window a fixed size and turns on "Build automatically".
     */
    public static void prepare() {
        String[] size = System.getProperty("docscreenshots.window", "1280x1000").split("x");
        int width = Integer.parseInt(size[0]);
        int height = Integer.parseInt(size[1]);
        syncExec(() -> {
            IWorkbench workbench = PlatformUI.getWorkbench();
            workbench.getIntroManager().closeIntro(workbench.getIntroManager().getIntro());
            IWorkbenchWindow window = workbench.getActiveWorkbenchWindow();
            try {
                IWorkbenchPage page = workbench.showPerspective(JAVA_PERSPECTIVE, window);
                page.resetPerspective();
            } catch (WorkbenchException e) {
                throw new IllegalStateException(e);
            }
            Shell shell = window.getShell();
            shell.setMaximized(false);
            shell.setBounds(0, 0, width, height);
            bringToFront(shell);
        });
        // Windows keeps a window that was started in the background inactive (grey title bars in
        // all dialogs)
        // until the user clicks into it
        Shell window = syncExec(() -> PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell());
        ContextMenus.giveWindowTheKeyboardFocus(window.getDisplay(), window);
        setAutoBuilding();
        setFormattingLocale();
        setDefaultValidityDate();
        checkDisplay();
    }

    /**
     * The wizards for product components and generations propose this date, see
     * {@link TutorialLanguage#month()}.
     */
    private static void setDefaultValidityDate() {
        IpsUIPlugin.getDefault().setDefaultValidityDate(new GregorianCalendar(TutorialLanguage.month().getYear(),
                TutorialLanguage.month().getMonthValue() - 1, 1));
    }

    /**
     * The images only look the same from run to run if the display is set up the same way. Scaling
     * other than 100 percent and a dark theme change every pixel of every image, so the run stops
     * before it takes the first screenshot. A blinking text caret only changes the images with a
     * focused text field, so it is reported. {@code -Ddocscreenshots.checkDisplay=false} switches
     * the check off, e.g. for trying a chapter on a laptop.
     */
    private static void checkDisplay() {
        if (!Boolean.parseBoolean(System.getProperty("docscreenshots.checkDisplay", "true"))) {
            return;
        }
        int zoom = syncExec(() -> PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell().getMonitor()
                .getZoom());
        boolean darkSystem = syncExec(Display::isSystemDarkTheme);
        String themeId = InstanceScope.INSTANCE.getNode("org.eclipse.e4.ui.css.swt.theme").get("themeid", "");
        if (zoom != 100) {
            throw new IllegalStateException(
                    "The display scaling is " + zoom + " percent, the images of the tutorial are "
                            + "taken at 100 percent (Windows: Settings > Display > Scale). Switch the check off with "
                            + "-Ddocscreenshots.checkDisplay=false.");
        }
        if (darkSystem || themeId.toLowerCase(Locale.ROOT).contains("dark")) {
            throw new IllegalStateException("The theme is dark (system dark theme: " + darkSystem + ", Eclipse theme '"
                    + themeId + "'), the images of the tutorial have the light theme. Switch the check off with "
                    + "-Ddocscreenshots.checkDisplay=false.");
        }
        if ("win32".equals(SWT.getPlatform())) {
            String blink = windowsCursorBlinkRate();
            if (!"-1".equals(blink)) {
                System.err.println("=== WARNING: the text caret blinks (CursorBlinkRate=" + blink + "), images with a "
                        + "focused text field then differ from run to run. Set the value CursorBlinkRate in "
                        + "HKCU\\Control Panel\\Desktop to -1 and log in again.");
            }
        }
    }

    private static String windowsCursorBlinkRate() {
        try {
            Process process = new ProcessBuilder("reg", "query", "HKCU\\Control Panel\\Desktop", "/v",
                    "CursorBlinkRate").redirectErrorStream(true).start();
            String output = new String(process.getInputStream().readAllBytes(),
                    StandardCharsets.UTF_8);
            process.waitFor();
            Matcher matcher = Pattern.compile("CursorBlinkRate\\s+REG_SZ\\s+(\\S+)")
                    .matcher(output);
            return matcher.find() ? matcher.group(1) : "not set";
        } catch (IOException e) {
            return "unknown";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "unknown";
        }
    }

    /**
     * Faktor-IPS formats and parses numbers and dates in its fields with its preference "datatype
     * formatting locale". Its default is the locale of the keyboard layout of the machine, not the
     * locale of the JVM, so the preference is set to the one of the tutorial language, as the
     * images follow the tutorial language and not the machine the tests run on.
     */
    private static void setFormattingLocale() {
        String ipsCore = "org.faktorips.devtools.core";
        IEclipsePreferences preferences = InstanceScope.INSTANCE.getNode(ipsCore);
        preferences.put(ipsCore + ".datatypeFormattingLocale",
                TutorialLanguage.current().formattingLocale().toString());
        try {
            preferences.flush();
        } catch (BackingStoreException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Brings the window in front of all other windows. On Windows {@link Shell#forceActive()} is
     * not enough: a process that does not have the focus (the test is started from a terminal) may
     * not activate its windows, they just flash in the task bar. Making the window topmost and
     * immediately not topmost again moves it to the top of the z-order anyway.
     */
    public static void bringToFront(Shell shell) {
        shell.forceActive();
        if (!"win32".equals(SWT.getPlatform())) {
            return;
        }
        try {
            Class<?> os = shell.getClass().getClassLoader().loadClass("org.eclipse.swt.internal.win32.OS");
            Method setWindowPos = os.getMethod("SetWindowPos", long.class, long.class, int.class, int.class,
                    int.class, int.class, int.class);
            long handle = shell.getClass().getField("handle").getLong(shell);
            setWindowPos.invoke(null, handle, HWND_TOPMOST, 0, 0, 0, 0, SWP_NOSIZE | SWP_NOMOVE | SWP_SHOWWINDOW);
            setWindowPos.invoke(null, handle, HWND_NOTOPMOST, 0, 0, 0, 0, SWP_NOSIZE | SWP_NOMOVE | SWP_SHOWWINDOW);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not bring " + shell.getText() + " to the front", e);
        }
    }

    public static Shell workbenchShell() {
        return syncExec(() -> PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell());
    }

    /** The tab folder a view is stacked in (contains the tabs and the view content). */
    public static CTabFolder tabFolderOf(SWTBotView view) {
        return syncExec(() -> {
            Control control = (Control)view.getWidget();
            Composite parent = control.getParent();
            while (parent != null && !(parent instanceof CTabFolder)) {
                parent = parent.getParent();
            }
            if (parent == null) {
                throw new IllegalStateException("View " + view.getTitle() + " is not in a tab folder");
            }
            return (CTabFolder)parent;
        });
    }

    /**
     * Waits until no job is running or waiting any more (Maven import, workspace build, Faktor-IPS
     * code generation, ...). The job manager has to be idle for a short while, because finished
     * jobs often schedule follow-up jobs.
     */
    public static void waitForBackgroundJobs(Duration timeout) {
        long end = System.nanoTime() + timeout.toNanos();
        int idleChecks = 0;
        while (idleChecks < 5) {
            if (System.nanoTime() > end) {
                throw new IllegalStateException("Background jobs still running after " + timeout + ": "
                        + describeJobs());
            }
            idleChecks = Job.getJobManager().isIdle() ? idleChecks + 1 : 0;
            sleep(Timing.JOB_POLL_INTERVAL_MS);
        }
    }

    private static String describeJobs() {
        StringBuilder sb = new StringBuilder();
        for (Job job : Job.getJobManager().find(null)) {
            if (job.getState() == Job.RUNNING || job.getState() == Job.WAITING) {
                sb.append(job.getName()).append(" (").append(job.getClass().getName()).append("); ");
            }
        }
        return sb.toString();
    }

    private static void setAutoBuilding() {
        IWorkspaceDescription description = ResourcesPlugin.getWorkspace().getDescription();
        if (!description.isAutoBuilding()) {
            description.setAutoBuilding(true);
            try {
                ResourcesPlugin.getWorkspace().setDescription(description);
            } catch (CoreException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    /**
     * Waits until the UI is idle: the UI thread has processed everything that was queued before,
     * and no job runs or waits to run (validation, content assist, generator, ...). Replaces a
     * fixed pause after a step that updates other widgets, so a slow node waits longer and a fast
     * one does not. A job that is still active after {@link Timing#UI_TIMEOUT_MS} is logged, the
     * step goes on.
     * <p>
     * Implicit jobs ({@code ThreadJob}) do not count: they exist while the UI thread holds a
     * scheduling rule, e.g. as long as a dialog is open that an action opened from within an
     * operation.
     */
    public static void waitForUi() {
        drainUiQueue();
        long end = System.nanoTime() + Duration.ofMillis(Timing.UI_TIMEOUT_MS).toNanos();
        int idleChecks = 0;
        while (idleChecks < UI_IDLE_CHECKS) {
            if (System.nanoTime() > end) {
                // a long build on a slow node is no reason to fail the step: go on like after a
                // fixed pause
                System.err.println("=== the UI is still busy after " + Timing.UI_TIMEOUT_MS + " ms, going on: "
                        + describeJobs());
                break;
            }
            idleChecks = noRealJobIsActive() ? idleChecks + 1 : 0;
            sleep(Timing.JOB_POLL_INTERVAL_MS);
        }
        drainUiQueue();
    }

    private static boolean noRealJobIsActive() {
        for (Job job : Job.getJobManager().find(null)) {
            int state = job.getState();
            if ((state == Job.RUNNING || state == Job.WAITING) && !job.getClass().getSimpleName().equals("ThreadJob")) {
                return false;
            }
        }
        return true;
    }

    private static void drainUiQueue() {
        // asyncExec runnables that were queued before are run before this one
        for (int i = 0; i < 2; i++) {
            syncExec(() -> {
                // nothing to do, the queue is processed first
            });
        }
    }

    public static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
