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
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.hamcrest.MatcherAssert.assertThat;

import java.io.File;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicReference;

import org.apache.commons.io.FileUtils;
import org.faktorips.devtools.abstraction.AResource.AResourceTreeTraversalDepth;
import org.faktorips.devtools.abstraction.plainjava.internal.PlainJavaImplementation;
import org.faktorips.devtools.abstraction.plainjava.internal.PlainJavaWorkspace;
import org.faktorips.devtools.model.IIpsModel;
import org.faktorips.devtools.model.internal.IpsModel;
import org.faktorips.devtools.model.ipsobject.IpsObjectType;
import org.faktorips.devtools.model.ipsobject.QualifiedNameType;
import org.faktorips.devtools.model.ipsproject.IIpsProject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * A project that is deleted from the workspace (e.g. a temporary copy of another branch in a server
 * application) must not stay in memory with its contents.
 */
public class DeletedProjectLeakTest {

    private static final String IPS_PROJECT = """
            <?xml version="1.0" encoding="UTF-8" standalone="no"?>
            <IpsProject changesInTimeNamingConvention="FIPS" modelProject="true" persistentProject="false" productDefinitionProject="true" runtimeIdPrefix="">
                <RequiredIpsFeatures>
                    <RequiredIpsFeature id="org.faktorips.feature" minVersion="3.18.0"/>
                </RequiredIpsFeatures>
                <IpsArtefactBuilderSet id="org.faktorips.devtools.stdbuilder.ipsstdbuilderset"/>
                <IpsObjectPath basePackageDerived="test" basePackageMergable="test" outputDefinedPerSrcFolder="false" outputFolderDerivedSources="derived" outputFolderMergableSources="src">
                    <Entry basePackageDerived="" basePackageMergable="" outputFolderDerived="" outputFolderMergable="" reexported="true" sourceFolder="model" tocPath="toc.xml" type="src" validationMessagesBundle="validation-messages"/>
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

    @BeforeEach
    @SuppressWarnings("deprecation")
    public void setUp() throws IOException {
        workspaceDir = Files.createTempDirectory(getClass().getSimpleName()).toFile();
        File project = new File(workspaceDir, "snapshot");
        new File(project, "model").mkdirs();
        Files.writeString(new File(project, ".ipsproject").toPath(), IPS_PROJECT);
        Files.writeString(new File(project, "model/Product 2024-01.ipsproduct").toPath(), PRODUCT);
        PlainJavaImplementation.get().setWorkspace(new PlainJavaWorkspace(workspaceDir));
        IpsModel.reInit();
    }

    @AfterEach
    @SuppressWarnings("deprecation")
    public void tearDown() throws IOException {
        IpsModel.reInit();
        FileUtils.deleteDirectory(workspaceDir);
    }

    @Test
    public void testDeleteProject_ContentsAreReleased() {
        var ipsProject = loadProject();
        var contentReference = new WeakReference<>(ipsProject
                .findIpsSrcFile(new QualifiedNameType("Product 2024-01", IpsObjectType.PRODUCT_CMPT)).getIpsObject());
        var projectReference = new WeakReference<>(ipsProject);

        ipsProject.getProject().delete(null);
        ipsProject = null;
        collectGarbage(contentReference);

        assertThat(contentReference.get(), is(nullValue()));
        assertThat(projectReference.get(), is(nullValue()));
    }

    @Test
    public void testDeleteProject_ProjectCreatedAgainIsNew() throws IOException {
        var ipsProject = loadProject();
        assertThat(ipsProject.findIpsSrcFile(new QualifiedNameType("Product 2024-01", IpsObjectType.PRODUCT_CMPT))
                .exists(), is(true));
        ipsProject.getProject().delete(null);

        File project = new File(workspaceDir, "snapshot");
        new File(project, "model").mkdirs();
        Files.writeString(new File(project, ".ipsproject").toPath(), IPS_PROJECT);
        Files.writeString(new File(project, "model/Other 2024-01.ipsproduct").toPath(),
                PRODUCT.replace("p.Product 2024-01", "p.Other 2024-01"));
        var created = loadProject();
        // the files were written without the API of the workspace
        created.getProject().refreshLocal(AResourceTreeTraversalDepth.INFINITE, null);

        assertThat(created == ipsProject, is(false));
        assertThat(created.findIpsSrcFile(new QualifiedNameType("Other 2024-01", IpsObjectType.PRODUCT_CMPT))
                .exists(), is(true));
        assertThat(created.findIpsSrcFile(new QualifiedNameType("Product 2024-01", IpsObjectType.PRODUCT_CMPT)),
                is(nullValue()));
    }

    @Test
    public void testDeleteIpsProject_ProjectIsReleased() {
        var ipsProject = loadProject();
        var projectReference = new WeakReference<>(ipsProject);

        ipsProject.delete();
        ipsProject = null;
        collectGarbage(projectReference);

        assertThat(projectReference.get(), is(nullValue()));
    }

    @Test
    public void testRemoveIpsProject_ProjectCreatedAgainWhileRemovingKeepsItsContent() throws Exception {
        var model = (IpsModel)IIpsModel.get();
        var qualifiedNameType = new QualifiedNameType("Product 2024-01", IpsObjectType.PRODUCT_CMPT);
        var original = loadProject();
        assertThat(original.findIpsSrcFile(qualifiedNameType).getIpsObject(), is(notNullValue()));
        assertThat(model.isCached(original.findIpsSrcFile(qualifiedNameType)), is(true));
        var created = new AtomicReference<IIpsProject>();
        var remover = new Thread(() -> model.removeIpsProject(original.getName()));
        var failure = new AtomicReference<Throwable>();
        var recreator = new Thread(() -> {
            var project = loadProject();
            project.findIpsSrcFile(qualifiedNameType).getIpsObject();
            created.set(project);
        });

        remover.setUncaughtExceptionHandler((t, e) -> failure.set(e));
        recreator.setUncaughtExceptionHandler((t, e) -> failure.set(e));

        // Holding the monitor of the validation result cache stops the remover while it is
        // evicting the content of the removed project, which happens inside the lock of the model
        synchronized (model.getValidationResultCache()) {
            remover.start();
            awaitBlocked(remover, failure);
            recreator.start();
            awaitBlocked(recreator, failure);
        }
        remover.join(10_000);
        recreator.join(10_000);

        assertThat(created.get() == original, is(false));
        assertThat(created.get(), is(notNullValue()));
        assertThat(model.isCached(created.get().findIpsSrcFile(qualifiedNameType)), is(true));
    }

    private static void awaitBlocked(Thread thread, AtomicReference<Throwable> failure)
            throws InterruptedException {
        long timeout = System.currentTimeMillis() + 10_000;
        while (thread.getState() != Thread.State.BLOCKED && System.currentTimeMillis() < timeout) {
            Thread.sleep(10);
        }
        if (failure.get() != null) {
            throw new AssertionError("Thread failed: " + failure.get(), failure.get());
        }
        assertThat(thread.getState(), is(Thread.State.BLOCKED));
    }

    private IIpsProject loadProject() {
        return IIpsModel.get().getIpsProject(PlainJavaImplementation.get().getWorkspace().getRoot()
                .getProject("snapshot"));
    }

    private static void collectGarbage(WeakReference<?> reference) {
        for (int i = 0; i < 10 && reference.get() != null; i++) {
            System.gc();
        }
    }
}
