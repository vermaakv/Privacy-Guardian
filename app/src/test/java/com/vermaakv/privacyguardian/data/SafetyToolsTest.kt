package com.vermaakv.privacyguardian.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.LocalDate

class LinkCheckTest {
    private fun ids(link: String) = LinkCheck.check(link).signs.map { it.id }

    @Test fun realBankSiteIsClean() {
        val v = LinkCheck.check("https://www.onlinesbi.sbi/")
        assertEquals(RiskLevel.LOW, v.level)
        assertEquals("onlinesbi.sbi", v.host)
    }

    @Test fun sbiCardIsNotACopy() = assertEquals(RiskLevel.LOW, LinkCheck.check("https://www.sbicard.com").level)

    @Test fun fakeKycLinkIsHigh() {
        val v = LinkCheck.check("http://sbi-kyc-update.xyz/login")
        assertEquals(RiskLevel.HIGH, v.level)
        val expected = listOf("brand-copy", "http", "risky-ending", "lure")
        assertTrue(ids("http://sbi-kyc-update.xyz/login").containsAll(expected))
    }

    @Test fun numberAddressIsHigh() = assertEquals(RiskLevel.HIGH, LinkCheck.check("http://192.168.10.5/pay").level)

    @Test fun lookalikeLettersIsHigh() = assertTrue("lookalike" in ids("https://xn--pypal-4ve.com"))

    @Test fun apkDownloadIsHigh() = assertTrue("apk" in ids("https://example.com/files/update.apk?x=1"))

    @Test fun atTrickIsHigh() = assertTrue("at-trick" in ids("https://sbi.co.in@evil.example/"))

    @Test fun shortLinkIsMedium() {
        val v = LinkCheck.check("bit.ly/abc")
        assertEquals(RiskLevel.MEDIUM, v.level)
        assertTrue("short-link" in v.signs.map { it.id })
    }

    @Test fun govSiteLureWordsIgnored() =
        assertEquals(RiskLevel.LOW, LinkCheck.check("https://www.incometax.gov.in/refund-status").level)

    @Test fun plainTextIsNotALink() {
        val v = LinkCheck.check("hello there")
        assertNull(v.host)
        assertEquals(listOf("not-a-link"), v.signs.map { it.id })
    }

    @Test fun emptyIsNotALink() = assertEquals(listOf("not-a-link"), ids("   "))
}

class PwnedPasswordsTest {
    @Test fun sha1OfPassword() =
        assertEquals("5BAA61E4C9B93F3F0682250B6CF8331B7EE68FD8", PwnedPasswords.sha1Hex("password"))

    @Test fun prefixAndSuffix() {
        val h = PwnedPasswords.sha1Hex("password")
        assertEquals("5BAA6", PwnedPasswords.prefix(h))
        assertEquals("1E4C9B93F3F0682250B6CF8331B7EE68FD8", PwnedPasswords.suffix(h))
    }

    @Test fun readsCountAndPadding() {
        val reply = "0018A45C4D1DEF81644B54AB7F969B88D65:1\r\n" +
            "1E4C9B93F3F0682250B6CF8331B7EE68FD8:3861493\r\n" +
            "00D4F6E8FA6EECAD2A3AA415EEC418D38EC:0\r\n"
        assertEquals(3_861_493, PwnedPasswords.timesSeen(reply, "1E4C9B93F3F0682250B6CF8331B7EE68FD8"))
        assertEquals(0, PwnedPasswords.timesSeen(reply, "00D4F6E8FA6EECAD2A3AA415EEC418D38EC"))
        assertEquals(0, PwnedPasswords.timesSeen(reply, "FFFFF6E8FA6EECAD2A3AA415EEC418D38EC"))
    }

    @Test fun badLinesGiveZero() = assertEquals(0, PwnedPasswords.timesSeen("garbage\nX:Y", "X"))
}

class TwoStepGuidesTest {
    @Test fun idsUnique() {
        val ids = TwoStepGuides.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test fun everyGuideHasStepsInBothLanguages() = TwoStepGuides.all.forEach { g ->
        assertTrue(g.id, g.steps.isNotEmpty() && g.packages.isNotEmpty())
        g.steps.forEach { assertTrue(g.id, it.en.isNotBlank() && it.hi.isNotBlank()) }
        assertTrue(g.id, g.note.en.isNotBlank() && g.note.hi.isNotBlank())
    }

    @Test fun onlyInstalledShownByDefault() {
        val shown = TwoStepGuides.forPhone(setOf("com.whatsapp", "com.phonepe.app"), showAll = false).map { it.id }
        assertEquals(listOf("whatsapp", "phonepe"), shown)
        assertEquals(TwoStepGuides.all.size, TwoStepGuides.forPhone(emptySet(), showAll = true).size)
        assertTrue(TwoStepGuides.forPhone(emptySet(), showAll = false).isEmpty())
    }

    @Test fun bothKindsPresent() {
        assertTrue(TwoStepGuides.all.any { it.kind == GuideKind.SOCIAL })
        assertTrue(TwoStepGuides.all.any { it.kind == GuideKind.PAYMENT })
        assertEquals("whatsapp", TwoStepGuides.byId("whatsapp")?.id)
        assertNull(TwoStepGuides.byId("nope"))
    }
}

class PhoneRulesTest {
    private val today = LocalDate.of(2026, 12, 26)

    @Test fun patchAge() {
        assertEquals(25L, PhoneRules.patchAgeDays("2026-12-01", today))
        assertNull(PhoneRules.patchAgeDays("", today))
        assertNull(PhoneRules.patchAgeDays("Dec 2026", today))
        assertEquals(0L, PhoneRules.patchAgeDays("2027-01-05", today))
    }

    @Test fun patchOldAfter90Days() {
        assertFalse(PhoneRules.patchIsOld(PhoneRules.patchAgeDays("2026-10-01", today)))
        assertTrue(PhoneRules.patchIsOld(PhoneRules.patchAgeDays("2026-08-01", today)))
        assertFalse(PhoneRules.patchIsOld(null))
    }

    @Test fun wifiSecurity() {
        assertEquals(WifiSafety.OPEN, PhoneRules.wifiSafety(0))
        assertEquals(WifiSafety.WEAK, PhoneRules.wifiSafety(1))
        assertEquals(WifiSafety.PROTECTED, PhoneRules.wifiSafety(2))
        assertEquals(WifiSafety.UNKNOWN, PhoneRules.wifiSafety(-1))
        assertEquals(WifiSafety.UNKNOWN, PhoneRules.wifiSafety(null))
    }
}

class RequestedGroupsTest {
    @Test fun askedButNotAllowedCounts() {
        val app = TestApps.app(granted = listOf(TestApps.P + "CAMERA"), asked = listOf(TestApps.P + "RECORD_AUDIO"))
        assertEquals(setOf(PermGroup.CAMERA, PermGroup.MICROPHONE), app.requestedGroups)
        assertEquals(setOf(PermGroup.CAMERA), RiskEngine.grantedGroups(app))
    }
}
