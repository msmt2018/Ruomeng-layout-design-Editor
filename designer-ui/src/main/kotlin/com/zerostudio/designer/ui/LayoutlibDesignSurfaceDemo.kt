package com.zerostudio.designer.ui

import android.content.Context
import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp

private data class DeviceArtProfile(
    val id: String,
    val label: String,
    val layoutAsset: String,
    val densityDpi: Int,
    val screenWidthDp: Int,
    val screenHeightDp: Int,
    val smallestWidthDp: Int,
    val backAsset: String,
    val overlayAsset: String?,
)

private val deviceProfiles = listOf(
    // Coordinates and artwork filenames are copied from the official device-art layout descriptors.
    DeviceArtProfile(
        id = "pixel_tablet",
        label = "Pixel Tablet",
        layoutAsset = "device-art-resources/pixel_tablet/layout",
        densityDpi = 320, screenWidthDp = 1280, screenHeightDp = 800, smallestWidthDp = 800,
        backAsset = "device-art-resources/pixel_tablet/back.webp",
        overlayAsset = "device-art-resources/pixel_tablet/mask.webp",
    ),
    DeviceArtProfile(
        id = "pixel_9_pro_fold",
        label = "Pixel 9 Pro Fold · unfolded",
        layoutAsset = "device-art-resources/pixel_9_pro_fold/default/layout",
        densityDpi = 320, screenWidthDp = 1038, screenHeightDp = 1076, smallestWidthDp = 1038,
        backAsset = "device-art-resources/pixel_9_pro_fold/default/back.webp",
        overlayAsset = "device-art-resources/pixel_9_pro_fold/default/mask.webp",
        overlayIsMask = true
    ),
    DeviceArtProfile(
        id = "tv_4k",
        label = "Android TV · 4K",
        layoutAsset = "device-art-resources/tv_4k/layout",
        densityDpi = 320, screenWidthDp = 1920, screenHeightDp = 1080, smallestWidthDp = 1080,
        backAsset = "device-art-resources/tv_4k/back.png",
        overlayAsset = "device-art-resources/tv_4k/fore.png",
    )
)

private data class DeviceArtGeometry(
    val outerWidth: Int,
    val outerHeight: Int,
    val screenX: Int,
    val screenY: Int,
    val screenWidth: Int,
    val screenHeight: Int
) {
    val aspectRatio: Float get() = outerWidth.toFloat() / outerHeight
}

/** Reads the official artwork layout descriptor rather than duplicating its coordinates. */
private fun loadDeviceArtGeometry(context: Context, assetPath: String): DeviceArtGeometry {
    val source = context.assets.open(assetPath).bufferedReader().use { it.readText() }
    val outer = Regex("""layouts\s*\{\s*landscape\s*\{\s*width\s+(\d+)\s+height\s+(\d+)""")
        .find(source)?.groupValues ?: error("Missing outer layout size in $assetPath")
    val display = Regex("""parts\s*\{\s*device\s*\{\s*display\s*\{\s*width\s+(\d+)\s+height\s+(\d+)\s+x\s+(\d+)\s+y\s+(\d+)""")
        .find(source)?.groupValues ?: error("Missing display rectangle in $assetPath")
    val devicePosition = Regex("""part\d+\s*\{\s*name\s+device\s+x\s+(\d+)\s+y\s+(\d+)""")
        .find(source)?.groupValues ?: error("Missing device artwork offset in $assetPath")
    return DeviceArtGeometry(
        outerWidth = outer[1].toInt(),
        outerHeight = outer[2].toInt(),
        screenX = display[3].toInt() + devicePosition[1].toInt(),
        screenY = display[4].toInt() + devicePosition[2].toInt(),
        screenWidth = display[1].toInt(),
        screenHeight = display[2].toInt()
    )
}

private fun loadDeviceArt(context: Context, assetPath: String) =
    context.assets.open(assetPath).use { BitmapFactory.decodeStream(it).asImageBitmap() }

