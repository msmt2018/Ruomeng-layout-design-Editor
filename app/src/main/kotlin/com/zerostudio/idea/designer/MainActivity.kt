package com.zerostudio.idea.designer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.zerostudio.designer.ui.LayoutEditor

/**
 * Thin Android host. The editor UI and its state are owned by designer-ui.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LayoutEditor()
        }
    }
}
