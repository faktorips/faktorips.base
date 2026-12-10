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

import static org.faktorips.abstracttest.MockUtil.createMocks;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.faktorips.datatype.EnumDatatype;
import org.faktorips.devtools.core.IpsPreferences;
import org.faktorips.devtools.model.plugin.NamedDataTypeDisplay;
import org.faktorips.runtime.internal.IpsStringUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.mockito.Mock;
import org.mockito.MockitoSession;

public class NamedDatatypeInputFormatTest {

    @Mock
    private EnumDatatype enumDatatype;

    @Mock
    private IpsPreferences ipsPreferences;

    private MockitoSession mockito;

    private NamedDatatypeInputFormat NamedDatatypeInputFormat;

    @BeforeEach
    public void setUp() {
        mockito = createMocks(this);
        lenient().when(enumDatatype.getValueByName(eq("nameA"), any(Locale.class))).thenReturn("a");
        lenient().when(enumDatatype.valueToString("a")).thenReturn("a");
        lenient().when(enumDatatype.getValueByName(eq("c (c)"), any(Locale.class))).thenReturn("c");
        lenient().when(enumDatatype.valueToString("c")).thenReturn("c");
        lenient().when(enumDatatype.isParsable("a")).thenReturn(true);
        lenient().when(enumDatatype.isParsable("c")).thenReturn(true);
        doReturn(Locale.GERMANY).when(ipsPreferences).getDatatypeFormattingLocale();
        NamedDatatypeInputFormat = new NamedDatatypeInputFormat(enumDatatype, ipsPreferences);
    }

    @AfterEach
    void tearDown() {
        mockito.finishMocking();
    }

    @Test
    public void testParseInternal_idConfigured_parseId() throws Exception {
        String parsed = NamedDatatypeInputFormat.parseInternal("a");

        assertThat(parsed, is("a"));
    }

    @Test
    public void testParseInternal_idConfigured_parseName() throws Exception {
        String parsed = NamedDatatypeInputFormat.parseInternal("nameA");

        assertThat(parsed, is("a"));
    }

    @Test
    public void testParseInternal_idConfigured_parseNameSpecial() throws Exception {
        String parsed = NamedDatatypeInputFormat.parseInternal("c (c)");

        assertThat(parsed, is("c"));
    }

    @Test
    public void testParseInternal_idConfigured_invalid() throws Exception {
        when(ipsPreferences.getNamedDataTypeDisplay()).thenReturn(NamedDataTypeDisplay.ID);

        String parsed = NamedDatatypeInputFormat.parseInternal("asdsdf");

        assertThat(parsed, is("asdsdf"));
    }

    @Test
    public void testParseInternal_idConfigured_invalidNameAndId() throws Exception {
        when(ipsPreferences.getNamedDataTypeDisplay()).thenReturn(NamedDataTypeDisplay.ID);

        String parsed = NamedDatatypeInputFormat.parseInternal("nameA (a)");

        assertThat(parsed, is("nameA (a)"));
    }

    @Test
    public void testParseInternal_nameConfigured_parseName() throws Exception {
        String parsed = NamedDatatypeInputFormat.parseInternal("nameA");

        assertThat(parsed, is("a"));
    }

    @Test
    public void testParseInternal_nameConfigured_parseId() throws Exception {
        String parsed = NamedDatatypeInputFormat.parseInternal("a");

        assertThat(parsed, is("a"));
    }

    @Test
    public void testParseInternal_nameConfigured_invalid() throws Exception {
        when(ipsPreferences.getNamedDataTypeDisplay()).thenReturn(NamedDataTypeDisplay.NAME);

        String parsed = NamedDatatypeInputFormat.parseInternal("asdfsadf");

        assertThat(parsed, is("asdfsadf"));
    }

