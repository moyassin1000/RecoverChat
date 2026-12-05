package com.recoverchat.app

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.concurrent.Executors

class CaptureService : NotificationListenerService() {
    private val worker = Executors.newSingleThreadExecutor()
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!CaptureRules.supported(sbn.packageName)) return
        val prefs = getSharedPreferences("capture", MODE_PRIVATE)
        val since = prefs.getLong("enabledAt", 0)
        if (!CaptureRules.eligible(sbn.postTime, since)) return
        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0 || n.flags and Notification.FLAG_ONGOING_EVENT != 0) return
        val app = if (sbn.packageName == "com.whatsapp") "WhatsApp" else "WhatsApp Business"
        val title = n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val rows = mutableListOf<Triple<String,String,Long>>()
        val style = androidx.core.app.NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(n)
        if (style != null && style.messages.isNotEmpty()) {
            for (m in style.messages) {
                val sender = m.person?.name?.toString()
                if (sender.isNullOrBlank()) continue
                val body = m.text?.toString().orEmpty()
                if (CaptureRules.eligible(m.timestamp, since) && CaptureRules.shouldStore(body)) rows += Triple(sender, body.take(16000), m.timestamp)
            }
        } else if (n.category == Notification.CATEGORY_MESSAGE) {
            val body = (n.extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: n.extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
            if (title.isNotBlank() && CaptureRules.shouldStore(body)) rows += Triple(title, body.take(16000), sbn.postTime)
        }
        if (rows.isEmpty()) return
        worker.execute {
            if (prefs.getLong("enabledAt", 0) != since) return@execute
            runCatching {
                for ((sender, body, time) in rows) {
                    val vault=Vault.get(this)
                    synchronized(vault) {
                        if(prefs.getLong("enabledAt",0)==since && CaptureRules.shouldStore(body)) vault.save(app,sbn.key,sender.take(500),body,time)
                    }
                }
            }.onFailure { prefs.edit().putBoolean("captureError", true).apply() }
        }
    }
    override fun onDestroy() { worker.shutdown(); super.onDestroy() }
}
