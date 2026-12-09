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

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IncrementalProjectBuilder;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.faktorips.doc.screenshots.common.TutorialLanguage;

/**
 * The manual source code edits of the tutorial: the parts of the generated Java classes the reader
 * writes by hand. The projects of the tutorial end up with the same code as the tutorial text
 * shows.
 */
final class Sources {

    private static final String BEGIN_USER_CODE = "// begin-user-code";
    private static final String END_USER_CODE = "// end-user-code";

    private Sources() {
        // utility
    }

    /**
     * Replaces the lines between {@code // begin-user-code} and {@code // end-user-code} of a
     * method that is generated with {@code @restrainedmodifiable}.
     *
     * @param signature the start of the method declaration, e.g. {@code public String getFoo()}
     * @param lines the new lines, without indentation
     */
    static void replaceUserCode(TutorialLanguage language, String className, String signature, String... lines) {
        String source = read(language, className);
        int method = indexOf(source, signature, 0);
        int begin = indexOf(source, BEGIN_USER_CODE, method);
        int end = indexOf(source, END_USER_CODE, begin);
        String indentation = "\t\t";
        StringBuilder body = new StringBuilder("\n");
        for (String line : lines) {
            body.append(indentation).append(line).append('\n');
        }
        body.append(indentation);
        write(language, className,
                source.substring(0, begin + BEGIN_USER_CODE.length()) + body + source.substring(end));
    }

    /**
     * Like {@link #replaceUserCode(TutorialLanguage, String, String, String...)} with the code of a
     * template.
     */
    static void replaceUserCode(TutorialLanguage language, String className, String signature, Template code) {
        replaceUserCode(language, className, signature, code.lines());
    }

    /**
     * Like {@link #implementMethod(TutorialLanguage, String, String, String...)} with the code of a
     * template.
     */
    static void implementMethod(TutorialLanguage language, String className, String signature, Template code) {
        implementMethod(language, className, signature, code.lines());
    }

    /**
     * Like {@link #replaceComment(TutorialLanguage, String, String, String...)} with the code of a
     * template.
     */
    static void replaceComment(TutorialLanguage language, String className, String signature, Template code) {
        replaceComment(language, className, signature, code.lines());
    }

    /**
     * Marks a generated method as handwritten ({@code @generated NOT}) and adds a statement as
     * first line, so that the generator does not overwrite it.
     */
    static void insertIntoGeneratedMethod(TutorialLanguage language,
            String className,
            String signature,
            String statement) {
        String source = read(language, className);
        int method = indexOf(source, signature, 0);
        int marker = source.lastIndexOf("@generated", method);
        assertTrue(marker >= 0, "No @generated before " + signature);
        int bodyStart = source.indexOf('{', method) + 1;
        String edited = source.substring(0, marker) + "@generated NOT"
                + source.substring(marker + "@generated".length(), bodyStart) + "\n\t\t" + statement
                + source.substring(bodyStart);
        write(language, className, edited);
    }

