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

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A piece of Java source code of the tutorial, written as text block with {@code ${name}}
 * placeholders for everything that depends on the language of the tutorial (class, attribute and
 * variable names, comments):
 *
 * <pre>
 * Template.of("""
 *         public void ${compute}() {
 *             ${result} = Money.NULL;
 *         }
 *         """).with("compute", language.premiumMethods()[1]).with("result", ...)
 * </pre>
 *
 * The text block is indented with four spaces per level, like the tutorial text. {@link #lines()}
 * turns them into tabs, as the code generator of Faktor-IPS indents the classes of the tutorial
 * project with tabs and a class must not mix both. A placeholder without a value, and a value
 * without a placeholder (typically a typo) fail the test.
 */
final class Template {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{(\\w+)}");
    private static final String INDENTATION = "    ";

    private final String text;
    private final Map<String, String> values = new HashMap<>();

    private Template(String text) {
        this.text = text;
    }

    static Template of(String textBlock) {
        return new Template(textBlock);
    }

    Template with(String name, String value) {
        if (values.put(name, value) != null) {
            throw new IllegalStateException("Value of ${" + name + "} set twice");
        }
        return this;
    }

    /**
     * The lines of the code, indented with tabs, without the line break at the end of the text
     * block.
     */
    String[] lines() {
        String resolved = resolve();
        if (resolved.endsWith("\n")) {
            resolved = resolved.substring(0, resolved.length() - 1);
        }
        return resolved.lines().map(Template::tabsForSpaces).toArray(String[]::new);
    }

    private String resolve() {
        Matcher matcher = PLACEHOLDER.matcher(text);
        StringBuilder result = new StringBuilder();
        Set<String> used = new HashSet<>();
        while (matcher.find()) {
            String name = matcher.group(1);
            String value = values.get(name);
            if (value == null) {
                throw new IllegalStateException("No value for ${" + name + "} in\n" + text);
            }
            used.add(name);
            matcher.appendReplacement(result, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(result);
        for (String name : values.keySet()) {
            if (!used.contains(name)) {
                throw new IllegalStateException("The template has no ${" + name + "}:\n" + text);
            }
        }
        return result.toString();
    }

    /**
     * Four leading spaces are one tab, the rest (e.g. the space of a comment line " * ...") stays.
     */
    private static String tabsForSpaces(String line) {
        int levels = 0;
        while (line.startsWith(INDENTATION, levels * INDENTATION.length())) {
            levels++;
        }
        return "\t".repeat(levels) + line.substring(levels * INDENTATION.length());
    }
}
