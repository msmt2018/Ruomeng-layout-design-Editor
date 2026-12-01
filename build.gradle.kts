import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.plugins.JavaPluginExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

allprojects {
    group = "com.zerostudio.idea.designer"
    version = providers.gradleProperty("projectVersion").orElse("0.1.0-dev").get()
}

val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")

val jvmOnlyModules = setOf(
    ":core:common", ":core:geometry", ":core:xml:document",
    ":core:xml:parser", ":core:xml:model", ":core:transaction",
    ":layoutlib:api", ":designer:scene", ":designer:interaction"
)
val androidLibraryModules = setOf(
    ":layoutlib:runtime", ":platform:android", ":platform:graphics",
    ":designer:surface", ":editor:xml", ":ui:theme", ":ui:editor"
)
val composeModules = setOf(":designer:surface", ":platform:graphics", ":ui:theme", ":ui:editor")
val apiModuleDependencies = mapOf(
    ":core:xml:document" to listOf(":core:common"),
    ":core:xml:parser" to listOf(":core:xml:document"),
    ":core:transaction" to listOf(":core:common", ":core:xml:document"),
    ":layoutlib:api" to listOf(":core:common"),
    ":designer:scene" to listOf(":core:geometry", ":layoutlib:api"),
    ":designer:interaction" to listOf(":core:geometry", ":designer:scene"),
    ":designer:surface" to listOf(":layoutlib:api", ":designer:scene", ":designer:interaction"),
    ":ui:editor" to listOf(":designer:surface"),
    ":editor:xml" to listOf(
        ":core:common",
        ":core:xml:document",
        ":core:xml:parser",
        ":core:xml:model",
        ":core:transaction"
    )
)

val moduleDependencies = mapOf(
    ":core:geometry" to listOf(":core:common"),
    ":core:xml:document" to listOf(":core:common"),
    ":core:xml:parser" to listOf(":core:xml:document"),
    ":core:xml:model" to listOf(":core:xml:document", ":core:geometry", ":core:xml:parser"),
    ":core:transaction" to listOf(":core:common", ":core:xml:document"),
    ":layoutlib:api" to listOf(":core:common", ":core:geometry", ":core:xml:document"),
    ":layoutlib:runtime" to listOf(":layoutlib:api", ":platform:android", ":platform:graphics"),
    ":platform:android" to listOf(":core:common", ":core:xml:document"),
    ":platform:graphics" to listOf(":core:geometry", ":layoutlib:api"),
    ":designer:scene" to listOf(":core:xml:model"),
    ":designer:interaction" to listOf(":core:xml:model", ":core:transaction"),
    ":designer:surface" to listOf(":platform:graphics"),
    ":editor:xml" to listOf(":platform:android"),
    ":ui:editor" to listOf(":editor:xml", ":ui:theme", ":core:xml:model"),
    ":app" to listOf(":ui:editor", ":ui:theme")
)

