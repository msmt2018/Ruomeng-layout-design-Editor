package com.zerostudio.designer.layoutlib.host

import com.android.ide.common.rendering.api.Bridge
import com.android.ide.common.rendering.api.ILayoutLog
import com.android.ide.common.rendering.api.RenderSession
import com.android.ide.common.rendering.api.SessionParams
import com.android.ide.common.rendering.api.ViewInfo
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.File
import javax.imageio.ImageIO

/**
 * Host-JVM configuration required by the real Layoutlib Bridge.
 *
 * Paths must point at one installed Android platform's data directory. They are
 * intentionally explicit: a renderer must not silently substitute fake SDK data.
 */
data class LayoutlibRuntimeConfig(
    val platformProperties: Map<String, String>,
    val fontDirectory: File,
    val nativeLibraryDirectory: File,
    val icuDataFile: File,
    val hyphenDataDirectory: File,
    val keyboardFiles: List<File>,
    val enumValues: Map<String, Map<String, Int>>,
    val log: ILayoutLog? = null,
) {
    init {
        require(fontDirectory.isDirectory) { "Layoutlib font directory does not exist: $fontDirectory" }
        require(nativeLibraryDirectory.isDirectory) { "Layoutlib native library directory does not exist: $nativeLibraryDirectory" }
        require(icuDataFile.isFile) { "Layoutlib ICU data file does not exist: $icuDataFile" }
        require(hyphenDataDirectory.isDirectory) { "Layoutlib hyphen data directory does not exist: $hyphenDataDirectory" }
        require(keyboardFiles.isNotEmpty() && keyboardFiles.all(File::isFile)) {
            "At least one existing keyboard map is required"
        }
    }
}

/** Pixel bounds in Layoutlib's screen coordinate space. */
data class LayoutlibNodeBounds(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
)

/**
 * Process-safe hierarchy data copied from Layoutlib's ViewInfo tree.
 *
 * [id] is supplied by [LayoutlibNodeIdResolver], so a project integration can
 * derive stable IDs from XML PSI cookies instead of depending on render order.
 */
data class LayoutlibViewNode(
    val id: String,
    val parentId: String?,
    val className: String,
    val bounds: LayoutlibNodeBounds,
    val zIndex: Int,
)

fun interface LayoutlibNodeIdResolver {
    fun resolve(cookie: Any?, path: List<Int>, className: String): String

    companion object {
        /** Deterministic fallback for previews; project integrations should resolve XML cookies. */
        val PATH_BASED = LayoutlibNodeIdResolver { _, path, _ ->
            "view-" + path.joinToString("-")
        }
    }
}

/**
 * Serialized render output. It contains no AWT, Layoutlib, View, or PSI objects,
 * and can therefore be sent across a host-service boundary.
 */
data class LayoutlibRenderFrame(
    val imagePng: ByteArray,
    val widthPx: Int,
    val heightPx: Int,
    val nodes: List<LayoutlibViewNode>,
    val resultStatus: String,
)

/**
 * Owns the lifecycle of the actual com.android.layoutlib.bridge.Bridge instance.
 *
 * This module is deliberately JVM-only. Android ART cannot load Layoutlib's AWT
 * rendering stack and native host payload as an ordinary Android library.
 */
