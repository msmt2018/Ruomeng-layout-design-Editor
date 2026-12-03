package com.zerostudio.designer.ui.editor

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.abs
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import com.zerostudio.designer.ui.design.DesignerColors
import com.zerostudio.designer.ui.editor.state.EditorCommand
import com.zerostudio.designer.ui.editor.state.EditorStateHolder
import com.zerostudio.designer.ui.editor.model.LayoutNode
import com.zerostudio.designer.ui.editor.model.LayoutDocument
import com.zerostudio.designer.ui.editor.model.toDemoXml
import com.zerostudio.designer.ui.editor.model.nextNodeId
import com.zerostudio.designer.ui.editor.model.findNodeLocation
import com.zerostudio.designer.ui.editor.model.findById
import com.zerostudio.designer.ui.editor.model.copyWithFreshIds
import com.zerostudio.designer.ui.editor.controls.DesignerCatalogItem
import com.zerostudio.designer.ui.editor.controls.DesignerControlButton
import com.zerostudio.designer.ui.editor.controls.DesignerPropertyControl
import com.zerostudio.designer.ui.editor.catalog.DemoDesignerComponentRegistry
import com.zerostudio.designer.ui.editor.workspace.DockableWindowFrame
import com.zerostudio.designer.ui.editor.workspace.DockableWindowTabGroup
import com.zerostudio.designer.ui.editor.workspace.DockableResizeHandle
import com.zerostudio.designer.ui.editor.workspace.DockableSplitPane
import com.zerostudio.designer.ui.editor.workspace.DesignerProblemsToolWindow
import com.zerostudio.designer.ui.editor.workspace.DesignerBuildToolWindow
import com.zerostudio.designer.ui.editor.workspace.DesignerLogcatToolWindow
import com.zerostudio.designer.ui.editor.workspace.DesignerComponentWindow

private val bg = DesignerColors.WorkbenchBackground
private val panel = DesignerColors.PanelBackground
private val raised = DesignerColors.ElevatedSurface
private val divider = DesignerColors.Divider
private val fg = Color(0xFFE2E4E9)
private val muted = Color(0xFF9AA2B1)
private val accent = DesignerColors.Primary

private enum class ViewMode { Design, Split, Code }
private enum class SurfaceMode { Design, Blueprint, Both, ThreeD }
private enum class PanelMode { Palette, Tree, Attributes, Devices, Problems, Build, Logcat }

