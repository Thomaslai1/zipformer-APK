cmake_minimum_required(VERSION 3.10.2)

project(zipformer_asr)

set(CMAKE_CXX_STANDARD 11)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

set(CPP_DIR ${CMAKE_SOURCE_DIR}/src/main/cpp)
set(THIRD_PARTY_DIR ${CPP_DIR}/third_party)

include_directories(
        ${CPP_DIR}
        ${CPP_DIR}/zipformer
        ${CPP_DIR}/zipformer/rknpu2
        ${CPP_DIR}/utils
        ${THIRD_PARTY_DIR}/timer
        ${THIRD_PARTY_DIR}/kaldi_native_fbank/include
        ${THIRD_PARTY_DIR}/libsndfile/include
)

add_library(rknn4j SHARED
        src/main/cpp/zipformer_jni.cc
        src/main/cpp/zipformer/zipformer_runner.cc
        src/main/cpp/zipformer/process.cc
        src/main/cpp/zipformer/rknpu2/zipformer.cc
        src/main/cpp/utils/audio_utils.c
        src/main/cpp/utils/file_utils.c
)

find_library(log-lib log)

target_link_libraries(rknn4j
        ${CMAKE_SOURCE_DIR}/src/main/jniLibs/${ANDROID_ABI}/librknnrt.so
        ${THIRD_PARTY_DIR}/kaldi_native_fbank/Android/${ANDROID_ABI}/libkaldi-native-fbank-core.a
        ${THIRD_PARTY_DIR}/libsndfile/Android/${ANDROID_ABI}/libsndfile.a
        ${log-lib}
)