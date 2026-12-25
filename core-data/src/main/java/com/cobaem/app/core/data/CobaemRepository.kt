package com.cobaem.app.core.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.cobaem.app.core.native.NativeBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Repositorio delgado: toda la lógica de almacenamiento, parseo y cálculo
 * vive en C++17 (NativeBridge / libcobaem_core.so).
 *
 * - Modo Titular: persiste credenciales cifradas y datos en cobaem_offline.db.
 * - Modo Invitado: usa un SiadesHttpClient aislado sin cookies persistentes y
 *   una instancia SQLite3 nativa :memory: que se destruye al salir.
 */
class CobaemRepository private constructor(private val appContext: Context) {

    private val sessionStore = SecureSessionStore(appContext)
    private val ownerHttpClient = SiadesHttpClient(sessionStore, persistCookies = true)
    private val guestHttpClient = SiadesHttpClient(sessionStore = null, persistCookies = false)

    @Volatile
    private var guestCredentials: SavedCredentials? = null

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var backgroundSyncJob: Job? = null

    private val _syncRevision = MutableStateFlow(0)
    val syncRevision: StateFlow<Int> = _syncRevision.asStateFlow()

    private val _isBackgroundSyncing = MutableStateFlow(false)
    val isBackgroundSyncing: StateFlow<Boolean> = _isBackgroundSyncing.asStateFlow()

    private val _syncStatusMessage = MutableStateFlow<String?>(null)
    val syncStatusMessage: StateFlow<String?> = _syncStatusMessage.asStateFlow()

    init {
        val dbPath = appContext.filesDir.absolutePath + "/cobaem_offline.db"
        if (!NativeBridge.isInitialized()) {
            NativeBridge.initDatabase(dbPath)
        }
    }

    fun hasSavedSession(): Boolean = sessionStore.getCredentials() != null

    fun getSavedMatricula(): String? = sessionStore.getMatricula()

    fun isGuestSessionActive(): Boolean = guestCredentials != null && NativeBridge.isGuestSession()

    private fun activeMatricula(): String =
        if (isGuestSessionActive()) guestCredentials?.matricula.orEmpty()
        else sessionStore.getMatricula().orEmpty()

    private fun activeHttpClient(): SiadesHttpClient =
        if (isGuestSessionActive()) guestHttpClient else ownerHttpClient

    fun hasOfflineData(): Boolean {
        val mat = sessionStore.getMatricula() ?: return false
        return loadOwnerDashboard(mat).valid || (!isGuestSessionActive() && loadCalificaciones(mat).items.isNotEmpty())
    }

    private fun parseDashboardJson(raw: String, fallbackMat: String): AlumnoPerfil {
        val obj = runCatching { JSONObject(raw) }.getOrDefault(JSONObject())
        val officialName = obj.optString("nombreCompleto", "")
        val customName = obj.optString("customNombre", "")
        val displayName = obj.optString("nombreMostrado", "").ifBlank {
            customName.ifBlank { officialName }
        }
        val officialFoto = obj.optString("fotoLocalPath", "")
        val customFoto = obj.optString("customFotoPath", "")
        val effectiveFoto = obj.optString("fotoEfectivaPath", "").ifBlank {
            customFoto.ifBlank { officialFoto }
        }
        return AlumnoPerfil(
            matricula = obj.optString("matricula", fallbackMat),
            nombreCompleto = officialName,
            estado = obj.optString("estado", ""),
            inscrito = obj.optString("inscrito", ""),
            capacitacion = obj.optString("capacitacion", ""),
            semestre = obj.optString("semestre", ""),
            grupoActual = obj.optString("grupoActual", ""),
            plantel = obj.optString("plantel", ""),
            fotoLocalPath = officialFoto,
            updatedAt = obj.optLong("updatedAt", 0L),
            valid = obj.optBoolean("valid", false),
            customNombre = customName,
            nombreMostrado = displayName,
            customFotoPath = customFoto,
            fotoEfectivaPath = effectiveFoto
        )
    }

