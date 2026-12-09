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
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.faktorips.doc.screenshots.common.ChapterScreenshots;
import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.Screenshot;
import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;
import org.faktorips.doc.screenshots.common.Widgets;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * The tutorial chapter "Erweiterung des Hausratmodells" / "Extending the Home Contents Model"
 * (04_erweiterung.adoc, image 117): the attributes of the contract, including the value ranges of
 * living space (0 to unlimited) and sum insured (0 EUR to unlimited), which the image does not
 * show.
 */
@Order(Chapters.EXTENSION)
class ExtensionScreenshots extends ChapterScreenshots {

    /**
     * "Öffnen Sie die Klasse HausratVertrag und legen Sie die Attribute an" - and the image of the
     * result.
     */
    @Test
    @Order(1)
    void contractAttributes() {
        SWTBotEditor editor = editors.openContractEditor();
        editors.addAttribute(language.zipcodeAttribute(), "String", null, null);
        editors.addAttribute(language.ratingDistrictAttribute(), "String", "DERIVED_ON_THE_FLY", null);
        editors.addAttribute(language.livingSpaceAttribute(), "Integer", null, "0");
        editors.addAttribute(language.proposedSumInsuredAttribute(), "Money", "DERIVED_ON_THE_FLY", null);
        editors.addAttribute(language.sumInsuredAttribute(), "Money", null, "0 EUR");
        editors.save(editor);

        SWTBotTable attributes = Widgets.tableInSection(workbenchShell, editors.attributesSection());
        attributes.select(attributes.rowCount() - 1);
        // the whole width of the editor, so that the associations on the right are complete
        editors.maximize(editor);
        Screenshot.of(editors.page(attributes.widget)).save(language, Images.CONTRACT_CLASS);
        editors.restore(editor);
    }

    /**
     * "Öffnen Sie die Klasse HausratVertrag im Java Editor und implementieren Sie die Getter der
     * abgeleiteten Attribute"
     */
    @Test
    @Order(2)
    void derivedAttributeGetters() {
        Sources.replaceUserCode(language, language.policyCmptTypeName(),
                "public String get" + Widgets.capitalize(language.ratingDistrictAttribute()) + "()", Template.of("""
                        ${todo}
                        return "I";
                        """)
                        .with("todo", ratingDistrictTodo()));
        Sources.replaceUserCode(language, language.policyCmptTypeName(),
                "public Money get" + Widgets.capitalize(language.proposedSumInsuredAttribute()) + "()", Template.of("""
                        ${todo}
                        return Money.euro(650).multiply(${livingSpace});
                        """)
                        .with("todo", proposedSumInsuredTodo())
                        .with("livingSpace", language.livingSpaceAttribute()));
        waits.forBuild();
        Sources.assertNoJavaErrors(language);
    }

    // ---------------------------------------------------------------- the names of this chapter

    /** The TODO comment of the rating district getter in the tutorial text. */
    private String ratingDistrictTodo() {
        return language.choose("// TODO: Wird spaeter anhand einer Tarifzonentabelle ermittelt",
                "// TODO: later we'll implement this with a table lookup");
    }

    /** The TODO comment of the proposed sum insured getter in the tutorial text. */
    private String proposedSumInsuredTodo() {
        return language.choose("// TODO: Der Multiplikator wird spaeter aus den Produktdaten ermittelt",
                "// TODO: later we'll implement this with a product data lookup");
    }

    /**
     * The images of this chapter: the part of the tutorial, the file name (without extension) in
     * the German and in the English tutorial. The English name is {@code null} if the English
     * tutorial has no such image.
     */
    enum Images implements DocImage {
        CONTRACT_CLASS(Part.MODELING, "117hausratvertrag", "en115home-contract-class");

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
