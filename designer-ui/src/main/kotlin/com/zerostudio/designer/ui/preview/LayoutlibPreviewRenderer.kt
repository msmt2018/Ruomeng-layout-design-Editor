package com.zerostudio.designer.ui.preview

import android.content.Context
import android.graphics.Bitmap
import java.io.File
import java.io.StringReader
import java.lang.reflect.Proxy

/**
 * Minimal in-process adapter for the published Layoutlib Bridge API.
 *
 * The fixed fixture is passed to Layoutlib as an XML pull parser. The preview bitmap and
 * ViewInfo geometry are read back from the real RenderSession. There is deliberately no
 * fallback View tree or synthetic image.
 */
class LayoutlibPreviewRenderer(context: Context) : AutoCloseable {
    private val appContext = context.applicationContext
    private var bridge: Any? = null
    private var bridgeClass: Class<*>? = null
    private var layoutLog: Any? = null
    private var sessionLog: Any? = null

    data class Initialization(
        val initialized: Boolean,
        val message: String,
        val bridgeClassName: String? = null
    )

    data class RenderedView(
        val name: String,
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int
    )

    data class Frame(
        val bitmap: Bitmap,
        val views: List<RenderedView>
    )

    fun initialize(): Initialization {
        if (bridge != null) {
            return Initialization(true, "Layoutlib Bridge 已初始化", bridgeClass?.name)
        }

        return try {
            val loader = appContext.classLoader
            val type = loader.loadClass("com.android.layoutlib.bridge.Bridge")
            val instance = type.getDeclaredConstructor().newInstance()
            // Bridge API versions use different logger contracts (ILayoutLog or LayoutLog).
            // Build the logger from the exact parameter type exposed by this Bridge version.
            val init = type.methods.firstOrNull {
                it.name == "init" && it.parameterTypes.firstOrNull() == Map::class.java
            } ?: error("当前 Layoutlib Bridge 没有公开 init() 方法")
            val logType = init.parameterTypes.last()
            val log = if (logType.isInterface) {
                createProxy(logType) { method, args ->
                    if (method == "error" || method == "warning" || method == "logAndroidFramework") {
                        android.util.Log.w(
                            "LayoutlibPreview",
                            args?.joinToString(" ") { it?.toString().orEmpty() }.orEmpty()
                        )
                    }
                    null
                }
            } else {
                logType.getDeclaredConstructor().newInstance()
            }

            // Layoutlib expects platform font/ICU data and its JNI library directory.
            val fonts = sequenceOf(File("/system/etc"), File("/system/fonts"))
                .firstOrNull { File(it, "fonts.xml").isFile }
                ?: error("设备上找不到 fonts.xml（检查 /system/etc 和 /system/fonts）")

            val initialized = when (init.parameterTypes.size) {
                4 -> init.invoke(
                    instance,
                    emptyMap<String, String>(),
                    fonts,
                    emptyMap<String, Map<String, Int>>(),
                    log
                )
                8 -> {
                    val icu = sequenceOf(
                        File("/apex/com.android.i18n/etc/icu"),
                        File("/system/usr/icu")
                    ).firstOrNull { it.isDirectory } ?: File("/system/usr/icu")
                    val hyphen = File("/system/usr/hyphen-data")
                    val keyboardPaths = arrayOf(
                        "/system/usr/keylayout",
                        "/system/usr/idc"
                    ).filter { File(it).isDirectory }.toTypedArray()
                    init.invoke(
                        instance,
                        emptyMap<String, String>(),
                        fonts,
                        appContext.applicationInfo.nativeLibraryDir,
                        icu.absolutePath,
                        hyphen.absolutePath,
                        keyboardPaths,
                        emptyMap<String, Map<String, Int>>(),
                        log
                    )
                }
                else -> error("不支持的 Bridge.init() 参数数量：${init.parameterTypes.size}")
            } as? Boolean ?: false

            if (!initialized) {
                runCatching { type.getMethod("dispose").invoke(instance) }
                Initialization(false, "Layoutlib Bridge.init() 返回 false", type.name)
            } else {
                val renderLog = loader.loadClass("com.android.ide.common.rendering.api.LayoutLog")
                    .getDeclaredConstructor().newInstance()
                bridge = instance
                bridgeClass = type
                layoutLog = log
                sessionLog = renderLog
                Initialization(true, "Layoutlib Bridge 初始化成功", type.name)
            }
        } catch (failure: Throwable) {
            val cause = generateSequence(failure) { it.cause }.last()
            Initialization(
                false,
                "Layoutlib 初始化失败：${cause.javaClass.simpleName}: ${cause.message ?: "无详细信息"}"
            )
        }
    }

