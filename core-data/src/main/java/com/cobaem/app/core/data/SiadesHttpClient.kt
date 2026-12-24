package com.cobaem.app.core.data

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
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val noRedirectClient = baseClient.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    fun loginWeb(matricula: String, dia: String, mes: String, anio: String): Result<Unit> = runCatching {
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
        noRedirectClient.newCall(req).execute().use { resp ->
            val code = resp.code
            val location = resp.header("Location").orEmpty()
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
    }

    fun fetchPage(path: String): Result<String> = runCatching {
        val url = if (path.startsWith("http")) path else SiadesEndpoints.BASE_URL + path
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        baseClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("HTTP ${resp.code} al consultar $path")
            }
            val finalUrl = resp.request.url.toString()
            val html = resp.body?.string().orEmpty()
            if (finalUrl.contains("/siades/login", ignoreCase = true) ||
                (html.contains("al_matricula", ignoreCase = true) && html.contains("contrasena", ignoreCase = true))
            ) {
                throw SessionExpiredException("La sesión SIADES expiró.")
            }
            html
        }
    }

    fun downloadAvatar(matricula: String, targetFile: File): Result<File> = runCatching {
        val req = Request.Builder()
            .url("${SiadesEndpoints.BASE_URL}${SiadesEndpoints.FOTO_ALUMNO_PREFIX}${matricula.trim()}.jpg")
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        baseClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("Sin foto disponible (HTTP ${resp.code})")
            val bytes = resp.body?.bytes() ?: throw IllegalStateException("Respuesta vacía")
            targetFile.parentFile?.mkdirs()
            targetFile.writeBytes(bytes)
            targetFile
        }
    }

    fun submitSimplePost(path: String): Result<String> = runCatching {
        val url = if (path.startsWith("http")) path else SiadesEndpoints.BASE_URL + path
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .post(FormBody.Builder().build())
            .build()
        baseClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful && resp.code !in 301..303) {
                throw IllegalStateException("HTTP ${resp.code} al enviar solicitud")
            }
            resp.body?.string().orEmpty()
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
        private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 COBAEM/2.0"
    }
}
