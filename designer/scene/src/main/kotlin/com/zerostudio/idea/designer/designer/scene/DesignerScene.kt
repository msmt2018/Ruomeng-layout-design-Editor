package com.zerostudio.idea.designer.designer.scene

import com.zerostudio.idea.designer.core.geometry.PointD
import com.zerostudio.idea.designer.layoutlib.api.RenderedBounds

data class SceneComponent(
    val stableId: String,
    val qualifiedClassName: String,
    val bounds: RenderedBounds,
    val children: List<SceneComponent> = emptyList()
)

data class DesignerScene(
    val documentRevision: Long,
    val components: List<SceneComponent>,
    val selection: Set<String> = emptySet(),
    val hover: String? = null
)

data class SceneHit(
    val componentId: String,
    val localPosition: PointD
)
