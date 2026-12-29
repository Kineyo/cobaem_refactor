#include <atomic>
#include <jni.h>
#include <mutex>
#include <string>
#include <utility>

#include "db/database.hpp"
#include "games/game_engines.hpp"
#include "parsers/siades_parser.hpp"

namespace {

cobaem::db::OfflineDatabase g_db;
cobaem::db::OfflineDatabase g_guest_db;
std::atomic<bool> g_guest_active{false};
std::mutex g_guest_mutex;

cobaem::games::HormigaEngine g_hormiga;
std::mutex g_hormiga_mutex;

cobaem::db::OfflineDatabase& active_db() {
    return g_guest_active.load() ? g_guest_db : g_db;
}

// Enrutamiento explícito: si forGuest == JNI_TRUE y la sesión de invitado ya no está activa,
// devuelve nullptr para abortar limpiamente sin contaminar jamás g_db.
template <typename Fn>
auto with_target_db(jboolean forGuest, Fn&& fn, decltype(fn(std::declval<cobaem::db::OfflineDatabase&>())) fallback) {
    if (forGuest == JNI_TRUE) {
        std::lock_guard<std::mutex> lock(g_guest_mutex);
        if (!g_guest_active.load()) {
            return fallback;
        }
        return fn(g_guest_db);
    }
    return fn(g_db);
}

std::string from_jstring(JNIEnv* env, jstring s) {
    if (!s) return "";
    const char* chars = env->GetStringUTFChars(s, nullptr);
    if (!chars) return "";
    std::string out(chars);
    env->ReleaseStringUTFChars(s, chars);
    return out;
}

jstring to_jstring(JNIEnv* env, const std::string& s) {
    return env->NewStringUTF(s.c_str());
}

} // namespace

extern "C" {

JNIEXPORT jstring JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeCoreInfo(JNIEnv* env, jobject) {
    return to_jstring(env, "C++17 NDK Backend + SQLite3 embebido + Sesión Invitado RAM + Motores de 3 juegos (API 21+)");
}

JNIEXPORT jboolean JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeInitDatabase(JNIEnv* env, jobject, jstring dbPath) {
    return g_db.init(from_jstring(env, dbPath)) ? JNI_TRUE : JNI_FALSE;
}

// --- Sesión Invitado aislada en SQLite3 :memory: ---

JNIEXPORT jboolean JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeStartGuestSession(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_guest_mutex);
    g_guest_active.store(false);
    g_guest_db.close();
    bool ok = g_guest_db.init(":memory:");
    g_guest_active.store(ok);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeEndGuestSession(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_guest_mutex);
    g_guest_active.store(false);
    g_guest_db.close();
}

