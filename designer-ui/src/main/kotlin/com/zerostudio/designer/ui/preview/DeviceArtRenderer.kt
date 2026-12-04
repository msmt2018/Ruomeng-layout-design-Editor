package com.zerostudio.designer.ui.preview

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect

/**
 * Android Studio device-art resource reader and compositor.
 *
 * Reads the real device-art "layout" DSL and composes the Layoutlib screen bitmap into the
 * display rectangle. Device bezels are decoded from the committed artwork assets; no frame
 * geometry or artwork is painted by hand.
 */
enum class PreviewDevice(
    val id: String,
    val title: String,
    val assetDirectory: String,
    val widthPx: Int,
    val heightPx: Int,
    val densityDpi: Int,
    val xdpi: Float,
    val ydpi: Float,
    val screenSize: String
) {
    PIXEL_9_PRO_FOLD(
        "pixel_9_pro_fold", "Pixel 9 Pro Fold", "pixel_9_pro_fold/default",
        2076, 2152, 390, 373.8f, 373.8f, "LARGE"
    ),
    PIXEL_TABLET(
        "pixel_tablet", "Pixel Tablet", "pixel_tablet",
        2560, 1600, 320, 276.462f, 275.524f, "XLARGE"
    ),
    TV_4K(
        "tv_4k", "4K TV", "tv_4k",
        3840, 2160, 320, 320f, 320f, "XLARGE"
    )
}

class DeviceArtRenderer(private val context: Context) : AutoCloseable {
    private data class Node(
        val name: String,
        val values: MutableMap<String, String> = linkedMapOf(),
        val children: MutableList<Node> = mutableListOf()
    ) {
        fun child(name: String): Node? = children.firstOrNull { it.name == name }
        fun value(name: String): String? = values[name]
    }

    private data class ArtLayout(
        val width: Int,
        val height: Int,
        val displayWidth: Int,
        val displayHeight: Int,
        val displayX: Int,
        val displayY: Int,
        val artworkX: Int,
        val artworkY: Int,
        val background: String,
        val mask: String?,
        val maskIsCutout: Boolean,
        val foreground: String?
    )

    private val decoded = mutableMapOf<String, Bitmap>()

    /** Returns the actual display rectangle in the composed device-art canvas coordinates. */
    fun displayBounds(device: PreviewDevice): Rect {
        val root = device.assetDirectory
        val layoutText = context.assets.open("$root/layout").bufferedReader().use { it.readText() }
        val layout = parseLayout(layoutText, root)
        return Rect(
            layout.displayX,
            layout.displayY,
            layout.displayX + layout.displayWidth,
            layout.displayY + layout.displayHeight
        )
    }

