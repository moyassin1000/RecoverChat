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

@Composable fun MediaScreen(ar: Boolean) {
    val context = LocalContext.current
    val vault = remember { MediaVault(context) }
    val scope = rememberCoroutineScope()
    fun tr(en: String, arabic: String) = if (ar) arabic else en
    var list by remember { mutableStateOf(emptyList<MediaItem>()) }
    var busy by remember { mutableStateOf(false) }
    var sort by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { list = withContext(Dispatchers.IO) { vault.purge(); vault.list() } }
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
    Column(Modifier.fillMaxSize()) {
        Text(tr("Private media copies", "نسخ الوسائط الخاصة"), style = MaterialTheme.typography.titleLarge)
        Text(tr("Choose accessible downloaded files. This does not retrieve previously deleted or view-once media.", "اختر ملفات تم تنزيلها ومتاحة. لا يسترجع هذا الملفات المحذوفة مسبقاً أو وسائط العرض مرة واحدة."))
        Text(tr("Storage: ", "التخزين: ") + "%.1f MB".format(list.sumOf { it.bytes } / 1048576.0))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = !busy, onClick = { picker.launch(arrayOf("*/*")) }) { Text(tr("Import", "حفظ ملفات")) }
            OutlinedButton(onClick = { sort = !sort }) { Text(tr("Sort size", "حسب الحجم")) }
        }
        OutlinedTextField(filter, { filter = it }, label = { Text(tr("File name or type", "اسم الملف أو النوع")) }, modifier = Modifier.fillMaxWidth())
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (error.isNotBlank()) Text(error)
        val visible = list.filter { it.name.contains(filter,true) || it.mime.contains(filter,true) }.let { if (sort) it.sortedByDescending { m -> m.bytes } else it }
        LazyColumn(Modifier.weight(1f)) {
            items(visible, key = { it.id }) { item ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(item.name); Text(item.mime + " • " + item.bytes/1024 + " KB")
                        Row {
                            TextButton(onClick = {
                                runCatching {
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
