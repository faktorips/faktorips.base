/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.core.tableconversion;

import java.util.Locale;

import edu.umd.cs.findbugs.annotations.CheckForNull;

/**
 * A column of the preview of an enum import. A multilingual enum attribute is represented by one
 * column per language in the external file, all of them sharing the same attribute.
 *
 * @param attributeIndex the index of the enum attribute this column belongs to, as returned by
 *            {@code IEnumType#getEnumAttributesIncludeSupertypeCopies(boolean)}
 * @param locale the language of the column if the attribute is multilingual, otherwise
 *            {@code null}
 */
public record EnumPreviewColumn(int attributeIndex, @CheckForNull Locale locale) {

}
