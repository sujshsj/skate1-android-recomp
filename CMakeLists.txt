# skate1 - ReXGlue Recompiled Project
#
# SDK boilerplate lives in generated/rexglue.cmake.

cmake_minimum_required(VERSION 3.25)
project(skate1 LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 23)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

include(generated/rexglue.cmake)

# Sources
set(SKATE1_SOURCES
    src/main.cpp
)

if(ANDROID)
    # Android: the game is libmain.so, which SDL3's activity loads and starts through SDL_main.
    add_library(skate1 SHARED ${SKATE1_SOURCES})
    set_target_properties(skate1 PROPERTIES OUTPUT_NAME main)
elseif(WIN32)
    add_executable(skate1 WIN32 ${SKATE1_SOURCES})
else()
    add_executable(skate1 ${SKATE1_SOURCES})
endif()

rexglue_setup_target(skate1 GPU_PLUGINS xenos)
