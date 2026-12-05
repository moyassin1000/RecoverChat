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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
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
    private var themeMode by mutableStateOf("system")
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
        themeMode=prefs.getString("theme","system") ?: "system"
        lockActive=prefs.getBoolean("lock",false)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            val dark = themeMode=="dark" || (themeMode=="system" && isSystemInDarkTheme())
            val scheme=if(dark) darkColorScheme(primary=Color(0xFF56E6BC),onPrimary=Color(0xFF00382C),background=Color(0xFF0C171D),surface=Color(0xFF15262D),surfaceVariant=Color(0xFF21373C),primaryContainer=Color(0xFF145747)) else lightColorScheme(primary=Color(0xFF08775E),onPrimary=Color.White,background=Color(0xFFF2F8F6),surface=Color.White,surfaceVariant=Color(0xFFE2EFEA),primaryContainer=Color(0xFFC8F4E4))
            MaterialTheme(colorScheme = scheme, shapes=Shapes(small=RoundedCornerShape(12.dp),medium=RoundedCornerShape(16.dp),large=RoundedCornerShape(24.dp))) {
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
        var adEnabled by remember { mutableStateOf(BuildConfig.ADS_AVAILABLE && prefs.getBoolean("ads", false)) }
        var lockEnabled by remember { mutableStateOf(prefs.getBoolean("lock", false)) }
        var rewardUntil by remember { mutableStateOf(prefs.getLong("rewardUntil",0L)) }
        var now by remember { mutableStateOf(System.currentTimeMillis()) }
        var timeFilter by remember { mutableIntStateOf(0) }
        var appFilter by remember { mutableIntStateOf(0) }
        var help by remember { mutableStateOf(false) }
        var confirmDelete by remember { mutableStateOf<Entry?>(null) }
        var mediaCount by remember { mutableIntStateOf(0) }
        var mediaBytes by remember { mutableStateOf(0L) }
        var favorites by remember { mutableStateOf(prefs.getStringSet("favorites", emptySet())?.toSet() ?: emptySet()) }
        var onlyFavorites by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        LaunchedEffect(Unit){premium.connect()}
        LaunchedEffect(adEnabled,premium.owned) { if(adEnabled&&!premium.owned) ads.start() else ads.stop() }
        LaunchedEffect(Unit) {
            while (true) {
                now=System.currentTimeMillis()
                allowed = access()
                enabled = prefs.getLong("enabledAt", 0) > 0
                val result = withContext(Dispatchers.IO) { runCatching { vault.entries() } }
                result.onSuccess { entries = it }
                if(tab==0) withContext(Dispatchers.IO){runCatching{MediaVault.get(this@MainActivity).list()}.onSuccess{mediaCount=it.size;mediaBytes=it.sumOf{m->m.bytes}}}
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
        if(help) AlertDialog(onDismissRequest={help=false},title={Text(tr("Quick guide","دليل الاستخدام"))},text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Text(tr("1. Enable notification capture and accept Android permission.","١. فعّل حفظ الإشعارات ووافق على إذن أندرويد."))
            Text(tr("2. New visible WhatsApp messages appear in History.","٢. تظهر رسائل واتساب الجديدة التي وصلت في الإشعارات داخل السجل."))
            Text(tr("3. Notices show deletion indications only; a previous message is a candidate, not proof.","٣. قسم الحذف يعرض إشعارات الحذف فقط؛ المحتوى السابق المحتمل ليس تأكيداً."))
            Text(tr("4. Choose media manually or enable periodic copies from an authorized folder.","٤. اختر الوسائط يدوياً أو فعّل النسخ الدوري من مجلد مصرح به."))
            Text(tr("5. Old messages and view-once media cannot be recovered.","٥. لا يمكن استرجاع الرسائل القديمة أو وسائط العرض مرة واحدة."))
        }},confirmButton={TextButton(onClick={help=false}){Text(tr("Close","إغلاق"))}})
        confirmDelete?.let { entry -> AlertDialog(onDismissRequest={confirmDelete=null},title={Text(tr("Delete local copy","حذف النسخة المحلية"))},text={Text(tr("The original WhatsApp message will not be changed.","لن تتغير الرسالة الأصلية في واتساب."))},confirmButton={TextButton(onClick={runCatching{vault.delete(entry.id)}.onSuccess{entries=entries.filter{it.id!=entry.id};favorites=favorites-entry.id.toString();prefs.edit().putStringSet("favorites",favorites).apply()}.onFailure{error=true};confirmDelete=null},colors=ButtonDefaults.textButtonColors(contentColor=MaterialTheme.colorScheme.error)){Text(tr("Delete","حذف"))}},dismissButton={TextButton(onClick={confirmDelete=null}){Text(tr("Cancel","إلغاء"))}}) }
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal=18.dp,vertical=12.dp),verticalAlignment=Alignment.CenterVertically) {
                Surface(shape=RoundedCornerShape(14.dp),color=MaterialTheme.colorScheme.primaryContainer){Box(Modifier.padding(10.dp)){RcIcon(R.drawable.rc_shield,tint=MaterialTheme.colorScheme.onPrimaryContainer)}}
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)){Text("RecoverChat",fontSize=24.sp,fontWeight=FontWeight.Bold);Text(tr("Your private notification history","سجل إشعاراتك الخاص"),style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)}
                IconButton(onClick={help=true}){RcIcon(R.drawable.rc_help,tr("Help","مساعدة"))}
            }
            Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal=16.dp)) {
            if(tab==0) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    Card(shape=RoundedCornerShape(24.dp)) {
                        Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF064D40),Color(0xFF0D8069)))).padding(20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment=Alignment.CenterVertically){RcIcon(R.drawable.rc_shield,tint=Color.White);Spacer(Modifier.width(10.dp));Text(if(allowed&&enabled) tr("Capture enabled","الحفظ مفعّل") else tr("Capture paused","الحفظ متوقف"),color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold)}
                            Text(if(!allowed) tr("Notification permission is required.","يلزم إذن الوصول للإشعارات.") else tr("Manage your local notification history.","تحكم بسجل الإشعارات المحفوظ محلياً."),color=Color(0xFFE4FFF6))
                            Button(onClick={if(enabled&&allowed){prefs.edit().putLong("enabledAt",0).apply();enabled=false}else if(enabled)startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))else consent=true},modifier=Modifier.fillMaxWidth().heightIn(min=50.dp),colors=ButtonDefaults.buttonColors(containerColor=Color.White,contentColor=Color(0xFF075E4D)),shape=RoundedCornerShape(14.dp)){Text(if(enabled&&allowed) tr("Pause capture","إيقاف الحفظ") else tr("Enable capture","تفعيل الحفظ"),fontWeight=FontWeight.Bold)}
                            if(error) Text(tr("Storage or capture error. Check settings.","حدث خطأ في التخزين أو الحفظ."),color=Color(0xFFFFDBBC))
                        }
                    }
                    Text(tr("Overview","نظرة عامة"),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold)
                    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){RcStat(tr("Saved messages","الرسائل المحفوظة"),entries.count{!it.notice}.toString(),R.drawable.rc_history,{tab=1},Modifier.weight(1f));RcStat(tr("Deletion notices","إشعارات الحذف"),entries.count{it.notice}.toString(),R.drawable.rc_notices,{tab=2},Modifier.weight(1f))}
                    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)){RcStat(tr("Media files","ملفات الوسائط"),mediaCount.toString(),R.drawable.rc_media,{tab=3},Modifier.weight(1f));RcStat(tr("Media storage","مساحة الوسائط"),"%.1f MB".format(mediaBytes/1048576.0),R.drawable.rc_settings,{tab=3},Modifier.weight(1f))}
                    RcSection(tr("Quick actions","إجراءات سريعة"),R.drawable.rc_arrow,true){
                        OutlinedButton(onClick={tab=1;query="";onlyFavorites=false},modifier=Modifier.fillMaxWidth()){RcIcon(R.drawable.rc_search);Spacer(Modifier.width(8.dp));Text(tr("Search messages","البحث في الرسائل"))}
                        OutlinedButton(onClick={tab=1;query="";onlyFavorites=true},modifier=Modifier.fillMaxWidth()){RcIcon(R.drawable.rc_star);Spacer(Modifier.width(8.dp));Text(tr("Favorites only","المفضلة فقط"))}
                        OutlinedButton(onClick={tab=3},modifier=Modifier.fillMaxWidth()){RcIcon(R.drawable.rc_media);Spacer(Modifier.width(8.dp));Text(tr("Media vault","خزنة الوسائط"))}
                    }
                    if(BuildConfig.ADS_AVAILABLE && adEnabled && !premium.owned && now>=rewardUntil) {
                        Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)){
                            Column(Modifier.padding(12.dp),horizontalAlignment=Alignment.CenterHorizontally){Text(if(BuildConfig.ADS_TEST) tr("Test advertisement","إعلان تجريبي") else tr("Advertisement","إعلان"),style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant);ads.Banner(Modifier.fillMaxWidth())}
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            } else if (tab == 3) { MediaScreen(lang) } else if (tab == 4) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Text(tr("Settings","الإعدادات"),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
                RcSection(tr("Appearance","المظهر واللغة"),R.drawable.rc_settings,true) {
                Box { OutlinedButton(onClick={languageMenu=true}) { Text("Language / اللغة: "+(Labels.languages[selectedLanguage] ?: "System")) }; DropdownMenu(expanded=languageMenu,onDismissRequest={languageMenu=false}) { Labels.languages.forEach { (code,name) -> DropdownMenuItem(text={Text(name)},onClick={selectedLanguage=code;prefs.edit().putString("language",code).apply();languageMenu=false}) } } }
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) { listOf("system" to tr("System","النظام"),"light" to tr("Light","فاتح"),"dark" to tr("Dark","داكن")).forEach{(mode,label)->FilterChip(themeMode==mode,{themeMode=mode;prefs.edit().putString("theme",mode).apply()},{Text(label)})} }
                }
                RcSection(tr("Privacy & storage","الخصوصية والتخزين"),R.drawable.rc_shield,true) {
                Text(tr("Messages are encrypted locally. Imported files are private app copies, not encrypted. Message contents are never provided to advertising SDKs. Deletion notices cannot identify a specific removed message.", "الرسائل مشفّرة محلياً. الملفات المستوردة نسخ خاصة بالتطبيق غير مشفّرة. لا يتم إرسال محتوى الرسائل إلى مكتبات الإعلانات. إشعار الحذف لا يحدد رسالة بعينها."))
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text(tr("Notification access", "إذن الإشعارات")) }
                OutlinedButton(onClick = { prefs.edit().putLong("enabledAt", 0).apply(); enabled = false }) { Text(tr("Stop capture", "إيقاف الحفظ")) }
                OutlinedButton(onClick = { clear = true },modifier=Modifier.fillMaxWidth(),colors=ButtonDefaults.outlinedButtonColors(contentColor=MaterialTheme.colorScheme.error)) { Text(tr("Clear all saved data", "حذف كل البيانات المحفوظة")) }
                Text(tr("Retention: $retention days", "مدة الاحتفاظ: $retention يوم"))
                Slider(value=retention.toFloat(), onValueChange={ retention=it.toInt().coerceIn(1,90); prefs.edit().putInt("retention",retention).apply() }, valueRange=1f..90f)
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(tr("Device lock","قفل الجهاز"),Modifier.weight(1f))
                    Switch(checked=lockEnabled,onCheckedChange={ desired ->
                        if (desired && BiometricManager.from(this@MainActivity).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL)!=BiometricManager.BIOMETRIC_SUCCESS) return@Switch
                        lockEnabled=desired; unlocked=!desired; lockActive=desired; prefs.edit().putBoolean("lock",desired).apply()
                    })
                }
                }
                RcSection(tr("Advertising and Premium","الإعلانات والنسخة المميزة"),R.drawable.rc_star) {
                if (BuildConfig.ADS_AVAILABLE) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Text(if(BuildConfig.ADS_TEST) tr("Enable Google test ads","تفعيل إعلانات جوجل التجريبية") else tr("Enable Google ads","تفعيل إعلانات جوجل"),Modifier.weight(1f))
                    Switch(checked=adEnabled,onCheckedChange={adEnabled=it; prefs.edit().putBoolean("ads",it).apply()})
                }
                if (adEnabled && !premium.owned) {
                    Text(tr("Google may process device and advertising data; no message content is sent.","قد تعالج جوجل بيانات الجهاز والإعلانات؛ لا يُرسل محتوى المحادثات."))
                    OutlinedButton(onClick={ads.privacy()}) { Text(tr("Ad privacy","خصوصية الإعلانات")) }
                    OutlinedButton(onClick={if(!ads.reward { rewardUntil=System.currentTimeMillis()+3600000L;prefs.edit().putLong("rewardUntil",rewardUntil).apply() }) android.widget.Toast.makeText(this@MainActivity,tr("Ad not ready","الإعلان غير متاح حالياً"),android.widget.Toast.LENGTH_SHORT).show()}) { Text(tr("Optional ad: hide ads for 1 hour","إعلان اختياري: إخفاء الإعلانات ساعة")) }
                    if(now<rewardUntil) Text(tr("Ads temporarily paused","تم إيقاف الإعلانات مؤقتاً"))
                }
                } else Text(tr("Offline internal test: no ads or purchases.","نسخة اختبار داخلية دون اتصال: لا إعلانات أو مشتريات."))
                Text("Premium")
                if(Premium.CONFIGURED){
                    Text(premium.status)
                    Button(enabled=premium.price.isNotBlank()&&!premium.owned,onClick={premium.buy()}){Text(tr("Remove ads","إزالة الإعلانات")+" "+premium.price)}
                    TextButton(onClick={premium.restore()}){Text(tr("Restore purchases","استعادة المشتريات"))}
                } else Text(tr("Store product not configured yet.","المنتج غير مهيأ بعد في متجر Google Play."))
                }
                RcSection(tr("Backup & restore","النسخ الاحتياطي والاستعادة"),R.drawable.rc_media) { BackupControls(ar) }
                RcSection(tr("Help & information","المساعدة والمعلومات"),R.drawable.rc_help) { OutlinedButton(onClick={help=true},modifier=Modifier.fillMaxWidth()){Text(tr("How to use RecoverChat","طريقة استخدام RecoverChat"))}; Text("V2.5.1 • Build 8") }
                }
            } else if(tab==1 || tab==2) {
                Text(if(tab==1) tr("History","سجل الرسائل") else tr("Notices","إشعارات الحذف"),style=MaterialTheme.typography.headlineSmall,fontWeight=FontWeight.Bold)
                OutlinedTextField(value = query, onValueChange = { query = it }, label = { Text(tr("Search history", "البحث في السجل")) }, singleLine = true, modifier = Modifier.fillMaxWidth(),leadingIcon={RcIcon(R.drawable.rc_search)},trailingIcon={if(query.isNotBlank()) TextButton(onClick={query=""}){Text("×")}})
                if (tab == 2) Text(tr("Notices only; not proof of a matched deletion.", "إشعارات الحذف فقط، دون تأكيد مطابقة رسالة بعينها."), modifier = Modifier.padding(vertical = 8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf(tr("All dates","كل التواريخ"),tr("Today","اليوم"),tr("7 days","7 أيام"),tr("30 days","30 يوم")).forEachIndexed{i,label->FilterChip(timeFilter==i,{timeFilter=i},{Text(label)})}}
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf(tr("All apps","كل التطبيقات"),"WhatsApp","Business").forEachIndexed{i,label->FilterChip(appFilter==i,{appFilter=i},{Text(label)})};FilterChip(onlyFavorites,{onlyFavorites=!onlyFavorites},{Text(tr("Favorites only","المفضلة فقط"))},leadingIcon={RcIcon(R.drawable.rc_star,modifier=Modifier.size(16.dp))})}
                val cutoff=when(timeFilter){1->java.util.Calendar.getInstance().apply{set(java.util.Calendar.HOUR_OF_DAY,0);set(java.util.Calendar.MINUTE,0);set(java.util.Calendar.SECOND,0);set(java.util.Calendar.MILLISECOND,0)}.timeInMillis;2->now-7L*86400000;3->now-30L*86400000;else->0L}
                val eventIndex=remember(entries){entries.filter{!it.notice&&it.event.isNotBlank()}.groupBy{listOf(it.app,it.sender,it.event,it.time.toString())}}
                val filtered = entries.filter { (tab == 1 || it.notice) && it.time>=cutoff && (appFilter==0 || (appFilter==1 && it.app=="WhatsApp") || (appFilter==2 && it.app=="WhatsApp Business")) && (!onlyFavorites || it.id.toString() in favorites) && (it.sender.contains(query, true) || it.text.contains(query, true)) }
                if (filtered.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    RcEmpty(tr("No saved notifications yet","لا توجد إشعارات مطابقة"),tr("Try a different filter or enable notification capture.","جرّب تغيير الفلتر أو تفعيل حفظ الإشعارات."),R.drawable.rc_history)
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
                                    val candidates=eventIndex[listOf(entry.app,entry.sender,entry.event,entry.time.toString())].orEmpty().filter{CaptureRules.sameEvent(it,entry)}
                                    if(candidates.size==1) Text(tr("Possible previous content (not confirmed): ","محتوى سابق محتمل (غير مؤكد): ")+candidates.first().text)
                                } else {
                                    val variants=eventIndex[listOf(entry.app,entry.sender,entry.event,entry.time.toString())].orEmpty().filter{CaptureRules.sameEvent(it,entry)}
                                    if(variants.isNotEmpty()) Text(tr("Another version of the same notification; edit not confirmed.","نسخة أخرى للإشعار نفسه؛ التعديل غير مؤكد."))
                                }
                                TextButton(onClick = { confirmDelete=entry },colors=ButtonDefaults.textButtonColors(contentColor=MaterialTheme.colorScheme.error)) { Text(tr("Delete local copy", "حذف النسخة المحلية")) }
                            }
                        }
                    }
                }
            }
            }
            NavigationBar(containerColor=MaterialTheme.colorScheme.surface, tonalElevation=3.dp) {
                val items=listOf(tr("Home","الرئيسية") to R.drawable.rc_home,tr("History","السجل") to R.drawable.rc_history,tr("Notices","الحذف") to R.drawable.rc_notices,tr("Media","الوسائط") to R.drawable.rc_media,tr("Settings","الإعدادات") to R.drawable.rc_settings)
                items.forEachIndexed { i,(label,icon) -> NavigationBarItem(selected=tab==i,onClick={tab=i},icon={RcIcon(icon)},label={Text(label,maxLines=1,overflow=TextOverflow.Ellipsis,fontSize=10.sp)}) }
            }
        }
    }
}
