package com.zerostudio.idea.designer.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zerostudio.idea.designer.designer.interaction.InteractionAction
import com.zerostudio.idea.designer.designer.interaction.InteractionHandler
import com.zerostudio.idea.designer.designer.scene.DesignerScene
import com.zerostudio.idea.designer.designer.surface.DesignerSurface
import com.zerostudio.idea.designer.layoutlib.api.RenderFrame

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesignerWorkspace(
    frame: RenderFrame? = null,
    scene: DesignerScene? = null,
    interactionHandler: InteractionHandler? = null,
    onInteractionAction: (InteractionAction) -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Ruomeng Layout Designer")
                        Text(
                            "Android Studio Designer Surface 移植工程",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { contentPadding ->
        Column(Modifier.fillMaxSize().padding(contentPadding)) {
            Row(Modifier.fillMaxWidth().weight(1f)) {
                Surface(
                    modifier = Modifier.weight(1f).fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    DesignerSurface(
                        frame = frame,
                        scene = scene,
                        interactionHandler = interactionHandler,
                        onInteractionAction = onInteractionAction,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Divider()
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    if (frame == null) {
                        "渲染状态：等待 Layoutlib Runtime"
                    } else {
                        "渲染状态：revision ${frame.documentRevision.value}"
                    }
                )
                Text(
                    "预览只显示真实 RenderFrame；选择、拖动、平移和缩放通过交互状态机处理。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