@Composable
fun DesignerEditorScreen(modifier: Modifier = Modifier) {
    var view by rememberSaveable { mutableStateOf(ViewMode.Design) }
    var surfaceMode by rememberSaveable { mutableStateOf(SurfaceMode.Both) }
    var panelMode by rememberSaveable { mutableStateOf(PanelMode.Tree) }
    val editorState = remember { EditorStateHolder() }
    val selected = editorState.state.selectedNodeId
    val onSelectNode: (String) -> Unit = { nodeId ->
        editorState.dispatch(EditorCommand.SelectNode(nodeId))
    }
    val onAttributeChange: (String, String?) -> Unit = { name, value ->
        editorState.dispatch(EditorCommand.SetAttribute(editorState.state.selectedNodeId, name, value))
    }
    val onAddChild: (String) -> Unit = { parentId ->
        val id = nextNodeId(editorState.state.document.root)
        editorState.dispatch(EditorCommand.AddNode(parentId, LayoutNode(
            id = id,
            type = "TextView",
            attributes = mapOf("android:text" to "New Text", "android:layout_width" to "wrap_content", "android:layout_height" to "wrap_content")
        )))
    }
    val onRemoveNode: (String) -> Unit = { nodeId -> editorState.dispatch(EditorCommand.RemoveNode(nodeId)) }
    val onDuplicateNode: (String) -> Unit = { nodeId ->
        val location = editorState.state.document.root.findNodeLocation(nodeId)
        val source = editorState.state.document.root.findById(nodeId)
        if (location != null && source != null) {
            val usedIds = mutableSetOf<String>()
            fun collect(node: LayoutNode) { usedIds += node.id; node.children.forEach(::collect) }
            collect(editorState.state.document.root)
            editorState.dispatch(EditorCommand.AddNode(location.first, source.copyWithFreshIds(usedIds)))
        }
    }
    var attributesVisible by rememberSaveable { mutableStateOf(true) }
    val onMoveNode: (String, Int) -> Unit = { nodeId, delta ->
        val location = editorState.state.document.root.findNodeLocation(nodeId)
        if (location != null) editorState.dispatch(EditorCommand.MoveNode(nodeId, location.first, (location.second + delta).coerceAtLeast(0)))
    }
    var device by rememberSaveable { mutableStateOf("Pixel 8 Pro · API 35") }
    var landscape by rememberSaveable { mutableStateOf(false) }
    var night by rememberSaveable { mutableStateOf(true) }
    var zoom by rememberSaveable { mutableFloatStateOf(editorState.state.zoom) }
    var leftFraction by rememberSaveable { mutableFloatStateOf(.22f) }
    var rightFraction by rememberSaveable { mutableFloatStateOf(.27f) }
    var mobilePanelFraction by rememberSaveable { mutableFloatStateOf(.50f) }
    var centerSplitRatio by rememberSaveable { mutableFloatStateOf(.78f) }
    var deviceToolTab by rememberSaveable { mutableIntStateOf(0) }
    var bottomWindowVisible by rememberSaveable { mutableStateOf(false) }
    var bottomWindowTab by rememberSaveable { mutableIntStateOf(4) }
    var bottomWindowHeight by rememberSaveable { mutableFloatStateOf(168f) }
    var floatingToolsVisible by rememberSaveable { mutableStateOf(false) }
    var floatingToolsTab by rememberSaveable { mutableIntStateOf(0) }
    var floatingToolsX by rememberSaveable { mutableFloatStateOf(0f) }
    var floatingToolsY by rememberSaveable { mutableFloatStateOf(0f) }
    var floatingToolsWidth by rememberSaveable { mutableFloatStateOf(380f) }
    var floatingToolsHeight by rememberSaveable { mutableFloatStateOf(440f) }
    var paletteWindowVisible by rememberSaveable { mutableStateOf(false) }
    var treeWindowVisible by rememberSaveable { mutableStateOf(false) }
    var inspectorWindowVisible by rememberSaveable { mutableStateOf(false) }
    var deviceMatrixWindowVisible by rememberSaveable { mutableStateOf(false) }
    var previewConfigWindowVisible by rememberSaveable { mutableStateOf(false) }
    var activeComponentWindow by rememberSaveable { mutableIntStateOf(2) }
    var paletteWindowX by rememberSaveable { mutableFloatStateOf(32f) }
    var paletteWindowY by rememberSaveable { mutableFloatStateOf(92f) }
    var treeWindowX by rememberSaveable { mutableFloatStateOf(280f) }
    var treeWindowY by rememberSaveable { mutableFloatStateOf(128f) }
    var inspectorWindowX by rememberSaveable { mutableFloatStateOf(560f) }
    var inspectorWindowY by rememberSaveable { mutableFloatStateOf(164f) }
    var paletteWindowWidth by rememberSaveable { mutableFloatStateOf(300f) }
    var paletteWindowHeight by rememberSaveable { mutableFloatStateOf(460f) }
    var treeWindowWidth by rememberSaveable { mutableFloatStateOf(330f) }
    var treeWindowHeight by rememberSaveable { mutableFloatStateOf(500f) }
    var inspectorWindowWidth by rememberSaveable { mutableFloatStateOf(360f) }
    var inspectorWindowHeight by rememberSaveable { mutableFloatStateOf(520f) }
    var paletteWindowMinimized by rememberSaveable { mutableStateOf(false) }
    var treeWindowMinimized by rememberSaveable { mutableStateOf(false) }
    var inspectorWindowMinimized by rememberSaveable { mutableStateOf(false) }
    var deviceMatrixWindowMinimized by rememberSaveable { mutableStateOf(false) }
    var previewConfigWindowMinimized by rememberSaveable { mutableStateOf(false) }
    var previewConfigWindowX by rememberSaveable { mutableFloatStateOf(700f) }
    var previewConfigWindowY by rememberSaveable { mutableFloatStateOf(270f) }
    var previewConfigWindowWidth by rememberSaveable { mutableFloatStateOf(310f) }
    var previewConfigWindowHeight by rememberSaveable { mutableFloatStateOf(260f) }
    var deviceMatrixWindowX by rememberSaveable { mutableFloatStateOf(420f) }
    var deviceMatrixWindowY by rememberSaveable { mutableFloatStateOf(220f) }
    var deviceMatrixWindowWidth by rememberSaveable { mutableFloatStateOf(340f) }
    var deviceMatrixWindowHeight by rememberSaveable { mutableFloatStateOf(480f) }
    val applyDesignWorkspace = {
        view = ViewMode.Design
        surfaceMode = SurfaceMode.Both
        attributesVisible = true
        bottomWindowVisible = false
        bottomWindowTab = 4
        floatingToolsVisible = false
    }
    val applyFocusWorkspace = {
        view = ViewMode.Code
        attributesVisible = false
        bottomWindowVisible = false
        floatingToolsVisible = false
    }
    val applyDebugWorkspace = {
        view = ViewMode.Design
        surfaceMode = SurfaceMode.Design
        attributesVisible = true
        bottomWindowVisible = true
        bottomWindowTab = 6
        floatingToolsVisible = false
    }
    val resetDesktopWindowLayout = {
        leftFraction = .22f
        rightFraction = .27f
        centerSplitRatio = .78f
        bottomWindowVisible = false
        bottomWindowTab = 4
        bottomWindowHeight = 168f
        floatingToolsVisible = false
        floatingToolsTab = 0
        floatingToolsX = 0f
        floatingToolsY = 0f
        floatingToolsWidth = 380f
        floatingToolsHeight = 440f
        paletteWindowVisible = false
        treeWindowVisible = false
        inspectorWindowVisible = false
        deviceMatrixWindowVisible = false
        previewConfigWindowVisible = false
        activeComponentWindow = 2
        paletteWindowX = 32f; paletteWindowY = 92f
        treeWindowX = 280f; treeWindowY = 128f
        inspectorWindowX = 560f; inspectorWindowY = 164f
        paletteWindowWidth = 300f; paletteWindowHeight = 460f
        treeWindowWidth = 330f; treeWindowHeight = 500f
        inspectorWindowWidth = 360f; inspectorWindowHeight = 520f
        paletteWindowMinimized = false; treeWindowMinimized = false; inspectorWindowMinimized = false
        deviceMatrixWindowMinimized = false
        deviceMatrixWindowX = 420f; deviceMatrixWindowY = 220f
        deviceMatrixWindowWidth = 340f; deviceMatrixWindowHeight = 480f
        previewConfigWindowMinimized = false
        previewConfigWindowX = 700f; previewConfigWindowY = 270f
        previewConfigWindowWidth = 310f; previewConfigWindowHeight = 260f
        attributesVisible = true
    }
    val density = LocalDensity.current.density
    var colorDialog by remember { mutableStateOf(false) }
    var searchDialog by remember { mutableStateOf(false) }
    var validationDialog by remember { mutableStateOf(false) }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = accent, background = bg, surface = panel, surfaceVariant = raised,
        onBackground = fg, onSurface = fg, outline = divider
    )) {
        BoxWithConstraints(modifier.fillMaxSize().background(bg)) {
            val windowWidth = maxWidth
            val windowHeight = maxHeight
            val compact = windowWidth < 600.dp
            val medium = windowWidth < 840.dp
            Column(Modifier.fillMaxSize()) {
                ProjectTabs()
                GlobalToolbar(device, { device = it; editorState.dispatch(EditorCommand.SetDevice(it)) }, landscape, { landscape = !landscape; editorState.dispatch(EditorCommand.SetOrientation(landscape)) },
                    night, { night = !night; editorState.dispatch(EditorCommand.SetNightMode(night)) }, view, { view = it }, compact,
                    editorState.canUndo, editorState.canRedo, editorState::undo, editorState::redo, { searchDialog = true }, { validationDialog = true }, attributesVisible, { attributesVisible = !attributesVisible },
                    floatingToolsVisible, { floatingToolsVisible = !floatingToolsVisible }, bottomWindowVisible, { bottomWindowVisible = !bottomWindowVisible }, resetDesktopWindowLayout,
                    applyDesignWorkspace, applyFocusWorkspace, applyDebugWorkspace,
                    { paletteWindowVisible = true; activeComponentWindow = 0 },
                    { treeWindowVisible = true; activeComponentWindow = 1 },
                    { inspectorWindowVisible = true; activeComponentWindow = 2 },
                    { deviceMatrixWindowVisible = true; activeComponentWindow = 3 },
                    { previewConfigWindowVisible = true; activeComponentWindow = 4 })
                SurfaceToolbar(surfaceMode, { surfaceMode = it }, zoom,
                    { zoom = it.coerceIn(.25f, 2f); editorState.dispatch(EditorCommand.SetZoom(zoom)) }, compact)
                if (!compact && !medium) DesktopToolWindowBar(
                    bottomVisible = bottomWindowVisible,
                    onToggleBottom = { bottomWindowVisible = !bottomWindowVisible },
                    onShowBottom = { bottomWindowVisible = true; bottomWindowTab = it },
                    activeTab = bottomWindowTab,
                    onFloatCurrent = { floatingToolsTab = bottomWindowTab; floatingToolsVisible = true }
                )
                if (compact) {
                    CanvasArea(surfaceMode, landscape, zoom, device, selected, onSelectNode, Modifier.weight(1f - mobilePanelFraction).fillMaxWidth())
                    MobilePanelTabs(
                        selected = panelMode,
                        onSelect = { panelMode = it },
                        onResize = { deltaPx -> mobilePanelFraction = (mobilePanelFraction - deltaPx / (windowHeight.value * density)).coerceIn(.25f, .85f) },
                        onDragEnd = { mobilePanelFraction = listOf(.25f, .50f, .85f).minBy { abs(it - mobilePanelFraction) } }
                    )
                    MobilePanel(panelMode, editorState.state.document.root, editorState.state.selectedNodeId, onSelectNode, onAddChild, onRemoveNode, onDuplicateNode, onMoveNode, onAttributeChange, device, { device = it; editorState.dispatch(EditorCommand.SetDevice(it)) }, { colorDialog = true },
                        Modifier.weight(mobilePanelFraction).fillMaxWidth())
                } else if (medium) {
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        CanvasArea(surfaceMode, landscape, zoom, device, selected, onSelectNode, Modifier.weight(1.18f).fillMaxHeight())
                        VerticalDivider(
                            modifier = Modifier.fillMaxHeight(),
                            color = divider
                        )
                        Column(Modifier.weight(1f).fillMaxHeight().background(panel)) {
                            DockableWindowFrame(
                                title = "Component Tree",
                                modifier = Modifier.weight(.48f).fillMaxWidth(),
                                active = true
                            ) {
                                Tree(
                                    editorState.state.document.root,
                                    editorState.state.selectedNodeId,
                                    onSelectNode,
                                    onAddChild,
                                    onRemoveNode,
                                    onDuplicateNode,
                                    onMoveNode
                                )
                            }
                            DockableResizeHandle(
                                Modifier.fillMaxWidth().height(7.dp),
                                vertical = false
                            ) { delta ->
                                centerSplitRatio = (centerSplitRatio - delta / (windowHeight.value * density))
                                    .coerceIn(.30f, .70f)
                            }
                            DockableWindowFrame(
                                title = "Attributes Inspector",
                                modifier = Modifier.weight(.52f).fillMaxWidth(),
                                active = true
                            ) {
                                Inspector(
                                    editorState.state.selectedNode,
                                    editorState.state.document.root,
                                    onAttributeChange,
                                    { colorDialog = true },
                                    Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                } else {
                    Column(Modifier.weight(1f).fillMaxWidth()) {
                    Row(Modifier.weight(1f).fillMaxWidth()) {
                        if (view != ViewMode.Code) {
                            LeftDockArea(
                                root = editorState.state.document.root,
                                selectedId = editorState.state.selectedNodeId,
                                onSelect = onSelectNode,
                                onAddChild = onAddChild,
                                onRemoveNode = onRemoveNode,
                                onDuplicateNode = onDuplicateNode,
                                onMoveNode = onMoveNode,
                                modifier = Modifier.width(if (medium) 250.dp else windowWidth * leftFraction).fillMaxHeight()
                            )
                            DockableResizeHandle(Modifier.fillMaxHeight().width(7.dp), vertical = true) {
                                leftFraction = (leftFraction + it / windowWidth.value).coerceIn(.16f, .34f)
                            }
                        }
                        DockableWindowFrame(
                            title = when (view) { ViewMode.Design -> "Design Surface"; ViewMode.Code -> "XML Code"; ViewMode.Split -> "Design / Code" },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            active = true
                        ) {
                            DockableSplitPane(
                                modifier = Modifier.fillMaxSize(),
                                vertical = false,
                                ratio = centerSplitRatio,
                                onRatioChange = { centerSplitRatio = it },
                                first = {
                                    Box(this.fillMaxSize()) {
                                        when (view) {
                                            ViewMode.Design -> CanvasArea(surfaceMode, landscape, zoom, device, selected, onSelectNode, Modifier.fillMaxSize())
                                            ViewMode.Code -> DemoCode(editorState.state.document, Modifier.fillMaxSize())
                                            ViewMode.Split -> Column(Modifier.fillMaxSize()) {
                                                CanvasArea(surfaceMode, landscape, zoom, device, selected, onSelectNode, Modifier.weight(1f).fillMaxWidth())
                                                HorizontalDivider(color = divider)
                                                DemoCode(editorState.state.document, Modifier.weight(.8f).fillMaxWidth())
                                            }
                                        }
                                    }
                                },
                                second = {
                                    DockableWindowTabGroup(
                                        title = "Device Tools",
                                        tabs = listOf("Device", "Preview"),
                                        selectedIndex = deviceToolTab,
                                        onSelectTab = { deviceToolTab = it },
                                        modifier = this
                                    ) { tab ->
                                        if (tab == 0) {
                                            DeviceMatrix(device) { selectedDevice ->
                                                device = selectedDevice
                                                editorState.dispatch(EditorCommand.SetDevice(selectedDevice))
                                            }
                                        } else {
                                            PreviewConfigurationPanel(
                                                landscape = landscape,
                                                night = night,
                                                zoom = zoom,
                                                onOrientation = {
                                                    landscape = !landscape
                                                    editorState.dispatch(EditorCommand.SetOrientation(landscape))
                                                },
                                                onTheme = {
                                                    night = !night
                                                    editorState.dispatch(EditorCommand.SetNightMode(night))
                                                }
                                            )
                                        }
                                    }
                                },
                                firstWeightRange = .55f.. .92f
                            )
                        }
                        if (view != ViewMode.Code && attributesVisible) {
                            DockableResizeHandle(Modifier.fillMaxHeight().width(7.dp), vertical = true) {
                                rightFraction = (rightFraction - it / windowWidth.value).coerceIn(.2f, .38f)
                            }
                            DockableWindowFrame(
                                title = "Attributes",
                                modifier = Modifier.width(if (medium) 260.dp else windowWidth * rightFraction).fillMaxHeight(),
                                active = true
                            ) {
                                Inspector(editorState.state.selectedNode, editorState.state.document.root, onAttributeChange, { colorDialog = true },
                                    Modifier.fillMaxSize())
                            }
                        }
                    }
                    if (bottomWindowVisible) {
                        DockableResizeHandle(Modifier.fillMaxWidth().height(7.dp), vertical = false) { delta ->
                            bottomWindowHeight = (bottomWindowHeight - delta / density).coerceIn(96f, 320f)
                        }
                        DockableWindowTabGroup(
                            title = "Tool Windows",
                            tabs = listOf("Palette", "Tree", "Attributes", "Device", "Problems", "Build", "Logcat", "Preview Config"),
                            selectedIndex = bottomWindowTab,
                            onSelectTab = { bottomWindowTab = it },
                            modifier = Modifier.fillMaxWidth().height(bottomWindowHeight.dp)
                        ) { tab -> DesktopWorkspaceToolContent(
                            tab, editorState.state.document.root, editorState.state.selectedNodeId,
                            onSelectNode, onAddChild, onRemoveNode, onDuplicateNode, onMoveNode,
                            onAttributeChange, { colorDialog = true }, device,
                            { device = it; editorState.dispatch(EditorCommand.SetDevice(it)) }
                        ) {
                            PreviewConfigurationPanel(
                                landscape = landscape, night = night, zoom = zoom,
                                onOrientation = { landscape = !landscape; editorState.dispatch(EditorCommand.SetOrientation(landscape)) },
                                onTheme = { night = !night; editorState.dispatch(EditorCommand.SetNightMode(night)) }
                            )
                        }
                    }
                    }
                }
                StatusBar(compact)
            }
            if (!compact && !medium && floatingToolsVisible) FloatingToolWindow(
                modifier = Modifier.align(Alignment.TopEnd),
                selectedTab = floatingToolsTab, onSelectTab = { floatingToolsTab = it },
                offsetX = floatingToolsX, offsetY = floatingToolsY,
                width = floatingToolsWidth, height = floatingToolsHeight,
                onDrag = { dx, dy ->
                    val minX = (floatingToolsWidth - windowWidth.value + 24f) * density
                    floatingToolsX = (floatingToolsX + dx).coerceIn(minX, 24f * density)
                    val maxY = (windowHeight.value - floatingToolsHeight - 108f).coerceAtLeast(-108f) * density
                    floatingToolsY = (floatingToolsY + dy).coerceIn(-108f * density, maxY)
                },
                onResize = { dx, dy ->
                    floatingToolsWidth = (floatingToolsWidth + dx / density).coerceIn(300f, (windowWidth.value - 32f).coerceAtLeast(300f))
                    floatingToolsHeight = (floatingToolsHeight + dy / density).coerceIn(240f, (windowHeight.value - 150f).coerceAtLeast(240f))
                },
                onClose = { floatingToolsVisible = false },
                onDockToBottom = { bottomWindowVisible = true; bottomWindowTab = floatingToolsTab; floatingToolsVisible = false },
                root = editorState.state.document.root,
                selectedId = editorState.state.selectedNodeId, onSelectNode = onSelectNode,
                onAddChild = onAddChild, onRemoveNode = onRemoveNode, onDuplicateNode = onDuplicateNode,
                onMoveNode = onMoveNode, onAttributeChange = onAttributeChange, onColor = { colorDialog = true },
                device = device, onDevice = { device = it; editorState.dispatch(EditorCommand.SetDevice(it)) }
            )
            if (!compact && !medium && paletteWindowVisible) DesignerComponentWindow(
                title = "Component Palette", x = paletteWindowX, y = paletteWindowY,
                width = paletteWindowWidth, height = paletteWindowHeight, minimized = paletteWindowMinimized,
                focused = activeComponentWindow == 0, onFocus = { activeComponentWindow = 0 },
                onDrag = { dx, dy -> paletteWindowX = (paletteWindowX + dx / density).coerceIn(0f, (windowWidth.value - 100f).coerceAtLeast(0f)); paletteWindowY = (paletteWindowY + dy / density).coerceIn(0f, (windowHeight.value - 80f).coerceAtLeast(0f)) },
                onDragEnd = {
                    if (paletteWindowY >= (windowHeight.value - 92f).coerceAtLeast(0f)) {
                        bottomWindowVisible = true
                        bottomWindowTab = 0
                        paletteWindowVisible = false
                    }
                },
                onResize = { dx, dy -> paletteWindowWidth = (paletteWindowWidth + dx / density).coerceIn(240f, (windowWidth.value - 24f).coerceAtLeast(240f)); paletteWindowHeight = (paletteWindowHeight + dy / density).coerceIn(220f, (windowHeight.value - 100f).coerceAtLeast(220f)) },
                onMinimize = { activeComponentWindow = 0; paletteWindowMinimized = !paletteWindowMinimized }, onClose = { paletteWindowVisible = false }
            ) { Palette() }
            if (!compact && !medium && treeWindowVisible) DesignerComponentWindow(
                title = "Component Tree", x = treeWindowX, y = treeWindowY,
                width = treeWindowWidth, height = treeWindowHeight, minimized = treeWindowMinimized,
                focused = activeComponentWindow == 1, onFocus = { activeComponentWindow = 1 },
                onDrag = { dx, dy -> treeWindowX = (treeWindowX + dx / density).coerceIn(0f, (windowWidth.value - 100f).coerceAtLeast(0f)); treeWindowY = (treeWindowY + dy / density).coerceIn(0f, (windowHeight.value - 80f).coerceAtLeast(0f)) },
                onDragEnd = {
                    if (treeWindowY >= (windowHeight.value - 92f).coerceAtLeast(0f)) {
                        bottomWindowVisible = true
                        bottomWindowTab = 1
                        treeWindowVisible = false
                    }
                },
                onResize = { dx, dy -> treeWindowWidth = (treeWindowWidth + dx / density).coerceIn(250f, (windowWidth.value - 24f).coerceAtLeast(250f)); treeWindowHeight = (treeWindowHeight + dy / density).coerceIn(220f, (windowHeight.value - 100f).coerceAtLeast(220f)) },
                onMinimize = { activeComponentWindow = 1; treeWindowMinimized = !treeWindowMinimized }, onClose = { treeWindowVisible = false }
            ) { Tree(editorState.state.document.root, editorState.state.selectedNodeId, onSelectNode, onAddChild, onRemoveNode, onDuplicateNode, onMoveNode) }
            if (!compact && !medium && inspectorWindowVisible) DesignerComponentWindow(
                title = "Attributes Inspector", x = inspectorWindowX, y = inspectorWindowY,
                width = inspectorWindowWidth, height = inspectorWindowHeight, minimized = inspectorWindowMinimized,
                focused = activeComponentWindow == 2, onFocus = { activeComponentWindow = 2 },
                onDrag = { dx, dy -> inspectorWindowX = (inspectorWindowX + dx / density).coerceIn(0f, (windowWidth.value - 100f).coerceAtLeast(0f)); inspectorWindowY = (inspectorWindowY + dy / density).coerceIn(0f, (windowHeight.value - 80f).coerceAtLeast(0f)) },
                onDragEnd = {
                    if (inspectorWindowY >= (windowHeight.value - 92f).coerceAtLeast(0f)) {
                        bottomWindowVisible = true
                        bottomWindowTab = 2
                        inspectorWindowVisible = false
                    }
                },
                onResize = { dx, dy -> inspectorWindowWidth = (inspectorWindowWidth + dx / density).coerceIn(260f, (windowWidth.value - 24f).coerceAtLeast(260f)); inspectorWindowHeight = (inspectorWindowHeight + dy / density).coerceIn(240f, (windowHeight.value - 100f).coerceAtLeast(240f)) },
                onMinimize = { activeComponentWindow = 2; inspectorWindowMinimized = !inspectorWindowMinimized }, onClose = { inspectorWindowVisible = false }
            ) { Inspector(editorState.state.selectedNode, editorState.state.document.root, onAttributeChange, { colorDialog = true }, Modifier.fillMaxSize()) }
            if (!compact && !medium && deviceMatrixWindowVisible) DesignerComponentWindow(
                title = "Device Matrix", x = deviceMatrixWindowX, y = deviceMatrixWindowY,
                width = deviceMatrixWindowWidth, height = deviceMatrixWindowHeight,
                minimized = deviceMatrixWindowMinimized,
                focused = activeComponentWindow == 3, onFocus = { activeComponentWindow = 3 },
                onDrag = { dx, dy ->
                    deviceMatrixWindowX = (deviceMatrixWindowX + dx / density).coerceIn(0f, (windowWidth.value - 100f).coerceAtLeast(0f))
                    deviceMatrixWindowY = (deviceMatrixWindowY + dy / density).coerceIn(0f, (windowHeight.value - 80f).coerceAtLeast(0f))
                },
                onDragEnd = {
                    if (deviceMatrixWindowY >= (windowHeight.value - 92f).coerceAtLeast(0f)) {
                        bottomWindowVisible = true
                        bottomWindowTab = 3
                        deviceMatrixWindowVisible = false
                    }
                },
                onResize = { dx, dy ->
                    deviceMatrixWindowWidth = (deviceMatrixWindowWidth + dx / density).coerceIn(260f, (windowWidth.value - 24f).coerceAtLeast(260f))
                    deviceMatrixWindowHeight = (deviceMatrixWindowHeight + dy / density).coerceIn(240f, (windowHeight.value - 100f).coerceAtLeast(240f))
                },
                onMinimize = { activeComponentWindow = 3; deviceMatrixWindowMinimized = !deviceMatrixWindowMinimized },
                onClose = { deviceMatrixWindowVisible = false }
            ) {
                DeviceMatrix(device) { selectedDevice ->
                    device = selectedDevice
                    editorState.dispatch(EditorCommand.SetDevice(selectedDevice))
                }
            }
            if (!compact && !medium && previewConfigWindowVisible) DesignerComponentWindow(
                title = "Preview Configuration", x = previewConfigWindowX, y = previewConfigWindowY,
                width = previewConfigWindowWidth, height = previewConfigWindowHeight,
                minimized = previewConfigWindowMinimized,
                focused = activeComponentWindow == 4, onFocus = { activeComponentWindow = 4 },
                onDrag = { dx, dy ->
                    previewConfigWindowX = (previewConfigWindowX + dx / density).coerceIn(0f, (windowWidth.value - 100f).coerceAtLeast(0f))
                    previewConfigWindowY = (previewConfigWindowY + dy / density).coerceIn(0f, (windowHeight.value - 80f).coerceAtLeast(0f))
                },
                onDragEnd = {
                    if (previewConfigWindowY >= (windowHeight.value - 92f).coerceAtLeast(0f)) {
                        bottomWindowVisible = true
                        bottomWindowTab = 7
                        previewConfigWindowVisible = false
                    }
                },
                onResize = { dx, dy ->
                    previewConfigWindowWidth = (previewConfigWindowWidth + dx / density).coerceIn(240f, (windowWidth.value - 24f).coerceAtLeast(240f))
                    previewConfigWindowHeight = (previewConfigWindowHeight + dy / density).coerceIn(190f, (windowHeight.value - 100f).coerceAtLeast(190f))
                },
                onMinimize = { activeComponentWindow = 4; previewConfigWindowMinimized = !previewConfigWindowMinimized },
                onClose = { previewConfigWindowVisible = false }
            ) {
                PreviewConfigurationPanel(
                    landscape = landscape, night = night, zoom = zoom,
                    onOrientation = {
                        landscape = !landscape
                        editorState.dispatch(EditorCommand.SetOrientation(landscape))
                    },
                    onTheme = {
                        night = !night
                        editorState.dispatch(EditorCommand.SetNightMode(night))
                    }
                )
            }
            if (colorDialog) ColorPickerDialog(
                onDismiss = { colorDialog = false },
                onApply = { hex -> onAttributeChange("android:textColor", hex); colorDialog = false }
            )
            if (searchDialog) EditorSearchDialog(
                root = editorState.state.document.root,
                onDismiss = { searchDialog = false },
                onSelect = { nodeId -> onSelectNode(nodeId); searchDialog = false }
            )
            if (validationDialog) LayoutValidationDialog(
                root = editorState.state.document.root,
                onDismiss = { validationDialog = false },
                onSelect = { nodeId -> onSelectNode(nodeId); panelMode = PanelMode.Attributes; validationDialog = false }
            )
        }
    }
}

@Composable private fun DesktopToolWindowBar(
    bottomVisible: Boolean,
    onToggleBottom: () -> Unit,
    onShowBottom: (Int) -> Unit,
    activeTab: Int, onFloatCurrent: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().height(27.dp).background(Color(0xFF191B20))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text("TOOL WINDOWS", color = muted, fontSize = 8.sp, fontWeight = FontWeight.SemiBold)
        listOf("Problems", "Build", "Logcat").forEachIndexed { index, label ->
            Text(
                label,
                Modifier.clip(RoundedCornerShape(3.dp))
                    .background(if (bottomVisible && activeTab == index + 4) Color(0xFF344C70) else Color.Transparent)
                    .clickable { onShowBottom(index + 4) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                color = if (bottomVisible) fg else muted,
                fontSize = 8.sp
            )
        }
        Spacer(Modifier.weight(1f))
        Text("Float active", Modifier.clickable(onClick = onFloatCurrent).padding(horizontal = 7.dp, vertical = 4.dp), color = accent, fontSize = 8.sp)
        Text(
            if (bottomVisible) "Hide bottom window  ×" else "Show bottom window  +",
            Modifier.clickable(onClick = onToggleBottom).padding(horizontal = 5.dp, vertical = 4.dp),
            color = muted, fontSize = 8.sp
        )
    }
}

@Composable private fun DesktopWorkspaceToolContent(
    tab: Int, root: LayoutNode, selectedId: String, onSelectNode: (String) -> Unit,
    onAddChild: (String) -> Unit, onRemoveNode: (String) -> Unit,
    onDuplicateNode: (String) -> Unit, onMoveNode: (String, Int) -> Unit,
    onAttributeChange: (String, String?) -> Unit, onColor: () -> Unit,
    device: String, onDevice: (String) -> Unit,
    previewConfiguration: @Composable () -> Unit
) {
    when (tab) {
        0 -> Palette()
        1 -> Tree(root, selectedId, onSelectNode, onAddChild, onRemoveNode, onDuplicateNode, onMoveNode)
        2 -> Inspector(root.findById(selectedId), root, onAttributeChange, onColor, Modifier.fillMaxSize())
        3 -> DeviceMatrix(device, onDevice)
        7 -> previewConfiguration()
        else -> DesktopBottomToolContent(tab - 4)
    }
}

@Composable private fun FloatingToolWindow(
    modifier: Modifier = Modifier,
    selectedTab: Int, onSelectTab: (Int) -> Unit,
    offsetX: Float, offsetY: Float, width: Float, height: Float,
    onDrag: (Float, Float) -> Unit, onResize: (Float, Float) -> Unit, onClose: () -> Unit, onDockToBottom: () -> Unit,
    root: LayoutNode, selectedId: String, onSelectNode: (String) -> Unit,
    onAddChild: (String) -> Unit, onRemoveNode: (String) -> Unit,
    onDuplicateNode: (String) -> Unit, onMoveNode: (String, Int) -> Unit,
    onAttributeChange: (String, String?) -> Unit, onColor: () -> Unit,
    device: String, onDevice: (String) -> Unit
) {
    var minimized by rememberSaveable { mutableStateOf(false) }
    Box(
        modifier.offset { IntOffset((-24).dp.roundToPx() + offsetX.roundToInt(), 108.dp.roundToPx() + offsetY.roundToInt()) }
            .width(width.dp).height(if (minimized) 34.dp else height.dp).shadow(18.dp, RoundedCornerShape(7.dp))
            .clip(RoundedCornerShape(7.dp)).background(Color(0xFF1B1D22))
            .border(1.dp, accent.copy(alpha = .9f), RoundedCornerShape(7.dp))
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().height(34.dp).background(Color(0xFF252932))
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            onDrag(drag.x, drag.y)
                        }
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("▣", Modifier.padding(start = 10.dp), color = accent, fontSize = 12.sp)
                Text("Floating Tool Window", Modifier.weight(1f).padding(start = 7.dp),
                    color = fg, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                Text("Dock ↓", Modifier.clickable(onClick = onDockToBottom).padding(horizontal = 7.dp, vertical = 5.dp), color = accent, fontSize = 8.sp)
                Text(if (minimized) "□" else "—", Modifier.clickable { minimized = !minimized }.padding(horizontal = 8.dp), color = muted, fontSize = 13.sp)
                Text("×", Modifier.clickable(onClick = onClose).padding(horizontal = 10.dp), color = muted, fontSize = 15.sp)
            }
            if (!minimized) DockableWindowTabGroup(
                title = "Workspace Tools",
                tabs = listOf("Palette", "Tree", "Attributes", "Device", "Problems", "Build", "Logcat"),
                selectedIndex = selectedTab, onSelectTab = onSelectTab,
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) { tab ->
                when (tab) {
                    0 -> Palette()
                    1 -> Tree(root, selectedId, onSelectNode, onAddChild, onRemoveNode, onDuplicateNode, onMoveNode)
                    2 -> Inspector(root.findById(selectedId), root, onAttributeChange, onColor, Modifier.fillMaxSize())
                    3 -> DeviceMatrix(device, onDevice)
                    4 -> DesktopBottomToolContent(0)
                    5 -> DesktopBottomToolContent(1)
                    else -> DesktopBottomToolContent(2)
                }
            }
            if (!minimized) Row(Modifier.fillMaxWidth().height(22.dp).background(Color(0xFF202329)),
                horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                Text("${width.toInt()} × ${height.toInt()} dp", color = muted, fontSize = 7.sp, modifier = Modifier.padding(end = 8.dp))
                Box(Modifier.size(22.dp).pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        onResize(drag.x, drag.y)
                    }
                }, contentAlignment = Alignment.Center) {
                    Text("◢", color = accent, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable private fun DesktopBottomToolContent(tab: Int) {
    when (tab) {
        0 -> DesignerProblemsToolWindow()
        1 -> DesignerBuildToolWindow()
        else -> DesignerLogcatToolWindow()
    }
}

@Composable private fun ProjectTabs() {
    Row(Modifier.fillMaxWidth().height(30.dp).background(Color(0xFF15171B)), verticalAlignment = Alignment.CenterVertically) {
        Text("  ▣  Project", color = muted, fontSize = 10.sp)
        Box(Modifier.padding(start = 14.dp).fillMaxHeight().background(panel).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            Text("activity_main.xml  ×", color = fg, fontSize = 10.sp)
        }
        Text("  fragment_home.xml", color = muted, fontSize = 10.sp)
        Spacer(Modifier.weight(1f)); Text("⋮  ", color = muted)
    }
}

@Composable private fun GlobalToolbar(
    device: String, onDevice: (String) -> Unit, landscape: Boolean, onOrientation: () -> Unit,
    night: Boolean, onTheme: () -> Unit, view: ViewMode, onView: (ViewMode) -> Unit, compact: Boolean,
    canUndo: Boolean, canRedo: Boolean, onUndo: () -> Unit, onRedo: () -> Unit, onSearch: () -> Unit, onValidate: () -> Unit,
    attributesVisible: Boolean, onToggleAttributes: () -> Unit,
    floatingToolsVisible: Boolean, onOpenFloatingTools: () -> Unit,
    bottomWindowVisible: Boolean, onToggleBottomWindow: () -> Unit,
    onResetDesktopLayout: () -> Unit,
    onDesignWorkspace: () -> Unit, onFocusWorkspace: () -> Unit, onDebugWorkspace: () -> Unit,
    onOpenPaletteWindow: () -> Unit, onOpenTreeWindow: () -> Unit,
    onOpenInspectorWindow: () -> Unit, onOpenDeviceMatrixWindow: () -> Unit,
    onOpenPreviewConfigWindow: () -> Unit
) {
    Row(Modifier.fillMaxWidth().height(42.dp).background(panel).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        var expanded by remember { mutableStateOf(false) }
        ToolChip("‹")
        Box {
            ToolChip(if (compact) device.substringBefore(" ·") else device, Modifier.clickable { expanded = true })
            DropdownMenu(expanded, { expanded = false }) {
                listOf("Pixel 8 Pro · API 35", "Pixel Fold · API 34", "Pixel Tablet · API 35", "Resizable · API 35").forEach {
                    DropdownMenuItem(text = { Text(it) }, onClick = { onDevice(it); expanded = false })
                }
            }
        }
        ToolChip(if (landscape) "▱" else "▯", Modifier.clickable(onClick = onOrientation))
        ToolChip(if (night) "☾" else "☀", Modifier.clickable(onClick = onTheme))
        ToolChip("↶", Modifier.clickable(enabled = canUndo, onClick = onUndo))
        ToolChip("↷", Modifier.clickable(enabled = canRedo, onClick = onRedo))
        Spacer(Modifier.weight(1f))
        Row(Modifier.clip(RoundedCornerShape(5.dp)).background(Color(0xFF15171B)).padding(2.dp)) {
            ViewMode.entries.forEach {
                Text(it.name, Modifier.clip(RoundedCornerShape(4.dp))
                    .background(if (view == it) raised else Color.Transparent)
                    .clickable { onView(it) }.padding(horizontal = 8.dp, vertical = 6.dp),
                    color = if (view == it) fg else muted, fontSize = 9.sp)
            }
        }
        ToolChip("⌕", Modifier.clickable(onClick = onSearch))
        var menuExpanded by remember { mutableStateOf(false) }
        Box {
            ToolChip("⋮", Modifier.clickable { menuExpanded = true })
            DropdownMenu(menuExpanded, { menuExpanded = false }) {
                DropdownMenuItem(text = { Text("Inspect Layout") }, onClick = { menuExpanded = false; onValidate() })
                DropdownMenuItem(text = { Text("Search Components") }, onClick = { menuExpanded = false; onSearch() })
                DropdownMenuItem(text = { Text(if (floatingToolsVisible) "Hide Floating Tool Window" else "Open Floating Tool Window…") }, onClick = { menuExpanded = false; onOpenFloatingTools() })
                HorizontalDivider()
                DropdownMenuItem(text = { Text("Open Component Palette Window") }, onClick = { menuExpanded = false; onOpenPaletteWindow() })
                DropdownMenuItem(text = { Text("Open Component Tree Window") }, onClick = { menuExpanded = false; onOpenTreeWindow() })
                DropdownMenuItem(text = { Text("Open Attributes Inspector Window") }, onClick = { menuExpanded = false; onOpenInspectorWindow() })
                DropdownMenuItem(text = { Text("Open Device Matrix Window") }, onClick = { menuExpanded = false; onOpenDeviceMatrixWindow() })
                DropdownMenuItem(text = { Text("Open Preview Configuration Window") }, onClick = { menuExpanded = false; onOpenPreviewConfigWindow() })
                DropdownMenuItem(text = { Text(if (bottomWindowVisible) "Hide Bottom Tool Window" else "Show Bottom Tool Window") }, onClick = { menuExpanded = false; onToggleBottomWindow() })
                DropdownMenuItem(text = { Text(if (attributesVisible) "Hide Attributes Window" else "Show Attributes Window") }, onClick = { menuExpanded = false; onToggleAttributes() })
                HorizontalDivider()
                DropdownMenuItem(text = { Text("Workspace: Design") }, onClick = { menuExpanded = false; onDesignWorkspace() })
                DropdownMenuItem(text = { Text("Workspace: Focus") }, onClick = { menuExpanded = false; onFocusWorkspace() })
                DropdownMenuItem(text = { Text("Workspace: Debug") }, onClick = { menuExpanded = false; onDebugWorkspace() })
                HorizontalDivider()
                DropdownMenuItem(text = { Text("Reset Desktop Window Layout") }, onClick = { menuExpanded = false; onResetDesktopLayout() })
            }
        }
    }
}

@Composable private fun SurfaceToolbar(mode: SurfaceMode, onMode: (SurfaceMode) -> Unit, zoom: Float, onZoom: (Float) -> Unit, compact: Boolean) {
    Row(Modifier.fillMaxWidth().height(38.dp).background(panel).padding(horizontal = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        if (!compact) Text("Design Surface", color = muted, fontSize = 9.sp)
        listOf(SurfaceMode.Design, SurfaceMode.Blueprint, SurfaceMode.Both, SurfaceMode.ThreeD).forEach {
            val label = when (it) { SurfaceMode.Design -> "Design"; SurfaceMode.Blueprint -> "Blueprint"; SurfaceMode.Both -> "Split"; SurfaceMode.ThreeD -> "3D" }
            Text(label, Modifier.padding(start = 3.dp).clip(RoundedCornerShape(4.dp))
                .background(if (mode == it) Color(0xFF344C70) else Color.Transparent)
                .clickable { onMode(it) }.padding(horizontal = 7.dp, vertical = 6.dp),
                color = if (mode == it) Color.White else muted, fontSize = 9.sp)
        }
        Spacer(Modifier.weight(1f))
        Text("−", Modifier.clickable { onZoom(zoom - .1f) }.padding(5.dp), color = muted)
        Text((zoom * 100).toInt().toString() + "%", color = fg, fontSize = 9.sp)
        Text("+", Modifier.clickable { onZoom(zoom + .1f) }.padding(5.dp), color = muted)
        if (!compact) Text(" Fit  ⛶ ", color = muted, fontSize = 9.sp)
    }
}

@Composable
private fun LeftDockArea(
    root: LayoutNode,
    selectedId: String,
    onSelect: (String) -> Unit,
    onAddChild: (String) -> Unit,
    onRemoveNode: (String) -> Unit,
    onDuplicateNode: (String) -> Unit,
    onMoveNode: (String, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var splitRatio by rememberSaveable { mutableFloatStateOf(.46f) }
    var showPalette by rememberSaveable { mutableStateOf(true) }
    var showTree by rememberSaveable { mutableStateOf(true) }
    var tabbed by rememberSaveable { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    when {
        showPalette && showTree && !tabbed -> DockableSplitPane(
            modifier = modifier, vertical = false, ratio = splitRatio,
            onRatioChange = { splitRatio = it },
            first = {
                DockableWindowFrame(title = "Palette", modifier = this, active = false,
                    onClose = { showPalette = false }, onMoveToTabGroup = { tabbed = true; selectedTab = 0 }) { Palette() }
            },
            second = {
                DockableWindowFrame(title = "Component Tree", modifier = this, active = true,
                    onClose = { showTree = false }, onMoveToTabGroup = { tabbed = true; selectedTab = 1 }) {
                    Tree(root, selectedId, onSelect, onAddChild, onRemoveNode, onDuplicateNode, onMoveNode)
                }
            }
        )
        showPalette && showTree -> DockableWindowTabGroup(
            title = "Project Tools", tabs = listOf("Palette", "Component Tree"),
            selectedIndex = selectedTab, onSelectTab = { selectedTab = it }, modifier = modifier
        ) { index ->
            if (index == 0) Palette() else Tree(root, selectedId, onSelect, onAddChild, onRemoveNode, onDuplicateNode, onMoveNode)
        }
        showPalette -> Row(modifier) {
            DockableWindowFrame(title = "Palette", modifier = Modifier.weight(1f).fillMaxHeight(), active = true,
                onClose = { showPalette = false }) { Palette() }
            DesignerControlButton("Show Tree", modifier = Modifier.padding(5.dp)) { showTree = true }
        }
        showTree -> Row(modifier) {
            DockableWindowFrame(title = "Component Tree", modifier = Modifier.weight(1f).fillMaxHeight(), active = true,
                onClose = { showTree = false }) { Tree(root, selectedId, onSelect, onAddChild, onRemoveNode, onDuplicateNode, onMoveNode) }
            DesignerControlButton("Show Palette", modifier = Modifier.padding(5.dp)) { showPalette = true }
        }
        else -> Row(modifier.background(Color(0xFF1B1D22)), verticalAlignment = Alignment.Top) {
            Text("Tool Windows", Modifier.padding(8.dp), color = muted, fontSize = 9.sp)
            if (!showPalette) DesignerCatalogItem("Palette", "Restore widget catalog", onClick = { showPalette = true })
            if (!showTree) DesignerCatalogItem("Component Tree", "Restore hierarchy", onClick = { showTree = true })
        }
    }
}

@Composable private fun LeftPanel(mode: PanelMode, root: LayoutNode, selectedId: String, onSelect: (String) -> Unit, onMode: (PanelMode) -> Unit, width: Dp) {
    Column(Modifier.width(width).fillMaxHeight().background(Color(0xFF1B1D22))) {
        Row(Modifier.fillMaxWidth().height(30.dp).background(Color(0xFF202329)).padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(if (mode == PanelMode.Palette) "Palette" else "Component Tree", color = fg, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("⌕", Modifier.clickable { onMode(if (mode == PanelMode.Tree) PanelMode.Palette else PanelMode.Tree) }.padding(horizontal = 5.dp), color = muted, fontSize = 13.sp)
            Text("⋮", color = muted, fontSize = 13.sp)
        }
        Row(Modifier.fillMaxWidth().height(27.dp).background(Color(0xFF17191E)), verticalAlignment = Alignment.CenterVertically) {
            listOf(PanelMode.Palette to "Palette", PanelMode.Tree to "Component Tree").forEach { (key, title) ->
                val active = mode == key
                Column(Modifier.weight(1f).fillMaxHeight().clickable { onMode(key) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    Text(title, color = if (active) fg else muted, fontSize = 8.sp)
                    Box(Modifier.padding(top = 5.dp).fillMaxWidth().height(2.dp).background(if (active) accent else Color.Transparent))
                }
            }
        }
        HorizontalDivider(color = divider)
        Box(Modifier.fillMaxSize().padding(top = 3.dp)) { if (mode == PanelMode.Palette) Palette() else Tree(root, selectedId, onSelect, {}, {}, {}, { _, _ -> }) }
    }
}
@Composable private fun MobilePanel(mode: PanelMode, root: LayoutNode, selectedId: String, onSelect: (String) -> Unit, onAddChild: (String) -> Unit, onRemoveNode: (String) -> Unit, onDuplicateNode: (String) -> Unit, onMoveNode: (String, Int) -> Unit, onAttributeChange: (String, String?) -> Unit, selectedDevice: String, onDeviceSelected: (String) -> Unit, onColor: () -> Unit, modifier: Modifier) {
    Column(modifier.background(panel)) {
        Text(mode.name, Modifier.padding(10.dp), color = fg, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        HorizontalDivider(color = divider)
        when (mode) {
            PanelMode.Palette -> Palette()
            PanelMode.Tree -> Tree(root, selectedId, onSelect, onAddChild, onRemoveNode, onDuplicateNode, onMoveNode)
            PanelMode.Attributes -> Inspector(root.findById(selectedId), root, onAttributeChange, onColor, Modifier.fillMaxSize())
            PanelMode.Devices -> DeviceMatrix(selectedDevice, onDeviceSelected)
            PanelMode.Problems -> DesignerProblemsToolWindow()
            PanelMode.Build -> DesignerBuildToolWindow()
            PanelMode.Logcat -> DesignerLogcatToolWindow()
        }
    }
}

@Composable private fun MobilePanelTabs(
    selected: PanelMode,
    onSelect: (PanelMode) -> Unit,
    onResize: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {}
) {
    // The mobile drawer is reserved for the four core design surfaces.
    // Problems, Build and Logcat remain desktop auxiliary tool windows.
    val tabs = listOf(
        PanelMode.Palette, PanelMode.Tree, PanelMode.Attributes, PanelMode.Devices
    )
    val labels = mapOf(
        PanelMode.Palette to ("▦" to "Palette"),
        PanelMode.Tree to ("☷" to "Tree"),
        PanelMode.Attributes to ("≡" to "Attributes"),
        PanelMode.Devices to ("▣" to "Device")
    )
    Column(
        Modifier.fillMaxWidth().background(Color(0xFF15171B))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragEnd
                ) { change, dragAmount ->
                    change.consume()
                    onResize(dragAmount.y)
                }
            }
    ) {
        Box(Modifier.fillMaxWidth().height(10.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(34.dp, 3.dp).background(Color(0xFF626B79), RoundedCornerShape(2.dp)))
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).height(42.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { mode ->
                val active = selected == mode
                val (glyph, label) = labels.getValue(mode)
                Column(
                    Modifier.widthIn(min = 64.dp).fillMaxHeight()
                        .background(if (active) Color(0xFF293B56) else Color.Transparent)
                        .clickable { onSelect(mode) }.padding(horizontal = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(glyph, color = if (active) accent else muted, fontSize = 13.sp)
                    Text(label, color = if (active) fg else muted, fontSize = 8.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable private fun Palette() {
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Common") }
    val categories = DemoDesignerComponentRegistry.categories()
    val filtered = DemoDesignerComponentRegistry.query(category, query)
    Column(Modifier.fillMaxSize()) {
        Search(query, { query = it }, "Search widgets…", Modifier.fillMaxWidth().padding(7.dp))
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            categories.forEach {
                Text(it, Modifier.padding(3.dp).clip(RoundedCornerShape(4.dp)).background(if (category == it) Color(0xFF344C70) else raised)
                    .clickable { category = it }.padding(6.dp), color = fg, fontSize = 8.sp)
            }
        }
        Text("WIDGET CATALOG · READ-ONLY DEMO REGISTRY", Modifier.padding(start = 9.dp, top = 7.dp, bottom = 3.dp),
            color = muted, fontSize = 7.sp, letterSpacing = .5.sp)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 6.dp)) {
            filtered.forEach { item ->
                DesignerCatalogItem(item.type, item.description, modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp))
                HorizontalDivider(color = divider.copy(alpha = .45f))
            }
            if (filtered.isEmpty()) Text("No catalog components match this search.", Modifier.padding(12.dp), color = muted, fontSize = 8.sp)
        }
        Text("Metadata is replaceable. Widget creation and wrapper binding are not enabled in this demo.",
            Modifier.fillMaxWidth().padding(8.dp), color = muted, fontSize = 7.sp)
    }
}

private fun LayoutNode.findById(targetId: String): LayoutNode? {
    if (id == targetId) return this
    return children.firstNotNullOfOrNull { it.findById(targetId) }
}

private fun LayoutNode.findNodeLocation(targetId: String): Pair<String, Int>? {
    children.forEachIndexed { index, child ->
        if (child.id == targetId) return id to index
        child.findNodeLocation(targetId)?.let { return it }
    }
    return null
}


private fun LayoutNode.copyWithFreshIds(usedIds: MutableSet<String>): LayoutNode {
    val base = id + "_copy"
    var candidate = base
    var suffix = 2
    while (!usedIds.add(candidate)) candidate = base + "_" + suffix++
    val copiedAttributes = attributes.toMutableMap()
    copiedAttributes["android:id"]?.let { value ->
        val idPrefix = when {
            value.startsWith("@+id/") -> "@+id/"
            value.startsWith("@id/") -> "@id/"
            else -> null
        }
        if (idPrefix != null) copiedAttributes["android:id"] = idPrefix + candidate
    }
    return copy(id = candidate, attributes = copiedAttributes, children = children.map { it.copyWithFreshIds(usedIds) })
}

private fun nextNodeId(root: LayoutNode): String {
    val ids = mutableSetOf<String>()
    fun collect(node: LayoutNode) { ids += node.id; node.children.forEach(::collect) }
    collect(root)
    var index = 1
    while ("component_$index" in ids) index++
    return "component_$index"
}

@Composable private fun Tree(root: LayoutNode, selectedId: String, onSelect: (String) -> Unit, onAddChild: (String) -> Unit, onRemoveNode: (String) -> Unit, onDuplicateNode: (String) -> Unit, onMoveNode: (String, Int) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val visibleRoot = remember(root, query) {
        fun filter(node: LayoutNode): LayoutNode? {
            val children = node.children.mapNotNull(::filter)
            val matches = query.isBlank() || node.type.contains(query, true) || node.id.contains(query, true) ||
                node.attributes.any { (key, value) -> key.contains(query, true) || value.contains(query, true) }
            return if (matches || children.isNotEmpty()) node.copy(children = if (query.isBlank()) node.children else children) else null
        }
        filter(root)
    }
    Column(Modifier.fillMaxSize()) {
        Search(query, { query = it }, "Filter components…", Modifier.fillMaxWidth().padding(6.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            visibleRoot?.let { TreeNode(it, selectedId, onSelect, onAddChild, onRemoveNode, onDuplicateNode, onMoveNode, depth = 0, forceExpanded = query.isNotBlank()) }
            if (visibleRoot == null) Text("No matching components", Modifier.padding(10.dp), color = muted, fontSize = 9.sp)
        }
    }
}

@Composable private fun TreeNode(
    node: LayoutNode,
    selectedId: String,
    onSelect: (String) -> Unit,
    onAddChild: (String) -> Unit,
    onRemoveNode: (String) -> Unit,
    onDuplicateNode: (String) -> Unit,
    onMoveNode: (String, Int) -> Unit,
    depth: Int,
    forceExpanded: Boolean = false
) {
    var expanded by remember(node.id) { mutableStateOf(true) }
    val showChildren = expanded || forceExpanded
    var menuExpanded by remember(node.id) { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth()
            .background(if (selectedId == node.id) Color(0xFF29436A) else Color.Transparent)
            .clickable { onSelect(node.id) }
            .padding(start = (8 + depth * 13).dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (node.children.isNotEmpty()) {
            Text(if (expanded) "▾" else "▸", Modifier.clickable { expanded = !expanded }, color = muted, fontSize = 9.sp)
        } else {
            Text("◇", color = muted, fontSize = 9.sp)
        }
        Text(node.type, Modifier.weight(1f).padding(start = 6.dp), color = fg, fontSize = 9.sp)
        if (node.warnings.isNotEmpty()) Text("⚠", color = DesignerColors.Warning, fontSize = 9.sp)
        Box {
            Text("⋮", Modifier.clickable { menuExpanded = true }.padding(start = 7.dp), color = muted, fontSize = 12.sp)
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                DropdownMenuItem(text = { Text("Add child component") }, onClick = {
                    onAddChild(node.id)
                    expanded = true
                    menuExpanded = false
                })
                DropdownMenuItem(text = { Text("Duplicate component") }, enabled = depth > 0, onClick = {
                    onDuplicateNode(node.id)
                    menuExpanded = false
                })
                DropdownMenuItem(text = { Text("Move up") }, enabled = depth > 0, onClick = {
                    onMoveNode(node.id, -1)
                    menuExpanded = false
                })
                DropdownMenuItem(text = { Text("Move down") }, enabled = depth > 0, onClick = {
                    onMoveNode(node.id, 1)
                    menuExpanded = false
                })
                DropdownMenuItem(text = { Text("Remove component", color = DesignerColors.Error) }, enabled = depth > 0, onClick = {
                    onRemoveNode(node.id)
                    menuExpanded = false
                })
            }
        }
    }
    if (showChildren) node.children.forEach { child -> TreeNode(child, selectedId, onSelect, onAddChild, onRemoveNode, onDuplicateNode, onMoveNode, depth + 1, forceExpanded) }
}

@Composable private fun Inspector(
    node: LayoutNode?,
    root: LayoutNode,
    onAttributeChange: (String, String?) -> Unit,
    onColor: () -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var open by remember { mutableStateOf(setOf("Declared Attributes", "Layout", "Spacing", "Common Attributes")) }
    var addAttributeExpanded by remember { mutableStateOf(false) }
    var showAllAttributes by rememberSaveable { mutableStateOf(false) }
    var inspectorMenuExpanded by remember { mutableStateOf(false) }
    val attributes = node?.attributes.orEmpty()
    val displayName = node?.type ?: "No selection"
    fun attr(name: String, fallback: String = "—") = attributes[name] ?: fallback
    Column(modifier.background(Color(0xFF1B1D22))) {
        Row(Modifier.fillMaxWidth().height(30.dp).background(Color(0xFF202329)).padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("Attributes", color = fg, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text(displayName, color = accent, fontSize = 8.sp)
            Box {
                Text("  ⋮", Modifier.clickable { inspectorMenuExpanded = true }.padding(horizontal = 5.dp), color = muted, fontSize = 13.sp)
                DropdownMenu(inspectorMenuExpanded, { inspectorMenuExpanded = false }) {
                    DropdownMenuItem(text = { Text("Expand all sections") }, onClick = {
                        open = setOf("Declared Attributes", "Component Properties", "Layout", "Spacing", "Common Attributes", "All Attributes")
                        inspectorMenuExpanded = false
                    })
                    DropdownMenuItem(text = { Text("Collapse all sections") }, onClick = {
                        open = emptySet()
                        inspectorMenuExpanded = false
                    })
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(26.dp).background(Color(0xFF17191E)).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("Declared", Modifier.clip(RoundedCornerShape(3.dp))
                .background(if (!showAllAttributes) Color(0xFF344C70) else Color.Transparent)
                .clickable { showAllAttributes = false }.padding(horizontal = 7.dp, vertical = 4.dp),
                color = if (!showAllAttributes) fg else muted, fontSize = 8.sp)
            Text("All", Modifier.padding(start = 4.dp).clip(RoundedCornerShape(3.dp))
                .background(if (showAllAttributes) Color(0xFF344C70) else Color.Transparent)
                .clickable { showAllAttributes = true }.padding(horizontal = 7.dp, vertical = 4.dp),
                color = if (showAllAttributes) fg else muted, fontSize = 8.sp)
            Spacer(Modifier.weight(1f))
            Text("⚙", color = muted, fontSize = 10.sp)
        }
        Search(search, { search = it }, "Search attributes…", Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 4.dp))
        if (node == null) {
            Text("Select a component in Component Tree or Palette", Modifier.padding(12.dp), color = muted, fontSize = 9.sp)
        } else {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
                if (!showAllAttributes) Box {
                    Section("Declared Attributes", open, { open = flip(open, it) }) {
                        val declared = attributes.toSortedMap().filter { (key, value) ->
                            search.isBlank() || key.contains(search, true) || value.contains(search, true)
                        }
                        declared.forEach { (key, value) ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) { Property(key, value) { onAttributeChange(key, it) } }
                                Text("×", Modifier.clickable { onAttributeChange(key, null) }.padding(horizontal = 5.dp),
                                    color = DesignerColors.Error, fontSize = 12.sp)
                            }
                        }
                        if (declared.isEmpty()) Text(if (attributes.isEmpty()) "No declared attributes" else "No attributes match this search", color = muted, fontSize = 8.sp)
                    }
                    Box(Modifier.align(Alignment.TopEnd).padding(end = 2.dp, top = 2.dp)) {
                        Text("+", Modifier.clickable { addAttributeExpanded = true }.padding(4.dp), color = accent, fontSize = 12.sp)
                        DropdownMenu(addAttributeExpanded, { addAttributeExpanded = false }) {
                            listOf(
                                "android:id" to "@+id/${node.id}",
                                "android:layout_width" to "wrap_content",
                                "android:layout_height" to "wrap_content",
                                "android:tag" to "",
                                "android:contentDescription" to ""
                            ).filter { it.first !in attributes }.forEach { (key, value) ->
                                DropdownMenuItem(text = { Text(key, fontSize = 9.sp) }, onClick = {
                                    onAttributeChange(key, value)
                                    addAttributeExpanded = false
                                })
                            }
                        }
                    }
                }
                Section("Component Properties", open, { open = flip(open, it) }) {
                    val definition = DemoDesignerComponentRegistry.find(node.type)
                    if (definition?.properties.isNullOrEmpty()) {
                        Text("No component-specific property metadata", color = muted, fontSize = 8.sp,
                            modifier = Modifier.padding(vertical = 5.dp))
                    } else {
                        definition!!.properties.forEach { property ->
                            val current = attributes[property.name] ?: property.defaultValue
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) { Property(property.name, current) { onAttributeChange(property.name, it) } }
                                Text("↺", Modifier.clickable { onAttributeChange(property.name, property.defaultValue) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp), color = accent, fontSize = 11.sp)
                            }
                        }
                    }
                }
                Section("Layout", open, { open = flip(open, it) }) {
                    ConstraintWidget(attributes, node, root, onAttributeChange)
                    Property("android:layout_width", attr("android:layout_width", "wrap_content")) { onAttributeChange("android:layout_width", it) }
                    Property("android:layout_height", attr("android:layout_height", "wrap_content")) { onAttributeChange("android:layout_height", it) }
                    Property("horizontal_bias", attr("app:layout_constraintHorizontal_bias", "0.5")) { onAttributeChange("app:layout_constraintHorizontal_bias", it) }
                    Property("vertical_bias", attr("app:layout_constraintVertical_bias", "0.5")) { onAttributeChange("app:layout_constraintVertical_bias", it) }
                    Property("dimension_ratio", attr("app:layout_constraintDimensionRatio")) { onAttributeChange("app:layout_constraintDimensionRatio", it) }
                    Text("Chains    [ Spread  ▾ ]", color = muted, fontSize = 9.sp, modifier = Modifier.padding(vertical = 6.dp))
                }
                Section("Spacing", open, { open = flip(open, it) }) {
                    listOf(
                        "android:layout_margin" to "0dp",
                        "android:layout_marginStart" to "0dp",
                        "android:layout_marginTop" to "0dp",
                        "android:layout_marginEnd" to "0dp",
                        "android:layout_marginBottom" to "0dp",
                        "android:padding" to "0dp",
                        "android:paddingStart" to "0dp",
                        "android:paddingTop" to "0dp",
                        "android:paddingEnd" to "0dp",
                        "android:paddingBottom" to "0dp"
                    ).forEach { (key, fallback) ->
                        Property(key, attr(key, fallback)) { onAttributeChange(key, it) }
                    }
                }
                Section("Common Attributes", open, { open = flip(open, it) }) {
                    Property("text", attr("android:text")) { onAttributeChange("android:text", it) }
                    Property("textSize", attr("android:textSize", "14sp")) { onAttributeChange("android:textSize", it) }
                    Row(Modifier.fillMaxWidth().clickable(onClick = onColor).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("textColor", Modifier.weight(1f), color = muted, fontSize = 9.sp)
                        Box(Modifier.size(16.dp).background(Color(0xFF6750A4), RoundedCornerShape(3.dp)))
                        Text("  ${attr("android:textColor", "#6750A4")}  ◉", color = fg, fontSize = 9.sp)
                    }
                    Property("gravity", attr("android:gravity", "center")) { onAttributeChange("android:gravity", it) }
                    Property("visibility", attr("android:visibility", "visible")) { onAttributeChange("android:visibility", it) }
                }
                if (showAllAttributes) Section("All Attributes", open, { open = flip(open, it) }) {
                    attributes.toSortedMap().filter { (key, value) ->
                        search.isBlank() || key.contains(search, true) || value.contains(search, true)
                    }.forEach { (key, value) ->
                        Property(key, value) { onAttributeChange(key, it) }
                    }
                    if (attributes.isEmpty()) Text("No attributes available", color = muted, fontSize = 8.sp)
                }
            }
        }
    }
}

private fun flip(set: Set<String>, key: String) = if (key in set) set - key else set + key

@Composable private fun Section(title: String, open: Set<String>, toggle: (String) -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth().clickable { toggle(title) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (title in open) "▾" else "▸", color = muted, fontSize = 9.sp)
            Text(title, Modifier.weight(1f).padding(start = 6.dp), color = fg, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            Text(if (title == "Declared Attributes") "+" else "⋮", color = muted, fontSize = 11.sp)
        }
        if (title in open) content()
        HorizontalDivider(color = divider.copy(alpha = .7f))
    }
}

@Composable private fun Property(name: String, value: String, onChange: ((String) -> Unit)? = null) {
    val choices = when (name) {
        "android:visibility" -> listOf("visible", "invisible", "gone")
        "android:gravity" -> listOf("center", "center_vertical", "center_horizontal", "start", "end", "top", "bottom")
        "android:layout_width", "android:layout_height" -> listOf("wrap_content", "match_parent", "0dp")
        "app:layout_constraintHorizontal_bias", "app:layout_constraintVertical_bias" -> listOf("0.0", "0.25", "0.5", "0.75", "1.0")
        "android:layout_margin", "android:layout_marginStart", "android:layout_marginEnd",
        "android:layout_marginTop", "android:layout_marginBottom", "android:padding",
        "android:paddingStart", "android:paddingEnd", "android:paddingTop", "android:paddingBottom" ->
            listOf("0dp", "4dp", "8dp", "12dp", "16dp", "24dp", "32dp")
        "app:layout_constraintTop_toTopOf", "app:layout_constraintBottom_toBottomOf",
        "app:layout_constraintStart_toStartOf", "app:layout_constraintEnd_toEndOf" ->
            listOf("parent", "@id/title", "@id/hero_image", "@id/continue")
        else -> emptyList()
    }
    if (onChange == null) {
        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, Modifier.weight(.9f), color = muted, fontSize = 8.sp)
            Text(value, Modifier.weight(1.1f), color = fg, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
        }
    } else DesignerPropertyControl(name, value, choices, onValueChange = onChange)
}
@Composable private fun ConstraintWidget(
    attributes: Map<String, String>,
    selectedNode: LayoutNode,
    root: LayoutNode,
    onAttributeChange: (String, String?) -> Unit
) {
    val candidates = remember(root, selectedNode.id) {
        buildList {
            fun visit(node: LayoutNode) {
                if (node.id == selectedNode.id) return
                add(node)
                node.children.forEach(::visit)
            }
            visit(root)
        }
    }
    val anchors = listOf(
        "Top" to "app:layout_constraintTop_toTopOf",
        "Start" to "app:layout_constraintStart_toStartOf",
        "End" to "app:layout_constraintEnd_toEndOf",
        "Bottom" to "app:layout_constraintBottom_toBottomOf"
    )
    Column(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        ConstraintAnchor(
            label = "Top",
            target = attributes[anchors[0].second],
            targets = candidates,
            onSelect = { onAttributeChange(anchors[0].second, it) },
            onClear = { onAttributeChange(anchors[0].second, null) }
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            ConstraintAnchor(
                label = "Start",
                target = attributes[anchors[1].second],
                targets = candidates,
                onSelect = { onAttributeChange(anchors[1].second, it) },
                onClear = { onAttributeChange(anchors[1].second, null) }
            )
            Box(Modifier.size(92.dp, 66.dp).border(1.dp, accent, RoundedCornerShape(3.dp))
                .background(Color(0xFF202630), RoundedCornerShape(3.dp)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Selected View", color = fg, fontSize = 8.sp)
                    Text("ConstraintLayout", color = muted, fontSize = 7.sp)
                }
            }
            ConstraintAnchor(
                label = "End",
                target = attributes[anchors[2].second],
                targets = candidates,
                onSelect = { onAttributeChange(anchors[2].second, it) },
                onClear = { onAttributeChange(anchors[2].second, null) }
            )
        }
        ConstraintAnchor(
            label = "Bottom",
            target = attributes[anchors[3].second],
            targets = candidates,
            onSelect = { onAttributeChange(anchors[3].second, it) },
            onClear = { onAttributeChange(anchors[3].second, null) }
        )
        Text(
            "Select an anchor to connect it to the parent or another component",
            color = muted, fontSize = 7.sp, modifier = Modifier.padding(top = 5.dp)
        )
    }
}

@Composable private fun ConstraintAnchor(
    label: String,
    target: String?,
    targets: List<LayoutNode>,
    onSelect: (String) -> Unit,
    onClear: () -> Unit
) {
    var expanded by remember(label) { mutableStateOf(false) }
    val connected = target != null
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(24.dp).clip(RoundedCornerShape(12.dp)).clickable { expanded = true },
            contentAlignment = Alignment.Center) {
            Text(if (connected) "●" else "○", color = if (connected) accent else muted, fontSize = 13.sp)
        }
        Text(label, color = if (connected) accent else muted, fontSize = 7.sp,
            modifier = Modifier.clickable { expanded = true }.padding(end = 3.dp))
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("parent", fontSize = 10.sp) }, onClick = {
                onSelect("parent")
                expanded = false
            })
            targets.forEach { candidate ->
                val reference = candidate.attributes["android:id"]
                    ?.removePrefix("@+id/")?.removePrefix("@id/")
                    ?.takeIf { it.isNotBlank() }
                    ?: candidate.id.replace(Regex("[^A-Za-z0-9_]"), "_")
                val value = "@id/$reference"
                val title = candidate.attributes["android:id"]?.substringAfterLast('/') ?: candidate.type
                DropdownMenuItem(text = { Text("$title  ($value)", fontSize = 10.sp) }, onClick = {
                    onSelect(value)
                    expanded = false
                })
            }
            if (connected) {
                HorizontalDivider()
                DropdownMenuItem(text = { Text("Disconnect", color = DesignerColors.Error, fontSize = 10.sp) }, onClick = {
                    onClear()
                    expanded = false
                })
            }
        }
    }
}
@Composable private fun CanvasArea(mode: SurfaceMode, landscape: Boolean, zoom: Float, device: String, selectedId: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.background(bg), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        if (mode == SurfaceMode.Design || mode == SurfaceMode.Both) DevicePreview(landscape, zoom, device, selectedId, onSelect, false, Modifier.weight(1f).fillMaxHeight().padding(7.dp))
        if (mode == SurfaceMode.Blueprint || mode == SurfaceMode.Both) DevicePreview(landscape, zoom, device, selectedId, onSelect, true, Modifier.weight(1f).fillMaxHeight().padding(7.dp))
        if (mode == SurfaceMode.ThreeD) ThreeDPreview(Modifier.fillMaxSize().padding(16.dp))
    }
}

@Composable private fun DevicePreview(landscape: Boolean, zoom: Float, device: String, selectedId: String, onSelect: (String) -> Unit, blueprint: Boolean, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val isTablet = device.contains("Tablet", ignoreCase = true)
        val isFoldable = device.contains("Fold", ignoreCase = true)
        val widthFraction = when {
            isTablet && landscape -> .86f
            isTablet -> .68f
            isFoldable && landscape -> .84f
            isFoldable -> .58f
            landscape -> .82f
            else -> .43f
        }
        val heightFraction = when {
            isTablet && landscape -> .76f
            isTablet -> .82f
            isFoldable && landscape -> .68f
            isFoldable -> .88f
            landscape -> .64f
            else -> .88f
        }
        val dw = (if (landscape || isTablet) maxWidth * widthFraction else maxHeight * widthFraction)
            .coerceAtMost(maxWidth * .92f).coerceAtLeast(90.dp) * zoom.coerceIn(.5f, 1.2f)
        val dh = (maxHeight * heightFraction).coerceAtMost(maxHeight * .92f).coerceAtLeast(145.dp) * zoom.coerceIn(.5f, 1.2f)
        Box(Modifier.size(dw, dh).clip(RoundedCornerShape(17.dp)).background(Color(0xFF090A0D))
            .border(2.dp, Color(0xFF555B65), RoundedCornerShape(17.dp)).padding(6.dp)) {
            Column(Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp)).background(if (blueprint) DesignerColors.BlueprintBackground else Color(0xFFF5F4F8))) {
                if (!blueprint) Row(Modifier.fillMaxWidth().height(18.dp).background(Color(0xFFE8E6ED)).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("9:41", color = Color.DarkGray, fontSize = 6.sp); Spacer(Modifier.weight(1f)); Text("●  ▰  ▴", color = Color.DarkGray, fontSize = 6.sp)
                }
                Box(Modifier.weight(1f).fillMaxWidth().padding(8.dp)) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PreviewNode("Top App Bar", "root", selectedId, onSelect, blueprint, Modifier.fillMaxWidth().height(22.dp))
                        PreviewNode("Welcome", "title", selectedId, onSelect, blueprint, Modifier.fillMaxWidth().height(42.dp))
                        PreviewNode("Image", "hero_image", selectedId, onSelect, blueprint, Modifier.fillMaxWidth().weight(1f))
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            PreviewNode("Cancel", "cancel", selectedId, onSelect, blueprint, Modifier.weight(1f).height(25.dp))
                            PreviewNode("Continue", "continue", selectedId, onSelect, blueprint, Modifier.weight(1f).height(25.dp))
                        }
                    }
                }
                if (!blueprint) Box(Modifier.fillMaxWidth().height(10.dp).background(Color(0xFFE8E6ED)))
            }
            if (blueprint) Text("${device.substringBefore(" ·").uppercase()} · BLUEPRINT · DEMO", Modifier.align(Alignment.TopCenter).padding(top = 4.dp), color = DesignerColors.BlueprintLine, fontSize = 6.sp)
        }
        if (!blueprint) Text("DEMO PREVIEW", Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp), color = muted, fontSize = 7.sp)
    }
}

