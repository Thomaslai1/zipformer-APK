#include <jni.h>

#include <mutex>
#include <sstream>
#include <string>

#include "zipformer/zipformer_runner.h"

static std::mutex g_runner_mutex;
static ZipformerRunner g_runner;

static std::string JStringToString(JNIEnv* env, jstring value) {
    if (value == nullptr) {
        return "";
    }

    const char* chars = env->GetStringUTFChars(value, nullptr);
    std::string result = chars ? chars : "";
    env->ReleaseStringUTFChars(value, chars);
    return result;
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_rockchip_gpadc_demo_zipformer_ZipformerWrapper_nativeInit(
        JNIEnv* env,
        jobject thiz,
        jstring encoder_path,
        jstring decoder_path,
        jstring joiner_path,
        jstring vocab_path) {
    std::lock_guard<std::mutex> lock(g_runner_mutex);

    std::string encoder = JStringToString(env, encoder_path);
    std::string decoder = JStringToString(env, decoder_path);
    std::string joiner = JStringToString(env, joiner_path);
    std::string vocab = JStringToString(env, vocab_path);

    return g_runner.Init(
            encoder.c_str(),
            decoder.c_str(),
            joiner.c_str(),
            vocab.c_str());
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_rockchip_gpadc_demo_zipformer_ZipformerWrapper_nativeRecognizeFile(
        JNIEnv* env,
        jobject thiz,
        jstring wav_path) {
    std::lock_guard<std::mutex> lock(g_runner_mutex);

    std::string wav = JStringToString(env, wav_path);
    std::string result;

    int ret = g_runner.RecognizeWav(wav.c_str(), &result);
    if (ret != 0) {
        std::ostringstream oss;
        oss << "ERROR: recognize failed, ret=" << ret
            << ", message=" << g_runner.LastError();
        return env->NewStringUTF(oss.str().c_str());
    }

    return env->NewStringUTF(result.c_str());
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_rockchip_gpadc_demo_zipformer_ZipformerWrapper_nativeLastError(
        JNIEnv* env,
        jobject thiz) {
    std::lock_guard<std::mutex> lock(g_runner_mutex);
    return env->NewStringUTF(g_runner.LastError().c_str());
}

extern "C"
JNIEXPORT void JNICALL
Java_com_rockchip_gpadc_demo_zipformer_ZipformerWrapper_nativeRelease(
        JNIEnv* env,
        jobject thiz) {
    std::lock_guard<std::mutex> lock(g_runner_mutex);
    g_runner.Release();
}