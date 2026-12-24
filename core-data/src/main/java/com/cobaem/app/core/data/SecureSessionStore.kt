package com.cobaem.app.core.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecureSessionStore(context: Context) {
    private val prefs: SharedPreferences = createPrefs(context.applicationContext)

    private fun createPrefs(context: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Throwable) {
            context.getSharedPreferences(PREFS_FALLBACK_NAME, Context.MODE_PRIVATE)
        }
    }

    fun saveCredentials(matricula: String, dia: String, mes: String, anio: String) {
        prefs.edit()
            .putString(KEY_MATRICULA, matricula.trim())
            .putString(KEY_DIA, dia.trim().padStart(2, '0'))
            .putString(KEY_MES, mes.trim().padStart(2, '0'))
            .putString(KEY_ANIO, anio.trim())
            .apply()
    }

    fun getCredentials(): SavedCredentials? {
        val m = prefs.getString(KEY_MATRICULA, null) ?: return null
        val d = prefs.getString(KEY_DIA, null) ?: return null
        val ms = prefs.getString(KEY_MES, null) ?: return null
        val a = prefs.getString(KEY_ANIO, null) ?: return null
        if (m.isBlank() || d.isBlank() || ms.isBlank() || a.isBlank()) return null
        return SavedCredentials(m, d, ms, a)
    }

    fun getMatricula(): String? = prefs.getString(KEY_MATRICULA, null)?.takeIf { it.isNotBlank() }

    fun saveCookies(host: String, serialized: String) {
        prefs.edit().putString("cookie_$host", serialized).apply()
    }

    fun loadCookies(host: String): String? = prefs.getString("cookie_$host", null)

    fun clear() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "cobaem_secure_session"
        private const val PREFS_FALLBACK_NAME = "cobaem_private_session"
        private const val KEY_MATRICULA = "matricula"
        private const val KEY_DIA = "dia"
        private const val KEY_MES = "mes"
        private const val KEY_ANIO = "anio"
    }
}
