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

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IProjectDescription;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IncrementalProjectBuilder;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestExecutionExceptionHandler;

/**
 * Makes the chapters runnable one by one: after each successful chapter the projects of the
 * workspace are copied to a snapshot, and a run that starts at a later chapter restores the
 * snapshot of the chapter before it instead of running all chapters before.
 * <p>
 * Parameters (system properties, in the pom as {@code docscreenshots.snapshots} and
 * {@code docscreenshots.from}):
 * <ul>
 * <li>{@code docscreenshots.snapshots}: the folder of the snapshots. Without it, nothing is saved.
 * <li>{@code docscreenshots.from}: the class of the first chapter to run, e.g.
 * {@code TestCaseScreenshots}. The chapters before are skipped, and the snapshot of the last
 * chapter before is restored. A full run has to create the snapshots first.
 * </ul>
 * Only the projects are part of a snapshot, not the preferences of the workspace and not the open
 * editors: a chapter must open what it needs.
 */
public class Snapshots implements ExecutionCondition, AfterAllCallback, TestExecutionExceptionHandler {

    private static final String SNAPSHOTS = "docscreenshots.snapshots";
    private static final String FROM = "docscreenshots.from";

    private static boolean fromReached;
    private static boolean restored;
    private boolean failed;

    @Override
    public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
        String from = from();
        Class<?> chapter = context.getTestClass().orElse(null);
        if (from == null || chapter == null
                || context.getParent().flatMap(ExtensionContext::getTestClass).isPresent()) {
            return ConditionEvaluationResult.enabled("all chapters run");
        }
        if (!fromReached && chapter.getSimpleName().equals(from)) {
            fromReached = true;
        }
        return fromReached ? ConditionEvaluationResult.enabled("from " + from)
                : ConditionEvaluationResult.disabled("before " + from);
    }

    @Override
    public void handleTestExecutionException(ExtensionContext context, Throwable throwable) throws Throwable {
        failed = true;
        throw throwable;
    }

    @Override
    public void afterAll(ExtensionContext context) {
        if (!failed) {
            // the sample solutions of the tutorial are the projects at the end of the chapter
            Workbench.waitForBackgroundJobs(Timing.BUILD_TIMEOUT);
            SampleSolutions.export(TutorialLanguage.current());
        }
        Path snapshots = snapshots();
        if (snapshots == null || failed || from() != null) {
            // a snapshot of a run that skipped chapters is the same as the one that exists, a
            // failed chapter is incomplete
            return;
        }
        Class<?> chapter = context.getRequiredTestClass();
        Workbench.waitForBackgroundJobs(Timing.BUILD_TIMEOUT);
        save(snapshots.resolve(name(chapter)));
    }

    /**
     * Restores the snapshot of the chapter before the first chapter of this run, if a start chapter
     * is given.
     */
    static void restoreIfRequested(Class<?> firstChapter) {
        String from = from();
        if (from == null || restored) {
            return;
        }
        restored = true;
        Path snapshots = snapshots();
        if (snapshots == null || !Files.isDirectory(snapshots)) {
            throw new IllegalStateException("No snapshots in " + snapshots + ": run all chapters once first");
        }
        String limit = name(firstChapter);
        List<Path> before = new ArrayList<>();
        try (Stream<Path> dirs = Files.list(snapshots)) {
            dirs.filter(dir -> String.valueOf(dir.getFileName()).compareTo(limit) < 0).sorted().forEach(before::add);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (before.isEmpty()) {
            throw new IllegalStateException("No snapshot before " + limit + " in " + snapshots);
        }
        restore(before.get(before.size() - 1));
        Workbench.waitForBackgroundJobs(Timing.BUILD_TIMEOUT);
    }

    private static String name(Class<?> chapter) {
        Order order = chapter.getAnnotation(Order.class);
        return String.format("%04d-%s", order == null ? 0 : order.value(), chapter.getSimpleName());
    }

    private static String from() {
        String from = System.getProperty(FROM, "").trim();
        // Surefire passes a property without value as "null"
        return from.isEmpty() || "null".equals(from) || from.startsWith("${") ? null : from;
    }

    private static Path snapshots() {
        String folder = System.getProperty(SNAPSHOTS, "").trim();
        return folder.isEmpty() ? null : Path.of(folder);
    }

    private static void save(Path snapshot) {
        try {
            deleteRecursively(snapshot);
            Files.createDirectories(snapshot);
            for (IProject project : ResourcesPlugin.getWorkspace().getRoot().getProjects()) {
                project.refreshLocal(IResource.DEPTH_INFINITE, new NullProgressMonitor());
                copy(project.getLocation().toFile().toPath(), snapshot.resolve(project.getName()));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (CoreException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void restore(Path snapshot) {
        try (Stream<Path> projects = Files.list(snapshot)) {
            Path root = ResourcesPlugin.getWorkspace().getRoot().getLocation().toFile().toPath();
            for (Path source : projects.toList()) {
                Path target = root.resolve(source.getFileName());
                deleteRecursively(target);
                copy(source, target);
                IProjectDescription description = ResourcesPlugin.getWorkspace()
                        .loadProjectDescription(org.eclipse.core.runtime.Path.fromOSString(
                                target.resolve(".project").toString()));
                IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(description.getName());
                project.create(description, new NullProgressMonitor());
                project.open(new NullProgressMonitor());
            }
            // the table of contents of the runtime repository is only complete after a full build:
            // the incremental
            // builds of the chapter would write a table of contents with just the changed objects
            ResourcesPlugin.getWorkspace().build(IncrementalProjectBuilder.CLEAN_BUILD, new NullProgressMonitor());
            ResourcesPlugin.getWorkspace().build(IncrementalProjectBuilder.FULL_BUILD, new NullProgressMonitor());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (CoreException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void copy(Path source, Path target) throws IOException {
        Files.walkFileTree(source, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                Files.createDirectories(target.resolve(source.relativize(dir).toString()));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.copy(file, target.resolve(source.relativize(file).toString()));
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static void deleteRecursively(Path folder) throws IOException {
        if (!Files.exists(folder)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(folder)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }
}
