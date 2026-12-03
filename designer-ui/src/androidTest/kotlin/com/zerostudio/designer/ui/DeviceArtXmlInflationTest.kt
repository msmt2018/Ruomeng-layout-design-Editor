package com.zerostudio.designer.ui

import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeviceArtXmlInflationTest {
    @Test
    fun sourceXmlInflatesIntoNativeAndroidViewHierarchy() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val root = LayoutInflater.from(context).inflate(R.layout.activity_designer, null, false)

        assertTrue(root is LinearLayout)
        assertNotNull(root.findViewById<TextView>(R.id.title))
        assertNotNull(root.findViewById<TextView>(R.id.subtitle))
        assertNotNull(root.findViewById<Button>(R.id.continue_button))
    }

    @Test
    fun officialDeviceArtDescriptorsAndLayersArePackaged() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val deviceDirectories = listOf(
            "pixel_tablet",
            "pixel_9_pro_fold/default",
            "tv_4k"
        )

        deviceDirectories.forEach { directory ->
            val base = "device-art-resources/$directory"
            val descriptor = context.assets.open("$base/layout").bufferedReader().use { it.readText() }
            assertTrue("Missing outer layout width for $directory", Regex("""layouts\s*\{\s*landscape\s*\{\s*width\s+\d+""").containsMatchIn(descriptor))
            assertTrue("Missing screen geometry for $directory", Regex("""display\s*\{\s*width\s+\d+\s+height\s+\d+""").containsMatchIn(descriptor))
            val backFile = if (directory == "tv_4k") "back.png" else "back.webp"
            val overlayFile = if (directory == "tv_4k") "fore.png" else "mask.webp"
            context.assets.open("$base/$backFile").use { stream ->
                assertNotNull(BitmapFactory.decodeStream(stream))
            }
            context.assets.open("$base/$overlayFile").use { stream ->
                assertNotNull(BitmapFactory.decodeStream(stream))
            }
        }
    }
    @Test
    fun officialLayoutDescriptorsProvideExactScreenRectangles() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals(
            DeviceArtGeometry(2798, 1837, 119, 117, 2560, 1600),
            loadDeviceArtGeometry(context, "device-art-resources/pixel_tablet/layout")
        )
        assertEquals(
            DeviceArtGeometry(2204, 2274, 62, 62, 2076, 2152),
            loadDeviceArtGeometry(context, "device-art-resources/pixel_9_pro_fold/default/layout")
        )
        assertEquals(
            DeviceArtGeometry(3912, 2356, 39, 33, 3840, 2160),
            loadDeviceArtGeometry(context, "device-art-resources/tv_4k/layout")
        )
    }

}
