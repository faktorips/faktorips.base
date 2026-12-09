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

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.util.Map;

import org.eclipse.core.runtime.Platform;
import org.eclipse.equinox.p2.core.IProvisioningAgent;
import org.eclipse.equinox.p2.core.ProvisionException;
import org.eclipse.equinox.p2.engine.IProfile;
import org.eclipse.equinox.p2.engine.IProfileRegistry;
import org.eclipse.equinox.p2.ui.ProvisioningUI;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swtbot.swt.finder.waits.Conditions;
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotButton;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Screenshot;
import org.faktorips.doc.screenshots.common.Timing;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Workbench;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The installation of Faktor-IPS in the chapter "Hello Faktor-IPS" (image
 * {@code feature-installation}). This runs in an Eclipse that does not contain Faktor-IPS
 * (otherwise the dialog would hide the features as already installed) and loads the features from
 * the public update site of this release stream, so the image always shows the current version.
 */
@Order(1)
class InstallationScreenshots extends ChapterScreenshots {

    /**
     * The Eclipse of the test is not provisioned by p2, so the dialog "Install New Software"
     * complains that the installation is not configured for updates. An empty profile fixes that,
     * the dialog then lists all features of the update site as not installed - like the Eclipse of
     * a reader.
     */
    private static void createProfile() {
        IProvisioningAgent agent = ProvisioningUI.getDefaultUI().getSession().getProvisioningAgent();
        IProfileRegistry registry = agent.getService(IProfileRegistry.class);
        String id = System.getProperty("eclipse.p2.profile");
        if (registry.getProfile(id) == null) {
            try {
                registry.addProfile(id, Map.of(IProfile.PROP_INSTALL_FOLDER,
                        Platform.getInstallLocation().getURL().getPath()));
            } catch (ProvisionException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    /** Whether the update site is a p2 repository (simple or composite) that can be reached. */
    private static boolean hasContent(String updateSite) {
        for (String file : new String[] { "compositeContent.xml", "content.xml", "content.jar" }) {
            try {
                HttpURLConnection connection = (HttpURLConnection)URI.create(updateSite + "/" + file).toURL()
                        .openConnection();
                connection.setRequestMethod("HEAD");
                connection.setConnectTimeout((int)Timing.UI_TIMEOUT_MS);
                connection.setReadTimeout((int)Timing.UI_TIMEOUT_MS);
                if (connection.getResponseCode() == HttpURLConnection.HTTP_OK) {
                    return true;
                }
            } catch (IOException e) {
                // try the next file
            }
        }
        return false;
    }

    @Test
    @Order(1)
    void installFeatures() {
        String updateSite = System.getProperty("docscreenshots.updatesite");
        assertTrue(updateSite != null && updateSite.startsWith("http"), "No update site: " + updateSite);
        // The release stream of a new development version (e.g. v27_7 right after the release
        // 27.1.0) has no build yet.
        Assumptions.assumeTrue(hasContent(updateSite), "The update site " + updateSite + " has no content (yet)");

        // like Eclipse for Java Developers, which does not contain Faktor-IPS
        createProfile();
        syncExec(() -> Workbench.bringToFront(workbenchShell));
        waits.forUi();
        bot.menu("Help").menu("Install New Software...").click();
        SWTBotShell install = waits.forDialog();
        install.bot().button("Add...").click();
        SWTBotShell add = waits.forDialog();
        fields.enter(add.bot().textWithLabel("Name:"), "Faktor-IPS");
        fields.enter(add.bot().textWithLabel("Location:"), updateSite);
        waits.untilEnabled(add, "Add");
        add.bot().button("Add").click();
        bot.waitUntil(Conditions.shellCloses(add));

        // the features are loaded from the internet
        SWTBotTree features = install.bot().tree();
        bot.waitUntil(new DefaultCondition() {
            @Override
            public boolean test() {
                return features.rowCount() > 0;
            }

            @Override
            public String getFailureMessage() {
                return "The update site " + updateSite + " did not offer any features";
            }
        }, Timing.NETWORK_TIMEOUT_MS);
        // selecting before the update site is completely loaded does not stick, so select until
        // "Next" is enabled
        SWTBotButton selectAll = install.bot().button("Select All");
        SWTBotButton next = install.bot().button(IDialogConstants.NEXT_LABEL);
        bot.waitUntil(new DefaultCondition() {
            @Override
            public boolean test() {
                if (selectAll.isEnabled() && !next.isEnabled()) {
                    selectAll.click();
                }
                return next.isEnabled();
            }

            @Override
            public String getFailureMessage() {
                return "The features of " + updateSite + " cannot be selected";
            }
        }, Timing.NETWORK_TIMEOUT_MS, Timing.POLL_INTERVAL_MS);
        // the dialog is small, the six features should fit into the list
        syncExec(() -> install.widget.setSize(install.widget.getSize().x, install.widget.getSize().y + 150));
        for (SWTBotTreeItem category : features.getAllItems()) {
            category.expand();
        }
        install.bot().button(IDialogConstants.NEXT_LABEL).setFocus();

        Screenshot.ofShell(install.widget).save(language, Images.FEATURE_INSTALLATION);

        install.bot().button(IDialogConstants.CANCEL_LABEL).click();
        bot.waitUntil(Conditions.shellCloses(install));
        syncExec(() -> workbenchShell.forceActive());
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        FEATURE_INSTALLATION(Part.MODELING, "feature-installation", "feature-installation");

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
