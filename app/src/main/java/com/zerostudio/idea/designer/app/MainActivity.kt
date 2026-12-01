package com.zerostudio.idea.designer.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.zerostudio.idea.designer.ui.editor.DesignerWorkspace
import com.zerostudio.idea.designer.ui.theme.DesignerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DesignerTheme {
                DesignerWorkspace()
            }
        }
    }
}