    /**
     * Implements a generated method by hand: marks it {@code @generated NOT} and replaces its body.
     *
     * @param signature the start of the method declaration, e.g. {@code public void foo()}
     * @param lines the lines of the body, without the base indentation (nested blocks start with
     *            tabs)
     */
    static void implementMethod(TutorialLanguage language, String className, String signature, String... lines) {
        String source = read(language, className);
        int method = indexOf(source, signature, 0);
        int marker = source.lastIndexOf("@generated", method);
        assertTrue(marker >= 0, "No @generated before " + signature);
        int open = source.indexOf('{', method);
        int depth = 0;
        int close = open;
        for (int i = open; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                close = i;
                break;
            }
        }
        StringBuilder body = new StringBuilder("{\n");
        for (String line : lines) {
            body.append(line.isEmpty() ? "" : "\t\t" + line).append('\n');
        }
        body.append("\t");
        String edited = source.substring(0, marker) + "@generated NOT"
                + source.substring(marker + "@generated".length(), open)
                + body + source.substring(close);
        write(language, className, edited);
    }

    /** Replaces the first block comment inside a method by lines of code. */
    static void replaceComment(TutorialLanguage language, String className, String signature, String... lines) {
        String source = read(language, className);
        int method = indexOf(source, signature, 0);
        int start = indexOf(source, "/*", method);
        int end = indexOf(source, "*/", start) + 2;
        start = source.lastIndexOf('\n', start) + 1;
        StringBuilder code = new StringBuilder();
        for (String line : lines) {
            code.append("\t\t").append(line).append('\n');
        }
        write(language, className, source.substring(0, start) + code.toString().stripTrailing()
                + source.substring(end));
    }

    /** Adds members (e.g. private methods) at the end of a class. */
    static void addMembers(TutorialLanguage language, String className, String members) {
        String source = read(language, className);
        int end = source.lastIndexOf('}');
        write(language, className, source.substring(0, end) + "\n" + members + "\n" + source.substring(end));
    }

    /**
     * Adds the members of a template (e.g. private methods) at the end of a class, indented as
     * class members.
     */
    static void addMembers(TutorialLanguage language, String className, Template members) {
        addMembers(language, className, String.join("\n",
                Arrays.stream(members.lines()).map(line -> line.isEmpty() ? line : "\t" + line).toList()));
    }

    /** Removes a method including its Javadoc and annotations. */
    static void removeMethod(TutorialLanguage language, String className, String signature) {
        String source = read(language, className);
        int method = indexOf(source, signature, 0);
        int start = source.lastIndexOf("/**", method);
        assertTrue(start >= 0, "No Javadoc before " + signature);
        start = source.lastIndexOf('\n', start) + 1;
        int depth = 0;
        int end = source.indexOf('{', method);
        for (int i = end; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}' && --depth == 0) {
                end = i + 1;
                break;
            }
        }
        write(language, className, source.substring(0, start) + source.substring(end).replaceFirst("^\\s*\\n", ""));
    }

    /**
     * Works around the bug of the merge tool of the code generator (JMerge, FIPS-6252): a method
     * that was generated with a body and has to be abstract now (e.g. the getters of an association
     * that became a derived union) keeps its body, and the compiler says "Abstract methods do not
     * specify a body". The body is replaced by a semicolon.
     *
     * @param javaPackagePath the package of the class as a path, e.g.
     *            {@code org/faktorips/tutorial/model}
     * @return the number of methods that were corrected
     */
    static int removeBodiesOfAbstractMethods(String projectName, String javaPackagePath, String className) {
        IFile file = ResourcesPlugin.getWorkspace().getRoot().getProject(projectName)
                .getFile("src/main/java/" + javaPackagePath + '/' + className + ".java");
        String source;
        try (InputStream in = file.getContents()) {
            source = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException | CoreException e) {
            throw new IllegalStateException(e);
        }
        StringBuilder result = new StringBuilder();
        int corrected = 0;
        Matcher declaration = Pattern
                .compile("(public|protected) abstract [^;{}=]*\\)(\\s+throws [^;{}]*)?\\s*\\{").matcher(source);
        int copied = 0;
        while (declaration.find(copied)) {
            int depth = 0;
            int end = -1;
            for (int i = declaration.end() - 1; i < source.length(); i++) {
                char c = source.charAt(i);
                if (c == '{') {
                    depth++;
                } else if (c == '}' && --depth == 0) {
                    end = i + 1;
                    break;
                }
            }
            assertTrue(end > 0, "No end of the body of " + declaration.group());
            result.append(source, copied, declaration.start());
            String header = source.substring(declaration.start(), declaration.end() - 1).stripTrailing();
            result.append(header).append(';');
            copied = end;
            corrected++;
        }
        result.append(source.substring(copied));
        if (corrected > 0) {
            try {
                file.setContents(new ByteArrayInputStream(result.toString().getBytes(StandardCharsets.UTF_8)), true,
                        true,
                        null);
            } catch (CoreException e) {
                throw new IllegalStateException(e);
            }
        }
        return corrected;
    }

    /**
     * Runs a full build of the tutorial project, so that the generated code reflects the saved
     * model.
     */
    static void rebuild(TutorialLanguage language) {
        try {
            project(language).build(IncrementalProjectBuilder.FULL_BUILD,
                    new NullProgressMonitor());
        } catch (CoreException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Adds an import statement after the package declaration, as the quick fix of the Java editor
     * does.
     */
    static void addImport(TutorialLanguage language, String className, String qualifiedName) {
        String source = read(language, className);
        String statement = "import " + qualifiedName + ";";
        if (source.contains(statement)) {
            return;
        }
        int packageEnd = source.indexOf('\n', indexOf(source, "package ", 0)) + 1;
        write(language, className, source.substring(0, packageEnd) + "\n" + statement + source.substring(packageEnd));
    }

    /** Replaces the first occurrence of a text in a class, e.g. the type of a parameter. */
    static void replace(TutorialLanguage language, String className, String from, String to) {
        String source = read(language, className);
        int index = indexOf(source, from, 0);
        write(language, className, source.substring(0, index) + to + source.substring(index + from.length()));
    }

    /** Fails if the tutorial project has a Java compile error, e.g. because a method is missing. */
    static void assertNoJavaErrors(TutorialLanguage language) {
        try {
            for (IMarker marker : project(language).findMarkers("org.eclipse.jdt.core.problem", true,
                    IResource.DEPTH_INFINITE)) {
                assertTrue(marker.getAttribute(IMarker.SEVERITY, IMarker.SEVERITY_INFO) < IMarker.SEVERITY_ERROR,
                        "Java error in " + marker.getResource().getName() + ": "
                                + marker.getAttribute(IMarker.MESSAGE));
            }
        } catch (CoreException e) {
            throw new IllegalStateException(e);
        }
    }

    private static int indexOf(String source, String text, int from) {
        int index = source.indexOf(text, from);
        assertTrue(index >= 0, "Not found in the source: " + text);
        return index;
    }

    private static IProject project(TutorialLanguage language) {
        return ResourcesPlugin.getWorkspace().getRoot().getProject(language.projectName());
    }

    /**
     * The file of a class of the model project: a simple name is in the package of the tutorial, a
     * name like test.Foo in a sibling package.
     */
    private static IFile file(TutorialLanguage language, String className) {
        // a class name with a package, e.g. test.Foo, is relative to the base package, not to the
        // package of the tutorial
        String javaPackage = className.contains(".") ? language.basePackageName() : language.javaPackageName();
        return project(language).getFile("src/main/java/" + javaPackage.replace('.', '/') + '/'
                + className.replace('.', '/') + ".java");
    }

    private static String read(TutorialLanguage language, String className) {
        try (InputStream in = file(language, className).getContents()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException | CoreException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void write(TutorialLanguage language, String className, String source) {
        try {
            file(language, className).setContents(new ByteArrayInputStream(source.getBytes(StandardCharsets.UTF_8)),
                    true, true, null);
        } catch (CoreException e) {
            throw new IllegalStateException(e);
        }
    }
}
