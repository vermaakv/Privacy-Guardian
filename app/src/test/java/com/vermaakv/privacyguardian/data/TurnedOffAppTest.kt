package com.vermaakv.privacyguardian.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TurnedOffAppTest {
    private val sms = TestApps.P + "READ_SMS"

    @Test
    fun turnedOffAppWithSmsGetsNoSmsWarningAndScoresZero() {
        // Ashok's PhonePe (13 Dec): Samsung "Deep sleeping" with an Enable button = app turned off.
        val app = TestApps.app(granted = listOf(sms, TestApps.P + "CAMERA"), enabled = false)
        val findings = RiskEngine.findings(app)
        assertEquals(listOf("turned-off"), findings.map { it.id })
        assertEquals(0, RiskEngine.score(app))
        assertTrue(RiskEngine.grantedGroups(app).isEmpty())
    }

    @Test
    fun sameAppTurnedOnStillWarnsAboutSms() {
        val app = TestApps.app(granted = listOf(sms), enabled = true)
        assertTrue(RiskEngine.findings(app).any { it.id == "sms-otp" })
    }
}
