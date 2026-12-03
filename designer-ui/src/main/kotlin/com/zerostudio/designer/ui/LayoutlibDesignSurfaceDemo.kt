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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.times
import android.content.pm.ActivityInfo

private data class DeviceArtProfile(
    val id: String,
    val label: String,
    val directory: String,
    val outerWidth: Int,
    val outerHeight: Int,
    val screenX: Int,
    val screenY: Int,
    val screenWidth: Int,
    val screenHeight: Int,
    val densityDpi: Int,
    val screenWidthDp: Int,
    val screenHeightDp: Int,
    val smallestWidthDp: Int,
    val backAsset: String,
    val overlayAsset: String?,
    val overlayIsMask: Boolean
) {
    val aspectRatio: Float get() = outerWidth.toFloat() / outerHeight
}

private val deviceProfiles = listOf(
    // Coordinates and artwork filenames are copied from the official device-art layout descriptors.
    DeviceArtProfile(
        id = "pixel_tablet",
        label = "Pixel Tablet",
        directory = "pixel_tablet",
        outerWidth = 2798, outerHeight = 1837,
        screenX = 119, screenY = 117, screenWidth = 2560, screenHeight = 1600,
        densityDpi = 320, screenWidthDp = 1280, screenHeightDp = 800, smallestWidthDp = 800,
        backAsset = "device-art-resources/pixel_tablet/back.webp",
        overlayAsset = "device-art-resources/pixel_tablet/mask.webp",
        overlayIsMask = true
    ),
    DeviceArtProfile(
        id = "pixel_9_pro_fold",
        label = "Pixel 9 Pro Fold · unfolded",
        directory = "pixel_9_pro_fold/default",
        outerWidth = 2204, outerHeight = 2274,
        screenX = 62, screenY = 62, screenWidth = 2076, screenHeight = 2152,
        densityDpi = 320, screenWidthDp = 1038, screenHeightDp = 1076, smallestWidthDp = 1038,
        backAsset = "device-art-resources/pixel_9_pro_fold/default/back.webp",
        overlayAsset = "device-art-resources/pixel_9_pro_fold/default/mask.webp",
        overlayIsMask = true
    ),
    DeviceArtProfile(
        id = "tv_4k",
        label = "Android TV · 4K",
        directory = "tv_4k",
        outerWidth = 3912, outerHeight = 2356,
        screenX = 39, screenY = 33, screenWidth = 3840, screenHeight = 2160,
        densityDpi = 320, screenWidthDp = 1920, screenHeightDp = 1080, smallestWidthDp = 1080,
        backAsset = "device-art-resources/tv_4k/back.png",
        overlayAsset = "device-art-resources/tv_4k/fore.png",
        overlayIsMask = false
    )
)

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
                    modifier = Modifier.fillMaxWidth().aspectRatio(profile.aspectRatio)
                ) {
                    val screenLeft = maxWidth * (profile.screenX.toFloat() / profile.outerWidth)
                    val screenTop = maxHeight * (profile.screenY.toFloat() / profile.outerHeight)
                    val screenWidth = maxWidth * (profile.screenWidth.toFloat() / profile.outerWidth)
                    val screenHeight = maxHeight * (profile.screenHeight.toFloat() / profile.outerHeight)

                    Image(
                        bitmap = backImage,
                        contentDescription = "${profile.label} device artwork",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )
                    key(profile.id) {
                        AndroidView(
                            factory = {
                                FrameLayout(it).apply {
                                    clipChildren = true
                                    clipToPadding = true
                                    LayoutInflater.from(targetContext)
                                        .inflate(R.layout.activity_designer, this, true)
                                }
                            },
                            modifier = Modifier
                                .offset(x = screenLeft, y = screenTop)
                                .size(width = screenWidth, height = screenHeight),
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
