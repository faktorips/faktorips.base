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

import org.faktorips.doc.screenshots.common.TutorialLanguage.Part;

/**
 * An image of the tutorial: the part of the tutorial it belongs to, and its file name (without
 * extension) in the German and in the English tutorial. Every chapter declares its images in a
 * nested enum {@code Images}, next to the steps that create them.
 */
public interface DocImage {

    /** The part of the tutorial, which gives the folder of the image in the tutorial repository. */
    Part part();

    /** The file name (without extension) in the German tutorial. */
    String germanName();

    /**
     * The file name (without extension) in the English tutorial, or {@code null} if it has no such
     * image.
     */
    String englishName();

    /**
     * The file name (without extension) in the tutorial of the language, or {@code null} if it has
     * none.
     */
    default String fileName(TutorialLanguage language) {
        return language == TutorialLanguage.DE ? germanName() : englishName();
    }
}
