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

import java.util.List;

/**
 * The preview of a file to be imported into an enum: the columns of the preview and the rows of
 * values, each row having one entry per column (extra entries are kept for rows that are longer
 * than expected, so that the user can see that the file does not fit).
 * <p>
 * The columns are needed because the number of columns in the file does not have to match the
 * number of enum attributes: a multilingual attribute has one column per language.
 *
 * @param columns the columns the file is expected to have, in the order of the file
 * @param rows the rows of the file as strings, never {@code null}. The preview contains only the
 *            first rows of the file.
 */
public record EnumImportPreview(List<EnumPreviewColumn> columns, List<String[]> rows) {

}
