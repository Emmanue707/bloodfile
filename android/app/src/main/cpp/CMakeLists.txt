cmake_minimum_required(VERSION 3.22.1)
project(bloodfile_jni)

add_library(bloodfile_core SHARED IMPORTED)
set_target_properties(bloodfile_core PROPERTIES
    IMPORTED_LOCATION "${CMAKE_CURRENT_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}/libbloodfile_core.so")

add_library(bloodfile_jni SHARED bloodfile_jni.c)

target_include_directories(bloodfile_jni PRIVATE
    "${CMAKE_CURRENT_SOURCE_DIR}/../../../../../core/include")

find_library(log-lib log)

target_link_libraries(bloodfile_jni bloodfile_core ${log-lib})