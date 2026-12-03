package com.zerostudio.designer.ui.preview

import com.android.ide.common.rendering.api.ActionBarCallback
import com.android.ide.common.rendering.api.AdapterBinding
import com.android.ide.common.rendering.api.ILayoutPullParser
import com.android.ide.common.rendering.api.LayoutlibCallback
import com.android.ide.common.rendering.api.ResourceReference
import com.android.ide.common.rendering.api.ResourceValue
import org.kxml2.io.KXmlParser
import org.xmlpull.v1.XmlPullParser

/**
 * Callback for the fixed fixture. It intentionally supports framework widgets only;
 * project custom views and adapter data are not part of this canvas smoke test.
 */
internal class MinimalLayoutlibCallback : LayoutlibCallback() {
    private val idsByReference = LinkedHashMap<ResourceReference, Int>()
    private val referencesById = HashMap<Int, ResourceReference>()
    private var nextId = 1

    override fun loadView(
        name: String,
        constructorSignature: Array<Class<*>>,
        constructorArgs: Array<out Any?>?
    ): Any? = null

    override fun resolveResourceId(id: Int): ResourceReference? = referencesById[id]

    override fun getOrGenerateResourceId(resource: ResourceReference): Int =
        idsByReference.getOrPut(resource) {
            val id = nextId++
            referencesById[id] = resource
            id
        }

    override fun getParser(layoutResource: ResourceValue): ILayoutPullParser? = null

    override fun getAdapterBinding(
        adapterViewRef: ResourceReference,
        adapterCookie: Any?,
        viewObject: Any?
    ): AdapterBinding? = null

    override fun getActionBarCallback(): ActionBarCallback? = null

    override fun createXmlParserForPsiFile(fileName: String): XmlPullParser? = null

    override fun createXmlParserForFile(fileName: String): XmlPullParser? = null

    override fun createXmlParser(): XmlPullParser = KXmlParser()
}
