package com.vermaakv.privacyguardian.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/** Answer of one password check. [timesSeen] is 0 when the password was not found in any leak. */
sealed interface BreachAnswer {
    data class Done(val timesSeen: Int) : BreachAnswer
    data class Failed(val reason: String) : BreachAnswer
}

/**
 * The only network call in the app. Runs only after the user switches on online checks and taps
 * Check. HTTPS only, 10-second limits, no cookies, and only the 5-letter code prefix is sent.
 */
object BreachClient {
    private const val TIMEOUT_MS = 10_000
    private const val MAX_REPLY_CHARS = 200_000

    /** Must run off the main thread. */
    fun check(password: String): BreachAnswer {
        if (password.isEmpty()) return BreachAnswer.Failed("empty")
        val hash = PwnedPasswords.sha1Hex(password)
        return try {
            val reply = fetchRange(PwnedPasswords.prefix(hash))
            BreachAnswer.Done(PwnedPasswords.timesSeen(reply, PwnedPasswords.suffix(hash)))
        } catch (e: IOException) {
            BreachAnswer.Failed(e.javaClass.simpleName)
        }
    }

    /** Reads at most one character past the limit, so a broken or hostile reply cannot fill memory. */
    private fun readLimited(reader: java.io.Reader): String {
        val buf = CharArray(MAX_REPLY_CHARS + 1)
        val reply = StringBuilder()
        var n = 0
        while (n >= 0 && reply.length <= MAX_REPLY_CHARS) {
            n = reader.read(buf, 0, buf.size - reply.length)
            if (n > 0) reply.append(buf, 0, n)
        }
        if (reply.length > MAX_REPLY_CHARS) throw IOException("reply too long")
        return reply.toString()
    }

    private fun fetchRange(prefix: String): String {
        val conn = URL(PwnedPasswords.RANGE_URL + prefix).openConnection() as HttpsURLConnection
        try {
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            conn.useCaches = false
            // Padding makes every reply a similar size, so even the reply length gives nothing away.
            conn.setRequestProperty("Add-Padding", "true")
            conn.setRequestProperty("User-Agent", "PrivacyGuardian-Android")
            if (conn.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { readLimited(it) }
        } finally {
            conn.disconnect()
        }
    }
}
