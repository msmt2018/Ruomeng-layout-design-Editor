plugins {
    id("ruomeng.android.library")
}

android {
    namespace = "com.zerostudio.androidfw"

    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 26
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
        externalNativeBuild {
            cmake {
                arguments += listOf(
                    "-DANDROID_STL=c++_shared",
                    "-DANDROIDFW_AOSP_DEPS_ROOT=${projectDir}/src/main/cpp/deps"
                )
                cppFlags += listOf("-std=gnu++23", "-fexceptions", "-frtti")
            }
        }
        consumerProguardFiles("consumer-rules.pro")
    }

    ndkVersion = "29.0.14206865"

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
    }
}
