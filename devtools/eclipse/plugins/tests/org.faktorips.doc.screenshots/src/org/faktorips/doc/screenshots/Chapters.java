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

/**
 * The order of the chapters of the tutorial. A chapter continues where the previous one ended (the
 * projects, classes and products it needs were created by the chapters before), so all chapters run
 * in one workbench in this order: {@code @Order(Chapters.X)} on the classes.
 * <p>
 * The numbers have gaps, so a new chapter between two others gets a number in between and nothing
 * has to be renumbered. A chapter that is inserted must only rely on what the chapters before it
 * have done.
 */
final class Chapters {

    /** Checks of the image table, they need no workbench. */
    static final int IMAGE_TABLE = 0;

    static final int HELLO_FAKTOR_IPS = 10;
    static final int MODEL_AND_SOURCECODE = 20;
    static final int ASSOCIATIONS = 30;
    static final int EXTENSION = 40;
    static final int PRODUCT_ASPECTS = 50;
    static final int ENUMERATIONS = 60;
    static final int PRODUCT_DEFINITION = 70;
    static final int RUNTIME_ACCESS = 80;
    static final int TABLES = 90;
    static final int PREMIUM_COMPUTATION = 100;
    static final int EXTRA_COVERAGES = 110;
    static final int GENERATIONS = 120;
    static final int FORMULAS = 130;
    static final int VALIDATION = 140;
    static final int TEST_CASE_TYPE = 150;
    static final int TEST_CASE = 160;
    static final int TEST_DERIVED_ATTRIBUTE = 170;
    static final int TEST_COPY = 180;
    static final int TEST_JUNIT_ADAPTER = 190;
    static final int PARTITIONING = 200;
    static final int FAQ = 210;

    private Chapters() {
        // constants
    }
}
