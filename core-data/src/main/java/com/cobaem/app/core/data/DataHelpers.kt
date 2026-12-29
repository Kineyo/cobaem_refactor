package com.cobaem.app.core.data

import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Calendar
import java.util.GregorianCalendar

/**
 * Validación pura de fecha de nacimiento usada como contraseña en SIADES (DD-MM-AAAA).
 */
object DateInputValidator {
    fun validateBirthDate(diaRaw: String, mesRaw: String, anioRaw: String): String? {
        val d = diaRaw.trim()
        val m = mesRaw.trim()
        val y = anioRaw.trim()
        if (d.isEmpty() || m.isEmpty() || y.isEmpty()) {
            return "Completa tu fecha de nacimiento (día, mes y año)."
        }
        val day = d.toIntOrNull() ?: return "El día debe ser numérico."
        val month = m.toIntOrNull() ?: return "El mes debe ser numérico."
        val year = y.toIntOrNull() ?: return "El año debe ser numérico."
        if (y.length != 4 || year < 1940 || year > 2025) {
            return "Ingresa un año válido de 4 dígitos (1940–2025)."
        }
        if (month !in 1..12) {
            return "El mes debe estar entre 01 y 12."
        }
        val maxDay = when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if (GregorianCalendar().isLeapYear(year)) 29 else 28
            else -> 31
        }
        if (day !in 1..maxDay) {
            return "El día debe estar entre 01 y ${maxDay.toString().padStart(2, '0')} para ese mes."
        }
        val now = Calendar.getInstance()
        val picked = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day)
        }
        if (picked.after(now)) {
            return "La fecha de nacimiento no puede ser futura."
        }
        return null
    }
}

data class StoredCookieRecord(
    val name: String,
    val value: String,
    val domain: String,
    val path: String,
    val expiresAt: Long,
    val secure: Boolean,
    val httpOnly: Boolean,
    val hostOnly: Boolean
)

/**
 * Serializador puro Kotlin (UTF-8 URL-encoded) para cookies.
 * Preserva expiración/atributos y soporta ';', '\n' o cualquier carácter especial
 * sin depender de org.json.
 */
object CookieSerializer {
    private const val HEADER_V2 = "v2|"

    private fun enc(s: String): String = URLEncoder.encode(s, "UTF-8")
    private fun dec(s: String): String = URLDecoder.decode(s, "UTF-8")

    fun encode(records: List<StoredCookieRecord>): String {
        if (records.isEmpty()) return ""
        return buildString {
            append(HEADER_V2)
            records.forEachIndexed { idx, c ->
                if (idx > 0) append('\n')
                append(enc(c.name)).append('\t')
                append(enc(c.value)).append('\t')
                append(enc(c.domain)).append('\t')
                append(enc(c.path)).append('\t')
                append(c.expiresAt).append('\t')
                append(if (c.secure) '1' else '0').append('\t')
                append(if (c.httpOnly) '1' else '0').append('\t')
                append(if (c.hostOnly) '1' else '0')
            }
        }
    }

    fun decode(raw: String, fallbackHost: String, nowMs: Long = System.currentTimeMillis()): List<StoredCookieRecord> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (trimmed.startsWith(HEADER_V2)) {
            val payload = trimmed.removePrefix(HEADER_V2)
            return payload.lineSequence()
                .mapNotNull { line ->
                    val cols = line.split('\t')
                    if (cols.size < 8) return@mapNotNull null
                    runCatching {
                        val name = dec(cols[0])
                        if (name.isEmpty()) return@mapNotNull null
                        val expiresAt = cols[4].toLongOrNull() ?: Long.MAX_VALUE
                        if (expiresAt <= nowMs) return@mapNotNull null
                        StoredCookieRecord(
                            name = name,
                            value = dec(cols[1]),
                            domain = dec(cols[2]).ifBlank { fallbackHost },
                            path = dec(cols[3]).ifBlank { "/" },
                            expiresAt = expiresAt,
                            secure = cols[5] == "1",
                            httpOnly = cols[6] == "1",
                            hostOnly = cols[7] == "1"
                        )
                    }.getOrNull()
                }
                .toList()
        }
        // Compatibilidad con formato legacy "name=val;domain;path"
        return trimmed.lineSequence()
            .mapNotNull { line ->
                val parts = line.split(";")
                if (parts.isEmpty()) return@mapNotNull null
                val kv = parts[0].split("=", limit = 2)
                if (kv.size != 2 || kv[0].isEmpty()) return@mapNotNull null
                StoredCookieRecord(
                    name = kv[0],
                    value = kv[1],
                    domain = parts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: fallbackHost,
                    path = parts.getOrNull(2)?.takeIf { it.isNotBlank() } ?: "/",
                    expiresAt = Long.MAX_VALUE,
                    secure = false,
                    httpOnly = false,
                    hostOnly = false
                )
            }
            .toList()
    }
}
