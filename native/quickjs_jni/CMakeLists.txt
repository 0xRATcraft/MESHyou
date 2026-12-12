cmake_minimum_required(VERSION 3.18)
project(quickjs_jni C)
set(CMAKE_C_STANDARD 11)
add_library(quickjs_jni SHARED
    ${CMAKE_CURRENT_SOURCE_DIR}/quickjs_jni.c
    ${QJS_DIR}/quickjs.c
    ${QJS_DIR}/libregexp.c
    ${QJS_DIR}/libunicode.c
    ${QJS_DIR}/cutils.c
    ${QJS_DIR}/xsum.c
)
target_include_directories(quickjs_jni PRIVATE ${QJS_DIR} ${CMAKE_CURRENT_SOURCE_DIR})
target_link_libraries(quickjs_jni log m)
