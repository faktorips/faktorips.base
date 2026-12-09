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

import static org.faktorips.doc.screenshots.common.Texts.ASSOCIATION_WIZARD_MESSAGES;
import static org.faktorips.doc.screenshots.common.Texts.ATTRIBUTE_MESSAGES;
import static org.faktorips.doc.screenshots.common.Texts.CORE_UI;
import static org.faktorips.doc.screenshots.common.Texts.IPS_PACKAGE_WIZARD_MESSAGES;
import static org.faktorips.doc.screenshots.common.Texts.OBJECT_WIZARD_MESSAGES;
import static org.faktorips.doc.screenshots.common.Texts.PRODUCT_WIZARD_MESSAGES;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;

/**
 * The wizards that create the things of the tutorial (packages, types, associations, product
 * components), each as the sequence of steps a reader does.
 */
public class Creation {

    private final Session session;
    private final Waits waits;
    private final Dialogs dialogs;
    private final Fields fields;
    private final DialogShots shots;
    private final DialogLayout layout;
    private final Editors editors;
    private final Explorers explorers;

    // CSOFF: ParameterNumber (the collaborators of the chapters)
    public Creation(Session session, Waits waits, Dialogs dialogs, Fields fields, DialogShots shots,
            DialogLayout layout, Editors editors, Explorers explorers) {
        this.session = session;
        this.waits = waits;
        this.dialogs = dialogs;
        this.fields = fields;
        this.shots = shots;
        this.layout = layout;
        this.editors = editors;
        this.explorers = explorers;
    }
    // CSON: ParameterNumber

    /**
     * "Create a new IPS package": opens the wizard in the toolbar for the selected source folder or
     * package and enters the name. The wizard is returned for the screenshot and
     * {@link Dialogs#finish}.
     */
    public SWTBotShell ipsPackageWizard(String name) {
        SWTBotShell wizard = dialogs
                .openWizardFromToolbar("org.faktorips.devtools.actions.OpenNewIpsPackageWizardAction");
        fields.enter(fields.field(wizard, IPS_PACKAGE_WIZARD_MESSAGES, "IpsPackagePage_labelName"), name);
        waits.untilEnabled(wizard, IDialogConstants.FINISH_LABEL);
        return wizard;
    }

    /**
     * "Click the symbol for a new product class in the toolbar, enter the name and in the field
     * contract class ...": creates the product component type that configures the policy component
     * type, in the IPS package of the tutorial.
     */
    public void productCmptType(String name, String qualifiedPolicyCmptTypeName) {
        TutorialLanguage language = session.language();
        explorers.node(explorers.packageExplorer(), language.projectName(), "model", language.ipsPackageName())
                .select();
        SWTBotShell wizard = dialogs.openWizardFromToolbar(
                "org.faktorips.devtools.core.ui.wizards.productcmpttype.OpenNewProductCmptTypeWizardAction");
        SWTBotText configures = Widgets.textInControl(wizard.widget, "PcTypeRefControl");
        // the wizard clears the field once while it initializes itself
        waits.forUi();
        configures.setFocus();
        fields.enter(configures, qualifiedPolicyCmptTypeName);
        fields.enter(fields.field(wizard, OBJECT_WIZARD_MESSAGES, "IpsObjectPage_labelName"), name);
        assertEquals(qualifiedPolicyCmptTypeName, configures.getText());
        dialogs.finish(wizard);
    }

    /**
     * Creates a policy component type in the IPS package of the tutorial, like the reader does it
     * with the button in the toolbar.
     */
    public void policyCmptType(String name) {
        TutorialLanguage language = session.language();
        explorers.packageExplorer().show();
        explorers.node(explorers.packageExplorer(), language.projectName(), "model", language.ipsPackageName())
                .select();
        SWTBotShell wizard = dialogs.openWizardFromToolbar("org.faktorips.devtools.actions.OpenNewPcTypeWizardAction");
        fields.enter(fields.field(wizard, OBJECT_WIZARD_MESSAGES, "IpsObjectPage_labelName"), name);
        dialogs.finish(wizard);
    }