class LayoutlibHostRenderer(
    private val bridge: Bridge,
) : Closeable {
    private var initialized = false
    private var closed = false

    @Synchronized
    fun initialize(config: LayoutlibRuntimeConfig) {
        check(!closed) { "Renderer has been closed" }
        check(!initialized) { "Layoutlib Bridge is already initialized" }

        val success = bridge.init(
            config.platformProperties,
            config.fontDirectory,
            config.nativeLibraryDirectory.absolutePath,
            config.icuDataFile.absolutePath,
            config.hyphenDataDirectory.absolutePath,
            config.keyboardFiles.map(File::getAbsolutePath).toTypedArray(),
            config.enumValues,
            config.log,
        )
        check(success) { "com.android.tools.layoutlib Bridge initialization failed" }
        initialized = true
    }

    /**
     * Inflates and renders the supplied real Layoutlib SessionParams.
     *
     * The returned PNG and hierarchy are detached from the Layoutlib session.
     * The recyclable image and RenderSession are always released before return.
     */
    @Synchronized
    fun render(
        params: SessionParams,
        idResolver: LayoutlibNodeIdResolver = LayoutlibNodeIdResolver.PATH_BASED,
    ): LayoutlibRenderFrame {
        check(initialized && !closed) { "Initialize Layoutlib before rendering" }

        val session: RenderSession = requireNotNull(bridge.createSession(params)) {
            "Layoutlib Bridge returned no RenderSession"
        }
        try {
            val result = session.result
            check(result.isSuccess) {
                "Layoutlib render failed: ${result.status}: ${result.errorMessage ?: "no error message"}"
            }

            val image = requireNotNull(session.recyclableImage) {
                "Layoutlib render succeeded without a recyclable image"
            }
            val imageWidth = image.width
            val imageHeight = image.height
            val imageCopy = try {
                check(image.isValid) { "Layoutlib returned an invalid recyclable image" }
                requireNotNull(image.getCopy()) { "Layoutlib image copy returned null" }
            } finally {
                image.close()
            }

            val png = try {
                ByteArrayOutputStream().use { output ->
                    check(ImageIO.write(imageCopy, "png", output)) {
                        "No PNG ImageIO writer is available in the host JVM"
                    }
                    output.toByteArray()
                }
            } finally {
                imageCopy.flush()
            }

            val nodes = flattenViewInfo(session.rootViews.orEmpty(), idResolver)
            return LayoutlibRenderFrame(
                imagePng = png,
                widthPx = imageWidth,
                heightPx = imageHeight,
                nodes = nodes,
                resultStatus = result.status.name,
            )
        } finally {
            session.dispose()
        }
    }

    @Synchronized
    override fun close() {
        if (!closed) {
            if (initialized) bridge.dispose()
            initialized = false
            closed = true
        }
    }

    companion object {
        /**
         * Loads the concrete implementation from the Layoutlib runtime classpath.
         *
         * Supply the isolated classloader prepared by the host integration; Android
         * Studio's upstream LayoutlibClassLoader remains the reference implementation.
         */
        fun loadBridge(classLoader: ClassLoader): Bridge {
            val bridgeClass = Class.forName(
                "com.android.layoutlib.bridge.Bridge",
                true,
                classLoader,
            )
            return bridgeClass.getDeclaredConstructor().newInstance() as Bridge
        }

        private fun flattenViewInfo(
            roots: List<ViewInfo>,
            idResolver: LayoutlibNodeIdResolver,
        ): List<LayoutlibViewNode> {
            val nodes = ArrayList<LayoutlibViewNode>()
            val usedIds = HashSet<String>()

            fun append(
                view: ViewInfo,
                parentId: String?,
                parentLeft: Int,
                parentTop: Int,
                path: List<Int>,
            ) {
                val className = view.className ?: "android.view.View"
                val id = idResolver.resolve(view.cookie, path, className)
                require(id.isNotBlank()) { "Layoutlib node resolver returned a blank id for $path" }
                require(usedIds.add(id)) { "Layoutlib node resolver returned duplicate id: $id" }

                val left = parentLeft + view.left
                val top = parentTop + view.top
                val right = parentLeft + view.right
                val bottom = parentTop + view.bottom
                nodes += LayoutlibViewNode(
                    id = id,
                    parentId = parentId,
                    className = className,
                    bounds = LayoutlibNodeBounds(left, top, right, bottom),
                    zIndex = nodes.size,
                )
                view.children.forEachIndexed { index, child ->
                    append(child, id, left, top, path + index)
                }
            }

            roots.forEachIndexed { index, root ->
                append(root, null, 0, 0, listOf(index))
            }
            return nodes
        }
    }
}
