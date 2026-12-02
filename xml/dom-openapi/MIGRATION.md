# DOM OpenAPI Android migration

This module keeps the upstream DOM model, descriptors, converters, reflection metadata, and XML navigation/resolve contracts while separating desktop-only presentation code from the Android runtime.

- Java/Kotlin source root: `src/`
- Module resources: `resources/`
- Android namespace: `com.intellij.xml.dom`
- API dependencies: the migrated XML PSI and XML analysis API modules
- Desktop-only source excluded from the Android source set: `com.intellij.util.xml.ui/**` and `DomGotoRelatedItem`

## Android platform adaptations

- `ElementPresentation.getIcon()`, `DomFileDescription.getFileIcon()`, and DOM presentation metadata use Android `Drawable` instead of Swing `Icon`.
- `DomMetaData` retains writable/name metadata but does not implement IntelliJ's Swing-based `PsiPresentableMetaData`.
- `ResolvingElementQuickFix` retains the DOM mutation as a `LocalQuickFix`. Parent selection is delegated to an Android host through `setParentChooser`; the default selects the first valid parent when no host chooser is installed.

The excluded upstream Swing UI source remains in the repository for reference and is not deleted. It must be replaced by native Compose UI in the Android editor layer before DOM editor widgets are exposed to users. This Android adaptation is not binary-compatible with the desktop IntelliJ icon/UI contracts.
