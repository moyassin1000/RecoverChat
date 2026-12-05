package com.recoverchat.app

object CaptureRules {
    fun supported(pkg: String): Boolean = pkg == "com.whatsapp" || pkg == "com.whatsapp.w4b"
    fun notice(text: String): Boolean {
        val normalized = text.trim().lowercase()
        return normalized in setOf("this message was deleted", "this message was deleted.", "you deleted this message", "you deleted this message.", "تم حذف هذه الرسالة", "تم حذف هذه الرسالة.", "ce message a été supprimé", "diese nachricht wurde gelöscht", "se eliminó este mensaje", "questo messaggio è stato eliminato", "bu mesaj silindi", "esta mensagem foi apagada", "यह संदेश हटा दिया गया", "pesan ini telah dihapus")
    }
    fun sameEvent(a: Entry,b: Entry): Boolean = a.event.isNotBlank() && a.event == b.event && a.app == b.app && a.sender == b.sender && a.time == b.time && a.text != b.text
    // Best-effort data minimization, not a guarantee that every sensitive message is recognized.
    private val sensitive = Regex("""(?i)\b(?:otp|one[- ]time(?: password| code)?|verification code|security code|login code|passcode|pin code|authentication code|2fa|cvv|cvc)\b|رمز التحقق|كود التحقق|رمز التأكيد|كود التأكيد|رمز الدخول|رمز الأمان|كلمة مرور لمرة واحدة|رمز المصادقة""")
    private val bareCode = Regex("""^\s*\p{Nd}{4,8}\s*$""")
    fun shouldStore(text: String): Boolean = text.isNotBlank() && !sensitive.containsMatchIn(text) && !bareCode.matches(text)
    fun eligible(timestamp: Long, enabledAt: Long): Boolean = enabledAt > 0 && timestamp >= enabledAt
}
