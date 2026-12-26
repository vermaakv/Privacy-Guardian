package com.vermaakv.privacyguardian.data

import java.security.MessageDigest
import java.util.Locale

/**
 * The parts of the password breach check that need no internet, kept apart so they can be tested.
 *
 * k-anonymity: only the first 5 of the 40 letters of the password's SHA-1 code are sent. The
 * service answers with every known code that starts with them, and the phone looks for the rest
 * itself. The password, and even its full code, never leave the phone.
 */
object PwnedPasswords {
    const val PREFIX_CHARS = 5
    const val RANGE_URL = "https://api.pwnedpasswords.com/range/"

    /** Upper-case hex SHA-1 of [password]. */
    fun sha1Hex(password: String): String =
        MessageDigest.getInstance("SHA-1").digest(password.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02X".format(it) }

    fun prefix(hash: String): String = hash.take(PREFIX_CHARS)

    fun suffix(hash: String): String = hash.drop(PREFIX_CHARS)

    /**
     * How many times the password appears in known leaks, from the service's reply lines
     * "SUFFIX:COUNT". Padding lines have count 0 and are ignored. 0 means not found.
     */
    fun timesSeen(reply: String, suffix: String): Int {
        val wanted = suffix.uppercase(Locale.ROOT)
        return reply.lineSequence()
            .map { it.trim() }
            .filter { it.contains(':') }
            .firstOrNull { it.substringBefore(':').uppercase(Locale.ROOT) == wanted }
            ?.substringAfter(':')?.trim()?.toIntOrNull() ?: 0
    }
}
