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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zerostudio.idea.designer.designer.interaction.InteractionAction
import com.zerostudio.idea.designer.designer.interaction.InteractionHandler
import com.zerostudio.idea.designer.designer.scene.DesignerScene
import com.zerostudio.idea.designer.designer.surface.DesignerSurface
import com.zerostudio.idea.designer.editor.xml.XmlEditorSession
import com.zerostudio.idea.designer.layoutlib.api.RenderFrame

private const val INITIAL_XML = """<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical">

    <TextView
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="Hello Designer" />

</LinearLayout>
"""

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesignerWorkspace(
    frame: RenderFrame? = null,
    scene: DesignerScene? = null,
    interactionHandler: InteractionHandler? = null,
    onInteractionAction: (InteractionAction) -> Unit = {}
) {
    val documentSession = remember { XmlEditorSession(INITIAL_XML) }
    val editorState by documentSession.state.collectAsState()

    DisposableEffect(documentSession) {
        onDispose { documentSession.close() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Ruomeng Layout Designer")
                        Text(
                            "XML Model · Source Editor · Designer Surface",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    TextButton(
                        enabled = editorState.canUndo,
                        onClick = { documentSession.undo() }
                    ) { Text("Undo") }
                    TextButton(
                        enabled = editorState.canRedo,
                        onClick = { documentSession.redo() }
                    ) { Text("Redo") }
                }
            )
        }
    ) { contentPadding ->
        Column(Modifier.fillMaxSize().padding(contentPadding)) {
            OutlinedTextField(
                value = editorState.snapshot.text,
                onValueChange = { documentSession.replaceText(it) },
                modifier = Modifier.fillMaxWidth().weight(0.44f),
                label = { Text("XML source") },
                textStyle = MaterialTheme.typography.bodySmall,
                minLines = 5,
                maxLines = 14
            )
            Row(Modifier.fillMaxWidth().weight(0.56f)) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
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
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val model = editorState.model
                val status = when {
                    editorState.isParsing -> "XML Model：正在解析 revision ${editorState.snapshot.revision.value}"
                    editorState.parseFailure != null -> "XML Model：解析失败"
                    model != null -> "XML Model：${model.roots.size} 个根节点 · ${editorState.diagnostics.size} 条诊断 · revision ${model.revision}"
                    else -> "XML Model：等待解析"
                }
                Text(status, style = MaterialTheme.typography.labelMedium)
                editorState.diagnostics.firstOrNull()?.let { diagnostic ->
                    Text(
                        diagnostic.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 1
                    )
                }
                Text(
                    if (frame == null) {
                        "Layoutlib：等待真实 RenderFrame；不会使用静态截图代替运行时渲染。"
                    } else {
                        "Layoutlib：revision ${frame.documentRevision.value}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