subprojects {
    if (path == ":app") {
        pluginManager.apply("com.android.application")
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        extensions.configure<ApplicationExtension> {
            namespace = "com.zerostudio.idea.designer.app"
            compileSdk {
                version = release(37) { minorApiLevel = 1 }
            }
            defaultConfig {
                applicationId = "com.zerostudio.idea.designer"
                minSdk = 26
                targetSdk = 36
                versionCode = 1
                versionName = project.version.toString()
                testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            }
            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }
            buildFeatures {
                compose = true
                buildConfig = true
            }
            packaging {
                resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/DEPENDENCIES")
            }
        }
        dependencies.add("implementation", catalog.findLibrary("androidx-activity-compose").get())
        dependencies.add("implementation", dependencies.platform(catalog.findLibrary("androidx-compose-bom").get()))
        dependencies.add("implementation", catalog.findLibrary("androidx-compose-ui").get())
        dependencies.add("implementation", catalog.findLibrary("androidx-compose-material3").get())
        dependencies.add("testImplementation", catalog.findLibrary("junit").get())
        dependencies.add("androidTestImplementation", dependencies.platform(catalog.findLibrary("androidx-compose-bom").get()))
        dependencies.add("androidTestImplementation", catalog.findLibrary("androidx-test-ext-junit").get())
        dependencies.add("androidTestImplementation", catalog.findLibrary("androidx-test-espresso-core").get())
        dependencies.add("androidTestImplementation", catalog.findLibrary("androidx-compose-ui-test-junit4").get())
        dependencies.add("debugImplementation", dependencies.platform(catalog.findLibrary("androidx-compose-bom").get()))
        dependencies.add("debugImplementation", catalog.findLibrary("androidx-compose-ui-test-manifest").get())
    } else if (path in jvmOnlyModules) {
        pluginManager.apply("java-library")
        pluginManager.apply("org.jetbrains.kotlin.jvm")
        extensions.configure<KotlinJvmProjectExtension> {
            jvmToolchain(21)
            compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
        }
        extensions.configure<JavaPluginExtension> {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }
        dependencies.add("testImplementation", catalog.findLibrary("kotlin-test-junit").get())
        dependencies.add("testImplementation", catalog.findLibrary("junit").get())
        tasks.withType<Test>().configureEach { useJUnit() }
    } else if (path in androidLibraryModules) {
        pluginManager.apply("com.android.library")
        if (path in composeModules) pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        extensions.configure<LibraryExtension> {
            namespace = "com.zerostudio.idea.designer." + path.removePrefix(":").replace(':', '.')
            compileSdk {
                version = release(37) { minorApiLevel = 1 }
            }
            defaultConfig { minSdk = 26 }
            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }
            if (path in composeModules) buildFeatures.compose = true
        }
        if (path == ":layoutlib:runtime") {
            dependencies.add("implementation", catalog.findLibrary("kotlinx-coroutines-core").get())
            dependencies.add("testImplementation", catalog.findLibrary("kotlinx-coroutines-test").get())
            dependencies.add("testImplementation", catalog.findLibrary("junit").get())
        }
        if (path == ":editor:xml") {
            dependencies.add("api", catalog.findLibrary("kotlinx-coroutines-core").get())
            dependencies.add("testImplementation", catalog.findLibrary("kotlinx-coroutines-test").get())
            dependencies.add("testImplementation", catalog.findLibrary("junit").get())
        }
        if (path in composeModules) {
            val composeBom = dependencies.platform(catalog.findLibrary("androidx-compose-bom").get())
            if (path == ":designer:surface") {
                dependencies.add("api", composeBom)
                dependencies.add("api", catalog.findLibrary("androidx-compose-ui").get())
            } else {
                dependencies.add("implementation", composeBom)
                dependencies.add("implementation", catalog.findLibrary("androidx-compose-ui").get())
            }
            dependencies.add("implementation", catalog.findLibrary("androidx-compose-ui-graphics").get())
            dependencies.add("implementation", catalog.findLibrary("androidx-compose-foundation").get())
            dependencies.add("implementation", catalog.findLibrary("androidx-compose-material3").get())
            dependencies.add("implementation", catalog.findLibrary("androidx-compose-ui-tooling-preview").get())
            dependencies.add("debugImplementation", catalog.findLibrary("androidx-compose-ui-tooling").get())
        }
    }

    apiModuleDependencies[path].orEmpty().forEach { dependencyPath ->
        dependencies.add("api", rootProject.project(dependencyPath))
    }
    moduleDependencies[path].orEmpty().forEach { dependencyPath ->
        dependencies.add("implementation", rootProject.project(dependencyPath))
    }

    tasks.withType<KotlinCompile>().configureEach {
        compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
    }
    tasks.withType<JavaCompile>().configureEach {
        sourceCompatibility = JavaVersion.VERSION_17.toString()
        targetCompatibility = JavaVersion.VERSION_17.toString()
    }
}
