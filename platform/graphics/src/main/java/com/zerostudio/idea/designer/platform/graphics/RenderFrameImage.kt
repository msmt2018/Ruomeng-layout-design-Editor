package com.zerostudio.idea.designer.platform.graphics

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.zerostudio.idea.designer.layoutlib.api.RenderFrame

fun RenderFrame.toImageBitmap(): ImageBitmap {
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    bitmap.setPixels(pixels, 0, widthPx, 0, 0, widthPx, heightPx)
    return bitmap.asImageBitmap()
}
