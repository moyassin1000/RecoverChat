package com.recoverchat.app

object CaptureRules {
    fun supported(pkg: String): Boolean = pkg == "com.whatsapp" || pkg == "com.whatsapp.w4b"
    fun notice(text: String): Boolean {
        val normalized = text.trim().lowercase()
        return normalized in setOf("this message was deleted", "this message was deleted.", "you deleted this message", "you deleted this message.", "تم حذف هذه الرسالة", "تم حذف هذه الرسالة.", "ce message a été supprimé", "diese nachricht wurde gelöscht", "se eliminó este mensaje", "questo messaggio è stato eliminato", "bu mesaj silindi", "esta mensagem foi apagada", "यह संदेश हटा दिया गया", "pesan ini telah dihapus")
    }
    fun sameEvent(a: Entry,b: Entry): Boolean = a.event.isNotBlank() && a.event == b.event && a.app == b.app && a.sender == b.sender && a.time == b.time && a.text != b.text
    fun eligible(timestamp: Long, enabledAt: Long): Boolean = enabledAt > 0 && timestamp >= enabledAt
}
