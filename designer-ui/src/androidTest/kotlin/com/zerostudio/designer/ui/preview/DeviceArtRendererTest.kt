package com.zerostudio.designer.ui.preview

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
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
}
