# Layoutlib Design Surface Demo

An isolated Android Gradle Compose library for iterating on the Layout Editor design surface. It is included in the root build under `:test/` and is not wired into the production app.

## Current capabilities

- Phone-sized viewport with fit-to-view, zoom controls, and pointer panning.
- Tap-to-select nodes with z-index-aware hit testing and selected bounds.
- Immutable `DesignSurfaceSnapshot` and `DesignSurfaceNode` inputs.
- Optional `ImageBitmap` frame supplied by a renderer adapter; geometry placeholders are drawn when no frame is available.
- Coordinate conversion between surface space and renderer pixel space.
- Compact inspector readout with selected-node properties.
- Unit tests for hit testing, stable node lookup, transform round trips, and invalid duplicate IDs.

## Renderer boundary

`LayoutlibDesignSurfaceDemo` does not own XML parsing or invoke Layoutlib. A renderer adapter should publish a snapshot containing:

1. Rendered frame as an `ImageBitmap` (optional during layout/preview failures).
2. Scene dimensions in renderer pixels.
3. Stable node IDs, parent IDs, z-order, bounds, and inspectable properties.

This keeps the Compose surface independent from Layoutlib execution, PSI, Swing, and AWT. The current preview scene remains synthetic; it is not evidence of Android XML rendering.

## Build and test

```shell
./gradlew :test:layoutlib-design-surface-demo:testDebugUnitTest
./gradlew :test:layoutlib-design-surface-demo:assembleDebug
```

The module is also included in the Android CI workflow. The production app does not depend on it.