    /** Load the committed XML fixture and send it through Bridge.createSession(). */
    fun renderFixedXml(device: PreviewDevice): Frame {
        check(bridge != null) { "请先成功初始化 Layoutlib Bridge" }
        val xml = appContext.assets.open("layout-preview/activity_preview.xml")
            .bufferedReader()
            .use { it.readText() }
        val params = createSessionParams(xml, device)
        return render(params)
    }

    /**
     * Creates SessionParams with device decor enabled so system bars are rendered by Layoutlib.
     *
     * The fixture intentionally uses framework widgets only. This first test bootstrap
     * supplies an empty resource map; missing framework resource/theme data must surface
     * as a Layoutlib render error rather than being hidden by a fake preview.
     */
    private fun createSessionParams(xml: String, device: PreviewDevice): Any {
        val loader = appContext.classLoader
        val parserType = loader.loadClass("org.kxml2.io.KXmlParser")
        val parser = parserType.getDeclaredConstructor().newInstance()
        parserType.getMethod("setFeature", String::class.java, Boolean::class.javaPrimitiveType)
            .invoke(parser, "http://xmlpull.org/v1/doc/features.html#process-namespaces", true)
        parserType.getMethod("setInput", java.io.Reader::class.java)
            .invoke(parser, StringReader(xml))

        val pullParserType = loader.loadClass("com.android.ide.common.rendering.api.ILayoutPullParser")
        val resourceNamespaceType = loader.loadClass("com.android.ide.common.rendering.api.ResourceNamespace")
        val autoNamespace = resourceNamespaceType.getField("RES_AUTO").get(null)
        val layoutParser = createProxy(pullParserType) { method, args ->
            when (method) {
                "getLayoutNamespace" -> autoNamespace
                "getViewCookie", "getParser" -> null
                "getAaptDeclaredAttrs" -> emptyMap<Any, Any>()
                else -> invokeIfPresent(parser, method, args)
            }
        }

        val resolverType = loader.loadClass("com.android.ide.common.resources.ResourceResolver")
        val resolverFactories = resolverType.methods.filter { it.name == "create" }
        val modernResolverFactory = resolverFactories.firstOrNull {
            it.parameterTypes.size == 2 && it.parameterTypes[0] == Map::class.java &&
                it.parameterTypes[1].simpleName == "ResourceReference"
        }
        val resolver = if (modernResolverFactory != null) {
            val namespaceType = loader.loadClass("com.android.ide.common.rendering.api.ResourceNamespace")
            val androidNamespace = namespaceType.getField("ANDROID").get(null)
            val autoNamespace = namespaceType.getField("RES_AUTO").get(null)
            val resourceType = loader.loadClass("com.android.resources.ResourceType")
            val styleType = enumValue(resourceType, "STYLE")
            val referenceType = loader.loadClass("com.android.ide.common.rendering.api.ResourceReference")
            val referenceConstructor = referenceType.constructors.firstOrNull { it.parameterTypes.size == 3 }
                ?: error("找不到 ResourceReference(namespace, type, name) 构造函数")
            val themeReference = referenceConstructor.newInstance(
                androidNamespace, styleType, "Theme.Material.Light.NoActionBar"
            )
            val resourceNamespaces = linkedMapOf(
                androidNamespace to emptyMap<Any, Any>(),
                autoNamespace to emptyMap<Any, Any>()
            )
            modernResolverFactory.invoke(null, resourceNamespaces, themeReference)
        } else {
            val legacyResolverFactory = resolverFactories.firstOrNull {
                it.parameterTypes.size == 4 && it.parameterTypes[0] == Map::class.java
            } ?: error("找不到兼容当前 Layoutlib API 的 ResourceResolver.create()")
            legacyResolverFactory.invoke(
                null, emptyMap<Any, Any>(), emptyMap<Any, Any>(),
                "Theme.Material.Light.NoActionBar", false
            )
        }

        val hardwareType = loader.loadClass("com.android.ide.common.rendering.api.HardwareConfig")
        val hardware = createHardwareConfig(hardwareType, device)

        val callback = MinimalLayoutlibCallback()

        val paramsType = loader.loadClass("com.android.ide.common.rendering.api.SessionParams")
        val constructor = paramsType.constructors.firstOrNull {
            it.parameterTypes.size in 9..10 &&
                it.parameterTypes.any { p -> p.name == pullParserType.name } &&
                it.parameterTypes.any { p -> p.name == hardwareType.name } &&
                it.parameterTypes.any { p -> p.isInstance(resolver) && p != Any::class.java }
        } ?: error("找不到兼容当前 Layoutlib API 的 SessionParams 构造函数")

        var intArgument = 0
        val args = constructor.parameterTypes.map { parameter ->
            when {
                parameter.name == pullParserType.name -> layoutParser
                parameter.isEnum && parameter.simpleName == "RenderingMode" ->
                    enumValue(parameter, "NORMAL")
                parameter.name == hardwareType.name -> hardware
                parameter.isInstance(resolver) && parameter != Any::class.java -> resolver
                parameter.isInstance(callback) && parameter != Any::class.java -> callback
                sessionLog != null && parameter.isInstance(sessionLog) && parameter != Any::class.java -> sessionLog
                layoutLog != null && parameter.isInstance(layoutLog) && parameter != Any::class.java -> layoutLog
                parameter == Int::class.javaPrimitiveType -> {
                    val value = if (intArgument++ == 0) 21 else if (intArgument == 2) 35 else 0
                    value
                }
                parameter == Any::class.java -> "ruomeng-layoutlib-preview"
                else -> null
            }
        }.toTypedArray()

        val params = constructor.newInstance(*args)
        runCatching { paramsType.getMethod("setExtendedViewInfoMode", Boolean::class.javaPrimitiveType).invoke(params, true) }
        return params
    }

