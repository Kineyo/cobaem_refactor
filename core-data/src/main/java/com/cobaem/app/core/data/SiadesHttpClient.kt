package com.cobaem.app.core.data

import android.util.Log
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Transporte TLS delgado y cancelable para SIADES.
 * No parsea HTML ni almacena modelos: entrega el HTML crudo al backend C++17.
 */
class SiadesHttpClient(
    private val sessionStore: SecureSessionStore?,
    private val persistCookies: Boolean = true
) {

    private val cookieLock = Any()
    private val cookieMemory = ConcurrentHashMap<String, List<Cookie>>()

    private val cookieJar = object : CookieJar {
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            synchronized(cookieLock) {
                val now = System.currentTimeMillis()
                val existing = (cookieMemory[url.host] ?: restoreLocked(url.host, now)).toMutableList()
                for (incoming in cookies) {
                    existing.removeAll {
                        it.name == incoming.name && it.domain == incoming.domain && it.path == incoming.path
                    }
                    if (!incoming.persistent || incoming.expiresAt > now) {
                        existing.add(incoming)
                    }
                }
                cookieMemory[url.host] = existing
                if (persistCookies && sessionStore != null) {
                    val encoded = CookieSerializer.encode(
                        existing.map { c ->
                            StoredCookieRecord(
                                name = c.name,
                                value = c.value,
                                domain = c.domain,
                                path = c.path,
                                expiresAt = if (c.persistent) c.expiresAt else Long.MAX_VALUE,
                                secure = c.secure,
                                httpOnly = c.httpOnly,
                                hostOnly = c.hostOnly
                            )
                        }
                    )
                    sessionStore.saveCookies(url.host, encoded)
                }
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            synchronized(cookieLock) {
                val now = System.currentTimeMillis()
                val all = cookieMemory[url.host] ?: restoreLocked(url.host, now).also {
                    cookieMemory[url.host] = it
                }
                val valid = all.filter { !it.persistent || it.expiresAt > now }
                if (valid.size != all.size) {
                    cookieMemory[url.host] = valid
                }
                return valid.filter { it.matches(url) }
            }
        }

        private fun restoreLocked(host: String, nowMs: Long): List<Cookie> {
            if (!persistCookies || sessionStore == null) return emptyList()
            val raw = sessionStore.loadCookies(host) ?: return emptyList()
            return CookieSerializer.decode(raw, host, nowMs).mapNotNull { rec ->
                try {
                    Cookie.Builder().apply {
                        name(rec.name)
                        value(rec.value)
                        if (rec.hostOnly) hostOnlyDomain(rec.domain) else domain(rec.domain)
                        path(rec.path)
                        if (rec.expiresAt != Long.MAX_VALUE) expiresAt(rec.expiresAt)
                        if (rec.secure) secure()
                        if (rec.httpOnly) httpOnly()
                    }.build()
                } catch (_: Throwable) {
                    null
                }
            }
        }
    }

    private val baseClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .callTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val noRedirectClient = baseClient.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private suspend fun OkHttpClient.executeCancellable(req: Request): Response =
        suspendCancellableCoroutine { cont ->
            val call = newCall(req)
            cont.invokeOnCancellation {
                call.cancel()
            }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) cont.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    if (cont.isActive) {
                        cont.resume(response) { _, res, _ -> res.close() }
                    } else {
                        response.close()
                    }
                }
            })
        }

    suspend fun loginWeb(matricula: String, dia: String, mes: String, anio: String): Result<Unit> = runCatching {
        val t0 = System.nanoTime()
        val password = "${dia.trim().padStart(2, '0')}-${mes.trim().padStart(2, '0')}-${anio.trim()}"
        val body = FormBody.Builder()
            .add("al_matricula", matricula.trim())
            .add("contrasena", password)
            .build()
        val req = Request.Builder()
            .url(SiadesEndpoints.BASE_URL + SiadesEndpoints.LOGIN_VALIDAR)
            .header("User-Agent", USER_AGENT)
            .post(body)
            .build()
        try {
            noRedirectClient.executeCancellable(req).use { resp ->
                val elapsedMs = (System.nanoTime() - t0) / 1_000_000L
                val code = resp.code
                val location = resp.header("Location").orEmpty()
                Log.i(TAG, "POST ${SiadesEndpoints.LOGIN_VALIDAR} HTTP=$code ${elapsedMs}ms")
                if (code == 302 || code == 303) {
                    if (location.contains("login", ignoreCase = true) && !location.contains("dashboard", ignoreCase = true)) {
                        throw IllegalStateException("Credenciales inválidas en SIADES.")
                    }
                    if (location.isBlank() || (!location.contains("dashboard", ignoreCase = true) && location.contains("error", ignoreCase = true))) {
                        throw IllegalStateException("Credenciales inválidas en SIADES.")
                    }
                    return@runCatching
                }
                if (code == 200) {
                    val text = resp.body?.string().orEmpty()
                    if (isLoginPage(resp.request.url.toString(), text) ||
                        (text.contains("al_matricula", ignoreCase = true) && !text.contains("Cerrar sesi", ignoreCase = true))
                    ) {
                        throw IllegalStateException("Credenciales inválidas o sesión rechazada.")
                    }
                    return@runCatching
                }
                throw IllegalStateException("Error del servidor SIADES (HTTP $code)")
            }
        } catch (t: Throwable) {
            val elapsedMs = (System.nanoTime() - t0) / 1_000_000L
            Log.w(TAG, "POST ${SiadesEndpoints.LOGIN_VALIDAR} FAIL ${elapsedMs}ms: ${t.message}")
            throw t
        }
    }

    suspend fun fetchPage(path: String): Result<String> = runCatching {
        val t0 = System.nanoTime()
        val url = if (path.startsWith("http")) path else SiadesEndpoints.BASE_URL + path
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        try {
            baseClient.executeCancellable(req).use { resp ->
                if (!resp.isSuccessful) {
                    val elapsedMs = (System.nanoTime() - t0) / 1_000_000L
                    Log.w(TAG, "GET $path HTTP=${resp.code} ${elapsedMs}ms")
                    throw IllegalStateException("HTTP ${resp.code} al consultar $path")
                }
                val finalUrl = resp.request.url.toString()
                val html = resp.body?.string().orEmpty()
                val elapsedMs = (System.nanoTime() - t0) / 1_000_000L
                val sizeKb = html.toByteArray(Charsets.UTF_8).size / 1024
                Log.i(TAG, "GET $path HTTP=${resp.code} ${elapsedMs}ms ${sizeKb}KB enc=${resp.header("Content-Encoding") ?: "none"}")
                if (isLoginPage(finalUrl, html)) {
                    throw SessionExpiredException("La sesión SIADES expiró.")
                }
                html
            }
        } catch (t: Throwable) {
            val elapsedMs = (System.nanoTime() - t0) / 1_000_000L
            Log.w(TAG, "GET $path FAIL ${elapsedMs}ms: ${t.message}")
            throw t
        }
    }

    suspend fun downloadAvatar(matricula: String, targetFile: File): Result<File> = runCatching {
        val t0 = System.nanoTime()
        val path = "${SiadesEndpoints.FOTO_ALUMNO_PREFIX}${matricula.trim()}.jpg"
        val req = Request.Builder()
            .url("${SiadesEndpoints.BASE_URL}$path")
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        try {
            baseClient.executeCancellable(req).use { resp ->
                val elapsedMs = (System.nanoTime() - t0) / 1_000_000L
                if (!resp.isSuccessful) {
                    Log.w(TAG, "GET $path HTTP=${resp.code} ${elapsedMs}ms")
                    throw IllegalStateException("Sin foto disponible (HTTP ${resp.code})")
                }
                val finalUrl = resp.request.url.toString()
                if (finalUrl.contains("/siades/login", ignoreCase = true)) {
                    throw SessionExpiredException("La sesión SIADES expiró.")
                }
                val bytes = resp.body?.bytes() ?: throw IllegalStateException("Respuesta vacía")
                if (!SiadesPhotoExtractor.isSupportedImageBytes(bytes)) {
                    throw IllegalStateException("La respuesta de avatar no es una imagen válida.")
                }
                Log.i(TAG, "GET $path HTTP=${resp.code} ${elapsedMs}ms ${bytes.size}B")
                writeBytesAtomically(targetFile, bytes)
                targetFile
            }
        } catch (t: Throwable) {
            val elapsedMs = (System.nanoTime() - t0) / 1_000_000L
            Log.w(TAG, "GET $path FAIL ${elapsedMs}ms: ${t.message}")
            throw t
        }
    }

    suspend fun submitSimplePost(path: String): Result<String> = runCatching {
        val t0 = System.nanoTime()
        val url = if (path.startsWith("http")) path else SiadesEndpoints.BASE_URL + path
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .post(FormBody.Builder().build())
            .build()
        try {
            baseClient.executeCancellable(req).use { resp ->
                val elapsedMs = (System.nanoTime() - t0) / 1_000_000L
                Log.i(TAG, "POST $path HTTP=${resp.code} ${elapsedMs}ms")
                if (!resp.isSuccessful && resp.code !in 301..303) {
                    throw IllegalStateException("HTTP ${resp.code} al enviar solicitud")
                }
                val finalUrl = resp.request.url.toString()
                val bodyText = resp.body?.string().orEmpty()
                if (isLoginPage(finalUrl, bodyText)) {
                    throw SessionExpiredException("La sesión SIADES expiró.")
                }
                bodyText
            }
        } catch (t: Throwable) {
            val elapsedMs = (System.nanoTime() - t0) / 1_000_000L
            Log.w(TAG, "POST $path FAIL ${elapsedMs}ms: ${t.message}")
            throw t
        }
    }

    fun clearMemoryCookies() {
        synchronized(cookieLock) {
            cookieMemory.clear()
        }
    }

    fun clearAllCookies() {
        synchronized(cookieLock) {
            cookieMemory.clear()
            if (persistCookies) {
                sessionStore?.clearAllCookies()
            }
        }
    }

    fun logoutBestEffort() {
        runCatching {
            val req = Request.Builder()
                .url(SiadesEndpoints.BASE_URL + SiadesEndpoints.LOGOUT)
                .header("User-Agent", USER_AGENT)
                .get()
                .build()
            baseClient.newCall(req).execute().close()
        }
    }

    class SessionExpiredException(message: String) : Exception(message)

    companion object {
        private const val TAG = "CobaemSync"
        private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 COBAEM/2.0"

        internal fun isLoginPage(finalUrl: String, html: String): Boolean {
            if (finalUrl.contains("/siades/login", ignoreCase = true)) return true
            return html.contains("al_matricula", ignoreCase = true) &&
                html.contains("contrasena", ignoreCase = true)
        }

        internal fun writeBytesAtomically(target: File, bytes: ByteArray) {
            target.parentFile?.mkdirs()
            val tmp = File(target.parentFile, "${target.name}.${System.nanoTime()}.tmp")
            try {
                tmp.writeBytes(bytes)
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
            } catch (t: Throwable) {
                if (tmp.exists()) tmp.delete()
                throw t
            }
        }
    }
}
