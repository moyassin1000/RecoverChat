package com.recoverchat.app
import org.junit.Assert.*
import org.junit.Test
class CaptureRulesTest {
    @Test fun onlySupportedPackages() {
        assertTrue(CaptureRules.supported("com.whatsapp"))
        assertTrue(CaptureRules.supported("com.whatsapp.w4b"))
        assertFalse(CaptureRules.supported("com.other"))
    }
    @Test fun optInRequired() {
        assertFalse(CaptureRules.eligible(100, 0))
        assertFalse(CaptureRules.eligible(100, 101))
        assertTrue(CaptureRules.eligible(101, 101))
    }
    @Test fun skipLikelyVerificationCodes() {
        assertFalse(CaptureRules.shouldStore("Your verification code is 123456"))
        assertFalse(CaptureRules.shouldStore("رمز التحقق هو ١٢٣٤٥٦"))
        assertFalse(CaptureRules.shouldStore("123456"))
        assertTrue(CaptureRules.shouldStore("Hello, see you tomorrow"))
    }
    @Test fun exactNoticeOnly() {
        assertTrue(CaptureRules.notice("تم حذف هذه الرسالة"))
        assertFalse(CaptureRules.notice("I think this message was deleted yesterday"))
    }
}
