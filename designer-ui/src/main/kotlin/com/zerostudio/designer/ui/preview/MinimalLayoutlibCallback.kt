package com.zerostudio.designer.ui.preview

import com.android.ide.common.rendering.api.ActionBarCallback
import com.android.ide.common.rendering.api.AdapterBinding
import com.android.ide.common.rendering.api.ILayoutPullParser
import com.android.ide.common.rendering.api.LayoutlibCallback
import com.android.ide.common.rendering.api.ResourceReference
import com.android.ide.common.rendering.api.ResourceValue

/**
 * Callback for the fixed fixture. It intentionally supports framework widgets only;
 * project custom views and adapter data are not part of this canvas smoke test.
 */
internal class MinimalLayoutlibCallback : LayoutlibCallback() {
    override fun loadView(
        name: String,
        constructorSignature: Array<Class<*>>,
        constructorArgs: Array<out Any?>?
    ): Any? = null

    override fun resolveResourceId(id: Int): ResourceReference? = null

    override fun getOrGenerateResourceId(resource: ResourceReference): Int = 0

    override fun getParser(layoutResource: ResourceValue): ILayoutPullParser? = null

    override fun getAdapterBinding(
        adapterViewRef: ResourceReference,
        adapterCookie: Any?,
        viewObject: Any?
    ): AdapterBinding? = null

    override fun getActionBarCallback(): ActionBarCallback? = null
}