    fun loadDashboard(matricula: String? = null): AlumnoPerfil {
        val mat = matricula ?: activeMatricula()
        return parseDashboardJson(NativeBridge.getDashboardJson(mat), mat)
    }

    fun loadOwnerDashboard(matricula: String? = null): AlumnoPerfil {
        val mat = matricula ?: sessionStore.getMatricula().orEmpty()
        return parseDashboardJson(NativeBridge.getOwnerDashboardJson(mat), mat)
    }

    fun loadCalificaciones(matricula: String? = null, semestreFilter: Int = 0): CalificacionesPayload {
        val mat = matricula ?: activeMatricula()
        val root = runCatching { JSONObject(NativeBridge.getCalificacionesJson(mat, semestreFilter)) }
            .getOrDefault(JSONObject())
        val sumObj = root.optJSONObject("summary") ?: JSONObject()
        val semArr = sumObj.optJSONArray("porSemestre") ?: JSONArray()
        val semList = buildList {
            for (i in 0 until semArr.length()) {
                val s = semArr.getJSONObject(i)
                add(
                    SemesterSummaryDto(
                        semestre = s.optInt("semestre", 0),
                        total = s.optInt("total", 0),
                        aprobadas = s.optInt("aprobadas", 0),
                        elegiblesTf = s.optInt("elegiblesTf", 0),
                        promedio = s.optDouble("promedio", 0.0)
                    )
                )
            }
        }
        val summary = GradesSummaryDto(
            totalMaterias = sumObj.optInt("totalMaterias", 0),
            conCalificacion = sumObj.optInt("conCalificacion", 0),
            aprobadas = sumObj.optInt("aprobadas", 0),
            elegiblesTf = sumObj.optInt("elegiblesTf", 0),
            conTf = sumObj.optInt("conTf", 0),
            conRecuperacion = sumObj.optInt("conRecuperacion", 0),
            promedioGeneral = sumObj.optDouble("promedioGeneral", 0.0),
            porSemestre = semList
        )

        val arr = root.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    CalificacionDto(
                        semestre = o.optInt("semestre", 0),
                        materiaId = o.optString("materiaId", ""),
                        materia = o.optString("materia", ""),
                        p1 = if (o.isNull("p1")) null else o.optDouble("p1"),
                        p2 = if (o.isNull("p2")) null else o.optDouble("p2"),
                        promedioParcial = if (o.isNull("promedioParcial")) null else o.optDouble("promedioParcial"),
                        trabajoFinal = if (o.isNull("trabajoFinal")) null else o.optDouble("trabajoFinal"),
                        exento = o.optBoolean("exento", false),
                        requiereTf = o.optBoolean("requiereTf", false),
                        aplicaTfSumado = o.optBoolean("aplicaTfSumado", false),
                        finalCalculado = if (o.isNull("finalCalculado")) null else o.optDouble("finalCalculado"),
                        finalRedondeado = if (o.isNull("finalRedondeado")) null else o.optInt("finalRedondeado"),
                        finalOficial = o.optString("finalOficial", ""),
                        r1 = o.optString("r1", ""),
                        r2 = o.optString("r2", ""),
                        r3 = o.optString("r3", ""),
                        periodo = o.optString("periodo", ""),
                        enRecuperacion = o.optBoolean("enRecuperacion", false)
                    )
                )
            }
        }
        return CalificacionesPayload(summary, items)
    }

    fun loadMaterias(matricula: String? = null): List<MateriaDto> {
        val mat = matricula ?: activeMatricula()
        val arr = runCatching { JSONArray(NativeBridge.getMateriasJson(mat)) }.getOrDefault(JSONArray())
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    MateriaDto(
                        numero = o.optInt("numero", i + 1),
                        nombre = o.optString("nombre", ""),
                        semestre = o.optInt("semestre", 0),
                        clave = o.optString("clave", ""),
                        materiaId = o.optString("materiaId", ""),
                        tipo = o.optString("tipo", "")
                    )
                )
            }
        }
    }

    fun loadPagos(matricula: String? = null): List<PagoDto> {
        val mat = matricula ?: activeMatricula()
        val arr = runCatching { JSONArray(NativeBridge.getPagosJson(mat)) }.getOrDefault(JSONArray())
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    PagoDto(
                        fechaVigencia = o.optString("fechaVigencia", ""),
                        periodo = o.optString("periodo", ""),
                        referencia = o.optString("referencia", ""),
                        total = o.optString("total", ""),
                        concepto = o.optString("concepto", ""),
                        materia = o.optString("materia", ""),
                        detalle = o.optString("detalle", ""),
                        detalleLink = o.optString("detalleLink", "")
                    )
                )
            }
        }
    }

    fun loadDocentes(matricula: String? = null): List<DocenteDto> {
        val mat = matricula ?: activeMatricula()
        val arr = runCatching { JSONArray(NativeBridge.getDocentesJson(mat)) }.getOrDefault(JSONArray())
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    DocenteDto(
                        numero = o.optInt("numero", i + 1),
                        docente = o.optString("docente", ""),
                        materia = o.optString("materia", ""),
                        semestre = o.optString("semestre", "")
                    )
                )
            }
        }
    }

    fun loadSeccionEstado(seccion: String, matricula: String? = null): SeccionEstadoDto {
        val mat = matricula ?: activeMatricula()
        val o = runCatching { JSONObject(NativeBridge.getSeccionEstadoJson(mat, seccion)) }.getOrDefault(JSONObject())
        return SeccionEstadoDto(
            found = o.optBoolean("found", false),
            titulo = o.optString("titulo", ""),
            mensaje = o.optString("mensaje", ""),
            manualUrl = o.optString("manualUrl", ""),
            actionEndpoint = o.optString("actionEndpoint", ""),
            updatedAt = o.optLong("updatedAt", 0L)
        )
    }

    fun lastGlobalSyncEpoch(): Long =
        maxOf(
            NativeBridge.lastSyncEpoch("dashboard"),
            NativeBridge.lastSyncEpoch("calificaciones"),
            NativeBridge.lastSyncEpoch("materias")
        )

    private fun avatarFileFor(matricula: String, isGuest: Boolean): File =
        if (isGuest) File(appContext.cacheDir, "guest_avatar.jpg")
        else File(appContext.filesDir, "avatars/$matricula.jpg")

    private fun extractAndSaveEmbeddedAvatar(
        matricula: String,
        dashboardHtml: String,
        isGuest: Boolean
    ): Boolean {
        val extracted = SiadesPhotoExtractor.extractFromDashboardHtml(dashboardHtml)
        if (extracted == null) {
            Log.w(TAG, "No se encontró foto embebida en el HTML del dashboard.")
            return false
        }
        return runCatching {
            val bytes = Base64.decode(extracted.base64Data, Base64.DEFAULT)
            if (!SiadesPhotoExtractor.isSupportedImageBytes(bytes)) {
                Log.w(TAG, "Bytes de avatar embebido inválidos (${bytes.size} B, mime=${extracted.mimeType}).")
                return false
            }
            val target = avatarFileFor(matricula, isGuest)
            target.parentFile?.mkdirs()
            target.writeBytes(bytes)
            NativeBridge.updateFotoPath(matricula, target.absolutePath)
            Log.i(TAG, "Avatar extraído del HTML del dashboard (${bytes.size} B, ${extracted.mimeType}) -> ${target.absolutePath}")
            true
        }.getOrElse { err ->
            Log.w(TAG, "Error al decodificar/guardar avatar embebido: ${err.message}")
            false
        }
    }

    private fun bumpSyncRevision() {
        _syncRevision.value = _syncRevision.value + 1
    }

    private fun startBackgroundSync(matricula: String, isGuest: Boolean, skipDashboard: Boolean) {
        backgroundSyncJob?.cancel()
        _isBackgroundSyncing.value = true
        _syncStatusMessage.value = "Actualizando secciones..."
        backgroundSyncJob = syncScope.launch {
            try {
                val res = syncAllInternal(
                    matricula = matricula,
                    force = true,
                    reauthIfExpired = true,
                    isGuest = isGuest,
                    skipDashboard = skipDashboard,
                    onProgress = { label -> _syncStatusMessage.value = "Sincronizando $label..." }
                )
                if (res.isFailure) {
                    Log.w(TAG, "Sincronización en segundo plano falló: ${res.exceptionOrNull()?.message}")
                }
            } finally {
                _isBackgroundSyncing.value = false
                _syncStatusMessage.value = null
            }
        }
    }

    suspend fun loginAndSync(matricula: String, dia: String, mes: String, anio: String): Result<String> =
        withContext(Dispatchers.IO) {
            val tStart = System.nanoTime()
            exitGuestSessionInternal()
            val cleanMat = matricula.trim()
            ownerHttpClient.clearMemoryCookies()
            ownerHttpClient.loginWeb(cleanMat, dia, mes, anio).getOrElse {
                return@withContext Result.failure(it)
            }
            sessionStore.saveCredentials(cleanMat, dia, mes, anio)

            // Fase 1 (bloqueante, rápida): dashboard + foto embebida para abrir el panel de inmediato.
            val dashHtml = ownerHttpClient.fetchPage(SiadesEndpoints.DASHBOARD).getOrElse {
                return@withContext Result.failure(it)
            }
            val tParse = System.nanoTime()
            NativeBridge.ingestDashboardHtml(cleanMat, dashHtml)
            extractAndSaveEmbeddedAvatar(cleanMat, dashHtml, isGuest = false)
            Log.i(
                TAG,
                "Fase 1 login lista en ${(System.nanoTime() - tStart) / 1_000_000L}ms (parse=${(System.nanoTime() - tParse) / 1_000_000L}ms)"
            )
            bumpSyncRevision()

            // Fase 2 (no bloqueante): resto de secciones en segundo plano.
            startBackgroundSync(cleanMat, isGuest = false, skipDashboard = true)
            Result.success(cleanMat)
        }

    suspend fun loginAsGuest(matricula: String, dia: String, mes: String, anio: String): Result<String> =
        withContext(Dispatchers.IO) {
            val tStart = System.nanoTime()
            exitGuestSessionInternal()
            val cleanMat = matricula.trim()
            val cleanDia = dia.trim().padStart(2, '0')
            val cleanMes = mes.trim().padStart(2, '0')
            val cleanAnio = anio.trim()

            guestHttpClient.clearMemoryCookies()
            guestHttpClient.loginWeb(cleanMat, cleanDia, cleanMes, cleanAnio).getOrElse {
                return@withContext Result.failure(it)
            }
            if (!NativeBridge.startGuestSession()) {
                guestHttpClient.clearMemoryCookies()
                return@withContext Result.failure(
                    IllegalStateException("No se pudo iniciar la base temporal de Modo Invitado.")
                )
            }
            guestCredentials = SavedCredentials(cleanMat, cleanDia, cleanMes, cleanAnio)

            // Fase 1 (bloqueante, rápida): dashboard + foto embebida.
            val dashHtml = guestHttpClient.fetchPage(SiadesEndpoints.DASHBOARD).getOrElse {
                exitGuestSessionInternal()
                return@withContext Result.failure(it)
            }
            val tParse = System.nanoTime()
            NativeBridge.ingestDashboardHtml(cleanMat, dashHtml)
            extractAndSaveEmbeddedAvatar(cleanMat, dashHtml, isGuest = true)
            Log.i(
                TAG,
                "Fase 1 invitado lista en ${(System.nanoTime() - tStart) / 1_000_000L}ms (parse=${(System.nanoTime() - tParse) / 1_000_000L}ms)"
            )
            bumpSyncRevision()

            // Fase 2 (no bloqueante): resto de secciones en memoria.
            startBackgroundSync(cleanMat, isGuest = true, skipDashboard = true)
            Result.success(cleanMat)
        }

    suspend fun syncAll(force: Boolean): Result<Int> = withContext(Dispatchers.IO) {
        val guest = isGuestSessionActive()
        val mat = activeMatricula()
        if (mat.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Sin sesión iniciada"))
        }
        if (force) {
            backgroundSyncJob?.cancel()
            _isBackgroundSyncing.value = false
            _syncStatusMessage.value = null
        }
        syncAllInternal(
            matricula = mat,
            force = force,
            reauthIfExpired = true,
            isGuest = guest,
            skipDashboard = false,
            onProgress = null
        )
    }

    private fun syncAllInternal(
        matricula: String,
        force: Boolean,
        reauthIfExpired: Boolean,
        isGuest: Boolean,
        skipDashboard: Boolean = false,
        onProgress: ((String) -> Unit)? = null
    ): Result<Int> {
        val totalStart = System.nanoTime()
        val maxAge = 86_400L
        var updatedSections = 0
        var firstError: Throwable? = null
        var embeddedPhotoSaved = false
        val client = if (isGuest) guestHttpClient else ownerHttpClient

        fun fetchWithAutoLogin(path: String): Result<String> {
            val res = client.fetchPage(path)
            if (res.isFailure && reauthIfExpired && res.exceptionOrNull() is SiadesHttpClient.SessionExpiredException) {
                val creds = if (isGuest) guestCredentials else sessionStore.getCredentials()
                creds ?: return res
                val login = client.loginWeb(creds.matricula, creds.dia, creds.mes, creds.anio)
                if (login.isSuccess) {
                    return client.fetchPage(path)
                }
                return Result.failure(login.exceptionOrNull() ?: res.exceptionOrNull()!!)
            }
            return res
        }

        val tasks: List<Pair<String, () -> Boolean>> = buildList {
            if (!skipDashboard) {
                add("dashboard" to {
                    fetchWithAutoLogin(SiadesEndpoints.DASHBOARD)
                        .onFailure { if (firstError == null) firstError = it }
                        .getOrNull()?.let { html ->
                            val t0 = System.nanoTime()
                            val ok = NativeBridge.ingestDashboardHtml(matricula, html)
                            embeddedPhotoSaved = extractAndSaveEmbeddedAvatar(matricula, html, isGuest)
                            Log.i(TAG, "Ingest dashboard ok=$ok parseMs=${(System.nanoTime() - t0) / 1_000_000L}")
                            ok || embeddedPhotoSaved
                        } ?: false
                })
            }
            add("calificaciones" to {
                fetchWithAutoLogin(SiadesEndpoints.CALIFICACIONES)
                    .onFailure { if (firstError == null) firstError = it }
                    .getOrNull()?.let { html ->
                        val t0 = System.nanoTime()
                        val ok = NativeBridge.ingestCalificacionesHtml(matricula, html)
                        Log.i(TAG, "Ingest calificaciones ok=$ok parseMs=${(System.nanoTime() - t0) / 1_000_000L}")
                        ok
                    } ?: false
            })
            add("materias" to {
                fetchWithAutoLogin(SiadesEndpoints.MATERIAS)
                    .onFailure { if (firstError == null) firstError = it }
                    .getOrNull()?.let { html ->
                        val t0 = System.nanoTime()
                        val ok = NativeBridge.ingestMateriasHtml(matricula, html)
                        Log.i(TAG, "Ingest materias ok=$ok parseMs=${(System.nanoTime() - t0) / 1_000_000L}")
                        ok
                    } ?: false
            })
            add("pagos" to {
                fetchWithAutoLogin(SiadesEndpoints.PAGOS)
                    .onFailure { if (firstError == null) firstError = it }
                    .getOrNull()?.let { html ->
                        val t0 = System.nanoTime()
                        val ok = NativeBridge.ingestPagosHtml(matricula, html)
                        Log.i(TAG, "Ingest pagos ok=$ok parseMs=${(System.nanoTime() - t0) / 1_000_000L}")
                        ok
                    } ?: false
            })
            add("docentes" to {
                fetchWithAutoLogin(SiadesEndpoints.DOCENTES)
                    .onFailure { if (firstError == null) firstError = it }
                    .getOrNull()?.let { html ->
                        val t0 = System.nanoTime()
                        val ok = NativeBridge.ingestDocentesHtml(matricula, html)
                        Log.i(TAG, "Ingest docentes ok=$ok parseMs=${(System.nanoTime() - t0) / 1_000_000L}")
                        ok
                    } ?: false
            })
            add("evaluacion_docente" to {
                fetchWithAutoLogin(SiadesEndpoints.EVALUACION_DOCENTE)
                    .getOrNull()?.let { html ->
                        val t0 = System.nanoTime()
                        val ok = NativeBridge.ingestEvaluacionHtml(matricula, html)
                        Log.i(TAG, "Ingest evaluacion_docente ok=$ok parseMs=${(System.nanoTime() - t0) / 1_000_000L}")
                        ok
                    } ?: false
            })
            add("solicitud_constancia" to {
                fetchWithAutoLogin(SiadesEndpoints.SOLICITUD_CONSTANCIA)
                    .getOrNull()?.let { html ->
                        val t0 = System.nanoTime()
                        val ok = NativeBridge.ingestSolicitudHtml(matricula, "constancia", html)
                        Log.i(TAG, "Ingest solicitud_constancia ok=$ok parseMs=${(System.nanoTime() - t0) / 1_000_000L}")
                        ok
                    } ?: false
            })
            add("solicitud_credencial" to {
                fetchWithAutoLogin(SiadesEndpoints.SOLICITUD_CREDENCIAL)
                    .getOrNull()?.let { html ->
                        val t0 = System.nanoTime()
                        val ok = NativeBridge.ingestSolicitudHtml(matricula, "credencial", html)
                        Log.i(TAG, "Ingest solicitud_credencial ok=$ok parseMs=${(System.nanoTime() - t0) / 1_000_000L}")
                        ok
                    } ?: false
            })
        }

        for ((section, runner) in tasks) {
            if (force || NativeBridge.shouldSync(section, maxAge)) {
                onProgress?.invoke(section.replace('_', ' '))
                if (runner()) {
                    updatedSections++
                    bumpSyncRevision()
                }
            }
        }

        // Respaldo legacy solo si el HTML del dashboard no incluyó la foto embebida.
        val avatarFile = avatarFileFor(matricula, isGuest)
        if (!embeddedPhotoSaved && !avatarFile.exists()) {
            client.downloadAvatar(matricula, avatarFile)
                .onSuccess { f ->
                    NativeBridge.updateFotoPath(matricula, f.absolutePath)
                    bumpSyncRevision()
                }
                .onFailure { err ->
                    Log.w(TAG, "Avatar fallback falló (${avatarFile.name}): ${err.message}")
                }
        }

        Log.i(
            TAG,
            "syncAllInternal fin: updated=$updatedSections skipDashboard=$skipDashboard totalMs=${(System.nanoTime() - totalStart) / 1_000_000L}"
        )

        return if (updatedSections > 0 || firstError == null) {
            Result.success(updatedSections)
        } else {
            Result.failure(firstError!!)
        }
    }

    suspend fun requestSolicitud(tipo: String): Result<String> = withContext(Dispatchers.IO) {
        val mat = activeMatricula()
        if (mat.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Sin sesión iniciada"))
        }
        val client = activeHttpClient()
        val endpoint = if (tipo == "constancia") {
            SiadesEndpoints.SOLICITUD_CONSTANCIA_NUEVA
        } else {
            SiadesEndpoints.SOLICITUD_CREDENCIAL_NUEVA
        }
        val postResult = client.submitSimplePost(endpoint)
        if (postResult.isFailure) {
            return@withContext Result.failure(postResult.exceptionOrNull()!!)
        }
        val listPath = if (tipo == "constancia") {
            SiadesEndpoints.SOLICITUD_CONSTANCIA
        } else {
            SiadesEndpoints.SOLICITUD_CREDENCIAL
        }
        client.fetchPage(listPath).onSuccess { NativeBridge.ingestSolicitudHtml(mat, tipo, it) }
        Result.success("Solicitud enviada correctamente. Verifica tu estado en SIADES.")
    }

    // --- Personalización persistente (solo cuenta titular, tabla alumno_personalizacion) ---

    suspend fun saveCustomDisplayName(customNombre: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (isGuestSessionActive()) {
            return@withContext Result.failure(IllegalStateException("No disponible en Modo Invitado."))
        }
        val mat = sessionStore.getMatricula()
            ?: return@withContext Result.failure(IllegalStateException("Sin cuenta titular guardada."))
        val current = loadOwnerDashboard(mat)
        val trimmed = customNombre.trim().take(80)
        val ok = NativeBridge.setAlumnoPersonalizacion(mat, trimmed, current.customFotoPath)
        if (ok) Result.success(Unit)
        else Result.failure(IllegalStateException("No se pudo guardar el nombre."))
    }

    suspend fun saveCustomProfilePhoto(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        if (isGuestSessionActive()) {
            return@withContext Result.failure(IllegalStateException("No disponible en Modo Invitado."))
        }
        val mat = sessionStore.getMatricula()
            ?: return@withContext Result.failure(IllegalStateException("Sin cuenta titular guardada."))
        val current = loadOwnerDashboard(mat)
        runCatching {
            val destFile = copyAndOptimizeAvatar(mat, uri)
            val ok = NativeBridge.setAlumnoPersonalizacion(mat, current.customNombre, destFile.absolutePath)
            if (!ok) throw IllegalStateException("No se pudo guardar la foto en la base de datos.")
            destFile.absolutePath
        }
    }

    suspend fun saveProfileCustomization(
        customNombre: String,
        pendingPhotoUri: Uri?,
        restoreOfficialPhoto: Boolean
    ): Result<AlumnoPerfil> = withContext(Dispatchers.IO) {
        if (isGuestSessionActive()) {
            return@withContext Result.failure(IllegalStateException("No disponible en Modo Invitado."))
        }
        val mat = sessionStore.getMatricula()
            ?: return@withContext Result.failure(IllegalStateException("Sin cuenta titular guardada."))
        runCatching {
            val current = loadOwnerDashboard(mat)
            val trimmedName = customNombre.trim().take(80)
            val nextFotoPath = when {
                restoreOfficialPhoto -> {
                    deleteCustomAvatarFiles(mat, keepPath = null)
                    ""
                }
                pendingPhotoUri != null -> {
                    copyAndOptimizeAvatar(mat, pendingPhotoUri).absolutePath
                }
                else -> current.customFotoPath
            }
            val ok = NativeBridge.setAlumnoPersonalizacion(mat, trimmedName, nextFotoPath)
            if (!ok) {
                throw IllegalStateException("No se pudo guardar la personalización del perfil.")
            }
            loadOwnerDashboard(mat)
        }
    }

    private fun deleteCustomAvatarFiles(matricula: String, keepPath: String?) {
        val dir = File(appContext.filesDir, "custom_avatars")
        if (!dir.exists()) return
        val prefix = "${matricula}_custom_"
        dir.listFiles()?.forEach { file ->
            if (file.name.startsWith(prefix) && file.absolutePath != keepPath) {
                file.delete()
            }
        }
    }

    private fun copyAndOptimizeAvatar(matricula: String, uri: Uri): File {
        val tempFile = File(appContext.cacheDir, "tmp_avatar_pick_${System.currentTimeMillis()}.img")
        try {
            val input = appContext.contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("No se pudo abrir la imagen seleccionada.")
            input.use { src ->
                FileOutputStream(tempFile).use { dst -> src.copyTo(dst) }
            }

            // Leer orientación EXIF usando ruta de archivo (compatible desde API 21)
            val orientation = runCatching {
                ExifInterface(tempFile.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            // Paso 1: leer dimensiones sin decodificar píxeles completos
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(tempFile.absolutePath, bounds)
            val maxTarget = 512
            var sampleSize = 1
            while ((bounds.outWidth / sampleSize) > maxTarget * 2 ||
                (bounds.outHeight / sampleSize) > maxTarget * 2
            ) {
                sampleSize *= 2
            }

            // Paso 2: decodificar escalado
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeFile(tempFile.absolutePath, decodeOpts)
                ?: throw IllegalStateException("El archivo seleccionado no es una imagen válida.")

            // Paso 3: rotar según EXIF y ajustar lado mayor a <= 512 px
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            }
            val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            if (rotated !== decoded) decoded.recycle()

            val maxDim = maxOf(rotated.width, rotated.height)
            val finalBmp = if (maxDim > maxTarget) {
                val scale = maxTarget.toFloat() / maxDim.toFloat()
                val targetW = (rotated.width * scale).toInt().coerceAtLeast(1)
                val targetH = (rotated.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(rotated, targetW, targetH, true).also {
                    if (it !== rotated) rotated.recycle()
                }
            } else {
                rotated
            }

            val dir = File(appContext.filesDir, "custom_avatars")
            if (!dir.exists()) dir.mkdirs()
            val destFile = File(dir, "${matricula}_custom_${System.currentTimeMillis()}.jpg")
            FileOutputStream(destFile).use { out ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            finalBmp.recycle()

            deleteCustomAvatarFiles(matricula, keepPath = destFile.absolutePath)
            return destFile
        } finally {
            if (tempFile.exists()) tempFile.delete()
        }
    }

    // --- Gestión de salida y cambio entre titular e invitado ---

    private fun exitGuestSessionInternal() {
        backgroundSyncJob?.cancel()
        _isBackgroundSyncing.value = false
        _syncStatusMessage.value = null
        val hadGuest = guestCredentials != null || NativeBridge.isGuestSession()
        if (hadGuest) {
            guestHttpClient.logoutBestEffort()
        }
        guestHttpClient.clearMemoryCookies()
        guestCredentials = null
        NativeBridge.endGuestSession()
        val guestAvatar = File(appContext.cacheDir, "guest_avatar.jpg")
        if (guestAvatar.exists()) guestAvatar.delete()
    }

    fun resumeOwnerSession() {
        exitGuestSessionInternal()
    }

    suspend fun exitGuestSession() = withContext(Dispatchers.IO) {
        exitGuestSessionInternal()
    }

    suspend fun forgetOwnerAccount() = withContext(Dispatchers.IO) {
        backgroundSyncJob?.cancel()
        _isBackgroundSyncing.value = false
        _syncStatusMessage.value = null
        exitGuestSessionInternal()
        val mat = sessionStore.getMatricula().orEmpty()
        ownerHttpClient.logoutBestEffort()
        ownerHttpClient.clearMemoryCookies()
        if (mat.isNotEmpty()) {
            NativeBridge.clearAcademicData(mat)
            File(appContext.filesDir, "avatars/$mat.jpg").delete()
        }
        sessionStore.clear()
        bumpSyncRevision()
    }

    suspend fun logout() = forgetOwnerAccount()

    companion object {
        private const val TAG = "CobaemSync"

        @Volatile
        private var INSTANCE: CobaemRepository? = null

        fun getInstance(context: Context): CobaemRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: CobaemRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
