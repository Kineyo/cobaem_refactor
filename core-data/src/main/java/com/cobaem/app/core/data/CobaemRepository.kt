package com.cobaem.app.core.data

import android.content.Context
import com.cobaem.app.core.native.NativeBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Repositorio delgado: toda la lógica de almacenamiento, parseo y cálculo
 * vive en C++17 (NativeBridge / libcobaem_core.so).
 */
class CobaemRepository private constructor(private val appContext: Context) {

    private val sessionStore = SecureSessionStore(appContext)
    private val httpClient = SiadesHttpClient(sessionStore)

    init {
        val dbPath = appContext.filesDir.absolutePath + "/cobaem_offline.db"
        if (!NativeBridge.isInitialized()) {
            NativeBridge.initDatabase(dbPath)
        }
    }

    fun hasSavedSession(): Boolean = sessionStore.getCredentials() != null

    fun getSavedMatricula(): String? = sessionStore.getMatricula()

    fun hasOfflineData(): Boolean {
        val mat = sessionStore.getMatricula() ?: return false
        return loadDashboard(mat).valid || loadCalificaciones(mat).items.isNotEmpty()
    }

    fun loadDashboard(matricula: String? = null): AlumnoPerfil {
        val mat = matricula ?: sessionStore.getMatricula().orEmpty()
        val obj = runCatching { JSONObject(NativeBridge.getDashboardJson(mat)) }.getOrDefault(JSONObject())
        return AlumnoPerfil(
            matricula = obj.optString("matricula", mat),
            nombreCompleto = obj.optString("nombreCompleto", ""),
            estado = obj.optString("estado", ""),
            inscrito = obj.optString("inscrito", ""),
            capacitacion = obj.optString("capacitacion", ""),
            semestre = obj.optString("semestre", ""),
            grupoActual = obj.optString("grupoActual", ""),
            plantel = obj.optString("plantel", ""),
            fotoLocalPath = obj.optString("fotoLocalPath", ""),
            updatedAt = obj.optLong("updatedAt", 0L),
            valid = obj.optBoolean("valid", false)
        )
    }

