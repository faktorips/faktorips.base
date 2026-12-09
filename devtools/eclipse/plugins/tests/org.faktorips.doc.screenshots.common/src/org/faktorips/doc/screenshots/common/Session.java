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

import org.eclipse.swt.widgets.Shell;
import org.eclipse.swtbot.eclipse.finder.SWTWorkbenchBot;

/**
 * What all step helpers ({@link Waits}, {@link Dialogs}, {@link Fields}, ...) of a chapter work
 * with: the bot, the window of the workbench and the language of the tutorial.
 */
public record Session(SWTWorkbenchBot bot, Shell workbenchShell, TutorialLanguage language) {
    // data only
}
