# Layoutlib Host Renderer

This is the host-side execution module for the real `com.android.layoutlib.bridge.Bridge`.
It is a Kotlin/JVM module, not an Android library. Layoutlib renders through AWT
(`BufferedImage` / `Graphics2D`) and requires the platform-specific native and resource
payload from an installed Android SDK target. Do not add this module as an Android app
dependency or package its runtime artifacts into an APK.

## Actual rendering path

1. Resolve one installed Android platform and supply its build properties, fonts,
   native library directory, ICU data, hyphenation data, keyboard maps, and enum values.
2. Load the concrete `com.android.layoutlib.bridge.Bridge` from the Layoutlib runtime
   with the host's isolated classloader.
3. Initialize `LayoutlibHostRenderer` with the real Bridge.
4. Build a real `SessionParams` using the project's `ILayoutPullParser`,
   `HardwareConfig`, `RenderResources`, and `LayoutlibCallback`.
5. Call `render(params)`. The result contains PNG bytes copied from Layoutlib's
   `RecyclableImage`, plus flattened absolute pixel bounds copied from the real
   `ViewInfo` tree. The recyclable image and `RenderSession` are disposed before
   returning; no View, PSI, AWT, or Layoutlib object escapes in the frame payload.
6. Supply a `LayoutlibNodeIdResolver` backed by XML PSI cookies to obtain stable
   node IDs. The path-based resolver is only a deterministic fallback.
7. Close the renderer to dispose the Bridge.

The renderer intentionally does not manufacture a SessionParams object: resource
resolution, XML pull parsing, project callbacks, and Android platform selection must
come from the editor's real project model.

## Runtime constraints

The Android Compose surface is a client of the renderer, not its execution host.
The next integration step is a host process/service boundary that transports the PNG
frame and flattened node geometry to the Android UI. A raw `BufferedImage`,
Layoutlib class, PSI object, View object, or recyclable image must never cross into ART.

The runtime dependency versions are taken from the root version catalog:
`layoutlib-api` uses the Android tools API line, while `layoutlib`,
`layoutlib-runtime`, and `layoutlib-resources` use the Layoutlib runtime line.
