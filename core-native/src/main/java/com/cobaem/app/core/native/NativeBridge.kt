package com.cobaem.app.core.native

/**
 * Puente JNI ligero hacia el núcleo nativo C++17 (libcobaem_core.so).
 * Incluye respaldo en Kotlin puro para pruebas unitarias en JVM sin .so.
 */
object NativeBridge {
    private val nativeLoaded: Boolean = try {
        System.loadLibrary("cobaem_core")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    fun coreInfo(): String {
        return if (nativeLoaded) {
            nativeCoreInfo()
        } else {
            "Kotlin fallback (núcleo nativo C++17 no cargado)"
        }
    }

    fun evaluateDilemaStyle(empatia: Int, justicia: Int, bienestar: Int): String {
        return if (nativeLoaded) {
            nativeEvaluateDilemaStyle(empatia, justicia, bienestar)
        } else {
            val maxVal = maxOf(empatia, justicia, bienestar)
            val minVal = minOf(empatia, justicia, bienestar)
            when {
                maxVal - minVal <= 10 -> "Equilibrado"
                empatia >= justicia && empatia >= bienestar -> if (justicia >= bienestar) "Mediador" else "Protector"
                justicia >= empatia && justicia >= bienestar -> "Justiciero"
                else -> "Pragmático"
            }
        }
    }

    /**
     * Genera un reto aritmético: [a, b, op (0=+, 1=-), respuestaCorrecta]
     */
    fun generateMathPair(seed: Int, difficulty: Int): IntArray {
        return if (nativeLoaded) {
            nativeGenerateMathPair(seed, difficulty)
        } else {
            val limit = (10 + difficulty * 3).coerceIn(5, 50)
            var a = ((seed.toLong() and 0x7fffffffL) % limit).toInt() + 1
            var b = (((seed.toLong() * 31 + 7) and 0x7fffffffL) % limit).toInt() + 1
            val op = (seed and 1)
            if (op == 1 && b > a) {
                val tmp = a
                a = b
                b = tmp
            }
            val correct = if (op == 0) a + b else a - b
            intArrayOf(a, b, op, correct)
        }
    }

    private external fun nativeCoreInfo(): String
    private external fun nativeEvaluateDilemaStyle(empatia: Int, justicia: Int, bienestar: Int): String
    private external fun nativeGenerateMathPair(seed: Int, difficulty: Int): IntArray
}
