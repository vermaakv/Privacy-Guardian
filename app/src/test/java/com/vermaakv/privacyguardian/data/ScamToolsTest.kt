package com.vermaakv.privacyguardian.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MessageCheckTest {
    private fun ids(msg: String) = MessageCheck.check(msg).signs.map { it.id }

    @Test fun kycFraudIsHigh() {
        val v = MessageCheck.check("Dear customer your SBI account will be blocked today. Update KYC: http://sbi-kyc.xyz/a")
        assertEquals(RiskLevel.HIGH, v.level)
        assertTrue(ids("account will be blocked, update kyc").contains("kyc"))
        assertEquals(1, v.links.size)
        assertEquals(RiskLevel.HIGH, v.links.first().level)
    }

    @Test fun hindiPowerCut() = assertTrue("power" in ids("आपकी बिजली आज रात 9 बजे काट दी जाएगी"))

    @Test fun otpAskIsHigh() = assertEquals(RiskLevel.HIGH, MessageCheck.check("Please share OTP to receive refund").level)

    @Test fun digitalArrest() = assertTrue("arrest" in ids("This is CBI. You are under digital arrest."))

    @Test fun normalMessageIsLow() {
        val v = MessageCheck.check("Hi beta, dinner at 8? Call me when you reach home.")
        assertEquals(RiskLevel.LOW, v.level)
        assertTrue(v.signs.isEmpty() && v.links.isEmpty())
    }

    @Test fun linksFoundAndTrimmed() {
        assertEquals(listOf("https://bit.ly/x1"), MessageCheck.linksIn("Click https://bit.ly/x1."))
        assertEquals(listOf("amazon.in"), MessageCheck.linksIn("Track on amazon.in, thanks"))
    }

    @Test fun longTextIsCut() = assertTrue(MessageCheck.check("a".repeat(MessageCheck.MAX_CHARS * 2)).signs.isEmpty())
}

class PayeeCheckTest {
    @Test fun normalUpiIsLow() {
        val v = PayeeCheck.check("ramesh.kumar@oksbi")
        assertEquals(PayeeKind.UPI_ID, v.kind)
        assertEquals(RiskLevel.LOW, v.level)
    }

    @Test fun baitUpiIsHigh() = assertEquals(RiskLevel.HIGH, PayeeCheck.check("sbi.refund.helpline@ybl").level)

    @Test fun unknownHandleIsMedium() {
        val v = PayeeCheck.check("shop@weirdbank")
        assertEquals(RiskLevel.MEDIUM, v.level)
        assertTrue(v.signs.any { it.id == "handle" })
    }

    @Test fun badUpi() = assertEquals(PayeeKind.UNKNOWN, PayeeCheck.check("a@b@c").kind)

    @Test fun indianMobileForms() {
        listOf("9876543210", "+91 98765 43210", "09876543210", "919876543210").forEach {
            val v = PayeeCheck.check(it)
            assertEquals(it, PayeeKind.INDIAN_MOBILE, v.kind)
            assertEquals("+91 9876543210", v.shown)
        }
    }

    @Test fun foreignNumberIsHigh() {
        val v = PayeeCheck.check("+92 300 1234567")
        assertEquals(PayeeKind.FOREIGN_NUMBER, v.kind)
        assertEquals(RiskLevel.HIGH, v.level)
    }

    @Test fun shortCode() = assertEquals(PayeeKind.SHORT_CODE, PayeeCheck.check("56767").kind)

    @Test fun oddNumber() = assertEquals(RiskLevel.MEDIUM, PayeeCheck.check("12345678").level)

    @Test fun nameWithGovIsNotBait() = assertEquals(RiskLevel.LOW, PayeeCheck.check("govind.sharma@okhdfcbank").level)
}

class PhoneSafetyTest {
    private val good = PhoneState(true, "2026-12-01", 26, false, false, WifiSafety.PROTECTED)

    @Test fun allGood() {
        val s = PhoneSafety.of(good, 0)
        assertEquals(6, s.count)
        assertEquals(6, s.total)
    }

    @Test fun eachFailureCounts() {
        val bad = good.copy(screenLockOn = false, patchAgeDays = 200, developerOptionsOn = true, usbDebuggingOn = true,
            wifi = WifiSafety.OPEN)
        val s = PhoneSafety.of(bad, 2)
        assertEquals(0, s.count)
        assertFalse(s.ok(PhoneCheck.WIFI))
    }

    @Test fun notOnWifiIsFine() = assertTrue(PhoneSafety.of(good.copy(wifi = WifiSafety.NOT_ON_WIFI), 0).ok(PhoneCheck.WIFI))

    @Test fun installerCountIgnoresSystemApps() {
        val on = mapOf(SpecialAccess.INSTALL_APPS to SpecialState.ON)
        val apps = listOf(TestApps.app(pkg = "a", special = on), TestApps.app(pkg = "b", special = on, isSystem = true),
            TestApps.app(pkg = "c"))
        assertEquals(1, PhoneSafety.installerApps(apps))
    }
}

class FamilyAndTipsTest {
    @Test fun summaryNamesMissingChecksAndApps() {
        val safety = PhoneSafety(setOf(PhoneCheck.WIFI, PhoneCheck.USB_DEBUGGING))
        val text = FamilySummary.text(40, safety, listOf("A", "B", "C", "D", "E", "F", "G"), hindi = false)
        assertTrue(text.contains("2 of 6"))
        assertTrue(text.contains("screen lock"))
        assertTrue(text.contains("and 2 more"))
        assertTrue(text.contains("1930"))
        assertFalse(text.contains("E, F"))
    }

    @Test fun summaryHindi() = assertTrue(FamilySummary.text(10, null, emptyList(), hindi = true).contains("एक्सपोज़र"))

    @Test fun tipStableInWeekAndBilingual() {
        assertEquals(SafetyTips.forWeek(LocalDate.of(2026, 12, 28)), SafetyTips.forWeek(LocalDate.of(2027, 1, 3)))
        SafetyTips.all.forEach { assertTrue(it.en.isNotBlank() && it.hi.isNotBlank()) }
    }
}

class LinkCheckHindiHostTest {
    @Test fun hindiHostIsLookalike() {
        val v = LinkCheck.check("https://पेटीएम.com/login")
        assertTrue(v.host!!.startsWith("xn--"))
        assertEquals(RiskLevel.HIGH, v.level)
    }
}
