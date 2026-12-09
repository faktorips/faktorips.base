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

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.TabFolder;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotButton;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCheckBox;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCombo;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;

/**
 * Lookups for the form based editors of Faktor-IPS.
 */
public final class Widgets {

    private Widgets() {
        // utility
    }

    /**
     * The button with the given text in the section with the given title, as the editors have the
     * same buttons (e.g. "New...") in several sections.
     */
    public static SWTBotButton buttonInSection(Control root, String sectionTitle, String buttonText) {
        Button button = syncExec(() -> findButton(root, sectionTitle, buttonText));
        if (button == null) {
            throw new IllegalStateException("No button '" + buttonText + "' in section '" + sectionTitle + "'");
        }
        return new SWTBotButton(button);
    }

    private static Button findButton(Control control, String sectionTitle, String buttonText) {
        if (!control.isVisible()) {
            return null;
        }
        if (control instanceof Button button && buttonText.equals(button.getText())
                && sectionTitle.equals(sectionTitleOf(button))) {
            return button;
        }
        if (control instanceof Composite composite) {
            for (Control child : composite.getChildren()) {
                Button found = findButton(child, sectionTitle, buttonText);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /** The CTabFolder that is {@code levels} folders up from the control (1 = the closest). */
    public static CTabFolder enclosingTabFolder(Control control, int levels) {
        return syncExec(() -> {
            int found = 0;
            for (Control parent = control.getParent(); parent != null; parent = parent.getParent()) {
                if (parent instanceof CTabFolder folder && ++found == levels) {
                    return folder;
                }
            }
            throw new IllegalStateException("The control is not in " + levels + " tab folders");
        });
    }

    /** The page that the folder shows. */
    public static Control selectedPage(CTabFolder folder) {
        return syncExec(() -> folder.getSelection().getControl());
    }

    /**
     * The section (the heading with the content below it) that has the control, or is the control.
     */
    public static Control enclosingSection(Control control) {
        return syncExec(() -> {
            for (Control parent = control; parent != null; parent = parent.getParent()) {
                if (parent.getClass().getName().equals("org.eclipse.ui.forms.widgets.Section")) {
                    return parent;
                }
            }
            throw new IllegalStateException("The control is not in a section");
        });
    }

    /** The section (the heading with the content below it) with the given title. */
    public static Control sectionByTitle(Control root, String sectionTitle) {
        Control section = syncExec(() -> findSection(root, sectionTitle));
        if (section == null) {
            throw new IllegalStateException("No section '" + sectionTitle + "'");
        }
        return section;
    }

    private static Control findSection(Control control, String sectionTitle) {
        if (!control.isVisible()) {
            return null;
        }
        if (control.getClass().getName().equals("org.eclipse.ui.forms.widgets.Section")
                && sectionTitle.equals(textOf(control))) {
            return control;
        }
        if (control instanceof Composite composite) {
            for (Control child : composite.getChildren()) {
                Control found = findSection(child, sectionTitle);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * The group box (e.g. "Override / Derived Union" in the dialog of an association) with the
     * title.
     */
    public static Control groupByTitle(Control root, String title) {
        Control group = syncExec(() -> findGroup(root, title));
        if (group == null) {
            throw new IllegalStateException("No group '" + title + "'");
        }
        return group;
    }

    private static Control findGroup(Control control, String title) {
        if (control instanceof Group group && title.equals(group.getText())) {
            return group;
        }
        if (control instanceof Composite composite) {
            for (Control child : composite.getChildren()) {
                Control found = findGroup(child, title);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static String textOf(Control control) {
        try {
            return (String)control.getClass().getMethod("getText").invoke(control);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Shows every tab of the tab folders in the shell once and goes back to the first. Changing
     * e.g. the data type updates the second tab of the attribute dialog, and GTK crashes the JVM
     * when that tab was never shown.
     */
    public static void visitAllTabs(Control root) {
        syncExec(() -> visitTabs(root));
    }

    private static void visitTabs(Control control) {
        if (control instanceof TabFolder folder) {
            for (int i = folder.getItemCount() - 1; i >= 0; i--) {
                folder.setSelection(i);
            }
        }
        if (control instanceof Composite composite) {
            for (Control child : composite.getChildren()) {
                visitTabs(child);
            }
        }
    }

    /**
     * The check box whose text starts with the given prefix (the text ends with a variable part).
     */
    public static SWTBotCheckBox checkBoxStartingWith(Control root, String prefix) {
        Button button = syncExec(() -> findCheckBox(root, prefix));
        if (button == null) {
            throw new IllegalStateException("No check box starting with '" + prefix + "'");
        }
        return new SWTBotCheckBox(button);
    }

    private static Button findCheckBox(Control control, String prefix) {
        if (control instanceof Button button && (button.getStyle() & SWT.CHECK) != 0
                && button.getText().trim().startsWith(prefix.trim())) {
            return button;
        }
        if (control instanceof Composite composite) {
            for (Control child : composite.getChildren()) {
                Button found = findCheckBox(child, prefix);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * The text field right after the check box with the given text, e.g. "Create ID attribute:"
     * with the name of the attribute. A label cannot find such a field.
     */
    public static SWTBotText textAfterCheckBox(Control root, String checkBoxText) {
        Text text = syncExec(() -> findTextAfterCheckBox(root, checkBoxText));
        if (text == null) {
            throw new IllegalStateException("No text field after the check box '" + checkBoxText + "'");
        }
        return new SWTBotText(text);
    }

    private static Text findTextAfterCheckBox(Control control, String checkBoxText) {
        if (control instanceof Composite composite) {
            Control[] children = composite.getChildren();
            for (int i = 0; i < children.length; i++) {
                if (isCheckBoxWithText(children[i], checkBoxText)) {
                    for (int j = i + 1; j < children.length; j++) {
                        if (children[j] instanceof Text text) {
                            return text;
                        }
                    }
                }
            }
            for (Control child : children) {
                Text found = findTextAfterCheckBox(child, checkBoxText);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static boolean isCheckBoxWithText(Control control, String text) {
        if (control instanceof Button button) {
            return (button.getStyle() & SWT.CHECK) != 0 && text.equals(button.getText());
        }
        if (control instanceof Composite composite && composite.getChildren().length == 1) {
            return isCheckBoxWithText(composite.getChildren()[0], text);
        }
        return false;
    }

    /** The first table in the section with the given title. */
    public static SWTBotTable tableInSection(Control root, String sectionTitle) {
        Table table = syncExec(() -> findTable(root, sectionTitle));
        if (table == null) {
            throw new IllegalStateException("No table in section '" + sectionTitle + "'");
        }
        return new SWTBotTable(table);
    }

    private static Table findTable(Control control, String sectionTitle) {
        if (!control.isVisible()) {
            return null;
        }
        if (control instanceof Table table && sectionTitle.equals(sectionTitleOf(table))) {
            return table;
        }
        if (control instanceof Composite composite) {
            for (Control child : composite.getChildren()) {
                Table found = findTable(child, sectionTitle);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /** The text field of the active cell editor of a table (a child of the table itself). */
    public static SWTBotText cellEditorOf(SWTBotTable table) {
        Text text = syncExec(() -> {
            for (Control child : table.widget.getChildren()) {
                if (child instanceof Text candidate && candidate.isVisible()) {
                    return candidate;
                }
            }
            return null;
        });
        if (text == null) {
            throw new IllegalStateException("The table has no active cell editor");
        }
        return new SWTBotText(text);
    }

    /**
     * The text field inside a composite control whose class name ends with the given name (e.g.
     * {@code DatatypeRefControl}, a text field with a "Browse" button), which a label cannot find.
     * Only visible controls are searched, so that editors in the background do not interfere.
     */
    public static SWTBotText textInControl(Control root, String controlClassName) {
        Text text = syncExec(() -> findText(root, controlClassName));
        if (text == null) {
            throw new IllegalStateException("No " + controlClassName + " with a text field");
        }
        return new SWTBotText(text);
    }

    private static Text findText(Control control, String controlClassName) {
        if (!control.isVisible()) {
            return null;
        }
        if (control instanceof Composite composite) {
            if (control.getClass().getSimpleName().endsWith(controlClassName)) {
                // the text field may be inside a composite of the control
                Text text = firstOf(composite, Text.class);
                if (text != null) {
                    return text;
                }
            }
            for (Control child : composite.getChildren()) {
                Text found = findText(child, controlClassName);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /** The title of the closest enclosing {@code org.eclipse.ui.forms.widgets.Section}. */
    private static String sectionTitleOf(Control control) {
        for (Control parent = control.getParent(); parent != null; parent = parent.getParent()) {
            if (parent.getClass().getName().equals("org.eclipse.ui.forms.widgets.Section")) {
                try {
                    Method getText = parent.getClass().getMethod("getText");
                    return (String)getText.invoke(parent);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        return null;
    }

    /**
     * The control that is {@code n} positions after the label with the given text in the same
     * composite (product editors show a label followed by its edit composite, e.g. "Produktname"
     * and then the text field).
     */
    public static Control siblingAfterLabel(Control root, String labelText, int n) {
        Control result = syncExec(() -> findSiblingAfterLabel(root, labelText, n));
        if (result == null) {
            throw new IllegalStateException("No control " + n + " after label '" + labelText + "'");
        }
        return result;
    }

    private static Control findSiblingAfterLabel(Control control, String labelText, int n) {
        if (!control.isVisible() || !(control instanceof Composite composite)) {
            return null;
        }
        Control[] children = composite.getChildren();
        for (int i = 0; i < children.length; i++) {
            if (children[i] instanceof Label label && labelText.equals(label.getText())) {
                Control sibling = i + n < children.length ? children[i + n] : siblingOfAloneLabel(composite, n);
                if (sibling != null) {
                    return sibling;
                }
            }
        }
        for (Control child : children) {
            Control found = findSiblingAfterLabel(child, labelText, n);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /**
     * The control {@code n} positions after the composite of a label that is alone in it: the field
     * is next to that composite. {@code null} if the composite holds more than the label.
     */
    private static Control siblingOfAloneLabel(Composite composite, int n) {
        Composite parent = composite.getParent();
        if (composite.getChildren().length != 1 || parent == null) {
            return null;
        }
        Control[] siblings = parent.getChildren();
        int position = Arrays.asList(siblings).indexOf(composite);
        return position >= 0 && position + n < siblings.length ? siblings[position + n] : null;
    }

    /** The first text field in the control that is {@code n} positions after the label. */
    public static SWTBotText textAfterLabel(Control root, String labelText, int n) {
        Control sibling = siblingAfterLabel(root, labelText, n);
        Text text = syncExec(() -> firstOf(sibling, Text.class));
        if (text == null) {
            throw new IllegalStateException("No text field in the control after label '" + labelText + "'");
        }
        return new SWTBotText(text);
    }

    /** The first button in the control that is {@code n} positions after the label. */
    public static SWTBotButton buttonAfterLabel(Control root, String labelText, int n) {
        Control sibling = siblingAfterLabel(root, labelText, n);
        Button button = syncExec(() -> firstOf(sibling, Button.class));
        if (button == null) {
            throw new IllegalStateException("No button in the control after label '" + labelText + "'");
        }
        return new SWTBotButton(button);
    }

    private static <T extends Control> T firstOf(Control control, Class<T> type) {
        if (type.isInstance(control)) {
            return type.cast(control);
        }
        if (control instanceof Composite composite) {
            for (Control child : composite.getChildren()) {
                T found = firstOf(child, type);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * The index of the first row of the table whose text in the given column starts with the
     * prefix.
     */
    public static int rowStartingWith(SWTBotTable table, int column, String prefix) {
        List<String> rows = new ArrayList<>();
        for (int i = 0; i < table.rowCount(); i++) {
            String text = table.cell(i, column);
            if (text.regionMatches(true, 0, prefix, 0, prefix.length())) {
                return i;
            }
            rows.add(text);
        }
        throw new IllegalStateException("No row starting with '" + prefix + "', rows: " + rows);
    }

    /** The name with a capital first letter, as used in the names of getters and labels. */
    public static String capitalize(String name) {
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    /**
     * "Kann in {0} verändert werden" gives "Kann in ": the part of a text that does not depend on
     * the project.
     */
    public static String textBeforeParameter(String message) {
        return message.substring(0, message.indexOf("{0}"));
    }

    /** The index of the first item of the combo that contains the text. */
    public static int indexOfItemContaining(SWTBotCombo combo, String text) {
        String[] items = combo.items();
        for (int i = 0; i < items.length; i++) {
            if (items[i].contains(text)) {
                return i;
            }
        }
        throw new IllegalStateException("No item with '" + text + "' in " + Arrays.toString(items));
    }

    /**
     * "Click the symbol with the tooltip ... in the toolbar of the editor": for toolbars whose
     * buttons SWTBot does not find with {@code toolbarButtonWithTooltip}. The item of a visible
     * toolbar is selected like a click does it.
     */
    public static void clickToolItemWithTooltip(String tooltip) {
        ToolItem item = toolItemWithTooltip(tooltip);
        syncExec(() -> {
            Event event = new Event();
            event.widget = item;
            event.type = SWT.Selection;
            item.notifyListeners(SWT.Selection, event);
        });
    }

    /** The enabled item with the given tooltip of a visible toolbar. */
    public static ToolItem toolItemWithTooltip(String tooltip) {
        return syncExec(() -> {
            for (Shell shell : Display.getCurrent().getShells()) {
                if (!shell.isDisposed() && shell.isVisible()) {
                    ToolItem item = findToolItem(shell, tooltip);
                    if (item != null) {
                        return item;
                    }
                }
            }
            throw new IllegalStateException("No visible tool item with the tooltip '" + tooltip + "'");
        });
    }

    private static ToolItem findToolItem(Control control, String tooltip) {
        if (!control.isVisible()) {
            return null;
        }
        if (control instanceof ToolBar toolBar) {
            for (ToolItem item : toolBar.getItems()) {
                if (tooltip.equals(item.getToolTipText()) && item.isEnabled()) {
                    return item;
                }
            }
        }
        if (control instanceof Composite composite) {
            for (Control child : composite.getChildren()) {
                ToolItem found = findToolItem(child, tooltip);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /** The first visible tree below the control, e.g. the tree of a section of an editor. */
    public static Tree firstTreeIn(Control root) {
        Tree tree = syncExec(() -> findTree(root));
        if (tree == null) {
            throw new IllegalStateException("No tree in the control");
        }
        return tree;
    }

    private static Tree findTree(Control control) {
        if (!control.isVisible()) {
            return null;
        }
        if (control instanceof Tree tree) {
            return tree;
        }
        if (control instanceof Composite composite) {
            for (Control child : composite.getChildren()) {
                Tree found = findTree(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * The first button in the visible control with the given class name, e.g. the folder button of
     * a reference field.
     */
    public static SWTBotButton buttonInControl(Control root, String controlClassName) {
        Button button = syncExec(() -> findButtonIn(root, controlClassName, false));
        if (button == null) {
            throw new IllegalStateException("No " + controlClassName + " with a button");
        }
        return new SWTBotButton(button);
    }

    private static Button findButtonIn(Control control, String controlClassName, boolean inside) {
        if (!control.isVisible()) {
            return null;
        }
        boolean in = inside || control.getClass().getSimpleName().endsWith(controlClassName);
        if (in && control instanceof Button button) {
            return button;
        }
        if (control instanceof Composite composite) {
            for (Control child : composite.getChildren()) {
                Button found = findButtonIn(child, controlClassName, in);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * The visible table with the given number of columns, e.g. the rows of the editor of a table
     * content.
     */
    public static SWTBotTable visibleTableWithColumns(Control root, int columnCount) {
        Table table = syncExec(() -> findTableWithColumns(root, columnCount));
        if (table == null) {
            throw new IllegalStateException("No visible table with " + columnCount + " columns, tables: "
                    + syncExec(() -> describeTables(root)));
        }
        return new SWTBotTable(table);
    }

    private static Table findTableWithColumns(Control control, int columnCount) {
        if (!control.isVisible()) {
            return null;
        }
        if (control instanceof Table table && table.getColumnCount() == columnCount) {
            return table;
        }
        if (control instanceof Composite composite) {
            for (Control child : composite.getChildren()) {
                Table found = findTableWithColumns(child, columnCount);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static String describeTables(Control control) {
        StringBuilder out = new StringBuilder();
        if (control instanceof Table table) {
            out.append(table.isVisible() ? "visible " : "hidden ").append(table.getColumnCount()).append(" columns/")
                    .append(table.getItemCount()).append(" rows");
            if (table.getItemCount() > 0) {
                out.append(" first row '").append(table.getItem(0).getText()).append('\'');
            }
            out.append("; ");
        }
        if (control instanceof Composite composite) {
            for (Control child : composite.getChildren()) {
                out.append(describeTables(child));
            }
        }
        return out.toString();
    }
}
