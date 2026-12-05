package com.recoverchat.app
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable fun MediaScreen(lang: String) {
    val ar=lang=="ar"
    val context = LocalContext.current
    val vault = remember { MediaVault.get(context) }
    val scope = rememberCoroutineScope()
    fun tr(en: String, arabic: String) = Labels.text(lang,en,arabic)
    var list by remember { mutableStateOf(emptyList<MediaItem>()) }
    var busy by remember { mutableStateOf(false) }
    var sort by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var auto by remember { mutableStateOf(MediaSync.prefs(context).getString("folder",null)!=null) }
    var explain by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<MediaItem?>(null) }
    var limit by remember { mutableStateOf(context.getSharedPreferences("capture",0).getLong("mediaLimit",256L*1024*1024)/1048576L) }
    val folderPicker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if(uri!=null) { auto=MediaSync.start(context,uri); if(!auto) error=tr("Select a standard WhatsApp media folder only","اختر مجلد وسائط واتساب معروفاً فقط") }
    }
    if(explain) AlertDialog(onDismissRequest={explain=false},title={Text(tr("Periodic local copies","نسخ محلي دوري"))},text={Text(tr("Choose an existing WhatsApp media subfolder on your own device. Existing files may be copied. Scans run every 15 minutes or later. Files deleted before a scan cannot be recovered. Hidden, sent and private folders are excluded.","اختر مجلد وسائط واتساب على جهازك فقط. قد تُنسخ الملفات الموجودة. الفحص كل 15 دقيقة أو أكثر. لا يمكن استرجاع ما حُذف قبل الفحص. تُستثنى المجلدات المخفية والخاصة والمرسلة."))},confirmButton={Button(onClick={explain=false;folderPicker.launch(null)}){Text(tr("Choose folder","اختيار مجلد"))}},dismissButton={TextButton(onClick={explain=false}){Text(tr("Cancel","إلغاء"))}})
    preview?.let{MediaPreview(it,vault){preview=null}}
    LaunchedEffect(Unit) { while(true) { list=withContext(Dispatchers.IO){vault.purge();vault.list()}; kotlinx.coroutines.delay(4000) } }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        scope.launch {
            busy = true
            var saved = 0
            var skipped = 0
            withContext(Dispatchers.IO) {
                for (uri in uris) { if (runCatching { vault.import(uri) }.getOrDefault(false)) saved++ else skipped++ }
                list = vault.list()
            }
            error = tr("Saved: $saved / skipped: $skipped", "تم حفظ: $saved / تخطي: $skipped")
            busy = false
        }
    }
    Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Text(tr("Private media copies", "خزنة الوسائط"), style = MaterialTheme.typography.headlineSmall)
        Text(tr("Choose accessible downloaded files. This does not retrieve previously deleted or view-once media.", "اختر ملفات تم تنزيلها ومتاحة. لا يسترجع هذا الملفات المحذوفة مسبقاً أو وسائط العرض مرة واحدة."))
        Text(tr("Storage: ", "التخزين: ") + "%.1f MB".format(list.sumOf { it.bytes } / 1048576.0) + " / $limit MB")
        LinearProgressIndicator(progress={ (list.sumOf{it.bytes}/(limit*1048576.0)).toFloat().coerceIn(0f,1f) },modifier=Modifier.fillMaxWidth())
        Row { listOf(128L,256L,512L).forEach { mb -> FilterChip(selected=limit==mb,onClick={limit=mb;context.getSharedPreferences("capture",0).edit().putLong("mediaLimit",mb*1048576L).apply()},label={Text("$mb MB")}) } }
        Row { OutlinedButton(onClick={if(auto){MediaSync.stop(context);auto=false}else explain=true}){Text(if(auto) tr("Stop auto-copy","إيقاف النسخ التلقائي") else tr("Auto-copy folder","نسخ مجلد دوري"))}; if(auto) TextButton(onClick={MediaSync.syncNow(context)}){Text(tr("Scan now","فحص الآن"))} }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = !busy, onClick = { picker.launch(arrayOf("*/*")) },modifier=Modifier.weight(1f)) { Text(tr("Import", "حفظ ملفات")) }
            OutlinedButton(onClick = { sort = !sort },modifier=Modifier.weight(1f)) { Text(tr("Sort size", "حسب الحجم")) }
        }
        OutlinedTextField(filter, { filter = it }, label = { Text(tr("File name or type", "اسم الملف أو النوع")) }, modifier = Modifier.fillMaxWidth())
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (error.isNotBlank()) Text(error)
        val visible = list.filter { it.name.contains(filter,true) || it.mime.contains(filter,true) }.let { if (sort) it.sortedByDescending { m -> m.bytes } else it }
        LazyColumn(Modifier.weight(1f)) {
            items(visible, key = { it.id }) { item ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){RcIcon(R.drawable.rc_media);Spacer(Modifier.width(8.dp));Text(item.name,style=MaterialTheme.typography.titleMedium)}; Text(item.mime + " • " + item.bytes/1024 + " KB")
                        Row {
                            TextButton(onClick = {
                                if(item.mime.startsWith("image/") || item.mime.startsWith("video/") || item.mime.startsWith("audio/")) preview=item else runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW).setDataAndType(vault.uri(item),item.mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    context.startActivity(intent)
                                }.onFailure { Toast.makeText(context,tr("No viewer available","لا يوجد مشغل متاح"),Toast.LENGTH_SHORT).show() }
                            }) { Text(tr("Open","فتح")) }
                            TextButton(onClick = {
                                val intent = Intent(Intent.ACTION_SEND).setType(item.mime).putExtra(Intent.EXTRA_STREAM,vault.uri(item)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                context.startActivity(Intent.createChooser(intent,null))
                            }) { Text(tr("Share","مشاركة")) }
                            TextButton(onClick = { scope.launch { list = withContext(Dispatchers.IO) { vault.delete(item.id); vault.list() } } }) { Text(tr("Delete","حذف")) }
                        }
                    }
                }
            }
        }
    }
}