    @Test
    public void testParseInternal_nameConfigured_invalidNameAndId() throws Exception {
        when(ipsPreferences.getNamedDataTypeDisplay()).thenReturn(NamedDataTypeDisplay.NAME);

        String parsed = NamedDatatypeInputFormat.parseInternal("nameA (a)");

        assertThat(parsed, is("nameA (a)"));
    }

    @Test
    public void testParseInternal_nameIdConfigured_parseNameId() throws Exception {
        when(ipsPreferences.getNamedDataTypeDisplay()).thenReturn(NamedDataTypeDisplay.NAME_AND_ID);

        String parsed = NamedDatatypeInputFormat.parseInternal("nameA (a)");

        assertThat(parsed, is("a"));
    }

    @Test
    public void testParseInternal_nameAndidConfigured_parseNameSpecial() throws Exception {
        when(ipsPreferences.getNamedDataTypeDisplay()).thenReturn(NamedDataTypeDisplay.NAME_AND_ID);

        String parsed = NamedDatatypeInputFormat.parseInternal("c (c) (c)");

        assertThat(parsed, is("c"));
    }

    @Test
    public void testParseInternal_nameIdConfigured_parseId() throws Exception {
        String parsed = NamedDatatypeInputFormat.parseInternal("a");

        assertThat(parsed, is("a"));
    }

    @Test
    public void testParseInternal_nameIdConfigured_parseName() throws Exception {
        String parsed = NamedDatatypeInputFormat.parseInternal("nameA");

        assertThat(parsed, is("a"));
    }

    @Test
    public void testParseInternal_nameIdConfigured_invalid() throws Exception {
        when(ipsPreferences.getNamedDataTypeDisplay()).thenReturn(NamedDataTypeDisplay.NAME_AND_ID);

        String parsed = NamedDatatypeInputFormat.parseInternal("asdfdsaf");

        assertThat(parsed, is("asdfdsaf"));
    }

    @Test
    public void testParseValueName_findName() throws Exception {
        String parseValueName = NamedDatatypeInputFormat.parseValueName("nameA");

        assertThat(parseValueName, is("a"));
    }

    @Test
    public void testParseValueName_invalidName() throws Exception {
        String parseValueName = NamedDatatypeInputFormat.parseValueName("xasd");

        assertThat(parseValueName, is(nullValue()));
    }

    @Test
    public void testParseValueNameAndID() throws Exception {
        String parseValueName = NamedDatatypeInputFormat.parseValueNameAndID("nameA (a)");

        assertThat(parseValueName, is("a"));
    }

    @Test
    public void testParseValueNameAndID_withParentheses() throws Exception {
        String parseValueName = NamedDatatypeInputFormat.parseValueNameAndID("nameA (xyz) (a)");

        assertThat(parseValueName, is("a"));
    }

    /*
     * Ensures that a string that violates the convention cannot be parsed. The pattern/convention
     * is "<enumValue-Name>(<enumValue-ID>)". The name can contain nested parentheses, the id can
     * not.
     */
    @Test
    public void testCannotParse_whenClosingParanthesisNotFollowedByStringEnding() throws Exception {
        String parseValueName = NamedDatatypeInputFormat.parseValueNameAndID("nameA(x(y)z)(a) ");

        assertThat(parseValueName, is(nullValue()));
    }

    /*
     * Ensures that a string that violates the convention cannot be parsed. The pattern/convention
     * is "<enumValue-Name>(<enumValue-ID>)". The name can contain nested parentheses, the id can
     * not.
     */
    @Test
    public void testCannotParse_whenIdContainsNestedParantheses() throws Exception {
        String parseValueName = NamedDatatypeInputFormat.parseValueNameAndID("nameA(x(y)z)(a(b)c)");

        assertThat(parseValueName, is(nullValue()));
    }

    @Test
    public void testParseValueNameAndID_invalidName() throws Exception {
        String parseValueName = NamedDatatypeInputFormat.parseValueNameAndID("asdsg (agds)");

        assertThat(parseValueName, is(nullValue()));
    }

