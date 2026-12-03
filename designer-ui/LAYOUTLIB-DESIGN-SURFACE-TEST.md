# Device-art XML Design Surface test

The Design Surface test has exactly two runtime targets:

1. Inflate the compiled source resource `res/layout/activity_designer.xml` with Android's real `LayoutInflater` into an Android `View` hierarchy. The XML is not parsed and reconstructed as Compose widgets.
2. Composite that live Android View hierarchy into the official Android Studio device artwork using the screen rectangle read from each original `layout` descriptor.

## Device profiles

| Device | Artwork | Screen rectangle from official descriptor | Runtime configuration |
|---|---|---:|---:|
| Pixel Tablet | `pixel_tablet` | 2560 × 1600 at (119, 117), outer canvas 2798 × 1837 | 1280 × 800 dp, 320 dpi |
| Pixel 9 Pro Fold (unfolded) | `pixel_9_pro_fold/default` | 2076 × 2152 at (62, 62), outer canvas 2204 × 2274 | 1038 × 1076 dp, 320 dpi |
| Android TV 4K | `tv_4k` | 3840 × 2160 at (39, 33), outer canvas 3912 × 2356 | 1920 × 1080 dp, 320 dpi |

The device artwork is consumed directly from `designer/artwork/resources`; Gradle packages only these three device folders and the shared `device-art.xml`. The `layout` descriptor is read at runtime, so screen offsets and dimensions are not re-created as approximate Compose constants.

The XML View is inflated using a per-device `Configuration` and density, laid out at the target display resolution, then scaled into the descriptor's screen rectangle. The artwork back layer is drawn first, the live Android View hierarchy second, and the mask/foreground layer last.

## Layoutlib dependency boundary

The four Layoutlib artifacts remain on the local JVM test classpath to keep their dependency-resolution experiment separate. They are not packaged into the Android runtime. This Demo's XML rendering is real Android framework View inflation and rendering, not a Layoutlib Bridge render session.

## Instrumentation coverage

- `sourceXmlInflatesIntoNativeAndroidViewHierarchy` verifies that the actual compiled XML creates the expected Android Views.
- `officialDeviceArtDescriptorsAndLayersArePackaged` verifies the three official descriptors and their artwork layers are available in the APK.
