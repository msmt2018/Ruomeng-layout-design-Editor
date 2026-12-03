package com.zerostudio.designer.ui.preview

import android.content.Context
import android.graphics.Bitmap
import java.io.File
import java.lang.reflect.Proxy

/**
 * Minimal in-process adapter for the public Layoutlib Bridge API.
 *
 * The adapter deliberately uses reflection so the Android app can compile even when
 * Layoutlib's host-side classes reference unavailable desktop types. Runtime failures
 * are returned to the demo instead of being replaced with a fabricated preview.
 */
class LayoutlibPreviewRenderer(context: Context) : AutoCloseable {
    private val appContext = context.applicationContext
    private var bridge: Any? = null
    private var bridgeClass: Class<*>? = null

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

    /**
     * Loads the real Bridge implementation and invokes Bridge.init(...).
     * No fallback renderer is used if the Layoutlib runtime cannot initialize.
     */
    fun initialize(): Initialization {
        if (bridge != null) {
            return Initialization(true, "Layoutlib Bridge 已初始化", bridgeClass?.name)
        }

        return try {
            val type = appContext.classLoader.loadClass("com.android.layoutlib.bridge.Bridge")
            val instance = type.getDeclaredConstructor().newInstance()
            val logType = appContext.classLoader.loadClass(
                "com.android.ide.common.rendering.api.ILayoutLog"
            )
            val log = Proxy.newProxyInstance(
                logType.classLoader,
                arrayOf(logType)
            ) { _, method, args ->
                when (method.name) {
                    "toString" -> "AndroidLayoutlibPreviewLog"
                    "hashCode" -> System.identityHashCode(this)
                    "equals" -> false
                    else -> defaultValue(method.returnType).also {
                        if (method.name == "error" || method.name == "warning") {
                            android.util.Log.w(
                                "LayoutlibPreview",
                                args?.joinToString(" ") { it?.toString().orEmpty() }.orEmpty()
                            )
                        }
                    }
                }
            }

            // Use the real device font directory for this on-device compatibility test.
            val fontDirectory = File("/system/fonts")
            require(fontDirectory.isDirectory) { "设备缺少 /system/fonts" }
            val init = type.methods.firstOrNull {
                it.name == "init" && it.parameterTypes.firstOrNull() == Map::class.java
            } ?: error("当前 Layoutlib Bridge 没有公开 init() 方法")

            val platformProperties = emptyMap<String, String>()
            val enumValueMap = emptyMap<String, Map<String, Int>>()
            val initialized = when (init.parameterTypes.size) {
                4 -> init.invoke(instance, platformProperties, fontDirectory, enumValueMap, log)
                8 -> {
                    val icuDirectory = sequenceOf(
                        File("/apex/com.android.i18n/etc/icu"),
                        File("/system/usr/icu")
                    ).firstOrNull { it.isDirectory } ?: File("/system/usr/icu")
                    val hyphenDirectory = File("/system/usr/hyphen-data")
                    val keyboardDirectories = arrayOf(
                        "/system/usr/keylayout",
                        "/system/usr/idc"
                    ).filter { File(it).isDirectory }.toTypedArray()
                    init.invoke(
                        instance,
                        platformProperties,
                        fontDirectory,
                        appContext.applicationInfo.nativeLibraryDir,
                        icuDirectory.absolutePath,
                        hyphenDirectory.absolutePath,
                        keyboardDirectories,
                        enumValueMap,
                        log
                    )
                }
                else -> error("不支持的 Layoutlib Bridge.init() 参数数量：${init.parameterTypes.size}")
            } as? Boolean ?: false

            if (!initialized) {
                runCatching { type.getMethod("dispose").invoke(instance) }
                Initialization(false, "Layoutlib Bridge.init() 返回 false", type.name)
            } else {
                bridgeClass = type
                bridge = instance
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

    /**
     * Renders a real SessionParams instance through Bridge.createSession().
     *
     * SessionParams is supplied by the resource/session bootstrapper; this method does
     * not synthesize a render tree or replace the returned image with a mock.
     */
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
            val result = session.javaClass.getMethod("getResult").invoke(session)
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

            result += RenderedView(
                name = name,
                left = int("getLeft"),
                top = int("getTop"),
                right = int("getRight"),
                bottom = int("getBottom")
            )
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
        runCatching {
            bridgeClass?.getMethod("dispose")?.invoke(instance)
        }
        bridge = null
        bridgeClass = null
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
