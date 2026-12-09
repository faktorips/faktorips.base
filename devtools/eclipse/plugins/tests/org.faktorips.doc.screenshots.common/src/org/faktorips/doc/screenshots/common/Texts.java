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

import java.lang.reflect.Field;

import org.eclipse.core.runtime.Platform;
import org.osgi.framework.Bundle;

/**
 * Looks up the UI texts of Faktor-IPS in the language of the running Eclipse ({@code -nl}). This
 * way the same test finds the widgets in the German and in the English run, and keeps working when
 * a text is changed in the message files.
 */
public final class Texts {

    public static final String CORE_UI = "org.faktorips.devtools.core.ui";
    public static final String STDBUILDER = "org.faktorips.devtools.stdbuilder";

    // The message classes of Faktor-IPS that several chapters read texts from
    public static final String TYPE_MESSAGES = "org.faktorips.devtools.core.ui.editors.type.Messages";
    public static final String PARTS_MESSAGES = "org.faktorips.devtools.core.ui.editors.Messages";
    public static final String ATTRIBUTE_MESSAGES = "org.faktorips.devtools.core.ui.editors.pctype.Messages";
    public static final String PRODUCT_TYPE_MESSAGES = "org.faktorips.devtools.core.ui.editors.productcmpttype.Messages";
    public static final String PRODUCT_WIZARD_MESSAGES = "org.faktorips.devtools.core.ui.wizards.productcmpt.Messages";
    public static final String OBJECT_WIZARD_MESSAGES = "org.faktorips.devtools.core.ui.wizards.Messages";
    public static final String TYPE_WIZARD_MESSAGES = "org.faktorips.devtools.core.ui.wizards.type.Messages";
    public static final String ASSOCIATION_WIZARD_MESSAGES = "org.faktorips.devtools.core.ui.editors.pctype.associationwizard.Messages";
    public static final String IPS_PACKAGE_WIZARD_MESSAGES = "org.faktorips.devtools.core.ui.wizards.ipspackage.Messages";

    /** The button of the property dialogs that saves and closes; Eclipse has no constant for it. */
    public static final String APPLY_AND_CLOSE = "Apply and Close";

    private Texts() {
        // utility
    }

    /**
     * A translated text of a {@code plugin.xml}, e.g. the tooltip of a toolbar action.
     *
     * @param bundleId the plug-in that contains the {@code plugin.properties}
     * @param key the key without the leading {@code %}
     */
    public static String plugin(String bundleId, String key) {
        String text = Platform.getResourceString(bundle(bundleId), '%' + key);
        if (text == null || text.startsWith("%")) {
            throw new IllegalArgumentException("No plugin text " + key + " in " + bundleId);
        }
        return text;
    }

    /**
     * A translated text of an {@code org.eclipse.osgi.util.NLS} messages class. The class is read
     * reflectively so that the screenshot tests do not depend on (mostly internal) Faktor-IPS
     * packages.
     *
     * @param bundleId the plug-in that contains the messages class
     * @param messagesClass the fully qualified name of the messages class
     * @param field the name of the message constant
     */
    public static String message(String bundleId, String messagesClass, String field) {
        try {
            Class<?> clazz = bundle(bundleId).loadClass(messagesClass);
            Field messageField = clazz.getDeclaredField(field);
            messageField.setAccessible(true);
            return (String)messageField.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("No message " + messagesClass + '.' + field, e);
        }
    }

    /**
     * The display name of an enum constant that has a {@code getName()} (e.g. the value set type
     * "Enumeration"/"Aufzählung").
     */
    public static String enumName(String bundleId, String enumClass, String constant) {
        try {
            Class<?> clazz = bundle(bundleId).loadClass(enumClass);
            Object value = clazz.getField(constant).get(null);
            return (String)clazz.getMethod("getName").invoke(value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("No enum constant " + enumClass + '.' + constant, e);
        }
    }

    private static Bundle bundle(String bundleId) {
        Bundle bundle = Platform.getBundle(bundleId);
        if (bundle == null) {
            throw new IllegalStateException("Bundle " + bundleId + " is not installed");
        }
        return bundle;
    }
}
