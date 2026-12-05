package com.recoverchat.app

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import org.json.JSONObject

data class MediaItem(val id: String, val name: String, val mime: String, val bytes: Long, val date: Long)
class MediaVault private constructor(private val context: Context) {
    companion object {
        @Volatile private var instance: MediaVault? = null
        fun get(context: Context): MediaVault = instance ?: synchronized(this) { instance ?: MediaVault(context.applicationContext).also { instance=it } }
    }
    private val root = File(context.filesDir, "media-vault").apply { mkdirs() }
    private val prefs = context.getSharedPreferences("capture", Context.MODE_PRIVATE)
    private fun meta(id: String) = File(root, "$id.json")
    private fun data(id: String) = File(root, "$id.bin")
    @Synchronized fun list(): List<MediaItem> = root.listFiles()?.filter { it.extension == "json" }?.mapNotNull {
        runCatching {
            val j = JSONObject(it.readText())
            MediaItem(it.nameWithoutExtension, j.getString("name"), j.getString("mime"), j.getLong("bytes"), j.getLong("date"))
        }.getOrNull()
    }?.filter { data(it.id).isFile }?.sortedByDescending { it.date } ?: emptyList()
    @Synchronized fun import(uri: Uri): Boolean {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        var name = "Media"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) name = it.getString(0) ?: name
        }
        val id = UUID.randomUUID().toString()
        val tmp = File(root, "$id.tmp")
        try {
            val limit = prefs.getLong("mediaLimit", 256L * 1024 * 1024)
            val remaining = limit - list().sumOf { it.bytes }
            val md = MessageDigest.getInstance("SHA-256")
            var count = 0L
            resolver.openInputStream(uri)?.use { input ->
                tmp.outputStream().use { out ->
                    val buf = ByteArray(65536)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        count += n
                        if (count > remaining || count > 128L * 1024 * 1024) error("Storage limit")
                        md.update(buf, 0, n)
                        out.write(buf, 0, n)
                    }
                }
            } ?: error("File inaccessible")
            val hash = md.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
            if (list().any { JSONObject(meta(it.id).readText()).optString("hash") == hash }) return false
            check(tmp.renameTo(data(id)))
            meta(id).writeText(JSONObject().put("name", name).put("mime", mime).put("bytes", count).put("date", System.currentTimeMillis()).put("hash", hash).toString())
            return true
        } finally { tmp.delete(); if (!meta(id).exists()) data(id).delete() }
    }
    fun uri(item: MediaItem): Uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".media", data(item.id))
    @Synchronized fun delete(id: String) { require(id.matches(Regex("[a-f0-9-]{36}"))); data(id).delete(); meta(id).delete() }
    @Synchronized fun clear() { list().forEach { delete(it.id) } }
    @Synchronized fun purge() {
        val cutoff = System.currentTimeMillis() - prefs.getInt("retention", 7).coerceIn(1,90) * 86400000L
        list().filter { it.date < cutoff }.forEach { delete(it.id) }
    }
}
