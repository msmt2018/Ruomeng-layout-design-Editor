package com.zerostudio.designer.ui.preview

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceArtRendererTest {

    @Test
    fun allBundledDeviceArtLayoutsComposeAtDeclaredCanvasSize() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val expected = mapOf(
            PreviewDevice.PIXEL_9_PRO_FOLD to (2204 to 2274),
            PreviewDevice.PIXEL_TABLET to (2798 to 1837),
            PreviewDevice.TV_4K to (3912 to 2356)
        )
        val expectedDisplayOrigins = mapOf(
            PreviewDevice.PIXEL_9_PRO_FOLD to (62 to 62),
            PreviewDevice.PIXEL_TABLET to (119 to 117),
            PreviewDevice.TV_4K to (39 to 33)
        )

        expected.forEach { (device, dimensions) ->
            val screen = Bitmap.createBitmap(
                device.widthPx,
                device.heightPx,
                Bitmap.Config.ARGB_8888
            )
            screen.eraseColor(0xFFFF00FF.toInt())
            val renderer = DeviceArtRenderer(context)
            try {
                val displayBounds = renderer.displayBounds(device)
                val composed = renderer.compose(device, screen)
                try {
                    assertEquals("${device.id} canvas width", dimensions.first, composed.width)
                    assertEquals("${device.id} canvas height", dimensions.second, composed.height)
                    val expectedOrigin = expectedDisplayOrigins.getValue(device)
                    assertEquals("${device.id} display left", expectedOrigin.first, displayBounds.left)
                    assertEquals("${device.id} display top", expectedOrigin.second, displayBounds.top)
                    assertEquals(
                        "${device.id} display right",
                        expectedOrigin.first + device.widthPx,
                        displayBounds.right
                    )
                    assertEquals(
                        "${device.id} display bottom",
                        expectedOrigin.second + device.heightPx,
                        displayBounds.bottom
                    )
                    val centerX = (displayBounds.left + displayBounds.right) / 2
                    val centerY = (displayBounds.top + displayBounds.bottom) / 2
                    val centerPixel = composed.getPixel(centerX, centerY)
                    // The TV foreground contains a translucent glass/reflection layer, so
                    // its final pixel is not byte-for-byte equal to the source screen color.
                    // Verify that the opaque magenta screen remains visible beneath it.
                    assertEquals(
                        "${device.id} display center must remain opaque",
                        0xFF,
                        (centerPixel ushr 24) and 0xFF
                    )
                    assertEquals(
                        "${device.id} display center must preserve screen red",
                        0xFF,
                        (centerPixel ushr 16) and 0xFF
                    )
                    assertEquals(
                        "${device.id} display center must preserve screen blue",
                        0xFF,
                        centerPixel and 0xFF
                    )
                    assertTrue(
                        "${device.id} foreground must not obscure the screen center",
                        (centerPixel ushr 8 and 0xFF) <= 0x40
                    )
                } finally {
                    composed.recycle()
                }
            } finally {
                renderer.close()
                screen.recycle()
            }
        }
    }

    @Test
    fun deviceArtRejectsScreenBitmapsThatDoNotMatchThePhysicalDisplay() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val renderer = DeviceArtRenderer(context)
        val invalidScreen = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        try {
            val failure = runCatching {
                renderer.compose(PreviewDevice.PIXEL_TABLET, invalidScreen)
            }.exceptionOrNull()
            assertTrue(
                "Device-art composition must reject mismatched Layoutlib dimensions",
                failure is IllegalArgumentException &&
                    failure.message.orEmpty().contains("禁止通过缩放掩盖配置错误")
            )
        } finally {
            invalidScreen.recycle()
            renderer.close()
        }
    }

    @Test
    fun comprehensiveXmlFixtureContainsFrameworkViewFamilies() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val xml = context.assets.open("layout-preview/activity_preview.xml")
            .bufferedReader()
            .use { it.readText() }

        listOf(
            "<ScrollView",
            "<TextView",
            "<Button",
            "<EditText",
            "<AutoCompleteTextView",
            "<CheckBox",
            "<RadioGroup",
            "<Switch",
            "<Spinner",
            "<ProgressBar",
            "<SeekBar",
            "<RatingBar",
            "<FrameLayout",
            "<ImageView",
            "<HorizontalScrollView",
            "<TableLayout",
            "<GridLayout",
            "<DatePicker",
            "<TimePicker",
            "<TextClock",
            "<ListView",
            "<GridView"
        ).forEach { tag ->
            org.junit.Assert.assertTrue("Missing fixture widget $tag", xml.contains(tag))
        }
    }
    @Test
    fun hostLayoutlibBridgeIsNotPackagedInsideAndroidRuntime() {
        // Android Studio Layoutlib is a host-JVM renderer (it depends on AWT and host
        // native components). The Android APK must not package or dex those host artifacts.
        val bridgeAvailable = runCatching {
            Class.forName("com.android.layoutlib.bridge.Bridge")
        }.isSuccess
        assertTrue(
            "Host Layoutlib must run in a separate JVM renderer, not inside Android ART",
            !bridgeAvailable
        )
    }

}
