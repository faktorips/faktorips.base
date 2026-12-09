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

import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.Creation.CompositionImages;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial chapter "Beziehungen" / "Associations" (03a_beziehungen.adoc, images 111 to 114):
 * the composition between the contract and the base coverage, with its inverse association.
 */
@Order(Chapters.ASSOCIATIONS)
class AssociationsScreenshots extends ChapterScreenshots {

    /** "Legen Sie zunächst die Klasse HausratGrunddeckung analog zur Klasse HausratVertrag an." */
    @Test
    @Order(1)
    void createBaseCoverage() {
        creation.policyCmptType(language.baseCoverageName());
    }

    /**
     * "Starten Sie den Assistenten zur Anlage einer neuen Beziehung ... Als Target wählen wir die
     * Klasse"
     */
    @Test
    @Order(2)
    void newAssociation() {
        SWTBotEditor editor = editors.openContractEditor();
        creation.compositionWithInverse(language.qualifiedBaseCoverageName(), "1", "1", language.baseCoverageName(),
                baseCoveragePluralName(), new CompositionImages(Images.NEW_ASSOCIATION_TARGET,
                        Images.NEW_ASSOCIATION_ROLES, Images.NEW_ASSOCIATION_INVERSE,
                        Images.NEW_ASSOCIATION_INVERSE_ROLES));
        editors.save(editor);
    }

    // ---------------------------------------------------------------- the names of this chapter

    private String baseCoveragePluralName() {
        return language.choose("HausratGrunddeckungen", "HomeBaseCoverages");
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        NEW_ASSOCIATION_TARGET(Part.MODELING, "111beziehung", "en111adding-relationship"),
        NEW_ASSOCIATION_ROLES(Part.MODELING, "112beziehung2", "en112role-name-and-cardinalities"),
        NEW_ASSOCIATION_INVERSE(Part.MODELING, "113beziehung-inverse", "en113inverse-association"),
        NEW_ASSOCIATION_INVERSE_ROLES(Part.MODELING, "114beziehung-inverse2", "en114inverse-association2");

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