    private fun createHardwareConfig(type: Class<*>, device: PreviewDevice): Any {
        val constructor = type.constructors.firstOrNull {
            it.parameterTypes.size >= 8 &&
                it.parameterTypes[0] == Int::class.javaPrimitiveType &&
                it.parameterTypes[1] == Int::class.javaPrimitiveType
        } ?: error("找不到 HardwareConfig 构造函数")

        return constructor.newInstance(*constructor.parameterTypes.mapIndexed { index, parameter ->
            when {
                index == 0 -> device.widthPx
                index == 1 -> device.heightPx
                parameter == Float::class.javaPrimitiveType -> if (index == 3) device.xdpi else device.ydpi
                parameter == Double::class.javaPrimitiveType -> if (index == 3) device.xdpi.toDouble() else device.ydpi.toDouble()
                parameter == Boolean::class.javaPrimitiveType -> true
                parameter.name == "com.android.resources.Density" -> densityValue(parameter, device.densityDpi)
                parameter.isEnum && parameter.simpleName == "ScreenSize" -> enumValue(parameter, device.screenSize)
                parameter.isEnum && parameter.simpleName == "ScreenOrientation" -> enumValue(
                    parameter,
                    if (device.widthPx >= device.heightPx) "LANDSCAPE" else "PORTRAIT"
                )
                parameter.isEnum && parameter.simpleName == "ScreenRoundness" -> enumValue(parameter, "NOTROUND")
                else -> null
            }
        }.toTypedArray())
    }

    private fun densityValue(type: Class<*>, dpi: Int): Any {
        val factory = type.methods.firstOrNull {
            it.name == "create" && it.parameterTypes.size == 1 &&
                it.parameterTypes[0] == Int::class.javaPrimitiveType
        } ?: type.methods.firstOrNull {
            it.name == "getEnum" && it.parameterTypes.size == 1 &&
                it.parameterTypes[0] == Int::class.javaPrimitiveType
        }
        if (factory != null) {
            return factory.invoke(null, dpi)
                ?: error("Layoutlib Density factory did not return a density for $dpi dpi")
        }
        val constructor = type.constructors.firstOrNull {
            it.parameterTypes.size == 1 && it.parameterTypes[0] == Int::class.javaPrimitiveType
        } ?: error("找不到 Density.create(int) / Density(int)：${type.name}")
        return constructor.newInstance(dpi)
    }

    private fun enumValue(type: Class<*>, preferred: String): Any =
        type.enumConstants?.firstOrNull { (it as Enum<*>).name == preferred }
            ?: type.enumConstants?.firstOrNull()
            ?: error("枚举没有可用值：${type.name}")

    private fun createProxy(
        type: Class<*>,
        call: (method: String, args: Array<out Any?>?) -> Any?
    ): Any {
        require(type.isInterface) { "Layoutlib bridge contract 不是接口：${type.name}" }
        return Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { proxy, method, args ->
            when (method.name) {
                "toString" -> type.simpleName + "Proxy"
                "hashCode" -> System.identityHashCode(proxy)
                "equals" -> proxy === args?.firstOrNull()
                else -> call(method.name, args) ?: defaultValue(method.returnType)
            }
        }
    }

    private fun invokeIfPresent(target: Any, name: String, args: Array<out Any?>?): Any? {
        val values = args ?: emptyArray()
        val method = target.javaClass.methods.firstOrNull {
            it.name == name && it.parameterTypes.size == values.size
        } ?: return null
        return method.invoke(target, *values)
    }

