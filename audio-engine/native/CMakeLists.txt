cmake_minimum_required(VERSION 3.20)
project(cinebeat_audio_dsp VERSION 0.1.0 LANGUAGES CXX)

add_library(cinebeat_audio_dsp STATIC src/audio_dsp.cpp)
target_include_directories(cinebeat_audio_dsp PUBLIC
    $<BUILD_INTERFACE:${CMAKE_CURRENT_SOURCE_DIR}/include>
)
target_compile_features(cinebeat_audio_dsp PUBLIC cxx_std_17)
set_target_properties(cinebeat_audio_dsp PROPERTIES
    CXX_EXTENSIONS OFF
    POSITION_INDEPENDENT_CODE ON
)
if(CMAKE_CXX_COMPILER_ID MATCHES "Clang|GNU")
    target_compile_options(cinebeat_audio_dsp PRIVATE
        -Wall -Wextra -Wpedantic -Wconversion -Wsign-conversion
    )
endif()
include(CTest)
if(BUILD_TESTING)
    add_executable(cinebeat_audio_dsp_tests tests/audio_dsp_test.cpp)
    target_link_libraries(cinebeat_audio_dsp_tests PRIVATE cinebeat_audio_dsp)
    add_test(NAME cinebeat_audio_dsp_tests COMMAND cinebeat_audio_dsp_tests)
endif()
