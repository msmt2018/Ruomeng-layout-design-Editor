import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

plugins {
    id("ruomeng.android.compose.library")
}

val deviceArtAssetsDirectory = layout.buildDirectory.dir("generated/device-art-assets")
val copyDeviceArtAssets by tasks.registering(Sync::class) {
    from("../designer/artwork/resources/device-art-resources") {
        include(
            "pixel_9_pro_fold/**",
            "pixel_tablet/**",
            "tv_4k/**"
        )
    }
    into(deviceArtAssetsDirectory)
}

android {
    namespace = "com.zerostudio.designer.ui"

    sourceSets {
        getByName("main") {
            assets.srcDir(deviceArtAssetsDirectory.get().asFile)
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn(copyDeviceArtAssets)
}

val layoutlibHostArtifacts by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
    exclude(group = "com.google.errorprone", module = "error_prone_annotations")
    // These are already supplied by the Android/Kotlin dependency graph in Android variants.
    exclude(group = "org.jetbrains.kotlinx", module = "kotlinx-coroutines-core-jvm")
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib")
    exclude(group = "org.jetbrains", module = "annotations")
    exclude(group = "org.jspecify", module = "jspecify")
    exclude(group = "net.sf.kxml", module = "kxml2")
    exclude(group = "com.google.guava", module = "listenablefuture")
}

val sanitizedLayoutlibDirectory = layout.buildDirectory.dir("intermediates/layoutlib/sanitized")
val sanitizeLayoutlibArtifacts by tasks.registering {
    inputs.files(layoutlibHostArtifacts)
    outputs.dir(sanitizedLayoutlibDirectory)

    doLast {
        val outputDirectory = sanitizedLayoutlibDirectory.get().asFile
        outputDirectory.deleteRecursively()
        outputDirectory.mkdirs()

        layoutlibHostArtifacts.files
            .filter { it.isFile && it.extension.equals("jar", ignoreCase = true) }
            .sortedBy { it.name }
            .forEachIndexed { index, source ->
                val target = File(
                    outputDirectory,
                    "${source.nameWithoutExtension}-${index}-android.jar"
                )

                ZipInputStream(BufferedInputStream(FileInputStream(source))).use { input ->
                    ZipOutputStream(BufferedOutputStream(FileOutputStream(target))).use { output ->
                        while (true) {
                            val entry = input.nextEntry ?: break
                            val name = entry.name
                            val normalized = name.lowercase()
                            val desktopOnlyMetadata =
                                name == "module-info.class" ||
                                    name.endsWith("/module-info.class") ||
                                    name.startsWith("META-INF/versions/") ||
                                    name == "META-INF/MANIFEST.MF" ||
                                    normalized.endsWith(".sf") ||
                                    normalized.endsWith(".rsa") ||
                                    normalized.endsWith(".dsa")
                            val embeddedErrorProne = name.startsWith(
                                "com/google/errorprone/annotations/"
                            )

                            if (entry.isDirectory || desktopOnlyMetadata || embeddedErrorProne) {
                                continue
                            }

                            output.putNextEntry(ZipEntry(name))
                            input.copyTo(output)
                            output.closeEntry()
                        }
                    }
                }
            }
    }
}

val sanitizedLayoutlibJars = files(
    provider {
        fileTree(sanitizedLayoutlibDirectory.get().asFile) {
            include("*.jar")
        }
    }
).builtBy(sanitizeLayoutlibArtifacts)

dependencies {
    // Keep all Layoutlib host artifacts in an isolated configuration so every JAR can be
    // normalized before AGP/D8 sees it. Do not put raw host JARs on the Android classpath.
    layoutlibHostArtifacts(libs.android.tools.layoutlib)
    layoutlibHostArtifacts(libs.android.tools.layoutlib.api)
    layoutlibHostArtifacts(libs.android.tools.layoutlib.resources)
    layoutlibHostArtifacts(libs.android.tools.layoutlib.runtime)
    layoutlibHostArtifacts(libs.android.tools.sdk.common)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kxml2)

    // Layoutlib is a host-JVM renderer (AWT/host natives), not an Android runtime dependency.
    // Keep it available to compile the integration seam, but do not feed its host bytecode to D8.
    compileOnly(sanitizedLayoutlibJars)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
