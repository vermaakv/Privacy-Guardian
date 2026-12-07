package com.vermaakv.privacyguardian.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashLogTest {
    @Test
    fun formatPutsVersionsAndPhoneFirst() {
        val text = CrashLog.format("1.0.9", "14", "Samsung SM-A155F", "java.lang.IllegalStateException: boom")
        assertTrue(text.startsWith("Privacy Guardian 1.0.9\nAndroid 14\nPhone Samsung SM-A155F\n\n"))
        assertTrue(text.endsWith("boom"))
    }

    @Test
    fun formatCutsVeryLongTraces() {
        val text = CrashLog.format("1", "12", "x", "a".repeat(20_000))
        assertEquals(6000, text.length)
    }
}