    @Test
    public void testParseValueNameAndID_notNameAndId() throws Exception {
        String parseValueName = NamedDatatypeInputFormat.parseValueNameAndID("agds (");

        assertThat(parseValueName, is(nullValue()));
    }

    @Test
    public void testParseInternal_nameIdConfigured_nullTerminatedList_isNotParsedAsValue() throws Exception {
        when(ipsPreferences.getNamedDataTypeDisplay()).thenReturn(NamedDataTypeDisplay.NAME_AND_ID);
        String joinedList = IntStream.range(0, 400)
                .mapToObj(i -> "Name" + i + " (id" + i + ")")
                .collect(Collectors.joining(" | ", "", " | <null>"));

        String parsed = NamedDatatypeInputFormat.parseInternal(joinedList);

        // the list is returned unchanged and was never tried as "name (id)"; the only id check is
        // the one for the whole text
        assertThat(parsed, is(joinedList));
        verify(enumDatatype, times(1)).isParsable(any());
        verify(enumDatatype).isParsable(joinedList);
    }

    @Test
    public void testParseValueNameAndID_plainNameAndId() throws Exception {
        assertThat(NamedDatatypeInputFormat.parseValueNameAndID("nameA (a)"), is("a"));
    }

    @Test
    public void testParseValueNameAndID_missingOpeningParenthesis() throws Exception {
        assertThat(NamedDatatypeInputFormat.parseValueNameAndID("abc)"), is(nullValue()));
    }

    @Test
    public void testParseValueNameAndID_severalBrackets_lastOneIsId() throws Exception {
        assertThat(NamedDatatypeInputFormat.parseValueNameAndID("a (b) (c)"), is("c"));
    }

    @Test
    public void testParseValueNameAndID_nameContainingPipe() throws Exception {
        assertThat(NamedDatatypeInputFormat.parseValueNameAndID("name | A (a)"), is("a"));
    }

    @Test
    public void testParseValueNameAndID_trailingSpace() throws Exception {
        assertThat(NamedDatatypeInputFormat.parseValueNameAndID("nameA (a) "), is(nullValue()));
    }

    @Test
    public void testParseValueNameAndID_longListNotEndingWithParenthesis_isFast() throws Exception {
        String joinedList = IntStream.range(0, 20_000)
                .mapToObj(i -> "Name" + i + " (id" + i + ")")
                .collect(Collectors.joining(" | ", "", " | <null>"));

        // the former regular expression needed hours for this input
        String parsed = assertTimeoutPreemptively(Duration.ofSeconds(2),
                () -> NamedDatatypeInputFormat.parseValueNameAndID(joinedList));

        assertThat(parsed, is(nullValue()));
    }

    @Test
    public void testParseValueNameAndID_longListEndingWithParenthesis_isFast() throws Exception {
        String joinedList = IntStream.range(0, 20_000)
                .mapToObj(i -> "Name" + i + " (id" + i + ")")
                .collect(Collectors.joining(" | "));
        lenient().when(enumDatatype.isParsable("id19999")).thenReturn(true);

        String parsed = assertTimeoutPreemptively(Duration.ofSeconds(2),
                () -> NamedDatatypeInputFormat.parseValueNameAndID(joinedList));

        assertThat(parsed, is("id19999"));
    }

    @Test
    public void testParseValueNameAndID_veryLongName_isFast() throws Exception {
        String longName = "x".repeat(200_000);
        lenient().when(enumDatatype.isParsable("a")).thenReturn(true);

        String parsed = assertTimeoutPreemptively(Duration.ofSeconds(2),
                () -> NamedDatatypeInputFormat.parseValueNameAndID(longName + " (a)"));

        assertThat(parsed, is("a"));
    }

