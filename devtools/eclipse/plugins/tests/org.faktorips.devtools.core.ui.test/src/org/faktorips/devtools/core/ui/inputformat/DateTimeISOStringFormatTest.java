/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.core.ui.inputformat;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import java.util.Locale;

import org.faktorips.abstracttest.AbstractIpsPluginTest;
import org.junit.jupiter.api.Test;

public class DateTimeISOStringFormatTest extends AbstractIpsPluginTest {

    @Test
    public void testParse() {
        DateTimeISOStringFormat format = new DateTimeISOStringFormat();
        format.initFormat(Locale.UK);

        assertThat(format.parse("20/05/2022 10:30:00"), is("2022-05-20T10:30:00"));
    }

    @Test
    public void testParse_YearWithMoreThanFourDigitsIsKeptAsEntered() {
        DateTimeISOStringFormat format = new DateTimeISOStringFormat();
        format.initFormat(Locale.UK);

        assertThat(format.parse("20/05/22222 10:30:00"), is("20/05/22222 10:30:00"));
        assertThat(format.format("20/05/22222 10:30:00"), is("20/05/22222 10:30:00"));
    }

}
