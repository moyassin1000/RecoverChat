package com.recoverchat.app

import android.app.NotificationManager
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("capture", MODE_PRIVATE) }
    private val vault by lazy { Vault.get(this) }
    private fun access(): Boolean = getSystemService(NotificationManager::class.java)
        .isNotificationListenerAccessGranted(android.content.ComponentName(this, CaptureService::class.java))
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF36D7A8), background = Color(0xFF101C23), surface = Color(0xFF1A2C33))) {
                Surface(modifier = Modifier.fillMaxSize()) { Home() }
            }
        }
    }

    @Composable private fun Home() {
        val ar = java.util.Locale.getDefault().language == "ar"
        fun tr(en: String, arabic: String) = if (ar) arabic else en
        var allowed by remember { mutableStateOf(access()) }
        var enabled by remember { mutableStateOf(prefs.getLong("enabledAt", 0) > 0) }
        var entries by remember { mutableStateOf(emptyList<Entry>()) }
        var query by remember { mutableStateOf("") }
        var tab by remember { mutableIntStateOf(0) }
        var consent by remember { mutableStateOf(false) }
        var clear by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            while (true) {
                allowed = access()
                enabled = prefs.getLong("enabledAt", 0) > 0
                val result = withContext(Dispatchers.IO) { runCatching { vault.entries() } }
                result.onSuccess { entries = it }
                error = result.isFailure || prefs.getBoolean("captureError", false)
                delay(1800)
            }
        }
        if (consent) AlertDialog(
            onDismissRequest = { consent = false },
            title = { Text(tr("Enable notification history?", "تفعيل سجل الإشعارات؟")) },
            text = { Text(tr("RecoverChat reads visible WhatsApp and WhatsApp Business message notifications on your own device only. Android grants notification access broadly, but other apps are ignored. Text is encrypted locally, retained for up to seven days during regular use, and never uploaded. You can stop or erase it at any time. Old deleted messages cannot be recovered.", "يحفظ التطبيق نصوص إشعارات واتساب وواتساب للأعمال الظاهرة على جهازك فقط. يمنح أندرويد وصولاً عاماً للإشعارات لكن التطبيق يتجاهل التطبيقات الأخرى. تُشفّر النصوص محلياً وتُحفظ لمدة تصل إلى سبعة أيام أثناء الاستخدام المنتظم دون رفعها. يمكنك إيقاف الحفظ أو حذف البيانات. لا يمكن استرجاع الرسائل القديمة المحذوفة.")) },
            confirmButton = { Button(onClick = {
                prefs.edit().putLong("enabledAt", System.currentTimeMillis()).putBoolean("captureError", false).apply()
                enabled = true; consent = false
                if (!allowed) startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }) { Text(tr("Agree and enable", "أوافق وأفعّل")) } },
            dismissButton = { TextButton(onClick = { consent = false }) { Text(tr("Cancel", "إلغاء")) } }
        )
        if (clear) AlertDialog(
            onDismissRequest = { clear = false },
            title = { Text(tr("Erase saved history?", "حذف السجل المحفوظ؟")) },
            text = { Text(tr("This deletes local copies and stops capture. Original WhatsApp messages are unchanged.", "يحذف النسخ المحلية ويوقف الحفظ. رسائل واتساب الأصلية لن تتغير.")) },
            confirmButton = { Button(onClick = {
                prefs.edit().putLong("enabledAt", 0).apply(); enabled = false
                runCatching { vault.clear() }.onSuccess { entries = emptyList() }.onFailure { error = true }
                clear = false
            }) { Text(tr("Erase", "حذف")) } },
            dismissButton = { TextButton(onClick = { clear = false }) { Text(tr("Cancel", "إلغاء")) } }
        )
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(18.dp)) {
            Text("RecoverChat", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(tr("Your private notification history", "سجل إشعاراتك الخاص"), color = Color(0xFFB7C8CC))
            Spacer(Modifier.height(16.dp))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(if (allowed && enabled) tr("Capture enabled", "الحفظ مفعّل") else tr("Capture paused", "الحفظ متوقف"), style = MaterialTheme.typography.titleLarge)
                    Text(tr("Saved: ", "المحفوظة: ") + entries.size + "  •  " + tr("Notices: ", "إشعارات الحذف: ") + entries.count { it.notice })
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        if (enabled && allowed) { prefs.edit().putLong("enabledAt", 0).apply(); enabled = false }
                        else if (enabled) startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        else consent = true
                    }) { Text(if (enabled && allowed) tr("Pause capture", "إيقاف الحفظ") else tr("Enable capture", "تفعيل الحفظ")) }
                    if (!allowed) Text(tr("Notification permission is required.", "يلزم إذن الوصول للإشعارات."))
                    if (error) Text(tr("Storage or capture error. Check settings.", "حدث خطأ في التخزين أو الحفظ."), color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(10.dp))
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(tr("History", "السجل")) })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(tr("Notices", "الحذف")) })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(tr("Settings", "الإعدادات")) })
            }
            Spacer(Modifier.height(10.dp))
            if (tab == 2) {
                Text(tr("Privacy & storage", "الخصوصية والتخزين"), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(tr("Local encrypted text only. No uploads, ads or media capture in this build. Entries expire after seven days and are removed when the app next processes history. A deletion notice cannot identify a specific removed message.", "نصوص محلية مشفّرة فقط. لا رفع أو إعلانات أو حفظ وسائط في هذا الإصدار. تُحذف السجلات المنتهية بعد سبعة أيام عند معالجة السجل التالية. إشعار الحذف لا يحدد رسالة محذوفة بعينها."))
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text(tr("Notification access", "إذن الإشعارات")) }
                OutlinedButton(onClick = { prefs.edit().putLong("enabledAt", 0).apply(); enabled = false }) { Text(tr("Stop capture", "إيقاف الحفظ")) }
                OutlinedButton(onClick = { clear = true }) { Text(tr("Clear all saved data", "حذف كل البيانات المحفوظة")) }
                Text("V1.0 • Build 1")
            } else {
                OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text(tr("Search history", "البحث في السجل")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (tab == 1) Text(tr("Notices only; not proof of a matched deletion.", "إشعارات الحذف فقط، دون تأكيد مطابقة رسالة بعينها."), modifier = Modifier.padding(vertical = 8.dp))
                val filtered = entries.filter { (tab == 0 || it.notice) && (it.sender.contains(query, true) || it.text.contains(query, true)) }
                if (filtered.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(tr("No saved notifications yet", "لا توجد إشعارات محفوظة"), color = Color(0xFFB7C8CC))
                } else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(top = 12.dp)) {
                    items(filtered, key = { it.id }) { entry ->
                        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                            Column(Modifier.padding(14.dp)) {
                                Text(entry.sender, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                                Text(entry.app + " • " + DateFormat.getDateTimeInstance().format(Date(entry.time)), style = MaterialTheme.typography.labelSmall)
                                Spacer(Modifier.height(6.dp))
                                Text(entry.text)
                                if (entry.notice) Text(tr("Deletion notice", "إشعار حذف"), color = Color(0xFFFFBD88))
                                TextButton(onClick = { runCatching { vault.delete(entry.id) }.onSuccess { entries = entries.filter { it.id != entry.id } }.onFailure { error = true } }) { Text(tr("Delete local copy", "حذف النسخة المحلية")) }
                            }
                        }
                    }
                }
            }
        }
    }
}
