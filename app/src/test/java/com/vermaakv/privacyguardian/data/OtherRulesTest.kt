package com.vermaakv.privacyguardian.data

import com.vermaakv.privacyguardian.data.TestApps.P
import com.vermaakv.privacyguardian.data.TestApps.app
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream

class OtherRulesTest {
    @Test
    fun installSourceClassification() {
        assertEquals(InstallSource.PLAY_STORE, InstallSources.classify("com.android.vending", false))
        assertEquals(InstallSource.PLAY_STORE, InstallSources.classify("com.android.vending", true))
        assertEquals(InstallSource.OTHER_STORE, InstallSources.classify("com.sec.android.app.samsungapps", false))
        assertEquals(InstallSource.PREINSTALLED, InstallSources.classify(null, true))
        assertEquals(InstallSource.OUTSIDE_STORE, InstallSources.classify(null, false))
        assertEquals(InstallSource.OUTSIDE_STORE, InstallSources.classify("com.google.android.packageinstaller", false))
    }

    /** Bug 7 Dec: Samsung Notes, Calculator etc. were shown as "Not from an app store". */
    @Test
    fun makerSignedAndRestoredApps() {
        assertEquals(InstallSource.MAKER_SIGNED, InstallSources.classify(null, false, makerSigned = true))
        assertEquals(InstallSource.RESTORED, InstallSources.classify("com.sec.android.easyMover", false))
        // A file install or one started by another app is never trusted on the key alone.
        assertEquals(InstallSource.OUTSIDE_STORE,
            InstallSources.classify("com.google.android.packageinstaller", false, makerSigned = true))
        assertEquals(InstallSource.OUTSIDE_STORE,
            InstallSources.classify(null, false, makerSigned = true, startedByOtherApp = true))
    }

    @Test
    fun snapshotRoundTrip() {
        val snaps = listOf(AppSnap("a.b", 3, setOf(P + "CAMERA", P + "READ_SMS")), AppSnap("c.d", 1, emptySet()))
        val (back, bad) = Snapshot.decode(Snapshot.encode(snaps))
        assertEquals(0, bad)
        assertEquals(snaps.associateBy { it.packageName }, back)
    }

    @Test
    fun damagedSnapshotLinesAreSkippedAndCounted() {
        val (map, bad) = Snapshot.decode("a.b\t2\tx\nbroken line\nc.d\tnotanumber\t\n")
        assertEquals(setOf("a.b"), map.keys)
        assertEquals(2, bad)
    }

    @Test
    fun firstRunReportsNoChanges() {
        val changes = Snapshot.diff(emptyMap(), listOf(AppSnap("a", 1, emptySet())))
        assertTrue(changes.isEmpty)
    }

    @Test
    fun diffFindsNewAppsAndAddedAccessOnly() {
        val old = mapOf("a" to AppSnap("a", 1, setOf(P + "CAMERA")))
        val now = listOf(
            AppSnap("a", 2, setOf(P + "CAMERA", P + "READ_CONTACTS", P + "POST_NOTIFICATIONS", "com.x.CUSTOM")),
            AppSnap("b", 1, emptySet()),
        )
        val changes = Snapshot.diff(old, now)
        assertEquals(listOf("b"), changes.newApps)
        assertEquals(listOf(P + "READ_CONTACTS"), changes.addedAccess.single().added.map { it.name })
    }

    @Test
    fun trackerMatcherFindsKitsIncludingAcrossPieceBoundary() {
        val kits = TrackerKits.all
        val sig = "Lcom/appsflyer/"
        // Put the signature right across the 1 MB piece boundary.
        val bytes = ByteArray(TrackerMatcher.CHUNK_BYTES + 100) { 'x'.code.toByte() }
        val start = TrackerMatcher.CHUNK_BYTES - 5
        sig.toByteArray(Charsets.ISO_8859_1).copyInto(bytes, start)
        "Lcom/google/android/gms/ads/".toByteArray().copyInto(bytes, 10)
        val found = TrackerMatcher.scan(ByteArrayInputStream(bytes), kits, Long.MAX_VALUE)
        assertEquals(setOf("appsflyer", "admob"), found)
    }

    @Test
    fun trackerMatcherStopsAtByteLimit() {
        val bytes = ByteArray(TrackerMatcher.CHUNK_BYTES * 3)
        "Lcom/adjust/sdk/".toByteArray().copyInto(bytes, TrackerMatcher.CHUNK_BYTES * 2 + 10)
        val limit = TrackerMatcher.CHUNK_BYTES.toLong()
        val found = TrackerMatcher.scan(ByteArrayInputStream(bytes), TrackerKits.all, limit)
        assertTrue(found.isEmpty())
    }

    @Test
    fun trackerCacheRoundTrip() {
        val cache = mapOf("a" to (5L to setOf("admob", "meta")), "b" to (0L to emptySet<String>()))
        assertEquals(cache, TrackerCache.decode(TrackerCache.encode(cache)))
    }

    @Test
    fun unusedButAllowedRule() {
        val day = 24L * 60 * 60 * 1000
        val now = 100 * day
        val old = 1L
        val camApp = app("cam", granted = listOf(P + "CAMERA"), firstInstallMs = old)
        val recent = app("new", granted = listOf(P + "CAMERA"), firstInstallMs = now - day)
        val noPerm = app("none", firstInstallMs = old)
        val used = app("used", granted = listOf(P + "RECORD_AUDIO"), firstInstallMs = old)
        val result = UsageRules.unusedButAllowed(
            listOf(camApp, recent, noPerm, used), mapOf("used" to now - day, "cam" to now - 40 * day), now,
        )
        assertEquals(listOf("cam"), result.map { it.packageName })
    }

    @Test
    fun everyKitHasASignature() {
        TrackerKits.all.forEach { assertTrue(it.signatures.all { s -> s.startsWith("L") && s.endsWith("/") }) }
        assertEquals(TrackerKits.all.size, TrackerKits.all.map { it.id }.toSet().size)
    }
}