JNIEXPORT jboolean JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeIsGuestSession(JNIEnv*, jobject) {
    return g_guest_active.load() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jstring JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeGetOwnerDashboardJson(JNIEnv* env, jobject, jstring matricula) {
    return to_jstring(env, g_db.get_dashboard_json(from_jstring(env, matricula)));
}

JNIEXPORT jboolean JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeSetAlumnoPersonalizacion(
    JNIEnv* env, jobject, jstring matricula, jstring customNombre, jstring customFotoPath
) {
    return g_db.set_alumno_personalizacion(
        from_jstring(env, matricula),
        from_jstring(env, customNombre),
        from_jstring(env, customFotoPath)
    ) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeClearAlumnoPersonalizacion(
    JNIEnv* env, jobject, jstring matricula
) {
    g_db.clear_alumno_personalizacion(from_jstring(env, matricula));
}

// --- Operaciones académicas (enrutamiento explícito titular/invitado) ---

JNIEXPORT jboolean JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeShouldSync(
    JNIEnv* env, jobject, jstring matricula, jstring seccion, jlong maxAgeSeconds, jboolean forGuest
) {
    std::string mat = from_jstring(env, matricula);
    std::string sec = from_jstring(env, seccion);
    return with_target_db(
        forGuest,
        [&](cobaem::db::OfflineDatabase& db) {
            return db.should_sync(mat, sec, static_cast<int64_t>(maxAgeSeconds)) ? JNI_TRUE : JNI_FALSE;
        },
        JNI_FALSE
    );
}

JNIEXPORT jlong JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeLastSyncEpoch(
    JNIEnv* env, jobject, jstring matricula, jstring seccion, jboolean forGuest
) {
    std::string mat = from_jstring(env, matricula);
    std::string sec = from_jstring(env, seccion);
    return with_target_db(
        forGuest,
        [&](cobaem::db::OfflineDatabase& db) {
            return static_cast<jlong>(db.last_sync_epoch(mat, sec));
        },
        static_cast<jlong>(0)
    );
}

JNIEXPORT jboolean JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeIngestDashboardHtml(
    JNIEnv* env, jobject, jstring matriculaHint, jstring html, jboolean forGuest
) {
    std::string mat = from_jstring(env, matriculaHint);
    std::string body = from_jstring(env, html);
    return with_target_db(
        forGuest,
        [&](cobaem::db::OfflineDatabase& db) {
            return db.ingest_dashboard_html(mat, body) ? JNI_TRUE : JNI_FALSE;
        },
        JNI_FALSE
    );
}

JNIEXPORT jboolean JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeIngestCalificacionesHtml(
    JNIEnv* env, jobject, jstring matricula, jstring html, jboolean forGuest
) {
    std::string mat = from_jstring(env, matricula);
    std::string body = from_jstring(env, html);
    return with_target_db(
        forGuest,
        [&](cobaem::db::OfflineDatabase& db) {
            return db.ingest_calificaciones_html(mat, body) ? JNI_TRUE : JNI_FALSE;
        },
        JNI_FALSE
    );
}

JNIEXPORT jboolean JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeIngestMateriasHtml(
    JNIEnv* env, jobject, jstring matricula, jstring html, jboolean forGuest
) {
    std::string mat = from_jstring(env, matricula);
    std::string body = from_jstring(env, html);
    return with_target_db(
        forGuest,
        [&](cobaem::db::OfflineDatabase& db) {
            return db.ingest_materias_html(mat, body) ? JNI_TRUE : JNI_FALSE;
        },
        JNI_FALSE
    );
}

JNIEXPORT jboolean JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeIngestPagosHtml(
    JNIEnv* env, jobject, jstring matricula, jstring html, jboolean forGuest
) {
    std::string mat = from_jstring(env, matricula);
    std::string body = from_jstring(env, html);
    return with_target_db(
        forGuest,
        [&](cobaem::db::OfflineDatabase& db) {
            return db.ingest_pagos_html(mat, body) ? JNI_TRUE : JNI_FALSE;
        },
        JNI_FALSE
    );
}

JNIEXPORT jboolean JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeIngestDocentesHtml(
    JNIEnv* env, jobject, jstring matricula, jstring html, jboolean forGuest
) {
    std::string mat = from_jstring(env, matricula);
    std::string body = from_jstring(env, html);
    return with_target_db(
        forGuest,
        [&](cobaem::db::OfflineDatabase& db) {
            return db.ingest_docentes_html(mat, body) ? JNI_TRUE : JNI_FALSE;
        },
        JNI_FALSE
    );
}

JNIEXPORT jboolean JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeIngestEvaluacionHtml(
    JNIEnv* env, jobject, jstring matricula, jstring html, jboolean forGuest
) {
    std::string mat = from_jstring(env, matricula);
    std::string body = from_jstring(env, html);
    return with_target_db(
        forGuest,
        [&](cobaem::db::OfflineDatabase& db) {
            return db.ingest_evaluacion_html(mat, body) ? JNI_TRUE : JNI_FALSE;
        },
        JNI_FALSE
    );
}

JNIEXPORT jboolean JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeIngestSolicitudHtml(
    JNIEnv* env, jobject, jstring matricula, jstring tipo, jstring html, jboolean forGuest
) {
    std::string mat = from_jstring(env, matricula);
    std::string t = from_jstring(env, tipo);
    std::string body = from_jstring(env, html);
    return with_target_db(
        forGuest,
        [&](cobaem::db::OfflineDatabase& db) {
            return db.ingest_solicitud_html(mat, t, body) ? JNI_TRUE : JNI_FALSE;
        },
        JNI_FALSE
    );
}

JNIEXPORT void JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeUpdateFotoPath(
    JNIEnv* env, jobject, jstring matricula, jstring localPath, jboolean forGuest
) {
    std::string mat = from_jstring(env, matricula);
    std::string path = from_jstring(env, localPath);
    if (forGuest == JNI_TRUE) {
        std::lock_guard<std::mutex> lock(g_guest_mutex);
        if (g_guest_active.load()) {
            g_guest_db.update_foto_path(mat, path);
        }
    } else {
        g_db.update_foto_path(mat, path);
    }
}

JNIEXPORT jstring JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeGetDashboardJson(JNIEnv* env, jobject, jstring matricula) {
    return to_jstring(env, active_db().get_dashboard_json(from_jstring(env, matricula)));
}

JNIEXPORT jstring JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeGetCalificacionesJson(
    JNIEnv* env, jobject, jstring matricula, jint semestreFilter
) {
    return to_jstring(env, active_db().get_calificaciones_json(from_jstring(env, matricula), static_cast<int>(semestreFilter)));
}

JNIEXPORT jstring JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeGetMateriasJson(JNIEnv* env, jobject, jstring matricula) {
    return to_jstring(env, active_db().get_materias_json(from_jstring(env, matricula)));
}

JNIEXPORT jstring JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeGetPagosJson(JNIEnv* env, jobject, jstring matricula) {
    return to_jstring(env, active_db().get_pagos_json(from_jstring(env, matricula)));
}

JNIEXPORT jstring JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeGetDocentesJson(JNIEnv* env, jobject, jstring matricula) {
    return to_jstring(env, active_db().get_docentes_json(from_jstring(env, matricula)));
}

JNIEXPORT jstring JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeGetSeccionEstadoJson(
    JNIEnv* env, jobject, jstring matricula, jstring seccion
) {
    return to_jstring(env, active_db().get_seccion_estado_json(from_jstring(env, matricula), from_jstring(env, seccion)));
}

JNIEXPORT jstring JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeGetSyncStatusJson(JNIEnv* env, jobject) {
    return to_jstring(env, active_db().get_sync_status_json());
}

JNIEXPORT void JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeClearAcademicData(JNIEnv* env, jobject, jstring matricula) {
    active_db().clear_academic_data(from_jstring(env, matricula));
}

// --- Juegos (siempre persisten en g_db) ---

JNIEXPORT void JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeHormigaReset(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_hormiga_mutex);
    g_hormiga.reset_and_start();
}

JNIEXPORT void JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeHormigaJumpPress(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_hormiga_mutex);
    g_hormiga.jump_press();
}

