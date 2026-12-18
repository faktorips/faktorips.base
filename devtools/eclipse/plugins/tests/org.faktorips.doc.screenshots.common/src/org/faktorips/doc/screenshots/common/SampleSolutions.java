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
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Stream;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;

/**
 * The sample solutions of the tutorial: the projects that the tests create while they walk through
 * the tutorial are what a reader has at the end of it. After every chapter their content is written
 * to {@code <output>/samples/<folder of the sample solution in the tutorial repository>}, in the
 * layout of the tutorial repository like the images. The job that creates the update of the
 * tutorial copies it there, so a diff of the sample solutions shows what the generator or the
 * tutorial text now produce differently.
 * <p>
 * Only what the reader creates is written (model, product data, generated sources and resources,
 * {@code pom.xml}, {@code .ipsproject}, the manifest and the project settings), not what the
 * IDE derives ({@code .project}, {@code .classpath}), build output ({@code target}, {@code bin}), or the
 * license files. The
 * projects have no special settings: they are what the defaults of Eclipse and Maven produce, as
 * for a reader. Only the line endings of the text files are normalised to LF, so the result does
 * not depend on the platform of the run.
 */
public final class SampleSolutions {

    /** The files of a project that the IDE derives or that are license files. */
    private static final Set<String> EXCLUDED_FILES = Set.of(".project", ".classpath", ".gitignore", "LICENSE.txt",
            "agpl-3.0.txt");

    private SampleSolutions() {
        // utility class
    }

    private static Sample[] samples(TutorialLanguage language) {
        return new Sample[] {
                new Sample(language.projectName(),
                        language.choose("Musterlösung/faktorips-tutorial-hausratmodell", "SampleSolution/HomeModel")),
                new Sample(language.productsProjectName(), language.choose(
                        "Musterlösung/faktorips-tutorial-hausratprodukte", "SampleSolution/HomeProducts")),
                new Sample(language.choose("Grundmodell", "BaseModel"), language.choose(
                        "MusterlösungModellPartitionierung/grundmodell",
                        "SampleSolutionModelPartitioning/basemodel")),
                new Sample(language.choose("HausratSparte", "HomeLine"), language.choose(
                        "MusterlösungModellPartitionierung/hausratmodell",
                        "SampleSolutionModelPartitioning/homemodel")) };
    }

    /**
     * Writes the projects of the sample solutions that exist in the workspace. A project that a
     * later chapter has not created yet is skipped; the last chapter that has changed a project
     * wins, as the files of a closed project stay as they are.
     */
    public static void export(TutorialLanguage language) {
        Path output = Screenshot.outputDirectory().resolve("samples");
        Arrays.stream(samples(language)).forEach(sample -> export(sample, output));
    }

    private static void export(Sample sample, Path output) {
        IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(sample.project());
        if (!project.exists() || project.getLocation() == null) {
            return;
        }
        Path source = project.getLocation().toFile().toPath();
        Path target = output.resolve(sample.folder());
        try {
            deleteRecursively(target);
            Files.walkFileTree(source, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                    String path = source.relativize(file).toString().replace('\\', '/');
                    if (isPartOfSample(path)) {
                        write(file, target.resolve(path));
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attributes) {
                    String name = String.valueOf(dir.getFileName());
                    return dir.equals(source) || !("target".equals(name) || "bin".equals(name) || ".git".equals(name))
                            ? FileVisitResult.CONTINUE
                            : FileVisitResult.SKIP_SUBTREE;
                }
            });
        } catch (IOException e) {
            throw new UncheckedIOException("The sample solution " + sample.folder() + " could not be written", e);
        }
    }

    /**
     * Whether the file (path below the project folder, with slashes) is part of the sample: all of
     * the project except what the IDE derives and the license files. The product data folder has the
     * name of the language, so no folder is listed.
     */
    static boolean isPartOfSample(String path) {
        if (path.startsWith(".settings/")) {
            return path.endsWith(".prefs");
        }
        return !EXCLUDED_FILES.contains(path);
    }

    private static void write(Path file, Path target) throws IOException {
        Path folder = target.getParent();
        if (folder != null) {
            Files.createDirectories(folder);
        }
        byte[] content = Files.readAllBytes(file);
        if (isBinary(content)) {
            Files.write(target, content);
            return;
        }
        String text = new String(content, StandardCharsets.UTF_8).replace("\r\n", "\n").replace("\r", "\n");
        Files.writeString(target, text, StandardCharsets.UTF_8);
    }

    private static boolean isBinary(byte[] content) {
        for (byte b : content) {
            if (b == 0) {
                return true;
            }
        }
        return false;
    }

    private static void deleteRecursively(Path folder) throws IOException {
        if (!Files.exists(folder)) {
            return;
        }
        try (Stream<Path> files = Files.walk(folder)) {
            for (Path path : files.sorted((a, b) -> b.compareTo(a)).toList()) {
                Files.delete(path);
            }
        }
    }

    /** A project of the tutorial and the folder of its sample solution in the tutorial repository. */
    private record Sample(String project, String folder) {
    }
}
