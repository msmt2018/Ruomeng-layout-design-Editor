package com.zerostudio.designer.ui.preview

import android.graphics.Bitmap
import android.os.Handler
import android.os.HandlerThread
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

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
                    assertEquals(
                        "${device.id} screen bitmap must occupy the artwork display rectangle",
                        0xFFFF00FF.toInt(),
                        composed.getPixel(centerX, centerY)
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
    fun layoutlibBridgeRendersTheFrameworkXmlForEveryDeviceProfile() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val renderer = LayoutlibPreviewRenderer(context)
        val thread = HandlerThread("LayoutlibInstrumentationTest").apply { start() }
        val finished = CountDownLatch(1)
        val failure = AtomicReference<Throwable?>()

        Handler(thread.looper).post {
            try {
                val initialization = renderer.initialize()
                check(initialization.initialized) { initialization.message }

                PreviewDevice.entries.forEach { device ->
                    val frame = renderer.renderFixedXml(device)
                    try {
                        check(frame.bitmap.width > 0 && frame.bitmap.height > 0) {
                            "${device.title}: Layoutlib returned an empty image"
                        }
                        check(frame.views.isNotEmpty()) {
                            "${device.title}: Layoutlib returned no ViewInfo geometry"
                        }
                    } finally {
                        frame.bitmap.recycle()
                    }
                }
            } catch (error: Throwable) {
                failure.set(error)
            } finally {
                renderer.close()
                finished.countDown()
            }
        }

        try {
            assertTrue(
                "Layoutlib did not finish rendering all device profiles within 120 seconds",
                finished.await(120, TimeUnit.SECONDS)
            )
            failure.get()?.let { throw AssertionError("In-APK Layoutlib render failed", it) }
        } finally {
            thread.quitSafely()
        }
    }

}
