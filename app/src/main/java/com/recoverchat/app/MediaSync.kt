package com.recoverchat.app
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.work.*
import java.util.concurrent.TimeUnit
import java.security.MessageDigest

object MediaSync {
    private const val NAME = "recoverchat-media-copy"
    val allowedFolders = setOf("whatsapp images","whatsapp video","whatsapp voice notes","whatsapp audio","whatsapp documents","whatsapp animated gifs","whatsapp stickers")
    fun prefs(c: Context) = c.getSharedPreferences("mediaSync", Context.MODE_PRIVATE)
    fun start(c: Context, uri: Uri): Boolean {
        val folder = DocumentFile.fromTreeUri(c,uri) ?: return false
        if (folder.name?.lowercase() !in allowedFolders || !folder.isDirectory) return false
        return runCatching {
            stop(c)
            c.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
            prefs(c).edit().putString("folder",uri.toString()).apply()
            WorkManager.getInstance(c).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, PeriodicWorkRequestBuilder<MediaWorker>(15,TimeUnit.MINUTES).build())
            syncNow(c)
            true
        }.getOrDefault(false)
    }
    fun stop(c: Context) {
        val old = prefs(c).getString("folder",null)
        prefs(c).edit().remove("folder").apply()
        WorkManager.getInstance(c).cancelUniqueWork(NAME)
        WorkManager.getInstance(c).cancelUniqueWork("$NAME-now")
        if(old != null) runCatching { c.contentResolver.releasePersistableUriPermission(Uri.parse(old),Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }
    fun syncNow(c: Context) {
        if(prefs(c).getString("folder",null)!=null)
            WorkManager.getInstance(c).enqueueUniqueWork("$NAME-now",ExistingWorkPolicy.KEEP,OneTimeWorkRequestBuilder<MediaWorker>().build())
    }
}
class MediaWorker(c: Context, p: WorkerParameters): Worker(c,p) {
    override fun doWork(): Result {
        val prefs = MediaSync.prefs(applicationContext)
        val folderUri = prefs.getString("folder",null) ?: return Result.success()
        val folder = DocumentFile.fromTreeUri(applicationContext, Uri.parse(folderUri)) ?: return Result.failure()
        if (folder.name?.lowercase() !in MediaSync.allowedFolders || !folder.canRead()) return Result.failure()
        val vault = MediaVault.get(applicationContext)
        return runCatching {
            vault.purge()
            Vault.get(applicationContext).purge()
            var checked = 0
            fun walk(dir: DocumentFile, depth: Int) {
                if (depth>3 || isStopped || prefs.getString("folder",null)!=folderUri) return
                for(file in dir.listFiles()) {
                    if(isStopped || checked >= 500 || prefs.getString("folder",null)!=folderUri) return
                    val name=file.name.orEmpty()
                    if(name.startsWith(".") || name.lowercase() in setOf("private","sent","view once","view_once")) continue
                    if(file.isDirectory) { walk(file,depth+1); continue }
                    if(!file.isFile || file.length()<=0 || file.length()>128L*1024*1024) continue
                    val fingerprint=MessageDigest.getInstance("SHA-256").digest((file.uri.toString()+"|"+file.length()+"|"+file.lastModified()).toByteArray()).joinToString("") { "%02x".format(it.toInt() and 255) }
                    if(prefs.getBoolean("seen_"+fingerprint,false)) continue
                    checked++
                    synchronized(vault) {
                        if(!isStopped && prefs.getString("folder",null)==folderUri) {
                            runCatching { vault.import(file.uri) }.onSuccess { prefs.edit().putBoolean("seen_"+fingerprint,true).apply() }
                        }
                    }
                }
            }
            walk(folder,0)
            prefs.edit().putLong("lastSync",System.currentTimeMillis()).apply()
            Result.success()
        }.getOrElse { Result.retry() }
    }
}
