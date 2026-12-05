package com.recoverchat.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class Entry(val id: Long, val app: String, val sender: String, val text: String, val time: Long, val notice: Boolean, val event: String = "")

class Vault private constructor(private val context: Context): SQLiteOpenHelper(context, "history.db", null, 1) {
    companion object {
        private const val DAY = 24L * 60 * 60 * 1000
        @Volatile private var instance: Vault? = null
        fun get(context: Context): Vault = instance ?: synchronized(this) {
            instance ?: Vault(context.applicationContext).also { instance = it }
        }
    }
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE history(id INTEGER PRIMARY KEY AUTOINCREMENT, digest TEXT UNIQUE NOT NULL, time INTEGER NOT NULL, payload TEXT NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    @Synchronized private fun key(alias: String, algorithm: String, purposes: Int): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(algorithm, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(alias, purposes)
        if (algorithm == KeyProperties.KEY_ALGORITHM_AES) {
            spec.setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256)
        } else {
            spec.setDigests(KeyProperties.DIGEST_SHA256).setKeySize(256)
        }
        generator.init(spec.build())
        return generator.generateKey()
    }
    private fun encode(value: ByteArray) = Base64.encodeToString(value, Base64.NO_WRAP)
    private fun decode(value: String) = Base64.decode(value, Base64.NO_WRAP)
    private fun encrypt(text: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key("recoverchat-aes", KeyProperties.KEY_ALGORITHM_AES, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT))
        return encode(cipher.iv) + ":" + encode(cipher.doFinal(text.toByteArray(Charsets.UTF_8)))
    }
    private fun decrypt(payload: String): String {
        val parts = payload.split(":", limit = 2)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key("recoverchat-aes", KeyProperties.KEY_ALGORITHM_AES, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT), GCMParameterSpec(128, decode(parts[0])))
        return String(cipher.doFinal(decode(parts[1])), Charsets.UTF_8)
    }
    private fun digest(value: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(key("recoverchat-hmac", KeyProperties.KEY_ALGORITHM_HMAC_SHA256, KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY))
        return encode(mac.doFinal(value.toByteArray(Charsets.UTF_8)))
    }
    @Synchronized fun save(app: String, notificationKey: String, sender: String, text: String, time: Long) {
        if (text.isBlank() || time <= 0 || time > System.currentTimeMillis()+300000L) return
        purge()
        val payload = JSONObject().put("app", app).put("sender", sender).put("text", text).put("event", notificationKey).toString()
        val unique = digest(JSONObject().put("key", notificationKey).put("time", time).put("payload", payload).toString())
        writableDatabase.insertWithOnConflict("history", null, ContentValues().apply {
            put("digest", unique); put("time", time); put("payload", encrypt(payload))
        }, SQLiteDatabase.CONFLICT_IGNORE)
    }
    @Synchronized fun purge() {
        writableDatabase.delete("history", "time < ?", arrayOf((System.currentTimeMillis() - DAY * context.getSharedPreferences("capture", Context.MODE_PRIVATE).getInt("retention", 7).coerceIn(1, 90)).toString()))
    }
    @Synchronized fun entries(): List<Entry> {
        purge()
        val list = mutableListOf<Entry>()
        readableDatabase.query("history", arrayOf("id", "time", "payload"), null, null, null, null, "time DESC, id DESC", "10000").use { cursor ->
            while (cursor.moveToNext()) {
                val payload = JSONObject(decrypt(cursor.getString(2)))
                val text = payload.getString("text")
                list += Entry(cursor.getLong(0), payload.getString("app"), payload.getString("sender"), text, cursor.getLong(1), CaptureRules.notice(text), payload.optString("event"))
            }
        }
        return list
    }
    @Synchronized fun delete(id: Long) { writableDatabase.delete("history", "id = ?", arrayOf(id.toString())) }
    @Synchronized fun clear() { writableDatabase.delete("history", null, null) }
}
