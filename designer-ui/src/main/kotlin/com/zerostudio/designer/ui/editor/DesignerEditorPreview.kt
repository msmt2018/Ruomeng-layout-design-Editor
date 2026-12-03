package com.zerostudio.designer.ui.editor

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

@Preview(name = "Layout Editor · Phone", showBackground = true, widthDp = 393, heightDp = 852)
@Composable
private fun PhoneLayoutEditorPreview() {
    DesignerEditorScreen()
}

@Preview(name = "Layout Editor · Tablet", showBackground = true, widthDp = 1280, heightDp = 800)
@Composable
private fun TabletLayoutEditorPreview() {
    DesignerEditorScreen()
}
