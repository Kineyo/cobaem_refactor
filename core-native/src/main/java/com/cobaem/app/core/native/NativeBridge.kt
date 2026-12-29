package com.cobaem.app.core.native

/**
 * Puente JNI delgado hacia el backend C++17 (libcobaem_core.so).
 * Toda la persistencia SQLite3, parseo HTML, cálculos académicos y motores de juego
 * viven exclusivamente en C++17.
 */
object NativeBridge {
    @Volatile
    private var initialized = false

    val nativeLoaded: Boolean = try {
        System.loadLibrary("cobaem_core")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    fun initDatabase(dbPath: String): Boolean {
        if (!nativeLoaded) return false
        val ok = nativeInitDatabase(dbPath)
        initialized = ok
        return ok
    }

    fun isInitialized(): Boolean = nativeLoaded && initialized

    fun coreInfo(): String = if (nativeLoaded) nativeCoreInfo() else "Backend nativo no disponible"

    // --- Sesión Invitado aislada en SQLite3 :memory: ---

    fun startGuestSession(): Boolean =
        if (nativeLoaded) nativeStartGuestSession() else false

    fun endGuestSession() {
        if (nativeLoaded) nativeEndGuestSession()
    }

    fun isGuestSession(): Boolean =
        if (nativeLoaded) nativeIsGuestSession() else false

    fun getOwnerDashboardJson(matricula: String): String =
        if (nativeLoaded) nativeGetOwnerDashboardJson(matricula) else "{\"valid\":false}"

    fun setAlumnoPersonalizacion(matricula: String, customNombre: String, customFotoPath: String): Boolean =
        if (nativeLoaded) nativeSetAlumnoPersonalizacion(matricula, customNombre, customFotoPath) else false

    fun clearAlumnoPersonalizacion(matricula: String) {
        if (nativeLoaded) nativeClearAlumnoPersonalizacion(matricula)
    }

    fun shouldSync(
        matricula: String,
        seccion: String,
        maxAgeSeconds: Long = 86_400L,
        forGuest: Boolean = false
    ): Boolean =
        if (nativeLoaded) nativeShouldSync(matricula, seccion, maxAgeSeconds, forGuest) else true

    fun lastSyncEpoch(
        matricula: String,
        seccion: String,
        forGuest: Boolean = false
    ): Long =
        if (nativeLoaded) nativeLastSyncEpoch(matricula, seccion, forGuest) else 0L

    fun ingestDashboardHtml(matriculaHint: String, html: String, forGuest: Boolean = false): Boolean =
        if (nativeLoaded) nativeIngestDashboardHtml(matriculaHint, html, forGuest) else false

    fun ingestCalificacionesHtml(matricula: String, html: String, forGuest: Boolean = false): Boolean =
        if (nativeLoaded) nativeIngestCalificacionesHtml(matricula, html, forGuest) else false

    fun ingestMateriasHtml(matricula: String, html: String, forGuest: Boolean = false): Boolean =
        if (nativeLoaded) nativeIngestMateriasHtml(matricula, html, forGuest) else false

    fun ingestPagosHtml(matricula: String, html: String, forGuest: Boolean = false): Boolean =
        if (nativeLoaded) nativeIngestPagosHtml(matricula, html, forGuest) else false

    fun ingestDocentesHtml(matricula: String, html: String, forGuest: Boolean = false): Boolean =
        if (nativeLoaded) nativeIngestDocentesHtml(matricula, html, forGuest) else false

    fun ingestEvaluacionHtml(matricula: String, html: String, forGuest: Boolean = false): Boolean =
        if (nativeLoaded) nativeIngestEvaluacionHtml(matricula, html, forGuest) else false

    fun ingestSolicitudHtml(matricula: String, tipo: String, html: String, forGuest: Boolean = false): Boolean =
        if (nativeLoaded) nativeIngestSolicitudHtml(matricula, tipo, html, forGuest) else false

    fun updateFotoPath(matricula: String, localPath: String, forGuest: Boolean = false) {
        if (nativeLoaded) nativeUpdateFotoPath(matricula, localPath, forGuest)
    }

    fun getDashboardJson(matricula: String): String =
        if (nativeLoaded) nativeGetDashboardJson(matricula) else "{\"valid\":false}"

    fun getCalificacionesJson(matricula: String, semestreFilter: Int = 0): String =
        if (nativeLoaded) nativeGetCalificacionesJson(matricula, semestreFilter) else "{\"summary\":{},\"items\":[]}"

    fun getMateriasJson(matricula: String): String =
        if (nativeLoaded) nativeGetMateriasJson(matricula) else "[]"

    fun getPagosJson(matricula: String): String =
        if (nativeLoaded) nativeGetPagosJson(matricula) else "[]"

    fun getDocentesJson(matricula: String): String =
        if (nativeLoaded) nativeGetDocentesJson(matricula) else "[]"

    fun getSeccionEstadoJson(matricula: String, seccion: String): String =
        if (nativeLoaded) nativeGetSeccionEstadoJson(matricula, seccion) else "{\"found\":false}"

    fun getSyncStatusJson(): String =
        if (nativeLoaded) nativeGetSyncStatusJson() else "{}"

    fun clearAcademicData(matricula: String = "") {
        if (nativeLoaded) nativeClearAcademicData(matricula)
    }

    // --- Motores de los 3 juegos ---

    fun hormigaReset() {
        if (nativeLoaded) nativeHormigaReset()
    }

    fun hormigaJumpPress() {
        if (nativeLoaded) nativeHormigaJumpPress()
    }

    fun hormigaJumpRelease() {
        if (nativeLoaded) nativeHormigaJumpRelease()
    }

    /** [antHeight, obstacleX, speed, score, playing(0/1), gameOver(0/1)] */
    fun hormigaStep(dtMs: Float): FloatArray =
        if (nativeLoaded) nativeHormigaStep(dtMs) else floatArrayOf(0f, 900f, 6f, 0f, 0f, 0f)

    fun evaluateDilemaStyle(empatia: Int, justicia: Int, bienestar: Int): String =
        if (nativeLoaded) nativeEvaluateDilemaStyle(empatia, justicia, bienestar) else "Equilibrado"

    fun evaluateDilemaDescription(archetype: String): String =
        if (nativeLoaded) nativeEvaluateDilemaDescription(archetype) else ""

    fun applyDilemaChoice(empatia: Int, justicia: Int, bienestar: Int, de: Int, dj: Int, db: Int): IntArray =
        if (nativeLoaded) nativeApplyDilemaChoice(empatia, justicia, bienestar, de, dj, db)
        else intArrayOf(empatia, justicia, bienestar)

    fun reflejoGenerateChallengeJson(seed: Int, difficulty: Int): String =
        if (nativeLoaded) nativeReflejoGenerateChallenge(seed, difficulty) else "{}"

    fun generateMathPair(seed: Int, difficulty: Int): IntArray =
        if (nativeLoaded) nativeGenerateMathPair(seed, difficulty) else intArrayOf(1, 1, 0, 2)

    fun getHighScore(gameId: String): Int =
        if (nativeLoaded) nativeGetHighScore(gameId) else 0

    fun submitScore(gameId: String, score: Int, extraJson: String = "{}"): Boolean =
        if (nativeLoaded) nativeSubmitScore(gameId, score, extraJson) else false

    fun getGameStatsJson(gameId: String): String =
        if (nativeLoaded) nativeGetGameStatsJson(gameId) else "{\"bestScore\":0,\"extra\":{}}"

    // --- Declaraciones externas JNI ---
    private external fun nativeCoreInfo(): String
    private external fun nativeInitDatabase(dbPath: String): Boolean
    private external fun nativeStartGuestSession(): Boolean
    private external fun nativeEndGuestSession()
    private external fun nativeIsGuestSession(): Boolean
    private external fun nativeGetOwnerDashboardJson(matricula: String): String
    private external fun nativeSetAlumnoPersonalizacion(matricula: String, customNombre: String, customFotoPath: String): Boolean
    private external fun nativeClearAlumnoPersonalizacion(matricula: String)
    private external fun nativeShouldSync(matricula: String, seccion: String, maxAgeSeconds: Long, forGuest: Boolean): Boolean
    private external fun nativeLastSyncEpoch(matricula: String, seccion: String, forGuest: Boolean): Long
    private external fun nativeIngestDashboardHtml(matriculaHint: String, html: String, forGuest: Boolean): Boolean
    private external fun nativeIngestCalificacionesHtml(matricula: String, html: String, forGuest: Boolean): Boolean
    private external fun nativeIngestMateriasHtml(matricula: String, html: String, forGuest: Boolean): Boolean
    private external fun nativeIngestPagosHtml(matricula: String, html: String, forGuest: Boolean): Boolean
    private external fun nativeIngestDocentesHtml(matricula: String, html: String, forGuest: Boolean): Boolean
    private external fun nativeIngestEvaluacionHtml(matricula: String, html: String, forGuest: Boolean): Boolean
    private external fun nativeIngestSolicitudHtml(matricula: String, tipo: String, html: String, forGuest: Boolean): Boolean
    private external fun nativeUpdateFotoPath(matricula: String, localPath: String, forGuest: Boolean)
    private external fun nativeGetDashboardJson(matricula: String): String
    private external fun nativeGetCalificacionesJson(matricula: String, semestreFilter: Int): String
    private external fun nativeGetMateriasJson(matricula: String): String
    private external fun nativeGetPagosJson(matricula: String): String
    private external fun nativeGetDocentesJson(matricula: String): String
    private external fun nativeGetSeccionEstadoJson(matricula: String, seccion: String): String
    private external fun nativeGetSyncStatusJson(): String
    private external fun nativeClearAcademicData(matricula: String)

    private external fun nativeHormigaReset()
    private external fun nativeHormigaJumpPress()
    private external fun nativeHormigaJumpRelease()
    private external fun nativeHormigaStep(dtMs: Float): FloatArray
    private external fun nativeEvaluateDilemaStyle(empatia: Int, justicia: Int, bienestar: Int): String
    private external fun nativeEvaluateDilemaDescription(archetype: String): String
    private external fun nativeApplyDilemaChoice(empatia: Int, justicia: Int, bienestar: Int, de: Int, dj: Int, db: Int): IntArray
    private external fun nativeGenerateMathPair(seed: Int, difficulty: Int): IntArray
    private external fun nativeReflejoGenerateChallenge(seed: Int, difficulty: Int): String
    private external fun nativeGetHighScore(gameId: String): Int
    private external fun nativeSubmitScore(gameId: String, score: Int, extraJson: String): Boolean
    private external fun nativeGetGameStatsJson(gameId: String): String
}
