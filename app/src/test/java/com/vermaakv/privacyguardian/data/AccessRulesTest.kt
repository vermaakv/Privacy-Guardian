package com.vermaakv.privacyguardian.data

import com.vermaakv.privacyguardian.data.AccessRules.MODE_ALLOWED
import com.vermaakv.privacyguardian.data.AccessRules.MODE_ERRORED
import com.vermaakv.privacyguardian.data.AccessRules.MODE_FOREGROUND
import com.vermaakv.privacyguardian.data.AccessRules.MODE_IGNORED
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessRulesTest {
    private val camera = "android.permission.CAMERA"
    private val sms = "android.permission.READ_SMS"

    @Test
    fun whileInUseCameraOfAnAppInTheBackgroundStillCountsAsAllowed() {
        // Bug in 1.1.21: Android says IGNORED for a background app, which made Camera show 0 apps.
        assertTrue(AccessRules.allowedNow(camera, flagGranted = true, checkGranted = true, opMode = MODE_IGNORED))
    }

    @Test
    fun smsSwitchedOffByAndroidIsNotAllowed() {
        assertFalse(AccessRules.allowedNow(sms, flagGranted = true, checkGranted = true, opMode = MODE_IGNORED))
        assertFalse(AccessRules.allowedNow(sms, flagGranted = true, checkGranted = true, opMode = MODE_ERRORED))
    }

    @Test
    fun anyNoFromAndroidMeansNotAllowed() {
        assertFalse(AccessRules.allowedNow(camera, flagGranted = false, checkGranted = true, opMode = MODE_ALLOWED))
        assertFalse(AccessRules.allowedNow(sms, flagGranted = true, checkGranted = false, opMode = null))
    }

    @Test
    fun allowedAndWhileInUseModesCount() {
        assertTrue(AccessRules.allowedNow(sms, flagGranted = true, checkGranted = true, opMode = MODE_ALLOWED))
        assertTrue(AccessRules.allowedNow(camera, flagGranted = true, checkGranted = true, opMode = MODE_FOREGROUND))
        assertTrue(AccessRules.allowedNow(sms, flagGranted = true, checkGranted = true, opMode = null))
    }

    @Test
    fun rawLineShowsEachAnswer() {
        assertEquals("flag yes · check no · op ignored", AccessRules.rawLine(true, false, MODE_IGNORED))
    }
}
