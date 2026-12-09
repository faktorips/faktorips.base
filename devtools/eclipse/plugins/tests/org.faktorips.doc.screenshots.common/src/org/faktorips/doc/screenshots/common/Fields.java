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

import static org.faktorips.doc.screenshots.common.Texts.CORE_UI;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.NumberFormat;
import java.text.ParsePosition;
import java.util.Arrays;
import java.util.function.Predicate;

import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCombo;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;

/**
 * Entering values into the fields of dialogs, editors and tables, and checking that the UI kept
 * them.
 */
public class Fields {

    private final Session session;
    private final Waits waits;

    public Fields(Session session, Waits waits) {
        this.session = session;
        this.waits = waits;
    }

    /** The text field with the label that is defined in the message class of Faktor-IPS. */
    public SWTBotText field(SWTBotShell dialog, String messagesClass, String labelKey) {
        return dialog.bot().textWithLabel(Texts.message(CORE_UI, messagesClass, labelKey));
    }

    /**
     * "Enter ... as name": types the text and checks that the dialog kept it. A dialog that is
     * still initializing or that updates dependent fields resets a field sometimes, so it is set
     * again.
     */
    public void enter(SWTBotText field, String value) {
        Waits.retry(() -> "The dialog did not accept the value '" + value + "', it shows '" + field.getText() + "'",
                () -> {
                    field.setText(value);
                    waits.forUi();
                    return value.equals(field.getText());
                });
    }

    /**
     * "Enter the value in the field of the editor": the editor takes the value over when the field
     * loses the focus, so another field gets it. Checks that the field kept the value.
     */
    public void inEditor(SWTBotText field, SWTBotText other, String value) {
        inEditor(field, other, value, value::equals);
    }

    /**
     * Like {@link #inEditor(SWTBotText, SWTBotText, String)}, for fields that show the value
     * reformatted (e.g. {@code 0.02} as {@code 0.020}, {@code 5000 EUR} as {@code 5,000.00 EUR}):
     * the digits are the same apart from trailing zeros, and so is the text around them.
     */
    public void inEditorReformatted(SWTBotText field, SWTBotText other, String value) {
        inEditor(field, other, value, shown -> sameDigitsAndUnit(value, shown));
    }

    private void inEditor(SWTBotText field, SWTBotText other, String value, Predicate<String> accepted) {
        Waits.retry(() -> "The field does not keep '" + value + "', it shows '" + field.getText() + "'", () -> {
            field.setText(value);
            other.setFocus();
            waits.forUi();
            return accepted.test(field.getText());
        });
    }

    private static boolean sameDigitsAndUnit(String entered, String shown) {
        return entered.replaceAll("[\\d.,\\s]", "").equals(shown.replaceAll("[\\d.,\\s]", ""))
                && shown.replaceAll("\\D", "").startsWith(entered.replaceAll("\\D", ""));
    }

    /** "Enter the data type": the text with the Browse button of the dialog of an attribute. */
    public void datatype(SWTBotShell dialog, String datatype) {
        enter(Widgets.textInControl(dialog.widget, "DatatypeRefControl"), datatype);
    }

    /**
     * The name and the data type of an attribute. The data type has to be entered first, as the
     * dialog clears it when the name is entered afterwards, and it is checked again after the name.
     */
    public void nameAndDatatype(SWTBotShell dialog, SWTBotText name, String nameValue, String datatype) {
        // Changing the data type updates the value set types of the second tab. If that tab was
        // never shown,
        // GTK sometimes crashes the JVM in Combo.removeAll, so look at it once, as a reader would.
        Widgets.visitAllTabs(dialog.widget);
        // the data type is a text with a "Browse" button, a label does not find its text
        SWTBotText datatypeField = Widgets.textInControl(dialog.widget, "DatatypeRefControl");
        enter(datatypeField, datatype);
        name.setText(nameValue);
        waits.forUi();
        enter(datatypeField, datatype);
    }