JNIEXPORT void JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeHormigaJumpRelease(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> lock(g_hormiga_mutex);
    g_hormiga.jump_release();
}

JNIEXPORT jfloatArray JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeHormigaStep(JNIEnv* env, jobject, jfloat dtMs) {
    std::array<float, 6> state;
    bool ended_now = false;
    int final_score = 0;
    {
        std::lock_guard<std::mutex> lock(g_hormiga_mutex);
        bool was_playing = g_hormiga.is_playing();
        state = g_hormiga.step(static_cast<float>(dtMs));
        if (was_playing && g_hormiga.is_game_over()) {
            ended_now = true;
            final_score = g_hormiga.score();
        }
    }
    if (ended_now) {
        g_db.submit_score("hormiga_run", final_score, "{}");
    }
    jfloatArray out = env->NewFloatArray(6);
    env->SetFloatArrayRegion(out, 0, 6, state.data());
    return out;
}

JNIEXPORT jstring JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeEvaluateDilemaStyle(
    JNIEnv* env, jobject, jint empatia, jint justicia, jint bienestar
) {
    return to_jstring(env, cobaem::games::evaluate_dilema_style(empatia, justicia, bienestar));
}

JNIEXPORT jstring JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeEvaluateDilemaDescription(
    JNIEnv* env, jobject, jstring archetype
) {
    return to_jstring(env, cobaem::games::evaluate_dilema_description(from_jstring(env, archetype)));
}

JNIEXPORT jintArray JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeApplyDilemaChoice(
    JNIEnv* env, jobject, jint empatia, jint justicia, jint bienestar, jint de, jint dj, jint db
) {
    auto res = cobaem::games::apply_dilema_choice(empatia, justicia, bienestar, de, dj, db);
    jintArray out = env->NewIntArray(3);
    env->SetIntArrayRegion(out, 0, 3, res.data());
    return out;
}

JNIEXPORT jintArray JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeGenerateMathPair(
    JNIEnv* env, jobject, jint seed, jint difficulty
) {
    auto res = cobaem::games::generate_math_pair(static_cast<uint32_t>(seed), static_cast<int>(difficulty));
    jintArray out = env->NewIntArray(4);
    env->SetIntArrayRegion(out, 0, 4, res.data());
    return out;
}

JNIEXPORT jstring JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeReflejoGenerateChallenge(
    JNIEnv* env, jobject, jint seed, jint difficulty
) {
    return to_jstring(env, cobaem::games::generate_reflejo_challenge_json(
        static_cast<uint32_t>(seed), static_cast<int>(difficulty)
    ));
}

JNIEXPORT jint JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeGetHighScore(JNIEnv* env, jobject, jstring gameId) {
    return static_cast<jint>(g_db.get_high_score(from_jstring(env, gameId)));
}

JNIEXPORT jboolean JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeSubmitScore(
    JNIEnv* env, jobject, jstring gameId, jint score, jstring extraJson
) {
    return g_db.submit_score(
        from_jstring(env, gameId),
        static_cast<int>(score),
        from_jstring(env, extraJson)
    ) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jstring JNICALL
Java_com_cobaem_app_core_native_NativeBridge_nativeGetGameStatsJson(JNIEnv* env, jobject, jstring gameId) {
    return to_jstring(env, g_db.get_game_stats_json(from_jstring(env, gameId)));
}

} // extern "C"
