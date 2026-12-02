# Designer UI implementation

## Current implementation boundary

The library exposes `com.zerostudio.designer.ui.LayoutEditor()`. The host Activity should only install this composable with `setContent`; it must not own editor layout or panel state.

### Implemented directly in Compose

- Adaptive workbench: compact phone layout with a canvas and switchable lower tool panel; medium/expanded layouts with docked Palette/Component Tree, central surface, and Attributes Inspector.
- Project tabs, device/API selector, orientation and theme controls, Design/Split/Code editor modes.
- Design, Blueprint, combined preview and 3D hierarchy presentation modes.
- Resizable side-panel dividers on larger windows.
- Read-only Demo Palette search/categories; selectable component tree.
- Expandable Declared Attributes, Layout, Common Attributes and All Attributes sections; inspector search filters declared keys/values.
- Typed dropdown editors for visibility, gravity, layout dimensions and ConstraintLayout bias values; free-form fields remain available for other attributes.
- Constraint widget presentation and editable demo attribute values. Anchor-to-document binding remains pending.
- HSV color picker with live preview and HEX output.
- Device matrix and XML source demo panels.

### Explicit demo adapters

The canvas, preview device frame, component hierarchy, XML source, device list and attribute metadata are sample data. They are intentionally local to the UI layer and do not claim to render a real Android project. Replace these demo providers with adapters to the migrated Designer / Layoutlib / XML resource modules when those are available.

Recommended future seams:

- `PreviewContentProvider`: returns render frames and preview configuration.
- `LayoutDocumentRepository`: supplies the XML/AST-backed node tree and source ranges.
- `EditorCommandDispatcher`: applies atomic edits and exposes undo/redo.
- `DeviceCatalog`: supplies SDK device profiles and hardware configuration.
- `AttributeSchemaProvider`: resolves widget-specific declared/common/all attributes.

Do not make the Compose workbench depend directly on IntelliJ PSI, Swing, Layoutlib render sessions or IDE classes. Keep those behind platform-neutral interfaces and Android-compatible adapters.

## Visual and adaptive rules

Colors and compact typography are centralized in `DesignerDesignTokens`. The workbench uses app-window width rather than physical device identity: compact below 600dp, medium below 840dp, and expanded at/above 840dp. These are initial workbench breakpoints and should be calibrated against the supplied reference images on real devices.

## Reference basis

- Repository `docs/UI-pages/ui.md` and the supplied twelve-panel reference montage.
- Android Developers: [Layout Editor](https://developer.android.com/studio/views/layout-editor) for Palette, Component Tree, Toolbar, Design/Blueprint, Attributes, Code/Split/Design and zoom/pan behavior.
- Android Developers: [Window size classes](https://developer.android.com/develop/ui/views/layout/use-window-size-classes) and [adaptive apps](https://developer.android.com/develop/adaptive-apps/guides/get-started-with-adaptive-apps) for app-window-based adaptive layout decisions.