@Composable private fun PreviewNode(label: String, nodeId: String, selectedId: String, onSelect: (String) -> Unit, blueprint: Boolean, modifier: Modifier = Modifier) {
    Box(modifier.clickable { onSelect(nodeId) }.border(if (blueprint || selectedId == nodeId) 1.dp else .5.dp,
        if (blueprint) DesignerColors.BlueprintLine else if (selectedId == nodeId) accent else Color(0xFFCBC7D2), RoundedCornerShape(4.dp))
        .background(if (blueprint) Color.Transparent else if (label == "Image") Color(0xFFD8D5DE) else Color.White, RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center) {
        if (!blueprint) Text(label, color = Color(0xFF4A4652), fontSize = 7.sp)
    }
}

@Composable private fun ThreeDPreview(modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        listOf("Elevation 24dp", "Elevation 12dp", "Elevation 4dp", "Base Layout").forEachIndexed { index, title ->
            Box(Modifier.padding(3.dp).size((190 - index * 18).dp, 38.dp)
                .background(listOf(Color(0xFF4B8FEA), Color(0xFF3570B8), Color(0xFF285482), Color(0xFF1A3855))[index], RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center) { Text(title, color = Color.White, fontSize = 9.sp) }
        }
        Text("3D HIERARCHY · DEMO", color = muted, fontSize = 8.sp)
    }
}

@Composable private fun DemoCode(document: LayoutDocument, modifier: Modifier = Modifier) {
    val lines = remember(document) { document.toDemoXml().lines() }
    Column(modifier.background(Color(0xFF17191E)).verticalScroll(rememberScrollState()).padding(10.dp)) {
        lines.forEachIndexed { index, line ->
            Row {
                Text((index + 1).toString(), Modifier.width(24.dp), color = Color(0xFF697386), fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                Text(line, color = if (line.contains("android:") || line.contains("app:")) Color(0xFF9FC6FF) else Color(0xFFD7DCE5),
                    fontSize = 8.sp, fontFamily = FontFamily.Monospace)
            }
        }
        Text("XML SOURCE · DEMO ADAPTER", color = muted, fontSize = 8.sp, modifier = Modifier.padding(top = 12.dp))
    }
}

@Composable
private fun PreviewConfigurationPanel(
    landscape: Boolean,
    night: Boolean,
    zoom: Float,
    onOrientation: () -> Unit,
    onTheme: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Preview Configuration", color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Orientation", color = muted, fontSize = 11.sp)
            Text(if (landscape) "Landscape" else "Portrait", Modifier.clickable(onClick = onOrientation).padding(6.dp), color = accent, fontSize = 11.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Theme", color = muted, fontSize = 11.sp)
            Text(if (night) "Dark" else "Light", Modifier.clickable(onClick = onTheme).padding(6.dp), color = accent, fontSize = 11.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Zoom", color = muted, fontSize = 11.sp)
            Text("${(zoom * 100).toInt()}%", color = fg, fontSize = 11.sp)
        }
    }
}

@Composable private fun DeviceMatrix(device: String, onDevice: (String) -> Unit) {
    val devices = listOf(
        "Pixel 8 Pro · API 35" to "412 × 915 · Google Pixel",
        "Pixel 9 · API 35" to "393 × 852 · Google Pixel",
        "Pixel Fold · API 34" to "673 × 841 · Foldable",
        "Pixel Tablet · API 35" to "1280 × 800 · Tablet",
        "Resizable · API 35" to "Custom dimensions"
    )
    var fontScale by remember { mutableFloatStateOf(1f) }
    var direction by remember { mutableStateOf("LTR") }
    var locale by remember { mutableStateOf("en-US") }
    var nightMode by remember { mutableStateOf(true) }
    var cutout by remember { mutableStateOf("Default") }
    var localeExpanded by remember { mutableStateOf(false) }
    var cutoutExpanded by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(10.dp)) {
        Text("Preview configurations", color = muted, fontSize = 9.sp)
        devices.forEach { (name, details) ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp))
                    .background(if (device == name) Color(0xFF263B58) else Color.Transparent)
                    .clickable { onDevice(name) }.padding(9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (device == name) "◉" else "○", color = if (device == name) accent else muted, fontSize = 12.sp)
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(name, color = fg, fontSize = 9.sp)
                    Text(details, color = muted, fontSize = 7.sp)
                }
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = divider)
        Text("Configuration overrides · DEMO", color = fg, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        Text("Font scale     ${(fontScale * 100).toInt()}%", color = muted, fontSize = 8.sp, modifier = Modifier.padding(top = 9.dp))
        Slider(value = fontScale, onValueChange = { fontScale = it }, valueRange = .85f..1.5f)
        Text("Layout direction", color = muted, fontSize = 8.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.padding(vertical = 5.dp)) {
            listOf("LTR", "RTL").forEach { value ->
                Text(value, Modifier.clip(RoundedCornerShape(4.dp))
                    .background(if (direction == value) Color(0xFF344C70) else raised)
                    .clickable { direction = value }.padding(horizontal = 12.dp, vertical = 6.dp),
                    color = fg, fontSize = 8.sp)
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Night mode", color = fg, fontSize = 9.sp)
                Text(if (nightMode) "Dark resource qualifier" else "Light resource qualifier", color = muted, fontSize = 7.sp)
            }
            Switch(checked = nightMode, onCheckedChange = { nightMode = it })
        }
        Text("Locale", color = muted, fontSize = 8.sp)
        Box {
            Text(locale + "   ▾", Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(raised)
                .clickable { localeExpanded = true }.padding(8.dp), color = fg, fontSize = 9.sp)
            DropdownMenu(localeExpanded, { localeExpanded = false }) {
                listOf("en-US", "zh-CN", "zh-TW", "ja-JP", "ko-KR", "fr-FR", "de-DE").forEach { value ->
                    DropdownMenuItem(text = { Text(value, fontSize = 9.sp) }, onClick = { locale = value; localeExpanded = false })
                }
            }
        }
        Text("Display cutout", color = muted, fontSize = 8.sp, modifier = Modifier.padding(top = 9.dp))
        Box {
            Text(cutout + "   ▾", Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(raised)
                .clickable { cutoutExpanded = true }.padding(8.dp), color = fg, fontSize = 9.sp)
            DropdownMenu(cutoutExpanded, { cutoutExpanded = false }) {
                listOf("Default", "None", "Punch hole", "Waterfall", "Double cutout").forEach { value ->
                    DropdownMenuItem(text = { Text(value, fontSize = 9.sp) }, onClick = { cutout = value; cutoutExpanded = false })
                }
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 9.dp), color = divider)
        Text("Active demo overrides", color = fg, fontSize = 8.sp, fontWeight = FontWeight.SemiBold)
        Text("${(fontScale * 100).toInt()}% · $direction · ${if (nightMode) "Night" else "Day"} · $locale · $cutout",
            color = muted, fontSize = 8.sp, modifier = Modifier.padding(top = 5.dp))
        Text("Overrides are local preview state until the SDK device adapter is connected.",
            color = muted, fontSize = 7.sp, modifier = Modifier.padding(top = 7.dp))
    }
}