    fun render(sessionParams: Any): Frame {
        val activeBridge = bridge ?: error("请先成功初始化 Layoutlib Bridge")
        val type = bridgeClass ?: error("Layoutlib Bridge 类型不可用")
        val createSession = type.methods.firstOrNull {
            it.name == "createSession" &&
                it.parameterTypes.size == 1 &&
                it.parameterTypes[0].isInstance(sessionParams)
        } ?: error("找不到与 SessionParams 匹配的 Bridge.createSession()")

        val session = createSession.invoke(activeBridge, sessionParams)
            ?: error("Bridge.createSession() 未返回 RenderSession")

        try {
            // createSession() only creates the RenderSession; it does not execute the
            // layout pass. Explicitly render before reading the result or image.
            val renderMethod = session.javaClass.methods.firstOrNull {
                it.name == "render" &&
                    it.parameterTypes.size == 1 &&
                    (it.parameterTypes[0] == java.lang.Long.TYPE ||
                        it.parameterTypes[0] == java.lang.Integer.TYPE)
            } ?: session.javaClass.methods.firstOrNull {
                it.name == "render" && it.parameterTypes.isEmpty()
            } ?: error("当前 Layoutlib RenderSession 没有可用的 render() 方法")

            val renderedResult = when {
                renderMethod.parameterTypes.isEmpty() -> renderMethod.invoke(session)
                renderMethod.parameterTypes[0] == java.lang.Long.TYPE ->
                    renderMethod.invoke(session, 10_000L)
                else -> renderMethod.invoke(session, 10_000)
            }
            val result = renderedResult
                ?: session.javaClass.getMethod("getResult").invoke(session)
            val success = result.javaClass.getMethod("isSuccess").invoke(result) as Boolean
            if (!success) {
                val message = runCatching {
                    result.javaClass.getMethod("getErrorMessage").invoke(result)?.toString()
                }.getOrNull()
                error(message ?: "Layoutlib RenderSession 返回失败")
            }

            val image = session.javaClass.getMethod("getImage").invoke(session)
                ?: error("Layoutlib RenderSession 没有返回图像")
            val width = image.javaClass.getMethod("getWidth").invoke(image) as Int
            val height = image.javaClass.getMethod("getHeight").invoke(image) as Int
            require(width > 0 && height > 0) { "Layoutlib 返回了无效图像尺寸：${width}x${height}" }

            val pixels = IntArray(width * height)
            image.javaClass.getMethod(
                "getRGB",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                IntArray::class.java,
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType
            ).invoke(image, 0, 0, width, height, pixels, 0, width)

            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
            return Frame(bitmap, readViewInfo(session))
        } finally {
            runCatching {
                session.javaClass.methods.firstOrNull {
                    it.name == "dispose" && it.parameterTypes.isEmpty()
                }?.invoke(session)
            }
        }
    }

    private fun readViewInfo(session: Any): List<RenderedView> {
        val roots = runCatching {
            session.javaClass.getMethod("getRootViews").invoke(session) as? Iterable<*>
        }.getOrNull() ?: return emptyList()

        val result = ArrayList<RenderedView>()
        fun visit(view: Any?) {
            if (view == null) return
            fun int(name: String): Int =
                runCatching { view.javaClass.getMethod(name).invoke(view) as Int }.getOrDefault(0)
            val name = runCatching {
                view.javaClass.getMethod("getName").invoke(view)?.toString()
            }.getOrNull() ?: view.javaClass.simpleName
            result += RenderedView(name, int("getLeft"), int("getTop"), int("getRight"), int("getBottom"))
            val children = runCatching {
                view.javaClass.getMethod("getChildren").invoke(view) as? Iterable<*>
            }.getOrNull()
            children?.forEach(::visit)
        }
        roots.forEach(::visit)
        return result
    }

    override fun close() {
        val instance = bridge ?: return
        runCatching { bridgeClass?.getMethod("dispose")?.invoke(instance) }
        bridge = null
        bridgeClass = null
        layoutLog = null
        sessionLog = null
    }

    private fun defaultValue(type: Class<*>): Any? = when (type) {
        java.lang.Boolean.TYPE -> false
        java.lang.Byte.TYPE -> 0.toByte()
        java.lang.Short.TYPE -> 0.toShort()
        java.lang.Integer.TYPE -> 0
        java.lang.Long.TYPE -> 0L
        java.lang.Float.TYPE -> 0f
        java.lang.Double.TYPE -> 0.0
        java.lang.Character.TYPE -> '\u0000'
        else -> null
    }
}
