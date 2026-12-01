cmake_minimum_required(VERSION 3.22.1)
project(androidfw LANGUAGES C CXX)

if(NOT ANDROID)
    message(FATAL_ERROR "androidfw is an Android-only native library; configure it with the Android NDK toolchain.")
endif()

set(CMAKE_CXX_STANDARD 23)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS ON)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)

set(ANDROIDFW_ROOT "${CMAKE_CURRENT_LIST_DIR}")
set(ANDROIDFW_DEPS_ROOT "${ANDROIDFW_AOSP_DEPS_ROOT}")

if(NOT IS_DIRECTORY "${ANDROIDFW_DEPS_ROOT}/include")
    message(FATAL_ERROR
        "Missing AOSP native dependency headers: ${ANDROIDFW_DEPS_ROOT}/include. "
        "Populate androidfw/src/main/cpp/deps from matching AOSP dependency revisions; "
        "do not replace these dependencies with stubs.")
endif()
if(NOT IS_DIRECTORY "${ANDROIDFW_DEPS_ROOT}/generated/include")
    message(FATAL_ERROR
        "Missing generated AOSP headers: ${ANDROIDFW_DEPS_ROOT}/generated/include. "
        "Generate the aconfig and platform headers required by frameworks/base/libandroidfw.")
endif()

set(ANDROIDFW_PRODUCTION_SOURCES
    ApkAssets.cpp
    ApkParsing.cpp
    Asset.cpp
    AssetDir.cpp
    AssetManager.cpp
    AssetManager2.cpp
    AssetsProvider.cpp
    AttributeResolution.cpp
    BigBuffer.cpp
    BigBufferStream.cpp
    ChunkIterator.cpp
    ConfigDescription.cpp
    FileStream.cpp
    Idmap.cpp
    LoadedArsc.cpp
    Locale.cpp
    LocaleData.cpp
    LocaleDataLookup.cpp
    misc.cpp
    NinePatch.cpp
    ObbFile.cpp
    PosixUtils.cpp
    Png.cpp
    PngChunkFilter.cpp
    PngCrunch.cpp
    ResourceTimer.cpp
    ResourceTypes.cpp
    ResourceUtils.cpp
    StreamingZipInflater.cpp
    StringPool.cpp
    TypeWrappers.cpp
    Util.cpp
    ZipFileRO.cpp
    ZipUtils.cpp
    BackupData.cpp
    BackupHelpers.cpp
    CursorWindow.cpp
)

foreach(source IN LISTS ANDROIDFW_PRODUCTION_SOURCES)
    if(NOT EXISTS "${ANDROIDFW_ROOT}/${source}")
        message(FATAL_ERROR "Missing upstream androidfw production source: ${source}")
    endif()
endforeach()

set(ANDROIDFW_AOSP_SHARED_LIBS base binder libcutils incfs utils)
set(ANDROIDFW_AOSP_STATIC_LIBS incfs-utils ziparchive_for_incfs png backup_flags_cc_lib)
foreach(lib IN LISTS ANDROIDFW_AOSP_SHARED_LIBS)
    if(NOT EXISTS "${ANDROIDFW_DEPS_ROOT}/lib/${ANDROID_ABI}/lib${lib}.so")
        message(FATAL_ERROR
            "Missing AOSP shared dependency lib${lib}.so for ${ANDROID_ABI} under "
            "${ANDROIDFW_DEPS_ROOT}/lib/${ANDROID_ABI}.")
    endif()
endforeach()
foreach(lib IN LISTS ANDROIDFW_AOSP_STATIC_LIBS)
    if(NOT EXISTS "${ANDROIDFW_DEPS_ROOT}/lib/${ANDROID_ABI}/lib${lib}.a")
        message(FATAL_ERROR
            "Missing AOSP static dependency lib${lib}.a for ${ANDROID_ABI} under "
            "${ANDROIDFW_DEPS_ROOT}/lib/${ANDROID_ABI}.")
    endif()
endforeach()

find_library(ANDROID_LOG_LIBRARY log REQUIRED)
find_library(ANDROID_Z_LIBRARY z REQUIRED)

add_library(androidfw_pathutils STATIC PathUtils.cpp)
target_include_directories(androidfw_pathutils PUBLIC
    "${ANDROIDFW_ROOT}/include"
    "${ANDROIDFW_ROOT}/include_pathutils"
    "${ANDROIDFW_DEPS_ROOT}/include"
    "${ANDROIDFW_DEPS_ROOT}/generated/include"
)
target_link_libraries(androidfw_pathutils PUBLIC
    "${ANDROIDFW_DEPS_ROOT}/lib/${ANDROID_ABI}/libutils.so"
)

add_library(androidfw SHARED ${ANDROIDFW_PRODUCTION_SOURCES})
target_include_directories(androidfw PUBLIC
    "${ANDROIDFW_ROOT}/include"
    "${ANDROIDFW_ROOT}/include_pathutils"
    "${ANDROIDFW_DEPS_ROOT}/include"
    "${ANDROIDFW_DEPS_ROOT}/generated/include"
)
target_compile_options(androidfw PRIVATE -Werror -Wunreachable-code)
target_link_libraries(androidfw PRIVATE
    androidfw_pathutils
    "${ANDROIDFW_DEPS_ROOT}/lib/${ANDROID_ABI}/libincfs-utils.a"
    "${ANDROIDFW_DEPS_ROOT}/lib/${ANDROID_ABI}/libziparchive_for_incfs.a"
    "${ANDROIDFW_DEPS_ROOT}/lib/${ANDROID_ABI}/libpng.a"
    "${ANDROIDFW_DEPS_ROOT}/lib/${ANDROID_ABI}/libbackup_flags_cc_lib.a"
    "${ANDROIDFW_DEPS_ROOT}/lib/${ANDROID_ABI}/libbase.so"
    "${ANDROIDFW_DEPS_ROOT}/lib/${ANDROID_ABI}/libbinder.so"
    "${ANDROIDFW_DEPS_ROOT}/lib/${ANDROID_ABI}/libcutils.so"
    "${ANDROIDFW_DEPS_ROOT}/lib/${ANDROID_ABI}/libincfs.so"
    "${ANDROIDFW_DEPS_ROOT}/lib/${ANDROID_ABI}/libutils.so"
    ${ANDROID_LOG_LIBRARY}
    ${ANDROID_Z_LIBRARY}
)
