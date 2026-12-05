package com.recoverchat.app

import android.app.NotificationManager
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.fragment.app.FragmentActivity
import androidx.biometric.BiometricPrompt
import androidx.biometric.BiometricManager
import androidx.core.content.ContextCompat
import androidx.compose.animation.core.*
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

class MainActivity : FragmentActivity() {
    private val prefs by lazy { getSharedPreferences("capture", MODE_PRIVATE) }
    private val vault by lazy { Vault.get(this) }
    private val ads by lazy { Ads(this) }
    private val premium by lazy { Premium(this) }
    override fun onDestroy(){premium.close();super.onDestroy()}
    private var unlocked by mutableStateOf(false)
    private var lockActive by mutableStateOf(false)
    private var selectedLanguage by mutableStateOf("system")
    private fun authenticate() {
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (BiometricManager.from(this).canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) return
        BiometricPrompt(this, ContextCompat.getMainExecutor(this), object: BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) { unlocked = true }
        }).authenticate(BiometricPrompt.PromptInfo.Builder().setTitle("RecoverChat").setAllowedAuthenticators(authenticators).build())
    }
    override fun onStop() { if (prefs.getBoolean("lock", false)) unlocked = false; super.onStop() }
    private fun access(): Boolean = packageName in androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(this)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedLanguage=prefs.getString("language","system") ?: "system"
        lockActive=prefs.getBoolean("lock",false)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF36D7A8), background = Color(0xFF101C23), surface = Color(0xFF1A2C33))) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var splash by remember { mutableStateOf(true) }
                    LaunchedEffect(Unit) { delay(1500); splash = false }
                    val lang=if(selectedLanguage=="system") java.util.Locale.getDefault().language else selectedLanguage
                    CompositionLocalProvider(LocalLayoutDirection provides if(lang=="ar") LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    if (splash) Intro() else if (lockActive && !unlocked) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Button(onClick = { authenticate() }) { Text("Unlock / فتح القفل") } }
                    } else Home(lang)
                    }
                }
            }
        }
    }

    @Composable private fun Intro() {
        val transition = rememberInfiniteTransition(label = "intro")
        val spin by transition.animateFloat(0f, 360f, infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "orbit")
        val scale by animateFloatAsState(1f, spring(dampingRatio = .55f), label = "stack")
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(180.dp).rotate(spin / 4f).scale(scale), contentAlignment = Alignment.Center) {
                    listOf("💬","↶","🎧","📁","🛡","▣").forEachIndexed { i, glyph ->
                        val angle = (i*60f + spin) * Math.PI/180.0
                        val radius = (48f * (1f-spin/420f)).coerceAtLeast(10f)
                        Box(Modifier.offset((kotlin.math.cos(angle)*radius).toFloat().dp, (kotlin.math.sin(angle)*radius).toFloat().dp).size(62.dp).rotate(-spin/4f).background(Color(0xFF17594E), CircleShape),contentAlignment=Alignment.Center) { Text(glyph,fontSize=27.sp) }
                    }
                }
                Text("RecoverChat", fontSize=32.sp, fontWeight=FontWeight.Bold)
            }
        }
    }
    @Composable private fun Home(lang:String) {
        val ar = lang == "ar"
        fun tr(en: String, arabic: String) = Labels.text(lang,en,arabic)
        var languageMenu by remember { mutableStateOf(false) }
        var allowed by remember { mutableStateOf(access()) }
        var enabled by remember { mutableStateOf(prefs.getLong("enabledAt", 0) > 0) }
        var entries by remember { mutableStateOf(emptyList<Entry>()) }
        var query by remember { mutableStateOf("") }
        var tab by remember { mutableIntStateOf(0) }
        var consent by remember { mutableStateOf(false) }
        var clear by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf(false) }
        var retention by remember { mutableIntStateOf(prefs.getInt("retention",7)) }
        var adEnabled by remember { mutableStateOf(BuildConfig.DEBUG && prefs.getBoolean("ads", false)) }
        var lockEnabled by remember { mutableStateOf(prefs.getBoolean("lock", false)) }
        var rewardUntil by remember { mutableStateOf(0L) }
        var favorites by remember { mutableStateOf(prefs.getStringSet("favorites", emptySet())?.toSet() ?: emptySet()) }
        var onlyFavorites by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        LaunchedEffect(Unit){premium.connect()}
        LaunchedEffect(adEnabled,premium.owned) { if(adEnabled&&!premium.owned) ads.start() }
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
            text = { Text(tr("RecoverChat reads visible WhatsApp and WhatsApp Business message notifications on your own device only. Android grants notification access broadly, but other apps are ignored. Text is encrypted locally, retained for the selected period during regular use, and never uploaded. You can stop or erase it at any time. Likely verification codes are skipped, but not all sensitive messages can be recognized. Do not enable on another person’s device. Old deleted messages cannot be recovered.", "يحفظ التطبيق نصوص إشعارات واتساب وواتساب للأعمال الظاهرة على جهازك فقط. يمنح أندرويد وصولاً عاماً للإشعارات لكن التطبيق يتجاهل التطبيقات الأخرى. تُشفّر النصوص محلياً وتُحفظ لمدة الاحتفاظ المحددة أثناء الاستخدام المنتظم دون رفعها. يمكنك إيقاف الحفظ أو حذف البيانات. يتم تجاهل رموز التحقق المحتملة، ولكن لا يمكن ضمان التعرف على كل الرسائل الحساسة. لا تفعّل الخدمة على جهاز شخص آخر. لا يمكن استرجاع الرسائل القديمة المحذوفة.")) },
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
                runCatching { vault.clear(); MediaSync.stop(this@MainActivity); MediaVault.get(this@MainActivity).clear() }.onSuccess { entries = emptyList() }.onFailure { error = true }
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
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text(tr("Media", "الوسائط")) })
                Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text(tr("Settings", "الإعدادات")) })
            }
            Spacer(Modifier.height(10.dp))
            if (tab == 2) { MediaScreen(lang) } else if (tab == 3) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Text(tr("Privacy & storage", "الخصوصية والتخزين"), style = MaterialTheme.typography.titleLarge)
                Box { OutlinedButton(onClick={languageMenu=true}) { Text("Language / اللغة: "+(Labels.languages[selectedLanguage] ?: "System")) }; DropdownMenu(expanded=languageMenu,onDismissRequest={languageMenu=false}) { Labels.languages.forEach { (code,name) -> DropdownMenuItem(text={Text(name)},onClick={selectedLanguage=code;prefs.edit().putString("language",code).apply();languageMenu=false}) } } }
                Spacer(Modifier.height(8.dp))
                Text(tr("Messages are encrypted locally. Imported files are private app copies, not encrypted. This release has no advertising SDK or direct Internet permission. Deletion notices cannot identify a specific removed message.", "الرسائل مشفّرة محلياً. الملفات المستوردة نسخ خاصة بالتطبيق غير مشفّرة. نسخة الاختبار الرسمية لا تحتوي على SDK الإعلانات أو إذن الإنترنت المباشر. إشعار الحذف لا يحدد رسالة بعينها."))
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text(tr("Notification access", "إذن الإشعارات")) }
                OutlinedButton(onClick = { prefs.edit().putLong("enabledAt", 0).apply(); enabled = false }) { Text(tr("Stop capture", "إيقاف الحفظ")) }
                OutlinedButton(onClick = { clear = true }) { Text(tr("Clear all saved data", "حذف كل البيانات المحفوظة")) }
                Text(tr("Retention: $retention days", "مدة الاحتفاظ: $retention يوم"))
                Slider(value=retention.toFloat(), onValueChange={ retention=it.toInt().coerceIn(1,90); prefs.edit().putInt("retention",retention).apply() }, valueRange=1f..90f)
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(tr("Device lock","قفل الجهاز"),Modifier.weight(1f))
                    Switch(checked=lockEnabled,onCheckedChange={ desired ->
                        if (desired && BiometricManager.from(this@MainActivity).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL)!=BiometricManager.BIOMETRIC_SUCCESS) return@Switch
                        lockEnabled=desired; unlocked=!desired; lockActive=desired; prefs.edit().putBoolean("lock",desired).apply()
                    })
                }
                if (BuildConfig.DEBUG) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(tr("Opt in to test ads (Google)","تفعيل إعلانات جوجل التجريبية اختيارياً"),Modifier.weight(1f))
                    Switch(checked=adEnabled,onCheckedChange={adEnabled=it; prefs.edit().putBoolean("ads",it).apply()})
                }
                if (adEnabled && !premium.owned) {
                    Text(tr("Google may process device and advertising data; no message content is sent.","قد تعالج جوجل بيانات الجهاز والإعلانات؛ لا يُرسل محتوى المحادثات."))
                    OutlinedButton(onClick={ads.privacy()}) { Text(tr("Ad privacy","خصوصية الإعلانات")) }
                    OutlinedButton(onClick={ads.reward { rewardUntil=System.currentTimeMillis()+3600000L }}) { Text(tr("Optional ad: hide banner for 1 hour","إعلان اختياري: إخفاء البانر ساعة")) }
                    if (System.currentTimeMillis()>rewardUntil) { ads.Banner(Modifier.fillMaxWidth()); ads.Native(Modifier.fillMaxWidth()) }
                }
                } else Text(tr("Offline internal test: no ads or purchases.","نسخة اختبار داخلية دون اتصال: لا إعلانات أو مشتريات."))
                Divider()
                BackupControls(ar)
                Divider()
                Text("Premium")
                if(Premium.CONFIGURED){
                    Text(premium.status)
                    Button(enabled=premium.price.isNotBlank()&&!premium.owned,onClick={premium.buy()}){Text(tr("Remove ads","إزالة الإعلانات")+" "+premium.price)}
                    TextButton(onClick={premium.restore()}){Text(tr("Restore purchases","استعادة المشتريات"))}
                } else Text(tr("Store product not configured yet.","المنتج غير مهيأ بعد في متجر Google Play."))
                Text("V2.4 • Build 6")
                }
            } else {
                OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text(tr("Search history", "البحث في السجل")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (tab == 1) Text(tr("Notices only; not proof of a matched deletion.", "إشعارات الحذف فقط، دون تأكيد مطابقة رسالة بعينها."), modifier = Modifier.padding(vertical = 8.dp))
                Row(verticalAlignment=Alignment.CenterVertically) { Checkbox(onlyFavorites,{onlyFavorites=it}); Text(tr("Favorites only","المفضلة فقط")) }
                val filtered = entries.filter { (tab == 0 || it.notice) && (!onlyFavorites || it.id.toString() in favorites) && (it.sender.contains(query, true) || it.text.contains(query, true)) }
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
                                TextButton(onClick={ val id=entry.id.toString(); favorites=if(id in favorites) favorites-id else favorites+id; prefs.edit().putStringSet("favorites",favorites).apply() }) { Text(if(entry.id.toString() in favorites) "★" else "☆") }
                                if (entry.notice) {
                                    Text(tr("Deletion notice", "إشعار حذف"), color = Color(0xFFFFBD88))
                                    val candidates=entries.filter{!it.notice&&CaptureRules.sameEvent(it,entry)}
                                    if(candidates.size==1) Text(tr("Possible previous content (not confirmed): ","محتوى سابق محتمل (غير مؤكد): ")+candidates.first().text)
                                } else {
                                    val variants=entries.filter{!it.notice&&CaptureRules.sameEvent(it,entry)}
                                    if(variants.isNotEmpty()) Text(tr("Another version of the same notification; edit not confirmed.","نسخة أخرى للإشعار نفسه؛ التعديل غير مؤكد."))
                                }
                                TextButton(onClick = { runCatching { vault.delete(entry.id) }.onSuccess { entries = entries.filter { it.id != entry.id } }.onFailure { error = true } }) { Text(tr("Delete local copy", "حذف النسخة المحلية")) }
                            }
                        }
                    }
                }
            }
        }
    }
}
