package com.cobaem.app.core.data

import android.util.Log
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Transporte TLS delgado para SIADES.
 * No parsea HTML ni almacena modelos: entrega el HTML crudo al backend C++17.
 */
class SiadesHttpClient(
    private val sessionStore: SecureSessionStore?,
    private val persistCookies: Boolean = true
) {

    private val cookieMemory = ConcurrentHashMap<String, List<Cookie>>()

    private val cookieJar = object : CookieJar {
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            val existing = (cookieMemory[url.host] ?: restore(url.host)).toMutableList()
            for (incoming in cookies) {
                existing.removeAll { it.name == incoming.name && it.domain == incoming.domain }
                if (incoming.expiresAt > System.currentTimeMillis() || !incoming.persistent) {
                    existing.add(incoming)
                }
            }
            cookieMemory[url.host] = existing
            if (persistCookies && sessionStore != null) {
                val encoded = existing.joinToString("\n") { "${it.name}=${it.value};${it.domain};${it.path}" }
                sessionStore.saveCookies(url.host, encoded)
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            return cookieMemory[url.host] ?: restore(url.host).also { cookieMemory[url.host] = it }
        }

        private fun restore(host: String): List<Cookie> {
            if (!persistCookies || sessionStore == null) return emptyList()
            val raw = sessionStore.loadCookies(host) ?: return emptyList()
            return raw.lineSequence()
                .mapNotNull { line ->
                    val parts = line.split(";")
                    if (parts.isEmpty()) return@mapNotNull null
                    val kv = parts[0].split("=", limit = 2)
                    if (kv.size != 2) return@mapNotNull null
                    val domain = parts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: host
                    val path = parts.getOrNull(2)?.takeIf { it.isNotBlank() } ?: "/"
                    try {
                        Cookie.Builder()
                            .name(kv[0])
                            .value(kv[1])
                            .domain(domain)
                            .path(path)
                            .build()
                    } catch (_: Throwable) {
                        null
                    }
                }
                .toList()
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

    fun loginWeb(matricula: String, dia: String, mes: String, anio: String): Result<Unit> = runCatching {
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
            noRedirectClient.newCall(req).execute().use { resp ->
                val elapsedMs = (System.nanoTime() - t0) / 1_000_000L
                val code = resp.code
                val location = resp.header("Location").orEmpty()
                Log.i(TAG, "POST ${SiadesEndpoints.LOGIN_VALIDAR} HTTP=$code ${elapsedMs}ms")
                // SIADES redirige con 302/303 al dashboard cuando las credenciales son válidas.
                if (code == 302 || code == 303) {
                    if (location.contains("login", ignoreCase = true) && !location.contains("dashboard", ignoreCase = true)) {
                        throw IllegalStateException("Credenciales inválidas en SIADES.")
                    }
                    return@runCatching
                }
                if (code == 200) {
                    val text = resp.body?.string().orEmpty()
                    if (text.contains("al_matricula", ignoreCase = true) && !text.contains("dashboard", ignoreCase = true)) {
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

    fun fetchPage(path: String): Result<String> = runCatching {
        val t0 = System.nanoTime()
        val url = if (path.startsWith("http")) path else SiadesEndpoints.BASE_URL + path
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        try {
            baseClient.newCall(req).execute().use { resp ->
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
                if (finalUrl.contains("/siades/login", ignoreCase = true) ||
                    (html.contains("al_matricula", ignoreCase = true) && html.contains("contrasena", ignoreCase = true))
                ) {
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

    fun downloadAvatar(matricula: String, targetFile: File): Result<File> = runCatching {
        val t0 = System.nanoTime()
        val path = "${SiadesEndpoints.FOTO_ALUMNO_PREFIX}${matricula.trim()}.jpg"
        val req = Request.Builder()
            .url("${SiadesEndpoints.BASE_URL}$path")
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        try {
            baseClient.newCall(req).execute().use { resp ->
                val elapsedMs = (System.nanoTime() - t0) / 1_000_000L
                if (!resp.isSuccessful) {
                    Log.w(TAG, "GET $path HTTP=${resp.code} ${elapsedMs}ms")
                    throw IllegalStateException("Sin foto disponible (HTTP ${resp.code})")
                }
                val bytes = resp.body?.bytes() ?: throw IllegalStateException("Respuesta vacía")
                Log.i(TAG, "GET $path HTTP=${resp.code} ${elapsedMs}ms ${bytes.size}B")
                targetFile.parentFile?.mkdirs()
                targetFile.writeBytes(bytes)
                targetFile
            }
        } catch (t: Throwable) {
            val elapsedMs = (System.nanoTime() - t0) / 1_000_000L
            Log.w(TAG, "GET $path FAIL ${elapsedMs}ms: ${t.message}")
            throw t
        }
    }

    fun submitSimplePost(path: String): Result<String> = runCatching {
        val t0 = System.nanoTime()
        val url = if (path.startsWith("http")) path else SiadesEndpoints.BASE_URL + path
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .post(FormBody.Builder().build())
            .build()
        try {
            baseClient.newCall(req).execute().use { resp ->
                val elapsedMs = (System.nanoTime() - t0) / 1_000_000L
                Log.i(TAG, "POST $path HTTP=${resp.code} ${elapsedMs}ms")
                if (!resp.isSuccessful && resp.code !in 301..303) {
                    throw IllegalStateException("HTTP ${resp.code} al enviar solicitud")
                }
                resp.body?.string().orEmpty()
            }
        } catch (t: Throwable) {
            val elapsedMs = (System.nanoTime() - t0) / 1_000_000L
            Log.w(TAG, "POST $path FAIL ${elapsedMs}ms: ${t.message}")
            throw t
        }
    }

    fun clearMemoryCookies() {
        cookieMemory.clear()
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
    }
}
