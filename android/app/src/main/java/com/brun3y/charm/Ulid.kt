package com.brun3y.charm

import java.security.SecureRandom

/**
 * ULID mínimo (26 caracteres Crockford base32: 48 bits de tiempo + 80 de
 * aleatoriedad), para el contrato de mensajes de docs/integration.md §4.
 * Sirve para emparejar petición/respuesta y detectar reintentos; no es un
 * secreto ni sustituye autenticación.
 */
object Ulid {
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    private val random = SecureRandom()

    fun new(): String {
        val time = System.currentTimeMillis()
        val sb = StringBuilder(26)
        // 10 caracteres de tiempo (48 bits).
        var t = time
        val timeChars = CharArray(10)
        for (i in 9 downTo 0) {
            timeChars[i] = ALPHABET[(t and 0x1F).toInt()]
            t = t shr 5
        }
        sb.append(timeChars)
        // 16 caracteres aleatorios (80 bits).
        repeat(16) { sb.append(ALPHABET[random.nextInt(32)]) }
        return sb.toString()
    }

    /** Sufijo corto y estable por instalación para el asunto del correo. */
    fun shortTag(): String {
        val hex = "0123456789abcdef"
        return buildString { repeat(4) { append(hex[random.nextInt(16)]) } }
    }
}
