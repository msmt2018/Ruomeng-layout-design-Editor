# Android module map

| Layer | Gradle projects | Responsibility |
|---|---|---|
| Application | `:app` | Android entry point and application wiring |
| Platform-neutral core | `:core:common`, `:core:geometry`, `:core:xml:document`, `:core:xml:parser`, `:core:xml:model`, `:core:transaction` | XML document semantics, parsing contracts, geometry, revisioning and transactions without Android UI dependencies |
| Layoutlib | `:layoutlib:api`, `:layoutlib:runtime` | Render protocol, Android runtime loading, actual layout execution and render-result ownership |
| Designer | `:designer:scene`, `:designer:interaction`, `:designer:surface` | Scene geometry, semantic input and Compose Surface |
| Editor | `:editor:xml` | XML editor/model synchronization |
| Android platform | `:platform:android`, `:platform:graphics` | ART, Android context/filesystem integration and Bitmap/ImageBitmap conversion |
| Compose UI | `:ui:theme`, `:ui:editor` | Material 3 theme and editor workspace |

## Dependency direction

Platform-neutral core modules must not depend on Android, Compose, IntelliJ Platform, Swing or AWT. Android modules may depend on core modules. Layoutlib runtime integration is isolated behind the render API so desktop-only Layoutlib dependencies cannot leak into Android runtime.

## Migration rule

Every migrated upstream file must be recorded with its source path, license, dependency closure, target module, migration disposition and test evidence. This module map is the initial Android placement, not permission to omit source modules or features.