    fun loadCalificaciones(matricula: String? = null, semestreFilter: Int = 0): CalificacionesPayload {
        val mat = matricula ?: sessionStore.getMatricula().orEmpty()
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
        val mat = matricula ?: sessionStore.getMatricula().orEmpty()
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
        val mat = matricula ?: sessionStore.getMatricula().orEmpty()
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
        val mat = matricula ?: sessionStore.getMatricula().orEmpty()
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
        val mat = matricula ?: sessionStore.getMatricula().orEmpty()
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

    suspend fun loginAndSync(matricula: String, dia: String, mes: String, anio: String): Result<String> =
        withContext(Dispatchers.IO) {
            val cleanMat = matricula.trim()
            httpClient.loginWeb(cleanMat, dia, mes, anio).getOrElse { return@withContext Result.failure(it) }
            sessionStore.saveCredentials(cleanMat, dia, mes, anio)
            val syncRes = syncAllInternal(cleanMat, force = true, reauthIfExpired = false)
            if (syncRes.isSuccess) Result.success(cleanMat)
            else Result.failure(syncRes.exceptionOrNull() ?: IllegalStateException("Error al sincronizar datos"))
        }

    suspend fun syncAll(force: Boolean): Result<Int> = withContext(Dispatchers.IO) {
        val mat = sessionStore.getMatricula()
            ?: return@withContext Result.failure(IllegalStateException("Sin sesión iniciada"))
        syncAllInternal(mat, force = force, reauthIfExpired = true)
    }

    private fun syncAllInternal(matricula: String, force: Boolean, reauthIfExpired: Boolean): Result<Int> {
        val maxAge = 86_400L
        var updatedSections = 0
        var firstError: Throwable? = null

        fun fetchWithAutoLogin(path: String): Result<String> {
            val res = httpClient.fetchPage(path)
            if (res.isFailure && reauthIfExpired && res.exceptionOrNull() is SiadesHttpClient.SessionExpiredException) {
                val creds = sessionStore.getCredentials() ?: return res
                val login = httpClient.loginWeb(creds.matricula, creds.dia, creds.mes, creds.anio)
                if (login.isSuccess) {
                    return httpClient.fetchPage(path)
                }
                return Result.failure(login.exceptionOrNull() ?: res.exceptionOrNull()!!)
            }
            return res
        }

        val tasks: List<Pair<String, () -> Boolean>> = listOf(
            "dashboard" to {
                fetchWithAutoLogin(SiadesEndpoints.DASHBOARD)
                    .onFailure { if (firstError == null) firstError = it }
                    .getOrNull()?.let { NativeBridge.ingestDashboardHtml(matricula, it) } ?: false
            },
            "calificaciones" to {
                fetchWithAutoLogin(SiadesEndpoints.CALIFICACIONES)
                    .onFailure { if (firstError == null) firstError = it }
                    .getOrNull()?.let { NativeBridge.ingestCalificacionesHtml(matricula, it) } ?: false
            },
            "materias" to {
                fetchWithAutoLogin(SiadesEndpoints.MATERIAS)
                    .onFailure { if (firstError == null) firstError = it }
                    .getOrNull()?.let { NativeBridge.ingestMateriasHtml(matricula, it) } ?: false
            },
            "pagos" to {
                fetchWithAutoLogin(SiadesEndpoints.PAGOS)
                    .onFailure { if (firstError == null) firstError = it }
                    .getOrNull()?.let { NativeBridge.ingestPagosHtml(matricula, it) } ?: false
            },
            "docentes" to {
                fetchWithAutoLogin(SiadesEndpoints.DOCENTES)
                    .onFailure { if (firstError == null) firstError = it }
                    .getOrNull()?.let { NativeBridge.ingestDocentesHtml(matricula, it) } ?: false
            },
            "evaluacion_docente" to {
                fetchWithAutoLogin(SiadesEndpoints.EVALUACION_DOCENTE)
                    .getOrNull()?.let { NativeBridge.ingestEvaluacionHtml(matricula, it) } ?: false
            },
            "solicitud_constancia" to {
                fetchWithAutoLogin(SiadesEndpoints.SOLICITUD_CONSTANCIA)
                    .getOrNull()?.let { NativeBridge.ingestSolicitudHtml(matricula, "constancia", it) } ?: false
            },
            "solicitud_credencial" to {
                fetchWithAutoLogin(SiadesEndpoints.SOLICITUD_CREDENCIAL)
                    .getOrNull()?.let { NativeBridge.ingestSolicitudHtml(matricula, "credencial", it) } ?: false
            }
        )

        for ((section, runner) in tasks) {
            if (force || NativeBridge.shouldSync(section, maxAge)) {
                if (runner()) updatedSections++
            }
        }

        // Descarga opcional de foto del alumno (si no existe o si se forzó sync).
        val avatarFile = File(appContext.filesDir, "avatars/$matricula.jpg")
        if (force || !avatarFile.exists()) {
            httpClient.downloadAvatar(matricula, avatarFile).onSuccess { f ->
                NativeBridge.updateFotoPath(matricula, f.absolutePath)
            }
        }

        return if (updatedSections > 0 || firstError == null) {
            Result.success(updatedSections)
        } else {
            Result.failure(firstError!!)
        }
    }

    suspend fun requestSolicitud(tipo: String): Result<String> = withContext(Dispatchers.IO) {
        val mat = sessionStore.getMatricula()
            ?: return@withContext Result.failure(IllegalStateException("Sin sesión iniciada"))
        val endpoint = if (tipo == "constancia") {
            SiadesEndpoints.SOLICITUD_CONSTANCIA_NUEVA
        } else {
            SiadesEndpoints.SOLICITUD_CREDENCIAL_NUEVA
        }
        val postResult = httpClient.submitSimplePost(endpoint)
        if (postResult.isFailure) {
            return@withContext Result.failure(postResult.exceptionOrNull()!!)
        }
        // Refrescar estado de la solicitud después del POST
        val listPath = if (tipo == "constancia") SiadesEndpoints.SOLICITUD_CONSTANCIA else SiadesEndpoints.SOLICITUD_CREDENCIAL
        httpClient.fetchPage(listPath).onSuccess { NativeBridge.ingestSolicitudHtml(mat, tipo, it) }
        Result.success("Solicitud enviada correctamente. Verifica tu estado en SIADES.")
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        val mat = sessionStore.getMatricula().orEmpty()
        httpClient.logoutBestEffort()
        if (mat.isNotEmpty()) {
            NativeBridge.clearAcademicData(mat)
            File(appContext.filesDir, "avatars/$mat.jpg").delete()
        }
        sessionStore.clear()
    }

    companion object {
        @Volatile
        private var INSTANCE: CobaemRepository? = null

        fun getInstance(context: Context): CobaemRepository {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: CobaemRepository(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
