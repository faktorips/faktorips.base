/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.model.internal;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import java.util.Set;

import org.faktorips.abstracttest.AbstractIpsPluginTest;
import org.faktorips.devtools.abstraction.AFile;
import org.faktorips.devtools.abstraction.AFolder;
import org.faktorips.devtools.abstraction.AResourceDelta.AResourceDeltaKind;
import org.faktorips.devtools.abstraction.Abstractions;
import org.faktorips.devtools.model.IIpsModel;
import org.faktorips.devtools.model.IIpsSrcFilesChangeListener;
import org.faktorips.devtools.model.IpsSrcFilesChangedEvent;
import org.faktorips.devtools.model.internal.pctype.PolicyCmptType;
import org.faktorips.devtools.model.ipsobject.IIpsSrcFile;
import org.faktorips.devtools.model.ipsobject.IpsObjectType;
import org.faktorips.devtools.model.ipsproject.IIpsPackageFragment;
import org.faktorips.devtools.model.ipsproject.IIpsPackageFragmentRoot;
import org.faktorips.devtools.model.ipsproject.IIpsProject;
import org.faktorips.devtools.model.pctype.IPolicyCmptType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class IpsSrcFilesChangeListenerTest extends AbstractIpsPluginTest implements IIpsSrcFilesChangeListener {
    private IIpsProject pdProject;
    private IIpsPackageFragmentRoot pdRootFolder;
    private IIpsPackageFragment pdFolder;
    private IIpsSrcFile pdSrcFile;
    private PolicyCmptType pcType;
    private IPolicyCmptType supertype;
    private IPolicyCmptType supersupertype;
    private volatile IpsSrcFilesChangedEvent event;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        if (Abstractions.isEclipseRunning()) {
            super.setUp();
            pdProject = this.newIpsProject("TestProject");
            pdRootFolder = pdProject.getIpsPackageFragmentRoots()[0];
            pdFolder = pdRootFolder.createPackageFragment("products.folder", true, null);
            pdSrcFile = pdFolder.createIpsFile(IpsObjectType.POLICY_CMPT_TYPE, "TestPolicy", true, null);
            pcType = (PolicyCmptType)pdSrcFile.getIpsObject();

            // create two more types that act as supertype and supertype's supertype
            IIpsSrcFile file1 = pdFolder.createIpsFile(IpsObjectType.POLICY_CMPT_TYPE, "Supertype", true, null);
            supertype = (PolicyCmptType)file1.getIpsObject();
            IIpsSrcFile file2 = pdFolder.createIpsFile(IpsObjectType.POLICY_CMPT_TYPE, "Supersupertype", true, null);
            supersupertype = (PolicyCmptType)file2.getIpsObject();
            pcType.setSupertype(supertype.getQualifiedName());
            supertype.setSupertype(supersupertype.getQualifiedName());
            IIpsModel.get().addIpsSrcFilesChangedListener(this);
        }
    }

    @Test
    public void testIpsSrcFilesChanged() throws InterruptedException {
        if (Abstractions.isEclipseRunning()) {
            // TODO: Gibt es eine Möglichkeit zwei save-Event gleichzeitig zu testen (saveAll)
            pcType.getIpsSrcFile().save(null);

            boolean status = false;
            int counter = 1;
            while (!(status || counter > 1000)) {
                status = event != null;
                Thread.sleep(counter *= 10);
            }
            Set<IIpsSrcFile> ipsSrcFiles = event.getChangedIpsSrcFiles();
            for (IIpsSrcFile ipsSrcFile : ipsSrcFiles) {
                assertTrue("TestPolicy.ipspolicycmpttype".equals(ipsSrcFile.getName()));
            }
        }
    }

    @Test
    public void testIpsSrcFilesChanged_NewFileInSourceFolderBelowProjectRoot() {
        if (Abstractions.isEclipseRunning()) {
            AFolder main = pdProject.getProject().getFolder("sources").getFolder("main");
            pdProject.getProject().getFolder("sources").create(null);
            main.create(null);
            newIpsPackageFragmentRoot(pdProject, main, "ips");
            IIpsPackageFragmentRoot nestedRoot = pdProject.findIpsPackageFragmentRoot("sources/main/ips");
            IIpsPackageFragment fragment = nestedRoot.createPackageFragment("products", true, null);
            event = null;

            IIpsSrcFile created = fragment.createIpsFile(IpsObjectType.POLICY_CMPT_TYPE, "Created", true, null);

            awaitEvent();
            assertThat(event != null && event.getChangedIpsSrcFiles().contains(created), is(true));
            assertThat(event.getResourceDelta(created).getKind(), is(AResourceDeltaKind.ADDED));
        }
    }

    @Test
    public void testIpsSrcFilesChanged_NonIpsFileInSourceFolderBelowProjectRoot() {
        if (Abstractions.isEclipseRunning()) {
            event = null;

            AFile textFile = ((AFolder)pdFolder.getCorrespondingResource()).getFile("notes.txt");
            textFile.create(new ByteArrayInputStream("text".getBytes(StandardCharsets.UTF_8)), null);
            AFile imageFile = ((AFolder)pdFolder.getCorrespondingResource()).getFile("icon.png");
            imageFile.create(new ByteArrayInputStream(new byte[] { 1 }), null);

            awaitEvent();
            assertThat(event == null || event.getChangedIpsSrcFiles().isEmpty(), is(true));
        }
    }

    private void awaitEvent() {
        try {
            for (int i = 0; i < 100 && event == null; i++) {
                Thread.sleep(50);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void ipsSrcFilesChanged(IpsSrcFilesChangedEvent event) {
        this.event = event;
    }

}
