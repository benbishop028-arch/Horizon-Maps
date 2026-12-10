cmake_minimum_required(VERSION 3.22.1)
project(landmarklayer CXX)
# A tiny bridge so the MapLibre test map can draw the 3D landmarks inside the map itself (MapLibre's "custom layer"), see landmark_layer.cpp.
add_library(landmarklayer SHARED landmark_layer.cpp)
target_compile_options(landmarklayer PRIVATE -O2 -fvisibility=hidden)
# 16 KB memory pages (Google Play requires it)
target_link_options(landmarklayer PRIVATE "-Wl,-z,max-page-size=16384")
target_link_libraries(landmarklayer log)
