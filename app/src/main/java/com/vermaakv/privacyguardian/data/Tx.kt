package com.vermaakv.privacyguardian.data

/** One piece of screen text in both languages. Every user-facing text in the app is a [Tx]. */
data class Tx(val en: String, val hi: String) {
    fun get(hindi: Boolean): String = if (hindi) hi else en
}