    fun compose(device: PreviewDevice, screen: Bitmap): Bitmap {
        val root = device.assetDirectory
        val layoutText = context.assets.open("$root/layout").bufferedReader().use { it.readText() }
        val layout = parseLayout(layoutText, root)
        require(layout.displayWidth == device.widthPx && layout.displayHeight == device.heightPx) {
            "设备配置分辨率与 device-art layout 不一致：${device.title} " +
                "${device.widthPx}x${device.heightPx} != ${layout.displayWidth}x${layout.displayHeight}"
        }
        require(screen.width == layout.displayWidth && screen.height == layout.displayHeight) {
            "Layoutlib 输出尺寸必须与设备真实显示区域一致：${device.title} " +
                "${screen.width}x${screen.height} != " +
                "${layout.displayWidth}x${layout.displayHeight}；禁止通过缩放掩盖配置错误"
        }

        val output = Bitmap.createBitmap(layout.width, layout.height, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

            val background = bitmap(layout.background)
            canvas.drawBitmap(background, layout.artworkX.toFloat(), layout.artworkY.toFloat(), paint)

            val screenLayer = Bitmap.createBitmap(
                layout.displayWidth, layout.displayHeight, Bitmap.Config.ARGB_8888
            )
            try {
                Canvas(screenLayer).drawBitmap(
                    screen,
                    null,
                    Rect(0, 0, layout.displayWidth, layout.displayHeight),
                    paint
                )

                layout.mask?.let { maskPath ->
                    val mask = bitmap(maskPath)
                    // Device-art mask assets are authored in artwork-canvas coordinates,
                    // not display-local coordinates. Crop the display window from the full
                    // artwork mask before applying it to the Layoutlib screen bitmap.
                    val maskSource = if (
                        mask.width == layout.width && mask.height == layout.height
                    ) {
                        Rect(
                            layout.displayX - layout.artworkX,
                            layout.displayY - layout.artworkY,
                            layout.displayX - layout.artworkX + layout.displayWidth,
                            layout.displayY - layout.artworkY + layout.displayHeight
                        )
                    } else {
                        Rect(0, 0, mask.width, mask.height)
                    }
                    val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        // Fold mask artwork is an inverse cutout; the other bundled mask
                        // assets mark the visible screen region directly.
                        xfermode = PorterDuffXfermode(
                            if (layout.maskIsCutout) PorterDuff.Mode.DST_OUT
                            else PorterDuff.Mode.DST_IN
                        )
                    }
                    Canvas(screenLayer).drawBitmap(
                        mask,
                        maskSource,
                        Rect(0, 0, layout.displayWidth, layout.displayHeight),
                        maskPaint
                    )
                    maskPaint.xfermode = null
                }

                canvas.drawBitmap(
                    screenLayer,
                    layout.displayX.toFloat(),
                    layout.displayY.toFloat(),
                    paint
                )
            } finally {
                screenLayer.recycle()
            }

            layout.foreground?.let { foreground ->
                canvas.drawBitmap(
                    bitmap(foreground),
                    layout.artworkX.toFloat(),
                    layout.artworkY.toFloat(),
                    paint
                )
            }

            return output
        } catch (failure: Throwable) {
            output.recycle()
            throw failure
        }
    }

    private fun parseLayout(text: String, root: String): ArtLayout {
        val tokens = Regex("[A-Za-z0-9_.:/-]+|[{}]").findAll(text)
            .map { it.value }.toList()
        var cursor = 0

        fun parseNode(name: String): Node {
            val node = Node(name)
            require(tokens.getOrNull(cursor++) == "{") { "device-art layout 缺少 '{'：$name" }
            while (cursor < tokens.size && tokens[cursor] != "}") {
                val key = tokens[cursor++]
                if (tokens.getOrNull(cursor) == "{") {
                    node.children += parseNode(key)
                } else {
                    val value = tokens.getOrNull(cursor++)
                        ?: error("device-art layout 属性缺少值：$key")
                    node.values[key] = value
                }
            }
            require(tokens.getOrNull(cursor++) == "}") { "device-art layout 缺少 '}'：$name" }
            return node
        }

        val document = Node("document")
        while (cursor < tokens.size) {
            val name = tokens[cursor++]
            if (tokens.getOrNull(cursor) == "{") document.children += parseNode(name)
        }

        val parts = document.child("parts") ?: error("device-art layout 缺少 parts")
        val devicePart = parts.child("device") ?: error("device-art layout 缺少 device part")
        val display = devicePart.child("display") ?: error("device-art layout 缺少 display 区域")
        val layouts = document.child("layouts") ?: error("device-art layout 缺少 layouts")
        val selectedLayout = layouts.children.firstOrNull()
            ?: error("device-art layout 没有可用的 orientation")
        val part1 = selectedLayout.child("part1") ?: error("device-art layout 缺少 part1")
        val part2 = selectedLayout.child("part2") ?: error("device-art layout 缺少 part2")
        val artworkPart = parts.child(part1.value("name") ?: "")
            ?: error("device-art layout 找不到 artwork part：${part1.value("name")}")
        val backgroundName = artworkPart.child("background")?.value("image")
            ?: error("device-art layout 缺少 background image")
        val maskName = artworkPart.child("foreground")?.value("mask")
        val foregroundName = artworkPart.child("foreground")?.value("image")
            ?: if (assetExists("$root/fore.png")) "fore.png" else null

        val deviceX = part2.value("x")?.toIntOrNull() ?: 0
        val deviceY = part2.value("y")?.toIntOrNull() ?: 0
        val displayX = display.value("x")?.toIntOrNull() ?: 0
        val displayY = display.value("y")?.toIntOrNull() ?: 0

        return ArtLayout(
            width = selectedLayout.value("width")?.toIntOrNull()
                ?: error("device-art layout 缺少总宽度"),
            height = selectedLayout.value("height")?.toIntOrNull()
                ?: error("device-art layout 缺少总高度"),
            displayWidth = display.value("width")?.toIntOrNull()
                ?: error("device-art layout 缺少屏幕宽度"),
            displayHeight = display.value("height")?.toIntOrNull()
                ?: error("device-art layout 缺少屏幕高度"),
            displayX = deviceX + displayX,
            displayY = deviceY + displayY,
            artworkX = part1.value("x")?.toIntOrNull() ?: 0,
            artworkY = part1.value("y")?.toIntOrNull() ?: 0,
            background = "$root/$backgroundName",
            mask = maskName?.let { "$root/$it" },
            maskIsCutout = root == "pixel_9_pro_fold/default" || root == "pixel_tablet",
            foreground = foregroundName?.let { "$root/$it" }
        )
    }

    private fun assetExists(path: String): Boolean =
        runCatching { context.assets.open(path).use { true } }.getOrDefault(false)

    private fun bitmap(path: String): Bitmap = decoded.getOrPut(path) {
        context.assets.open(path).use { stream ->
            BitmapFactory.decodeStream(stream)
                ?: error("无法解码设备外观资源：$path")
        }
    }

    override fun close() {
        decoded.values.forEach { if (!it.isRecycled) it.recycle() }
        decoded.clear()
    }
}
