package com.recoverchat.app

object CaptureRules {
    fun supported(pkg: String): Boolean = pkg == "com.whatsapp" || pkg == "com.whatsapp.w4b"
    fun notice(text: String): Boolean {
        val normalized = text.trim().lowercase()
        return normalized in setOf("this message was deleted", "this message was deleted.", "you deleted this message", "you deleted this message.", "تم حذف هذه الرسالة", "تم حذف هذه الرسالة.")
    }
    fun eligible(timestamp: Long, enabledAt: Long): Boolean = enabledAt > 0 && timestamp >= enabledAt
}
