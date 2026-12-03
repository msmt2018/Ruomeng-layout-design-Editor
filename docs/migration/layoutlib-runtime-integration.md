# Layoutlib runtime dependency and integration notes

## Google-published artifacts

The version catalog defines these artifacts under the `com.android.tools.layoutlib` group:

| Catalog alias | Maven artifact | Version line | Responsibility |
| --- | --- | --- | --- |
| `android-tools-layoutlib-api` | `layoutlib-api` | Android tools line (`32.6.0-alpha07`) | Host/guest API contracts |
| `android-tools-layoutlib` | `layoutlib` | Layoutlib runtime line (`17.0.4`) | Layout rendering implementation, including Bridge |
| `android-tools-layoutlib-runtime` | `layoutlib-runtime` | Layoutlib runtime line (`17.0.4`) | Native runtime payload |
| `android-tools-layoutlib-resources` | `layoutlib-resources` | Layoutlib runtime line (`17.0.4`) | Runtime resource payload |

The API and runtime version numbers are intentionally independent. Do not force the API artifact to share the runtime artifact's version just because both are published by Google.

## Bridge entry point

The upstream implementation exposes `com.android.layoutlib.bridge.Bridge`. The integration must preserve its real lifecycle: initialize with the appropriate `Bridge` initialization parameters, create a `RenderSession` using the project/resource/framework context, retrieve the rendered image and result metadata, then dispose the session and bridge resources.

The existing Android Studio implementation in the upstream source tree remains the reference for API contract and classloader requirements. Avoid writing a parallel fake Bridge or reducing a render session to a placeholder bitmap.

## Execution boundary

These artifacts are host-side rendering technology, not Android UI widgets. Their rendering environment depends on a compatible JVM runtime and the Layoutlib native/resource payload. A dependency declaration alone does not establish that the code can execute inside Android ART or be packaged safely in the app process.

The application should therefore keep editor UI and host rendering concerns behind a defined boundary. Validate the actual deployment model (host JVM/service or a proven compatible Android port) before wiring these runtime artifacts into the Android application dependency graph. The Gradle catalog declarations are reusable coordinates; they do not imply runtime compatibility.

## Next integration gates

1. Resolve exact transitive dependencies and the required native/resource payload for the selected Layoutlib release.
2. Implement a real bridge bootstrap using the upstream classloader and target SDK conventions.
3. Add an end-to-end render test that creates a session and validates a non-empty image/result.
4. Test disposal and repeated render cycles for native memory/resource leaks.
5. Only then connect the render executor to the Compose designer canvas.