    @TestFactory
    public Stream<DynamicTest> testParseValueNameAndID_sameResultAsFormerRegularExpression() {
        return Stream.of("", "(", ")", "()", ")(", "()()", "(a)", "a(b", "a)(b)", "((a))", "a (b) (c)", "a (b)c)",
                "a (b) ", "a | b (c) | <null>")
                .map(text -> DynamicTest.dynamicTest("text " + text, () -> assertSameAsFormerRegex(text)));
    }

    @Test
    public void testParseValueNameAndID_sameResultAsFormerRegularExpression_randomStrings() {
        // fixed seed: the test is deterministic
        Random random = new Random(42);
        String alphabet = "ab ()|";
        for (int i = 0; i < 20_000; i++) {
            StringBuilder text = new StringBuilder();
            int length = random.nextInt(12);
            for (int j = 0; j < length; j++) {
                text.append(alphabet.charAt(random.nextInt(alphabet.length())));
            }

            assertSameAsFormerRegex(text.toString());
        }
    }

    private void assertSameAsFormerRegex(String text) {
        EnumDatatype datatype = mock(EnumDatatype.class);
        lenient().when(datatype.isParsable(any())).thenReturn(true);
        NamedDatatypeInputFormat format = new NamedDatatypeInputFormat(datatype, ipsPreferences);

        assertThat("text: " + text, format.parseValueNameAndID(text), is(parseWithFormerRegex(text)));
    }

    private static String parseWithFormerRegex(String text) {
        Matcher matcher = Pattern.compile(".*\\((.*?)\\)$").matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }

    @Test
    public void testParseValueNameAndID_emptyString() throws Exception {
        assertThat(NamedDatatypeInputFormat.parseValueNameAndID(""), is(nullValue()));
    }

    @Test
    public void testParseValueNameAndID_onlyEmptyParentheses_asksForEmptyId() throws Exception {
        lenient().when(enumDatatype.isParsable("")).thenReturn(true);

        assertThat(NamedDatatypeInputFormat.parseValueNameAndID("()"), is(""));
        verify(enumDatatype).isParsable("");
    }

    @Test
    public void testParseValueNameAndID_emptyId_notParsable() throws Exception {
        assertThat(NamedDatatypeInputFormat.parseValueNameAndID("nameA ()"), is(nullValue()));
    }

    @Test
    public void testParseValueNameAndID_noName() throws Exception {
        assertThat(NamedDatatypeInputFormat.parseValueNameAndID("(a)"), is("a"));
    }

    @Test
    public void testParseValueNameAndID_closingParenthesisInId_isPassedOn() throws Exception {
        lenient().when(enumDatatype.isParsable("a)b")).thenReturn(true);

        assertThat(NamedDatatypeInputFormat.parseValueNameAndID("nameA (a)b)"), is("a)b"));
    }

    @Test
    public void testParseInternal_nameConfigured_doesNotParseNameAndId() throws Exception {
        when(ipsPreferences.getNamedDataTypeDisplay()).thenReturn(NamedDataTypeDisplay.NAME);

        NamedDatatypeInputFormat.parseInternal("unknown (a)");

        verify(enumDatatype, never()).isParsable("a");
    }

    @Test
    public void testParseInternal_idConfigured_doesNotParseNameAndId() throws Exception {
        when(ipsPreferences.getNamedDataTypeDisplay()).thenReturn(NamedDataTypeDisplay.ID);

        NamedDatatypeInputFormat.parseInternal("unknown (a)");

        verify(enumDatatype, never()).isParsable("a");
    }

    @Test
    public void testParseInternal_nameAndIdConfigured_parsesNameAndId() throws Exception {
        when(ipsPreferences.getNamedDataTypeDisplay()).thenReturn(NamedDataTypeDisplay.NAME_AND_ID);

        NamedDatatypeInputFormat.parseInternal("unknown (a)");

        verify(enumDatatype).isParsable("a");
    }

    @Test
    public void testFormatNullIsEmptyString() throws Exception {
        String nullString = NamedDatatypeInputFormat.format(null);

        assertThat(nullString, is(IpsStringUtils.EMPTY));
    }

}