    /**
     * "Start the wizard for a new association in the associations section ... choose the target ...
     * enter the cardinalities and role names ... choose a new inverse association": adds a
     * composition from the type of the open editor (on the properties page) to the target, and its
     * inverse association with the proposed names.
     *
     * @param target the target type, qualified with its IPS package if it has one
     * @param rolePlural the plural role name, or {@code null} if it is not needed
     */
    public void compositionWithInverse(String target,
            String min,
            String max,
            String role,
            String rolePlural,
            CompositionImages images) {
        Widgets.buttonInSection(session.workbenchShell(), editors.associationsSection(),
                Texts.message(CORE_UI, ATTRIBUTE_MESSAGES, "PolicyCmptTypeAssociationsSection_newButton")).click();
        SWTBotShell wizard = waits.forDialog();

        SWTBotText targetField = Widgets.textInControl(wizard.widget, "PcTypeRefControl");
        // the wizard clears the field once while it initializes itself
        waits.forUi();
        targetField.setFocus();
        fields.enter(targetField, target);
        // leaving the field applies the value
        wizard.bot().comboBox(0).setFocus();
        waits.forUi();
        waits.untilEnabled(wizard, IDialogConstants.NEXT_LABEL);
        shots.ofIfPresent(wizard, images.target());
        dialogs.next(wizard);

        // changing a field may reset the others, so each value is set and checked on its own
        fields.enter(fields.field(wizard, ASSOCIATION_WIZARD_MESSAGES, "PropertyPage_labelMinimumCardinality"), min);
        fields.enter(fields.field(wizard, ASSOCIATION_WIZARD_MESSAGES, "PropertyPage_labelMaximumCardinality"), max);
        fields.enter(fields.field(wizard, ASSOCIATION_WIZARD_MESSAGES, "PropertyPage_labelTargetRoleSingular"), role);
        if (rolePlural != null) {
            fields.enter(fields.field(wizard, ASSOCIATION_WIZARD_MESSAGES, "PropertyPage_labelTargetRolePlural"),
                    rolePlural);
        }
        fields.enter(fields.field(wizard, ASSOCIATION_WIZARD_MESSAGES, "PropertyPage_labelMinimumCardinality"), min);
        wizard.bot().button(IDialogConstants.FINISH_LABEL).setFocus();
        waits.untilEnabled(wizard, IDialogConstants.NEXT_LABEL);
        shots.ofIfPresent(wizard, images.roles());
        dialogs.next(wizard);

        wizard.bot()
                .radio(Texts.message(CORE_UI, ASSOCIATION_WIZARD_MESSAGES,
                        "InverseAssociationPage_labelNewInverseAssociation"))
                .click();
        waits.untilEnabled(wizard, IDialogConstants.NEXT_LABEL);
        shots.ofIfPresent(wizard, images.inverse());
        dialogs.next(wizard);

        waits.untilEnabled(wizard, IDialogConstants.FINISH_LABEL);
        wizard.bot().button(IDialogConstants.FINISH_LABEL).setFocus();
        if (images.inverseRoles() != null) {
            // not so much of the empty description
            layout.resizeHeightTo(wizard, 524);
        }
        shots.ofIfPresent(wizard, images.inverseRoles());
        dialogs.finish(wizard);
    }

    /**
     * "Select the package, click the symbol for a new product component in the toolbar, choose the
     * product class, enter the name": creates a product component in the product definition
     * project.
     *
     * @param typeImage the screenshot of the first page (the choice of the class), or {@code null}
     * @param nameImage the screenshot of the second page (the name), or {@code null}
     */
    public void productCmpt(String ipsPackage, String typeName, String name, DocImage typeImage, DocImage nameImage) {
        TutorialLanguage language = session.language();
        explorers.node(explorers.productExplorer(), language.productsProjectName(), language.productsSourceFolder(),
                ipsPackage).select();
        SWTBotShell wizard = dialogs
                .openWizardFromToolbar("org.faktorips.devtools.actions.OpenNewProductCmptWizardAction");
        dialogs.selectInList(wizard, typeName);
        shots.ofIfPresent(wizard, typeImage);
        dialogs.next(wizard);
        fields.enter(fields.field(wizard, PRODUCT_WIZARD_MESSAGES, "ProductCmptPage_label_name"), name);
        waits.untilEnabled(wizard, IDialogConstants.FINISH_LABEL);
        shots.ofIfPresent(wizard, nameImage);
        dialogs.finish(wizard);
    }

    /** The name that the wizard gives a product component: the name and the effective date. */
    public static String productCmptTitle(String name) {
        return name + " " + TutorialLanguage.month();
    }

    /** The optional images of the pages of {@link #compositionWithInverse}. */
    public record CompositionImages(DocImage target, DocImage roles, DocImage inverse, DocImage inverseRoles) {

        public static final CompositionImages NONE = new CompositionImages(null, null, null, null);
    }
}