private fun Color.toArgbHex(): String = "#%02X%02X%02X".format((red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())

@Composable private fun EditorSearchDialog(
    root: LayoutNode,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val matches = remember(root, query) {
        fun collect(node: LayoutNode): List<LayoutNode> =
            (if (query.isBlank() || node.type.contains(query, true) || node.id.contains(query, true) ||
                node.attributes.any { (key, value) -> key.contains(query, true) || value.contains(query, true) }
            ) listOf(node) else emptyList()) + node.children.flatMap(::collect)
        if (query.isBlank()) emptyList() else collect(root).take(30)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = raised,
        title = { Text("Search in Layout", color = fg, fontSize = 14.sp) },
        text = {
            Column {
                Search(query, { query = it }, "Component, id or attribute…", Modifier.fillMaxWidth())
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    matches.forEach { node ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onSelect(node.id) }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(node.type, Modifier.weight(1f), color = fg, fontSize = 10.sp)
                            Text("@+id/${node.id}", color = muted, fontSize = 8.sp)
                        }
                    }
                    if (query.isNotBlank() && matches.isEmpty()) {
                        Text("No matching components or attributes", color = muted, fontSize = 9.sp, modifier = Modifier.padding(8.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable private fun Search(value: String, onValue: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    Row(modifier.clip(RoundedCornerShape(4.dp)).background(Color(0xFF15171B)).padding(horizontal = 7.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("⌕", color = muted, fontSize = 11.sp)
        BasicTextField(value, onValue, Modifier.padding(start = 6.dp).fillMaxWidth(),
            textStyle = androidx.compose.ui.text.TextStyle(color = fg, fontSize = 9.sp), singleLine = true,
            decorationBox = { inner -> if (value.isEmpty()) Text(hint, color = muted, fontSize = 9.sp); inner() })
    }
}

@Composable private fun ToolChip(label: String, modifier: Modifier = Modifier) {
    Text(label, modifier.clip(RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 6.dp), color = muted, fontSize = 9.sp)
}

@Composable private fun DragDivider(modifier: Modifier = Modifier, onDrag: (Float) -> Unit) {
    Box(modifier.background(bg).pointerInput(Unit) {
        detectDragGestures { change, drag -> change.consume(); onDrag(drag.x) }
    }, contentAlignment = Alignment.Center) {
        Box(Modifier.width(2.dp).fillMaxHeight(.22f).background(divider, RoundedCornerShape(2.dp)))
    }
}

@Composable private fun StatusBar(compact: Boolean) {
    Row(Modifier.fillMaxWidth().height(22.dp).background(Color(0xFF15171B)).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("●  Demo layout · No XML project connected", color = muted, fontSize = 7.sp)
        Spacer(Modifier.weight(1f))
        if (!compact) Text("UTF-8    Android XML    Ln 1, Col 1    ", color = muted, fontSize = 7.sp)
        Text("Ready", color = Color(0xFF72C995), fontSize = 7.sp)
    }
}

@Composable private fun ColorPickerDialog(onDismiss: () -> Unit, onApply: (String) -> Unit) {
    var hue by remember { mutableFloatStateOf(265f) }
    var saturation by remember { mutableFloatStateOf(.48f) }
    var brightness by remember { mutableFloatStateOf(.64f) }
    var hexInput by remember { mutableStateOf("#8054A3") }
    val sliderColor = Color.hsv(hue, saturation, brightness)
    val parsedColor = remember(hexInput) {
        runCatching {
            val raw = hexInput.removePrefix("#")
            require(raw.length == 6 || raw.length == 8)
            val value = raw.toLong(16)
            if (raw.length == 8) Color(
                ((value shr 16) and 0xFF).toInt() / 255f,
                ((value shr 8) and 0xFF).toInt() / 255f,
                (value and 0xFF).toInt() / 255f,
                ((value shr 24) and 0xFF).toInt() / 255f
            ) else Color(
                ((value shr 16) and 0xFF).toInt() / 255f,
                ((value shr 8) and 0xFF).toInt() / 255f,
                (value and 0xFF).toInt() / 255f
            )
        }.getOrNull()
    }
    val color = parsedColor ?: sliderColor
    val hex = hexInput.uppercase()
    AlertDialog(onDismissRequest = onDismiss, containerColor = raised,
        title = { Text("Color Picker", color = fg, fontSize = 15.sp) },
        text = {
            Column {
                Box(Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(7.dp)).background(color))
                Text("HEX / ARGB", color = muted, fontSize = 9.sp, modifier = Modifier.padding(top = 9.dp))
                BasicTextField(
                    value = hexInput,
                    onValueChange = { input -> hexInput = input.filter { it == '#' || it.digitToIntOrNull(16) != null }.take(9) },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(Color(0xFF15171B)).padding(9.dp),
                    singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(color = if (parsedColor != null) fg else DesignerColors.Error, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                )
                if (parsedColor == null) Text("Enter #RRGGBB or #AARRGGBB", color = DesignerColors.Error, fontSize = 8.sp)
                Text("Hue", color = muted, fontSize = 9.sp); Slider(hue, { hue = it; hexInput = Color.hsv(it, saturation, brightness).toArgbHex() }, valueRange = 0f..360f)
                Text("Saturation", color = muted, fontSize = 9.sp); Slider(saturation, { saturation = it; hexInput = Color.hsv(hue, it, brightness).toArgbHex() })
                Text("Brightness", color = muted, fontSize = 9.sp); Slider(brightness, { brightness = it; hexInput = Color.hsv(hue, saturation, it).toArgbHex() })
            }
        },
        confirmButton = { TextButton(onClick = { if (parsedColor != null) onApply(hex) }, enabled = parsedColor != null) { Text("Apply") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}
