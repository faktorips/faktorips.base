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

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swtbot.swt.finder.exceptions.WidgetNotFoundException;
import org.eclipse.swtbot.swt.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;

/** Opening, operating and closing dialogs and wizards, like a reader does with the mouse. */
public class Dialogs {

    private final Session session;
    private final Waits waits;

    public Dialogs(Session session, Waits waits) {
        this.session = session;
        this.waits = waits;
    }

    /**
     * "Click the symbol ... in the toolbar": opens the wizard of the action with the given id of
     * the plugin.xml of Faktor-IPS, e.g.
     * {@code org.faktorips.devtools.actions.OpenNewPcTypeWizardAction}.
     */
    public SWTBotShell openWizardFromToolbar(String actionId) {
        session.bot().toolbarButtonWithTooltip(Texts.plugin(CORE_UI, actionId + ".tooltip")).click();
        return waits.forDialog();
    }

    /** "Click Next >" */
    public void next(SWTBotShell wizard) {
        waits.untilEnabled(wizard, IDialogConstants.NEXT_LABEL);
        wizard.bot().button(IDialogConstants.NEXT_LABEL).click();
    }

    /** "Click Finish": the wizard closes and the build of the new files is done. */
    public void finish(SWTBotShell wizard) {
        closeWith(wizard, IDialogConstants.FINISH_LABEL);
        waits.forBuild();
    }

    /** "Click OK" */
    public void ok(SWTBotShell dialog) {
        closeWith(dialog, IDialogConstants.OK_LABEL);
    }

    /** "Click Cancel" */
    public void cancel(SWTBotShell dialog) {
        closeWith(dialog, IDialogConstants.CANCEL_LABEL);
    }

    /**
     * The OK button has the focus, as it has when the reader has entered everything: it is the
     * default in the image.
     */
    public void focusOk(SWTBotShell dialog) {
        dialog.bot().button(IDialogConstants.OK_LABEL).setFocus();
    }

    private void closeWith(SWTBotShell dialog, String buttonText) {
        waits.untilEnabled(dialog, buttonText);
        dialog.bot().button(buttonText).click();
        session.bot().waitUntil(Conditions.shellCloses(dialog));
    }

    /**
     * An action that opens a modal dialog from the UI thread and does not return until the dialog
     * is closed (SWTBot waits for the click to finish): the action happens in a thread of its own,
     * and the dialog is returned.
     */
    public SWTBotShell opens(String name, Runnable action) {
        startThread(name, action);
        return waits.forDialog();
    }

    /**
     * An action in a dialog that opens a modal dialog of its own, e.g. the Browse button of a
     * field. Like {@link #opens}, but the dialog that was open before is not the result.
     */
    public SWTBotShell opensFrom(SWTBotShell parent, String name, Runnable action) {
        startThread(name, action);
        Shell parentShell = parent.widget;
        return waits.forDialogOtherThan(parentShell, "No dialog opened by " + name);
    }

    private static void startThread(String name, Runnable action) {
        Thread opener = new Thread(action, name);
        opener.setDaemon(true);
        opener.start();
    }

    /**
     * "Select the entry in the list or tree of the wizard" (the entries may have a suffix, e.g. the
     * package).
     */
    public void selectInList(SWTBotShell wizard, String entry) {
        Waits.withTimeout(Timing.SETTLE_LONG_MS, () -> {
            try {
                SWTBotTable list = wizard.bot().table();
                list.select(Widgets.rowStartingWith(list, 0, entry));
            } catch (WidgetNotFoundException e) {
                wizard.bot().tree().select(entry);
            }
            return null;
        });
    }
}
