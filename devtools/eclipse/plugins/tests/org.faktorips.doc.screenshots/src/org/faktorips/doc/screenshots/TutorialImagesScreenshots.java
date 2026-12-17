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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.faktorips.doc.screenshots.common.DocImage;
import org.faktorips.doc.screenshots.common.TutorialLanguage;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

/**
 * Checks the images of the chapters: the German and the English tutorial have the same images,
 * except the known ones, and no two images share a file. Needs no workbench, so it runs first and
 * fails fast if an image was added for one language only.
 * <p>
 * Every chapter declares its images in its nested enum {@code Images}; a new chapter is added to
 * {@link #ALL}.
 */
@Order(Chapters.IMAGE_TABLE)
class TutorialImagesScreenshots {

    /** The images of all chapters, in the order of the tutorial. */
    private static final List<DocImage> ALL = Stream.<DocImage[]> of(
            AssociationsScreenshots.Images.values(),
            CopyTestCaseScreenshots.Images.values(),
            DerivedAttributeScreenshots.Images.values(),
            EnumerationsScreenshots.Images.values(),
            ExtensionScreenshots.Images.values(),
            ExtraCoveragesScreenshots.Images.values(),
            FaqScreenshots.Images.values(),
            FormulasScreenshots.Images.values(),
            GenerationsScreenshots.Images.values(),
            HelloFaktorIpsScreenshots.Images.values(),
            JUnitAdapterScreenshots.Images.values(),
            ModelAndSourcecodeScreenshots.Images.values(),
            PartitioningScreenshots.Images.values(),
            PremiumComputationScreenshots.Images.values(),
            ProductAspectsScreenshots.Images.values(),
            ProductDefinitionScreenshots.Images.values(),
            RuntimeAccessScreenshots.Images.values(),
            TablesScreenshots.Images.values(),
            TestCaseScreenshots.Images.values(),
            TestCaseTypeScreenshots.Images.values(),
            ValidationScreenshots.Images.values()).flatMap(Arrays::stream).toList();

    /**
     * The images the English tutorial does not have, as the German one illustrates steps the
     * English text does not. Both tutorials have the same images (FIPS-15885): add an image here
     * only if the English text really has no such step, otherwise give it its English file name.
     */
    private static final Set<DocImage> GERMAN_ONLY = Set.of();

    @Test
    void englishHasAllImagesOfTheGermanTutorialExceptTheKnownOnes() {
        Set<DocImage> missing = new HashSet<>();
        for (DocImage image : ALL) {
            assertTrue(TutorialLanguage.DE.hasImage(image), "The German tutorial has no name for " + image);
            if (!TutorialLanguage.EN.hasImage(image)) {
                missing.add(image);
            }
        }
        assertEquals(GERMAN_ONLY, missing,
                "Images without English name. Add the image name for EN, or, if the English tutorial really does not"
                        + " have the image, add it to GERMAN_ONLY");
    }

    @Test
    void imageFilesAreUniquePerLanguage() {
        for (TutorialLanguage language : TutorialLanguage.values()) {
            Set<String> files = new HashSet<>();
            for (DocImage image : ALL) {
                if (language.hasImage(image)) {
                    String file = language.imagesFolder(image) + '/' + language.imageName(image);
                    assertTrue(files.add(file), language + ": " + file + " is used by two images");
                }
            }
        }
    }
}