    /**
     * "Click into the cell and enter the value": a table with cell editors, e.g. the enumeration
     * values.
     */
    public void cell(SWTBotTable table, int row, int column, String value) {
        table.click(row, column);
        waits.forUi();
        SWTBotText editor;
        try {
            editor = Widgets.cellEditorOf(table);
        } catch (IllegalStateException e) {
            // the first click only selects the row
            table.click(row, column);
            waits.forUi();
            editor = Widgets.cellEditorOf(table);
        }
        editor.setText(value);
        // leaving the cell applies the value
        table.setFocus();
        waits.forUi();
        assertTrue(sameValue(value, table.cell(row, column)),
                "The cell shows '" + table.cell(row, column) + "' instead of '" + value + "'");
    }

    /**
     * The cell shows numbers in their short form: 0.8 for 0.80 (0,8 for 0,80 in the German
     * tutorial).
     */
    private static boolean sameValue(String entered, String shown) {
        if (entered.equals(shown)) {
            return true;
        }
        BigDecimal enteredNumber = parseNumber(entered);
        BigDecimal shownNumber = parseNumber(shown);
        return enteredNumber != null && shownNumber != null && enteredNumber.compareTo(shownNumber) == 0;
    }

    /**
     * The number in the format of the default locale, which is the one of the tutorial language, or
     * {@code null}.
     */
    private static BigDecimal parseNumber(String text) {
        DecimalFormat format = (DecimalFormat)NumberFormat.getInstance();
        format.setParseBigDecimal(true);
        ParsePosition position = new ParsePosition(0);
        Number number = format.parse(text, position);
        return number != null && position.getIndex() == text.length() ? (BigDecimal)number : null;
    }

    /**
     * "Click into the value of the property": the table of a property page opens a cell editor with
     * a combo. The first click can only select the row (e.g. while the dialog is still starting),
     * so the cell is clicked again until the editor is open, and the screenshot always shows it
     * open.
     *
     * @param dialog the dialog with the table
     * @param valueInEditor an entry of the combo of the cell editor, to find it among the other
     *            combos of the dialog
     * @return the combo of the cell editor
     */
    public SWTBotCombo cellEditorCombo(SWTBotShell dialog,
            SWTBotTable table,
            int row,
            int column,
            String valueInEditor) {
        table.select(row);
        table.click(row, column);
        waits.forUi();
        SWTBotCombo[] editor = new SWTBotCombo[1];
        long[] lastClick = { System.currentTimeMillis() };
        session.bot().waitUntil(new DefaultCondition() {
            @Override
            public boolean test() {
                editor[0] = comboWith(dialog, valueInEditor);
                if (editor[0] == null && System.currentTimeMillis() - lastClick[0] > 3_000) {
                    // the cell editor is not open yet
                    table.click(row, column);
                    lastClick[0] = System.currentTimeMillis();
                }
                return editor[0] != null;
            }

            @Override
            public String getFailureMessage() {
                return "The cell in row " + row + " opens no combo with the value " + valueInEditor + ", only"
                        + describeCombos(dialog);
            }
        });
        return editor[0];
    }

    /** The first combo of the dialog that offers the value, or {@code null}. */
    private static SWTBotCombo comboWith(SWTBotShell dialog, String value) {
        try {
            for (int i = 0;; i++) {
                SWTBotCombo combo = dialog.bot().comboBox(i);
                if (Arrays.asList(combo.items()).contains(value)) {
                    return combo;
                }
            }
        } catch (IndexOutOfBoundsException e) {
            // no more combos
            return null;
        }
    }

    private static String describeCombos(SWTBotShell dialog) {
        StringBuilder combos = new StringBuilder();
        try {
            for (int i = 0;; i++) {
                SWTBotCombo combo = dialog.bot().comboBox(i);
                combos.append(" [").append(combo.getText()).append(": ").append(Arrays.toString(combo.items()))
                        .append(']');
            }
        } catch (IndexOutOfBoundsException e) {
            // all combos listed
            return combos.toString();
        }
    }
}
