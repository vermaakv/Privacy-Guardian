package com.vermaakv.privacyguardian.data

import com.vermaakv.privacyguardian.data.TestApps.P
import com.vermaakv.privacyguardian.data.TestApps.app
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RiskEngineTest {
    @Test
    fun appWithNothingAllowedScoresZeroAndLow() {
        val a = app(asked = listOf(P + "CAMERA"))
        assertEquals(0, RiskEngine.score(a))
        assertEquals(RiskLevel.LOW, RiskEngine.level(RiskEngine.score(a)))
        assertTrue(RiskEngine.findings(a).isEmpty())
    }

    @Test
    fun preciseAndApproximateLocationCountAsOneGroup() {
        val a = app(granted = listOf(PermissionCatalog.FINE_LOCATION, PermissionCatalog.COARSE_LOCATION))
        assertEquals(setOf(PermGroup.LOCATION), RiskEngine.grantedGroups(a))
        assertEquals(PermGroup.LOCATION.weight, RiskEngine.score(a))
    }

    @Test
    fun smsReadingIsHighUnlessItIsTheSmsApp() {
        val other = app(granted = listOf(PermissionCatalog.READ_SMS))
        val smsApp = app(granted = listOf(PermissionCatalog.READ_SMS), defaultSms = true)
        assertEquals(RiskLevel.HIGH, RiskEngine.findings(other).first { it.id == "sms-otp" }.level)
        assertEquals(RiskLevel.MEDIUM, RiskEngine.findings(smsApp).first { it.id == "sms-otp" }.level)
    }

    @Test
    fun backgroundLocationIsHigh() {
        val a = app(granted = listOf(PermissionCatalog.FINE_LOCATION, PermissionCatalog.BACKGROUND_LOCATION))
        assertTrue(RiskEngine.findings(a).any { it.id == "location-always" && it.level == RiskLevel.HIGH })
    }

    @Test
    fun accessibilityFromOutsideStoreIsHighWithFraudNote() {
        val a = app(
            source = InstallSource.OUTSIDE_STORE,
            special = mapOf(SpecialAccess.ACCESSIBILITY to SpecialState.ON),
        )
        val f = RiskEngine.findings(a).first { it.id == "special-ACCESSIBILITY" }
        assertEquals(RiskLevel.HIGH, f.level)
        assertTrue(f.detail.en.contains("banking-fraud"))
        assertTrue(RiskEngine.findings(a).any { it.id == "outside-store" && it.level == RiskLevel.HIGH })
    }

    @Test
    fun accessibilityOnFromPlayStoreIsStillHigh() {
        val a = app(special = mapOf(SpecialAccess.ACCESSIBILITY to SpecialState.ON))
        assertEquals(RiskLevel.HIGH, RiskEngine.findings(a).first().level)
    }

    @Test
    fun cameraMicLocationTogetherIsACombination() {
        val a = app(granted = listOf(P + "CAMERA", P + "RECORD_AUDIO", PermissionCatalog.COARSE_LOCATION))
        assertTrue(RiskEngine.findings(a).any { it.id == "see-hear-locate" })
    }

    @Test
    fun outsideStoreWithoutSensitiveAccessIsOnlyMedium() {
        val a = app(source = InstallSource.OUTSIDE_STORE, granted = listOf(P + "POST_NOTIFICATIONS"))
        assertEquals(RiskLevel.MEDIUM, RiskEngine.findings(a).single().level)
    }

    @Test
    fun scoreNeverGoesAbove100() {
        val all = PermissionCatalog.all.map { it.name }
        val a = app(granted = all, source = InstallSource.OUTSIDE_STORE,
            special = SpecialAccess.entries.associateWith { SpecialState.ON })
        assertEquals(RiskEngine.MAX_SCORE, RiskEngine.score(a))
    }

    @Test
    fun findingsAreSortedHighFirst() {
        val a = app(granted = listOf(P + "CAMERA", P + "RECORD_AUDIO", PermissionCatalog.COARSE_LOCATION,
            PermissionCatalog.READ_SMS))
        val levels = RiskEngine.findings(a).map { it.level.ordinal }
        assertEquals(levels.sorted(), levels)
    }

    @Test
    fun phoneScoreIsAverageOfTopTen() {
        assertEquals(0, RiskEngine.phoneScore(emptyList()))
        val scores = List(10) { 50 } + List(20) { 0 }
        assertEquals(50, RiskEngine.phoneScore(scores))
    }

    @Test
    fun levelThresholds() {
        assertEquals(RiskLevel.HIGH, RiskEngine.level(60))
        assertEquals(RiskLevel.MEDIUM, RiskEngine.level(59))
        assertEquals(RiskLevel.MEDIUM, RiskEngine.level(25))
        assertEquals(RiskLevel.LOW, RiskEngine.level(24))
    }

    @Test
    fun everyCatalogueTextHasBothLanguages() {
        PermissionCatalog.all.forEach { assertFalse(it.line.en.isBlank() || it.line.hi.isBlank()) }
        PermGroup.entries.forEach { assertFalse(it.title.hi.isBlank() || it.realLife.hi.isBlank()) }
        SpecialAccess.entries.forEach { assertFalse(it.title.hi.isBlank() || it.realLife.hi.isBlank()) }
    }

    @Test
    fun sideLoadedAccessibilityThatIsOffIsStillAWarning() {
        val a = app(
            source = InstallSource.OUTSIDE_STORE,
            special = mapOf(SpecialAccess.ACCESSIBILITY to SpecialState.ASKS),
        )
        assertEquals(RiskLevel.MEDIUM, RiskEngine.findings(a).first { it.id == "special-ACCESSIBILITY" }.level)
    }

    /** Bug 8 Dec: access that is off now (for example "Display over other apps") raised the score. */
    @Test
    fun accessThatIsOffNowAddsNothingToTheScore() {
        val a = app(special = mapOf(SpecialAccess.DISPLAY_OVER_APPS to SpecialState.ASKS))
        assertEquals(RiskLevel.LOW, RiskEngine.findings(a).first().level)
        assertEquals(0, RiskEngine.score(a))
    }

    /** Bug 8 Dec: PhonePe / GPay asked for SMS at install, Android removed it ("Deep sleeping"). */
    @Test
    fun smsThatIsNotAllowedNowGivesNoSmsWarning() {
        val a = app(granted = emptyList(), asked = listOf(P + "READ_SMS", P + "RECEIVE_SMS"))
        assertTrue(RiskEngine.findings(a).none { it.id == "sms-otp" })
        assertEquals(0, RiskEngine.score(a))
    }
}
