/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.model.plainjava.internal;

import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.io.FileUtils;
import org.faktorips.devtools.abstraction.AFile;
import org.faktorips.devtools.abstraction.AResourceDelta.AResourceDeltaKind;
import org.faktorips.devtools.abstraction.plainjava.internal.PlainJavaImplementation;
import org.faktorips.devtools.abstraction.plainjava.internal.PlainJavaWorkspace;
import org.faktorips.devtools.model.IIpsModel;
import org.faktorips.devtools.model.IIpsSrcFilesChangeListener;
import org.faktorips.devtools.model.internal.IpsModel;
import org.faktorips.devtools.model.ipsproject.IIpsProject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Listeners must be informed about IPS files, regardless of whether the source folder is the
 * project root or a folder below it.
 */
public class PlainJavaIpsModelSrcFilesChangeTest {

    private static final String IPS_PROJECT = """
            <?xml version="1.0" encoding="UTF-8" standalone="no"?>
            <IpsProject changesInTimeNamingConvention="FIPS" modelProject="true" persistentProject="false" productDefinitionProject="true" runtimeIdPrefix="">
                <RequiredIpsFeatures>
                    <RequiredIpsFeature id="org.faktorips.feature" minVersion="3.18.0"/>
                </RequiredIpsFeatures>
                <IpsArtefactBuilderSet id="org.faktorips.devtools.stdbuilder.ipsstdbuilderset"/>
                <IpsObjectPath basePackageDerived="test" basePackageMergable="test" outputDefinedPerSrcFolder="false" outputFolderDerivedSources="derived" outputFolderMergableSources="src">
                    <Entry basePackageDerived="" basePackageMergable="" outputFolderDerived="" outputFolderMergable="" reexported="true" sourceFolder="SRC_FOLDER" tocPath="toc.xml" type="src" validationMessagesBundle="validation-messages"/>
                </IpsObjectPath>
                <IpsProjectProperties/>
            </IpsProject>
            """;

    private static final String PRODUCT = """
            <?xml version="1.0" encoding="UTF-8"?>
            <ProductCmpt xmlns="http://www.faktorzehn.org" productCmptType="Type" runtimeId="p.Product 2024-01" validFrom="2024-01-01">
             <validTo isNull="true"/>
             <Generation validFrom="2024-01-01"/>
            </ProductCmpt>
            """;

    private File workspaceDir;
    private final List<Change> changes = new ArrayList<>();
    private final IIpsSrcFilesChangeListener listener = event -> event.getChangedIpsSrcFiles()
            .forEach(f -> changes.add(new Change(f.getName(), event.getResourceDelta(f).getKind())));

    @BeforeEach
    @SuppressWarnings("deprecation")
    public void setUp() throws IOException {
        workspaceDir = Files.createTempDirectory(getClass().getSimpleName()).toFile();
        PlainJavaImplementation.get().setWorkspace(new PlainJavaWorkspace(workspaceDir));
        IpsModel.reInit();
        IIpsModel.get().addIpsSrcFilesChangedListener(listener);
    }

    @AfterEach
    @SuppressWarnings("deprecation")
    public void tearDown() throws IOException {
        IIpsModel.get().removeIpsSrcFilesChangedListener(listener);
        IpsModel.reInit();
        FileUtils.deleteDirectory(workspaceDir);
    }

    @Test
    public void testNewFile_Added_SourceFolderIsProjectRoot() throws IOException {
        testNewFile_Added("");
    }

    @Test
    public void testNewFile_Added_SourceFolderBelowProjectRoot() throws IOException {
        testNewFile_Added("src/main/ips");
    }

    private void testNewFile_Added(String srcFolder) throws IOException {
        var project = createProject(srcFolder);
        changes.clear();

        write(project, srcFolder, "products/New 2024-01.ipsproduct", PRODUCT);

        assertThat(changes.contains(new Change("New 2024-01.ipsproduct", AResourceDeltaKind.ADDED)), is(true));
    }

    @Test
    public void testKnownFile_Changed_SourceFolderIsProjectRoot() throws IOException {
        testKnownFile_Changed("");
    }

    @Test
    public void testKnownFile_Changed_SourceFolderBelowProjectRoot() throws IOException {
        testKnownFile_Changed("src/main/ips");
    }

    private void testKnownFile_Changed(String srcFolder) throws IOException {
        var project = createProject(srcFolder);
        write(project, srcFolder, "products/Known 2024-01.ipsproduct", PRODUCT);
        project.findIpsSrcFile(new org.faktorips.devtools.model.ipsobject.QualifiedNameType("products.Known 2024-01",
                org.faktorips.devtools.model.ipsobject.IpsObjectType.PRODUCT_CMPT)).getIpsObject();
        changes.clear();

        write(project, srcFolder, "products/Known 2024-01.ipsproduct", PRODUCT + "\n");

        assertThat(changes.contains(new Change("Known 2024-01.ipsproduct", AResourceDeltaKind.CHANGED)), is(true));
    }

    @Test
    public void testDeletedFile_Removed_SourceFolderIsProjectRoot() throws IOException {
        testDeletedFile_Removed("");
    }

    @Test
    public void testDeletedFile_Removed_SourceFolderBelowProjectRoot() throws IOException {
        testDeletedFile_Removed("src/main/ips");
    }

    private void testDeletedFile_Removed(String srcFolder) throws IOException {
        var project = createProject(srcFolder);
        write(project, srcFolder, "products/Gone 2024-01.ipsproduct", PRODUCT);
        changes.clear();

        var file = project.getProject().getFile(path(srcFolder, "products/Gone 2024-01.ipsproduct"));
        file.delete(null);

        assertThat(changes.contains(new Change("Gone 2024-01.ipsproduct", AResourceDeltaKind.REMOVED)), is(true));
    }

    @Test
    public void testNonIpsFiles_NoEvent() throws IOException {
        var project = createProject("src/main/ips");
        changes.clear();

        write(project, "src/main/ips", "products/notes.txt", "text");
        write(project, "src/main/ips", "products/icon.png", "png");

        assertThat(changes.isEmpty(), is(true));
    }

    private IIpsProject createProject(String srcFolder) throws IOException {
        File projectDir = new File(workspaceDir, "project");
        new File(new File(projectDir, srcFolder), "products").mkdirs();
        Files.writeString(new File(projectDir, ".ipsproject").toPath(),
                IPS_PROJECT.replace("SRC_FOLDER", srcFolder.isEmpty() ? "" : srcFolder));
        var ipsProject = IIpsModel.get().getIpsProject(
                PlainJavaImplementation.get().getWorkspace().getRoot().getProject("project"));
        ipsProject.getProject().refreshLocal(
                org.faktorips.devtools.abstraction.AResource.AResourceTreeTraversalDepth.INFINITE, null);
        return ipsProject;
    }

    private static String path(String srcFolder, String relative) {
        return srcFolder.isEmpty() ? relative : srcFolder + "/" + relative;
    }

    private static void write(IIpsProject project, String srcFolder, String relative, String content) {
        AFile file = project.getProject().getFile(path(srcFolder, relative));
        if (file.exists()) {
            file.setContents(new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)), true, null);
        } else {
            file.create(new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)), null);
        }
    }

    private record Change(String name, AResourceDeltaKind kind) {
    }
}
