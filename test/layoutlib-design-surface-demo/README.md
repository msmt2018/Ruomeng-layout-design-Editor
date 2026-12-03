# Layoutlib Design Surface Demo

An isolated Android Gradle Compose library for iterating on the Layout Editor design surface. It is included in the root build under `:test/` and is not wired into the production app.

## Current capabilities

- Phone viewport with fit-to-view, zoom controls, and pointer panning.
- Tap-to-select nodes with z-index-aware hit testing and selected bounds.
- Platform-independent Scene interaction state for additive selection, hover state, and reverse-direction marquee selection.
- Immutable `DesignSurfaceSnapshot` and `DesignSurfaceNode` inputs.
- Android `Bitmap` to `ImageBitmap` adapter with explicit bitmap ownership semantics.
- Optional renderer `ImageBitmap` plus device frame back/front layers.
- Screen-local node coordinates mapped into device-frame coordinates for rendering and hit testing.
- Compact inspector readout with selected-node properties.
- Unit tests for hit testing, transform round trips, duplicate IDs, device-frame geometry, selection toggling, and marquee intersection.

## Renderer boundary

`LayoutlibDesignSurfaceDemo` does not own XML parsing or invoke Layoutlib. A renderer adapter should publish:

1. Rendered screen frame as an `ImageBitmap`, or adapt an Android `Bitmap` with `designSurfaceSnapshotFromBitmap`.
2. Screen dimensions in renderer pixels.
3. Stable node IDs, parent IDs, z-order, screen-local bounds, and inspectable properties.
4. Optional device-frame dimensions, screen bounds, and back/front shell images.

The bitmap adapter wraps rather than copies the Android bitmap. The renderer must not recycle or mutate that bitmap while the surface displays its snapshot. The back image is drawn behind the rendered screen; the front image is drawn above it for glass and cut-out details. Device-frame geometry uses frame-pixel coordinates; node bounds remain screen-local. This keeps the Compose surface independent from Layoutlib execution, PSI, Swing, and AWT. The preview scene remains synthetic and is not evidence of Android XML rendering.

## Build and test

```shell
./gradlew :test:layoutlib-design-surface-demo:testDebugUnitTest
./gradlew :test:layoutlib-design-surface-demo:assembleDebug
```

The production app does not depend on this demo module.
