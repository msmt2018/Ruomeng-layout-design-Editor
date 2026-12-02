plugins {
    id("ruomeng.android.library")
}

android {
    namespace = "com.intellij.psi.impl.xml"

    defaultConfig {
        minSdk = 23
    }

    sourceSets {
        getByName("main") {
            java.setSrcDirs(
                listOf(
                    fileTree("src") {
                        // Android consumes XML language/AST/PSI behavior, not IDE file-type
                        // registrations. FileType's icon contract is Swing-based, so the host
                        // creates XML PSI directly from XMLLanguage via PsiFileFactory.
                        exclude(
                            "com/intellij/codeInsight/daemon/impl/tagTreeHighlighting/XmlTagTreeHighlightingColors.java",
                            "com/intellij/xml/util/ColorMap.java",
                            "com/intellij/xml/util/ColorIconCache.java",
                            "com/intellij/xml/util/XmlIconProvider.java",
                            "com/intellij/ide/highlighter/XmlLikeFileType.java",
                            "com/intellij/ide/highlighter/XmlFileType.java",
                            "com/intellij/ide/highlighter/HtmlFileType.java",
                            "com/intellij/ide/highlighter/XHtmlFileType.java",
                            "com/intellij/ide/highlighter/DTDFileType.java",
                        )
                    },
                    fileTree("gen") {
                        // The generated IntelliJ icon class uses Swing IconManager; Android documentation
                        // renders the baseline status text without the desktop-only decorative icon.
                        exclude("com/intellij/xml/psi/impl/icons/XmlPsiImplIcons.java")
                    },
                )
            )
            kotlin.setSrcDirs(listOf("src", "gen"))
            resources.setSrcDirs(listOf("resources", "resources-gen"))
        }
    }
}

val intellijVersion = libs.versions.intellij.platform.get()

dependencies {
    api(project(":xml-psi-api"))
    implementation(project(":xml-parser"))
    implementation(project(":xml-syntax"))

    implementation(libs.intellij.platform.analysis)
    implementation(libs.intellij.platform.core)
    implementation(libs.intellij.platform.core.impl)
    implementation(libs.intellij.platform.project.model)
    implementation(libs.intellij.platform.editor.ui)
    implementation(libs.intellij.platform.util)
    implementation(libs.intellij.platform.util.multiplatform)
    implementation(libs.intellij.platform.util.base)
    implementation(libs.intellij.platform.syntax)
    implementation(libs.intellij.platform.syntax.psi)

    // Additional IntelliJ Platform implementation modules used by the upstream
    // intellij.xml.psi.impl sources.
    implementation("com.jetbrains.intellij.platform:project-model-impl:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:jps-model-serialization:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:util-jdom:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:util-xml-dom:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:concurrency:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:util-ui:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:ide-core:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:ide-core-impl:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:lang:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:lang-impl:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:markdown-utils:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:poly-symbols:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:poly-symbols-web:$intellijVersion")
    implementation("com.jetbrains.intellij.platform:ide-impl:$intellijVersion")
    implementation("com.jetbrains.intellij.regexp:regexp:$intellijVersion")
    implementation("xml-resolver:xml-resolver:1.2")
    implementation("com.fasterxml:aalto-xml:1.3.3")
    implementation(libs.stax.api)
    implementation(libs.woodstox.core)

    implementation(libs.jetbrains.annotations)
    implementation(libs.kotlinx.collections.immutable)
}
