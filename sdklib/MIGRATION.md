# sdklib migration

Exact copy of all 368 files from `source/sdklib/`, including production/test sources, SDK metadata, resources, schemas/build rules, notices, source.properties and tool metadata. The original source tree remains unchanged.

## Verified upstream dependency closure

The portable `tools.sdklib.core` target depends on:
- Android tools common
- device-validator / dvlib
- Layoutlib API
- repository
- Gson
- Apache HttpCore
- JAXB runtime
- Kotlin reflection and coroutines

The full published `sdklib` artifact additionally bundles SDK repository/addon/site/system-image schema-generated libraries and command-line manager components. The IDE-facing IML target also references IntelliJ Java/SDK and generated schema classes. The source BUILD file excludes the `tool/**` Java sources from the core target and compiles CLI tools as separate targets; preserve this distinction.

## Android compatibility findings

The production device model uses desktop AWT geometry types, including:
- `java.awt.Point` in `Meta.java`, `DeviceWriter.java` and `DeviceParser.java`
- `java.awt.Dimension` in `Device.java` and `DeviceScreenShape.kt`
- `java.awt.Shape`, `java.awt.geom.Area`, `Ellipse2D` and `Rectangle2D` in `DeviceScreenShape.kt`

These are not Android graphics APIs. The device geometry and screen-shape algorithms must be ported to Android-native `android.graphics.Point`, `PointF`, `RectF`, `Path` / `Region` or a portable geometry layer, with adapters at API boundaries where required. Preserve shape semantics, cutout geometry, device XML parsing and serialization; do not exclude these classes or replace them with fixed/default values.

## Android migration status

- [x] Copy all 368 upstream files and metadata unchanged.
- [ ] Resolve common, device-validator, Layoutlib API and repository dependencies.
- [ ] Reproduce XSD-generated SDK schema archives and their resource packaging.
- [ ] Separate SDK model/configuration APIs from CLI and IntelliJ-specific integration.
- [ ] Define Android Gradle source sets without excluding required core classes.
- [ ] Test SDK package metadata, device definitions, revision/configuration parsing and resource loading in Android Runtime.

Do not flatten the generated schema archives, discard platform/device data, or stub SDK APIs.
