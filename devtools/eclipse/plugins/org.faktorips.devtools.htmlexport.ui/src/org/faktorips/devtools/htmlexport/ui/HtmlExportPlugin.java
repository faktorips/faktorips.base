/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 * 
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 * 
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.htmlexport.ui;

import org.eclipse.ui.plugin.AbstractUIPlugin;
import org.faktorips.devtools.core.ui.IpsUIPlugin;
import org.osgi.framework.BundleContext;

/**
 * The activator class for the HtmlExport
 */
public class HtmlExportPlugin extends AbstractUIPlugin {

    public static final String PLUGIN_ID = "org.faktorips.devtools.htmlexport.ui"; //$NON-NLS-1$

    private static HtmlExportPlugin plugin;

    private IpsUIPlugin.ImageHandling images;

    /**
     * The constructor
     */
    public HtmlExportPlugin() {
        //
    }

    @Override
    public void start(BundleContext context) throws Exception {
        super.start(context);
        plugin = this;
        images = new IpsUIPlugin.ImageHandling(context.getBundle());
    }

    @Override
    public void stop(BundleContext context) throws Exception {
        images.dispose();
        plugin = null;
        super.stop(context);
    }

    /**
     * Returns the shared instance
     * 
     * @return plugin the shared instance
     */
    public static HtmlExportPlugin getDefault() {
        return plugin;
    }

    /**
     * Returns the {@link IpsUIPlugin.ImageHandling image handling} for the icons in the
     * <code>icons</code> folder of this plug-in.
     */
    public static IpsUIPlugin.ImageHandling getImageHandling() {
        return plugin.images;
    }
}
