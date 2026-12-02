# Designer UI architecture

This document records the Android application boundary for the Layout Editor UI. It is based on the repository's Designer architecture notes and the migration constraints documented in `移植.txt`.

## 1. UI and host boundary

- `app` owns the Android Activity lifecycle and installs `LayoutEditor()`.
- `designer-ui` owns Compose screens, workbench state, visual interaction and demo adapters.
- The Compose layer must not import IntelliJ Platform, Swing, PSI, Layoutlib implementation classes or Android Studio plugin APIs.

## 2. Model and Scene separation

The current `editor/model` package contains a platform-neutral `LayoutDocument` and immutable `LayoutNode` tree. It represents source structure and attributes, not rendered pixel coordinates.

The future scene package will own geometry and interaction metadata: screen-space bounds, selection handles, snapping guides, constraint paths and viewport transforms. It will consume render/layout results through an adapter; it must not mutate the source model directly while drawing.

The intended pipeline is:

`Android-compatible XML AST adapter -> LayoutDocument -> EditorCommand -> document update -> render request -> SceneSnapshot -> Compose canvas`

The current preview surface is explicitly a Demo renderer until the rendering migration is connected.

## 3. Command and transaction boundary

`EditorStateHolder` exposes immutable UI state and typed `EditorCommand` operations. Document edits are grouped as one command and participate in bounded undo/redo history.

When the Android XML backend is available, implement a repository/command adapter over a lightweight XML AST (not IntelliJ PSI) that:
1. Resolves the target node against the current document revision.
2. Executes structural or attribute changes in one atomic document transaction. The upstream Designer's `NlWriteCommandAction` is a behavioral reference only; do not bring its IntelliJ/Swing implementation into the Android process.
3. Applies formatting/rearrangement after structural XML changes.
4. Reconciles the document tree while preserving selection where possible.
5. Publishes the updated immutable state only after the transaction succeeds.

Do not add IntelliJ PSI, Swing or AWT dependencies to the Android app. Do not make Compose UI code call parser/backend methods or perform partial XML writes.

## 4. Rendering and threading boundary

Rendering must be requested through an asynchronous `PreviewRenderer` interface. Keep expensive resource/configuration lookup and rendering work off the UI thread. The UI receives immutable render snapshots and image ownership must be explicit.

When adapting Layoutlib, follow its resource lifecycle rules: dispose each render task and render result on success, failure, timeout and cancellation; release image buffers when replaced or when the preview surface is disposed. Do not block the UI thread waiting for render completion.

## 5. Device configuration boundary

Represent device selection as a stable device identifier plus a separate preview configuration (API level, density, dimensions, orientation, font scale, locale, layout direction, night mode and display cutout). The UI's current device menu is sample data; later connect it to a device catalog sourced from SDK device definitions.

## 6. Demo status

| Area | Current status | Replacement seam |
|---|---|---|
| Layout document/tree | Demo model with commands and undo/redo | Android-compatible XML AST repository adapter |
| Design/Blueprint surface | Compose demo preview | Async Layoutlib renderer + Scene snapshot |
| Device picker | Local sample list | SDK device catalog/configuration adapter |
| Attributes | UI-local sample values | Attribute schema + document command adapter |
| Palette | Sample widget metadata | ViewHandler/widget metadata catalog |
| Color picker | Local HSV/HEX control | Keep as native UI; bind selected attribute command |
| XML editor | Fixed sample text | Incremental source editor / AST synchronization |

The UI should remain usable with the demo adapters while each backend is migrated independently.


## 7. Current Compose implementation

The current UI now uses the following seams:

- `EditorStateHolder`: a single UDF state owner for selection, device, orientation, night mode, zoom, document edits and bounded undo/redo.
- `LayoutDocument` / `LayoutNode`: immutable source hierarchy and attributes. The Component Tree and Attributes Inspector read this model; edits dispatch typed commands.
- `toDemoXml()`: generates the Code/Split sample from the same document tree, so model edits are reflected consistently. It is not a parser and does not write a project file.
- `SceneSnapshot`: geometry-only normalized bounds with hit testing. `toDemoSceneSnapshot()` is placeholder geometry only; it must be replaced by renderer-provided ViewInfo bounds.
- `DeviceMatrix`: selects sample phone, foldable and tablet profiles. These are UI presets, not yet loaded from the SDK device catalog.
- `ColorPickerDialog`: native Compose HSV/HEX picker that writes the selected node's `android:textColor` through an editor command.

The current canvas nodes are clickable and update Component Tree selection. The search dialog finds nodes by type, id and attribute text. The Code/Split surface is generated from the document model and remains marked Demo.

## 8. Remaining integration work

1. Replace the demo document provider with the Android XML AST repository and source synchronization.
2. Replace demo scene geometry with asynchronous renderer snapshots; include scene revision checks to reject stale results.
3. Connect ConstraintWidget controls to actual constraint attributes and implement anchor drag, snapping, bias, chains and dimension ratio editing.
4. Replace sample device profiles with SDK device definitions and real hardware configuration overrides.
5. Add drag/drop transactions, accessibility semantics, keyboard shortcuts and deterministic Compose UI tests.
6. Integrate device-art resources and the full skin composition pipeline only after the Android-compatible resource/artwork adapters are ready.


## 9. Workbench interaction additions

- The toolbar overflow menu now exposes **Inspect Layout** and **Search Components**.
- Layout Validation currently checks the demo tree for missing `android:layout_width` / `android:layout_height` and unresolved `TODO` values. Selecting an issue navigates to the component and opens the Attributes panel. This is intentionally a demo validator, not a replacement for Android Lint, resource linking or XML PSI diagnostics.
- The Attributes panel's Declared Attributes section now lists the selected node's complete attribute map, supports editing and removal, and offers a small insertion menu for common Android attributes. All changes flow through `EditorCommand.SetAttribute` and therefore participate in undo/redo.
- The XML serializer test now expects XML 1.0 escaping for `>` as `&gt;`; the previous assertion incorrectly expected the raw character.


## 10. Palette and device configuration demo behavior

- The Palette is a read-only catalog presentation backed by local demo metadata. Selecting a catalog row does not add a node to the document.
- Do not implement widget creation, Android View/Compose wrappers, reflection-based instantiation, or custom control packaging in this UI module. Those responsibilities are intentionally deferred to the migrated designer module integration.
- Device Matrix exposes local demo overrides for font scale, layout direction, night mode, locale and display cutout. These values are presentation state only until the SDK/device configuration adapter is integrated.
- Keep the catalog and device-override state behind replaceable data/provider boundaries when the real designer and SDK modules are migrated.


## 11. Reusable Compose control kit and tool-window behavior

The editor now has a reusable control package at `editor/controls`:

- `DesignerControlButton`: compact IDE action control with button semantics and selected/disabled states.
- `DesignerCatalogItem`: reusable catalog row for component metadata. It is presentation-only and does not insert or instantiate widgets.
- `DesignerPropertyControl`: common property editor supporting constrained dropdown values and free-form text values.

The left workbench area treats Palette and Component Tree as separate tool windows. Each window can be hidden from its title bar; a hidden window can be restored from the remaining window's restore control. When both are visible, they can be displayed as split windows or moved into a shared tab group. The split ratio and visibility/tab selection are saveable UI state.

This is an initial functional tool-window manager, not yet a complete IntelliJ docking implementation: drag-and-drop docking between arbitrary edges, floating windows, multi-group docking layouts, and persisted workspace profiles remain pending.
