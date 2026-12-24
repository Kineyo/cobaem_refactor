#include <jni.h>
#include <string>
#include <algorithm>
#include <cstdlib>
#include <cmath>
#include <random>

namespace {

std::string eval_archetype_internal(int empatia, int justicia, int bienestar) {
    int max_val = std::max({empatia, justicia, bienestar});
    int min_val = std::min({empatia, justicia, bienestar});
    if (max_val - min_val <= 10) {
        return "Equilibrado";
    }
    if (empatia >= justicia && empatia >= bienestar) {
        return (justicia >= bienestar) ? "Mediador" : "Protector";
    }
    if (justicia >= empatia && justicia >= bienestar) {
        return "Justiciero";
    }
    return "Pragmático";
}

uint32_t next_seed(uint32_t state) {
    state ^= state << 13;
    state ^= state >> 17;
    state ^= state << 5;
    return state;
}

} // namespace

extern "C" {

JNIEXPORT jstring JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeCoreInfo(
    JNIEnv* env,
    jobject /* thiz */
) {
    const char* info = "C++17 NDK Core + Lua 5.4 mini-tasks (API 21+, arm64-v8a / armeabi-v7a)";
    return env->NewStringUTF(info);
}

JNIEXPORT jstring JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeEvaluateDilemaStyle(
    JNIEnv* env,
    jobject /* thiz */,
    jint empatia,
    jint justicia,
    jint bienestar
) {
    std::string style = eval_archetype_internal(empatia, justicia, bienestar);
    return env->NewStringUTF(style.c_str());
}

JNIEXPORT jintArray JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeGenerateMathPair(
    JNIEnv* env,
    jobject /* thiz */,
    jint seed,
    jint difficulty
) {
    uint32_t s = next_seed(static_cast<uint32_t>(seed == 0 ? 1337 : seed));
    int limit = std::max(5, std::min(50, 10 + difficulty * 3));
    int a = static_cast<int>(s % limit) + 1;
    s = next_seed(s);
    int b = static_cast<int>(s % limit) + 1;
    s = next_seed(s);
    int op = static_cast<int>(s % 2); // 0 = suma, 1 = resta
    if (op == 1 && b > a) {
        std::swap(a, b);
    }
    int correct = (op == 0) ? (a + b) : (a - b);
    jint result[4] = { a, b, op, correct };
    jintArray out = env->NewIntArray(4);
    env->SetIntArrayRegion(out, 0, 4, result);
    return out;
}

} // extern "C"
