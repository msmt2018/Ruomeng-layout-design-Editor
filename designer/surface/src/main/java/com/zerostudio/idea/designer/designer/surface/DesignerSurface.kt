package com.zerostudio.idea.designer.designer.surface

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale as drawScale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.onSizeChanged
import com.zerostudio.idea.designer.core.geometry.PointD
import com.zerostudio.idea.designer.core.geometry.ViewportTransform
import com.zerostudio.idea.designer.designer.interaction.InteractionAction
import com.zerostudio.idea.designer.designer.interaction.InteractionHandler
import com.zerostudio.idea.designer.designer.interaction.SurfaceInput
import com.zerostudio.idea.designer.designer.scene.DesignerScene
import com.zerostudio.idea.designer.designer.scene.SceneComponent
import com.zerostudio.idea.designer.layoutlib.api.RenderFrame
import com.zerostudio.idea.designer.platform.graphics.toImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.hypot

private data class SurfaceInteractionSnapshot(
    val scene: DesignerScene,
    val viewport: ViewportTransform
)

/**
 * Interactive Compose renderer for real RenderFrame pixels and the synchronized Scene tree.
 *
 * The surface owns no XML mutations. It translates pointer input into InteractionAction values
 * and delegates source edits to the caller's ViewHandler / DocumentHistory pipeline.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DesignerSurface(
    frame: RenderFrame?,
    modifier: Modifier = Modifier,
    scene: DesignerScene? = null,
    interactionHandler: InteractionHandler? = null,
    onInteractionAction: (InteractionAction) -> Unit = {}
) {
    val image by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = frame
    ) {
        value = frame?.let { renderFrame ->
            withContext(Dispatchers.Default) { renderFrame.toImageBitmap() }
        }
    }

    var interaction by remember(interactionHandler) {
        mutableStateOf(
            interactionHandler?.let {
                SurfaceInteractionSnapshot(it.scene, it.viewport)
            }
        )
    }
    val currentActionCallback by rememberUpdatedState(onInteractionAction)
    val selectedColor = MaterialTheme.colorScheme.primary
    val hoverColor = MaterialTheme.colorScheme.tertiary
    var surfaceSize by remember { mutableStateOf(IntSize.Zero) }
    val fitScale = if (frame != null && surfaceSize.width > 0 && surfaceSize.height > 0) {
        minOf(
            surfaceSize.width.toFloat() / frame.widthPx,
            surfaceSize.height.toFloat() / frame.heightPx
        ).coerceAtLeast(0.0001f)
    } else {
        1f
    }
    val fitLeft = if (frame != null) (surfaceSize.width - frame.widthPx * fitScale) / 2f else 0f
    val fitTop = if (frame != null) (surfaceSize.height - frame.heightPx * fitScale) / 2f else 0f

    fun Offset.toHandlerPointD() = PointD(
        x = ((x - fitLeft) / fitScale).toDouble(),
        y = ((y - fitTop) / fitScale).toDouble()
    )

    LaunchedEffect(interactionHandler, scene) {
        if (interactionHandler != null && scene != null) {
            interactionHandler.updateScene(scene)
            interaction = SurfaceInteractionSnapshot(
                interactionHandler.scene,
                interactionHandler.viewport
            )
        }
    }

    val dispatchInput: (SurfaceInput) -> Unit = { input ->
        interactionHandler?.let { handler ->
            val actions = handler.dispatch(input)
            interaction = SurfaceInteractionSnapshot(handler.scene, handler.viewport)
            actions.forEach(currentActionCallback)
        }
    }
    val currentDispatch by rememberUpdatedState(dispatchInput)

    Box(
        modifier = modifier
            .onSizeChanged { surfaceSize = it }
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .pointerInput(interactionHandler, fitScale, fitLeft, fitTop) {
                if (interactionHandler == null) return@pointerInput
                var activePointerId: Int? = null
                var multiTouch = false

                try {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Scroll) {
                                val change = event.changes.firstOrNull()
                                if (change != null) {
                                    currentDispatch(
                                        SurfaceInput.Scroll(
                                            position = change.position.toHandlerPointD(),
                                            deltaX = (change.scrollDelta.x * 48f / fitScale).toDouble(),
                                            deltaY = (change.scrollDelta.y * 48f / fitScale).toDouble()
                                        )
                                    )
                                    change.consume()
                                }
                                continue
                            }

                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size >= 2) {
                                if (!multiTouch) {
                                    activePointerId?.let { pointerId ->
                                        val activeChange = event.changes.firstOrNull {
                                            it.id.value.toInt() == pointerId
                                        }
                                        currentDispatch(
                                            SurfaceInput.Cancel(
                                                position = activeChange?.position?.toHandlerPointD() ?: PointD(0.0, 0.0),
                                                pointerId = pointerId
                                            )
                                        )
                                    }
                                    activePointerId = null
                                    multiTouch = true
                                }

                                val previousCentroid = pressed.centroid(previous = true)
                                val currentCentroid = pressed.centroid(previous = false)
                                val previousSpan = pressed.averageSpan(previousCentroid, previous = true)
                                val currentSpan = pressed.averageSpan(currentCentroid, previous = false)
                                if (previousSpan > 0f && currentSpan > 0f) {
                                    val factor = currentSpan / previousSpan
                                    if (factor.isFinite() && factor > 0f) {
                                        currentDispatch(
                                            SurfaceInput.Zoom(currentCentroid.toHandlerPointD(), factor.toDouble())
                                        )
                                    }
                                }

                                val deltaX = currentCentroid.x - previousCentroid.x
                                val deltaY = currentCentroid.y - previousCentroid.y
                                if (deltaX != 0f || deltaY != 0f) {
                                    currentDispatch(
                                        SurfaceInput.Scroll(
                                            position = currentCentroid.toHandlerPointD(),
                                            deltaX = -(deltaX / fitScale).toDouble(),
                                            deltaY = -(deltaY / fitScale).toDouble()
                                        )
                                    )
                                }
                                event.changes.forEach { it.consume() }
                                continue
                            }

                            if (multiTouch) {
                                if (pressed.isEmpty()) {
                                    multiTouch = false
                                    activePointerId = null
                                }
                                event.changes.forEach { it.consume() }
                                continue
                            }

                            event.changes.forEach { change ->
                                val pointerId = change.id.value.toInt()
                                when {
                                    change.pressed && !change.previousPressed -> {
                                        activePointerId = pointerId
                                        currentDispatch(
                                            SurfaceInput.Down(change.position.toHandlerPointD(), pointerId)
                                        )
                                    }
                                    change.pressed && change.positionChanged() -> {
                                        currentDispatch(
                                            SurfaceInput.Move(change.position.toHandlerPointD(), pointerId)
                                        )
                                    }
                                    !change.pressed && change.previousPressed -> {
                                        currentDispatch(
                                            SurfaceInput.Up(change.position.toHandlerPointD(), pointerId)
                                        )
                                        if (activePointerId == pointerId) activePointerId = null
                                    }
                                }
                                change.consume()
                            }
                        }
                    }
                } finally {
                    activePointerId?.let { pointerId ->
                        currentDispatch(SurfaceInput.Cancel(PointD(0.0, 0.0), pointerId))
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val snapshot = interaction
            val currentScene = snapshot?.scene ?: scene
            val transform = snapshot?.viewport ?: ViewportTransform()
            val zoom = (fitScale * transform.scale.toFloat()).coerceAtLeast(0.0001f)

            translate(
                left = fitLeft + transform.translateX.toFloat() * fitScale,
                top = fitTop + transform.translateY.toFloat() * fitScale
            ) {
                drawScale(zoom, zoom, pivot = Offset.Zero) {
                    image?.let { drawImage(it) }
                    currentScene?.let {
                        drawSceneOverlay(
                            components = it.components,
                            selectedIds = it.selection,
                            hoveredId = it.hover,
                            selectedColor = selectedColor,
                            hoverColor = hoverColor,
                            zoom = zoom
                        )
                    }
                }
            }
        }

        if (image == null) {
            Text(
                text = if (frame == null) "等待真实 Layoutlib 渲染结果" else "正在准备渲染帧…",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun List<PointerInputChange>.centroid(previous: Boolean): Offset {
    if (isEmpty()) return Offset.Zero
    val x = sumOf { if (previous) it.previousPosition.x.toDouble() else it.position.x.toDouble() }
    val y = sumOf { if (previous) it.previousPosition.y.toDouble() else it.position.y.toDouble() }
    return Offset((x / size).toFloat(), (y / size).toFloat())
}

private fun List<PointerInputChange>.averageSpan(
    centroid: Offset,
    previous: Boolean
): Float {
    if (isEmpty()) return 0f
    return (sumOf {
        val position = if (previous) it.previousPosition else it.position
        hypot(
            (position.x - centroid.x).toDouble(),
            (position.y - centroid.y).toDouble()
        )
    } / size).toFloat()
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSceneOverlay(
    components: List<SceneComponent>,
    selectedIds: Set<String>,
    hoveredId: String?,
    selectedColor: Color,
    hoverColor: Color,
    zoom: Float
) {
    components.forEach { component ->
        val color = when {
            component.stableId in selectedIds -> selectedColor
            component.stableId == hoveredId -> hoverColor
            else -> null
        }
        if (color != null) {
            val bounds = component.bounds
            drawRect(
                color = color,
                topLeft = Offset(bounds.left, bounds.top),
                size = androidx.compose.ui.geometry.Size(
                    width = bounds.right - bounds.left,
                    height = bounds.bottom - bounds.top
                ),
                style = Stroke(width = 2f / zoom)
            )
        }
        drawSceneOverlay(
            components = component.children,
            selectedIds = selectedIds,
            hoveredId = hoveredId,
            selectedColor = selectedColor,
            hoverColor = hoverColor,
            zoom = zoom
        )
    }
}