/**
 * Real Android View inflation of the source layout resource, composited into
 * the official Android Studio device-art coordinates. No Compose widget tree
 * is generated from the XML and no preview placeholder is drawn.
 */
@Composable
fun LayoutlibDesignSurfaceDemo(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var selectedDeviceId = remember { androidx.compose.runtime.mutableStateOf(deviceProfiles.first().id) }
    val profile = deviceProfiles.first { it.id == selectedDeviceId.value }
    val targetContext = remember(profile.id, context) {
        context.createConfigurationContext(
            Configuration(context.resources.configuration).apply {
                densityDpi = profile.densityDpi
                screenWidthDp = profile.screenWidthDp
                screenHeightDp = profile.screenHeightDp
                smallestScreenWidthDp = profile.smallestWidthDp
                orientation = if (profile.screenWidthDp >= profile.screenHeightDp) {
                    Configuration.ORIENTATION_LANDSCAPE
                } else {
                    Configuration.ORIENTATION_PORTRAIT
                }
            }
        )
    }
    val geometry = remember(profile.layoutAsset, context) { loadDeviceArtGeometry(context, profile.layoutAsset) }
    val backImage = remember(profile.backAsset, context) { loadDeviceArt(context, profile.backAsset) }
    val overlayImage = remember(profile.overlayAsset, context, profile.id) {
        profile.overlayAsset?.let { loadDeviceArt(context, it) }
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Design Surface · Android XML runtime", style = MaterialTheme.typography.titleLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                deviceProfiles.forEach { device ->
                    FilterChip(
                        selected = selectedDeviceId.value == device.id,
                        onClick = { selectedDeviceId.value = device.id },
                        label = { Text(device.label) }
                    )
                }
            }
            Text(
                "${profile.label} · ${profile.screenWidthDp} × ${profile.screenHeightDp} dp · ${profile.densityDpi} dpi",
                style = MaterialTheme.typography.labelMedium
            )
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth().aspectRatio(geometry.aspectRatio)
                ) {
                    val screenLeft = maxWidth * (geometry.screenX.toFloat() / geometry.outerWidth)
                    val screenTop = maxHeight * (geometry.screenY.toFloat() / geometry.outerHeight)
                    val screenWidth = maxWidth * (geometry.screenWidth.toFloat() / geometry.outerWidth)
                    val screenHeight = maxHeight * (geometry.screenHeight.toFloat() / geometry.outerHeight)

                    Image(
                        bitmap = backImage,
                        contentDescription = "${profile.label} device artwork",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )
                    val targetDensityScale = profile.densityDpi / 160f
                    val viewWidthDp = (profile.screenWidthDp * targetDensityScale / density.density).dp
                    val viewHeightDp = (profile.screenHeightDp * targetDensityScale / density.density).dp
                    key(profile.id) {
                        AndroidView(
                            factory = {
                                FrameLayout(targetContext).apply {
                                    clipChildren = true
                                    clipToPadding = true
                                    LayoutInflater.from(targetContext)
                                        .inflate(R.layout.activity_designer, this, true)
                                }
                            },
                            modifier = Modifier
                                .offset(x = screenLeft, y = screenTop)
                                .size(width = viewWidthDp, height = viewHeightDp)
                                .graphicsLayer {
                                    transformOrigin = TransformOrigin(0f, 0f)
                                    scaleX = screenWidth / viewWidthDp
                                    scaleY = screenHeight / viewHeightDp
                                },
                            update = { view ->
                                view.requestLayout()
                                view.invalidate()
                            }
                        )
                    }
                    overlayImage?.let { overlay ->
                        Image(
                            bitmap = overlay,
                            contentDescription = "${profile.label} screen mask or foreground",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
            Text(
                "Rendered by Android LayoutInflater from res/layout/activity_designer.xml. " +
                    "The selected profile changes the Android Configuration and uses the device-art screen rectangle.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
