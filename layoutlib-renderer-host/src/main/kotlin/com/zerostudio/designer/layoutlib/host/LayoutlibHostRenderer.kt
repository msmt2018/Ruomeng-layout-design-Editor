package com.zerostudio.designer.layoutlib.host

import com.android.ide.common.rendering.api.Bridge
import com.android.ide.common.rendering.api.ILayoutLog
import com.android.ide.common.rendering.api.RenderSession
import com.android.ide.common.rendering.api.Result
import com.android.ide.common.rendering.api.SessionParams
import com.android.ide.common.rendering.api.ViewInfo
import java.awt.image.BufferedImage
import java.io.Closeable
import java.io.File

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

/** One actual Layoutlib render, detached from Layoutlib's recyclable image pool. */
data class LayoutlibRenderFrame(
    val image: BufferedImage,
    val rootViews: List<ViewInfo>,
    val result: Result,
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
     * The returned BufferedImage is an owned copy. The recyclable Layoutlib
     * image and RenderSession are always released before this method returns.
     */
    @Synchronized
    fun render(params: SessionParams): LayoutlibRenderFrame {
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
            val imageCopy = try {
                check(image.isValid) { "Layoutlib returned an invalid recyclable image" }
                requireNotNull(image.getCopy()) { "Layoutlib image copy returned null" }
            } finally {
                image.close()
            }

            return LayoutlibRenderFrame(
                image = imageCopy,
                rootViews = session.rootViews.orEmpty().toList(),
                result = result,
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
    }
}
