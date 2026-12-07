package com.vermaakv.privacyguardian.ui

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

/** Reads text aloud with the phone's own voice (no internet needed), for simple mode. */
class Speaker(context: Context) : TextToSpeech.OnInitListener {
    private val tts = TextToSpeech(context.applicationContext, this)
    private var ready = false

    override fun onInit(status: Int) {
        ready = status == TextToSpeech.SUCCESS
        if (!ready) Log.w(TAG, "Text-to-speech is not available on this phone")
    }

    /** Returns false when the phone cannot speak, so the screen can say so. */
    fun speak(text: String, hindi: Boolean): Boolean {
        if (!ready) return false
        tts.language = if (hindi) Locale.forLanguageTag("hi-IN") else Locale.forLanguageTag("en-IN")
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pg")
        return true
    }

    fun shutdown() = tts.shutdown()

    private companion object {
        const val TAG = "Speaker"
    }
}
