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
