# Layoutlib Design Surface Demo

An isolated Android Gradle library demonstrating the Compose-side design surface contract for the Layout Editor. It lives under `test/` intentionally and is not wired into the production app.

## Scope

- A phone-shaped preview viewport with a simple synthetic scene.
- Tap-to-select scene nodes, selected-node bounds, and a compact inspector readout.
- Zoom controls and draggable viewport panning.
- Scene geometry is kept separate from source document structure.
- Uses Compose Canvas only; does not depend on IntelliJ Platform, PSI, Swing, AWT, or a real Layoutlib render session.

This is a UI/interaction demo, not an Android XML renderer. The synthetic scene is placeholder geometry and should later be replaced with immutable render snapshots from an asynchronous Layoutlib adapter.

## Module

The module is included as `:test:layoutlib-design-surface-demo` in the root Gradle settings. Build it with:

```shell
./gradlew :test:layoutlib-design-surface-demo:assembleDebug
./gradlew :test:layoutlib-design-surface-demo:testDebugUnitTest
```

The host app may opt into the demo by adding a dependency on this module and displaying `LayoutlibDesignSurfaceDemo()`; it is intentionally not added to the app by default.
