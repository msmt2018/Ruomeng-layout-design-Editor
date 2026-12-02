package com.zerostudio.designer.ui.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * UI tokens transcribed from docs/UI-pages/ui.md.
 *
 * Keep visual values centralized so screenshot-driven calibration can update
 * the design system without scattering constants across editor surfaces.
 */
object DesignerColors {
    val WorkbenchBackground = Color(0xFF181A1F)
    val PanelBackground = Color(0xFF1E2025)
    val ElevatedSurface = Color(0xFF282B33)
    val Divider = Color(0xFF343842)
    val Primary = Color(0xFF4C8DF6)
    val BlueprintBackground = Color(0xFF122338)
    val BlueprintLine = Color(0xFF5BB2FF)
    val BlueprintLineSecondary = Color(0xFF8CE0FF)
    val Warning = Color(0xFFF2B84B)
    val Error = Color(0xFFF25C54)
}

object DesignerDimensions {
    val PanelTitle = 12.sp
    val PropertyText = 11.sp
    val AuxiliaryText = 10.sp

    val CompactRowHeight: Dp = 26.dp
    val DividerThickness: Dp = 1.dp
    val MinimumVisualTarget: Dp = 36.dp
    val MaximumCompactTarget: Dp = 40.dp
}
