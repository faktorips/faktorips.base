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

import java.time.Duration;

/**
 * All waiting times of the tests. Nothing else may use a literal timeout or pause, so a slow node
 * can be handled with one parameter: the system property {@code docscreenshots.timeoutFactor}
 * (Maven property of the same name, parameter {@code TIMEOUT_FACTOR} of the Jenkins job) multiplies
 * all of them. The base values are the ones that work on a normal node.
 */
public final class Timing {

    /** Multiplies all times, e.g. 2 on a node that is half as fast. */
    public static final double FACTOR = Double.parseDouble(System.getProperty("docscreenshots.timeoutFactor", "1"));

    /** How long SWTBot waits for a widget, a dialog or a widget to be enabled. */
    public static final long UI_TIMEOUT_MS = scaled(30_000);

    /** How long Maven needs to find the project to import. */
    public static final long MAVEN_PROJECT_SEARCH_TIMEOUT_MS = scaled(60_000);

    /**
     * How long the import of a Maven project takes (downloads and the first build are not
     * included).
     */
    public static final long IMPORT_TIMEOUT_MS = scaled(120_000);

    /** How long loading from the internet (update sites) takes. */
    public static final long NETWORK_TIMEOUT_MS = scaled(180_000);

    /**
     * How long the workspace build and the Faktor-IPS generator may need until all jobs are idle.
     */
    public static final Duration BUILD_TIMEOUT = Duration.ofMillis(scaled(300_000));

    /** Interval of checks for conditions that are waited for. */
    public static final long POLL_INTERVAL_MS = scaled(2_000);

    /** Interval of the checks whether all jobs are idle. */
    public static final long JOB_POLL_INTERVAL_MS = scaled(200);

    /**
     * Interval of the repaints before a screenshot is taken (three times), for asynchronous UI
     * updates.
     */
    public static final long PAINT_INTERVAL_MS = scaled(150);

    /** How often a field is set again if the dialog reset it meanwhile. */
    public static final int FIELD_ATTEMPTS = 3;

    /**
     * The pauses of {@link #retryPause()} and {@link #testRunStartPause()}, and the short timeout
     * of {@code withTimeout} calls.
     */
    public static final long SETTLE_MS = scaled(500);
    public static final long SETTLE_LONG_MS = scaled(1_000);

    private Timing() {
        // constants
    }

    public static long scaled(long milliseconds) {
        return Math.round(milliseconds * FACTOR);
    }

    /** The pause between two attempts of a step that is repeated until the UI accepts it. */
    public static void retryPause() {
        Workbench.sleep(SETTLE_LONG_MS);
    }

    /**
     * The pause after a test run was started: the test runner view still shows the end of the run
     * before, so the end of the new run cannot be recognized earlier.
     */
    public static void testRunStartPause() {
        Workbench.sleep(SETTLE_LONG_MS);
    }
}
