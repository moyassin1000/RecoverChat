package com.recoverchat.app
import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import java.io.ByteArrayOutputStream
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object Backup {
    private val magic="RCB1".toByteArray(Charsets.US_ASCII)
    private fun key(password:String,salt:ByteArray):SecretKeySpec {
        val spec=PBEKeySpec(password.toCharArray(),salt,310000,256)
        return try { SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded,"AES") } finally {spec.clearPassword()}
    }
    fun write(c:Context,uri:Uri,password:String) {
        require(password.length>=12)
        val rows=JSONArray()
        Vault.get(c).entries().forEach { e -> rows.put(JSONObject().put("app",e.app).put("sender",e.sender).put("text",e.text).put("time",e.time).put("event",e.event)) }
        val salt=ByteArray(16).also{SecureRandom().nextBytes(it)}
        val iv=ByteArray(12).also{SecureRandom().nextBytes(it)}
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,key(password,salt),GCMParameterSpec(128,iv))
        cipher.updateAAD(magic)
        val encrypted=cipher.doFinal(rows.toString().toByteArray(Charsets.UTF_8))
        check(encrypted.size<=32*1024*1024)
        c.contentResolver.openOutputStream(uri,"wt")?.use{it.write(magic);it.write(salt);it.write(iv);it.write(encrypted)}?:error("Cannot write backup")
    }
    fun read(c:Context,uri:Uri,password:String):Int {
        require(password.length>=12)
        val bytes=c.contentResolver.openInputStream(uri)?.use{input->
            val output=ByteArrayOutputStream()
            val buffer=ByteArray(65536)
            while(true){val n=input.read(buffer);if(n<0)break;check(output.size()+n<=32*1024*1024+32);output.write(buffer,0,n)}
            output.toByteArray()
        }?:error("Cannot read backup")
        require(bytes.size>=48 && bytes.copyOfRange(0,4).contentEquals(magic))
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE,key(password,bytes.copyOfRange(4,20)),GCMParameterSpec(128,bytes.copyOfRange(20,32)))
        cipher.updateAAD(magic)
        val rows=JSONArray(String(cipher.doFinal(bytes.copyOfRange(32,bytes.size)),Charsets.UTF_8))
        require(rows.length()<=10000)
        val entries=(0 until rows.length()).map { i ->
            val j=rows.getJSONObject(i)
            val app=j.getString("app")
            require(app=="WhatsApp"||app=="WhatsApp Business")
            val sender=j.getString("sender");val text=j.getString("text");val time=j.getLong("time");val event=j.optString("event")
            require(sender.length<=500 && text.length<=16000 && event.length<=4096 && time>0 && time<=System.currentTimeMillis()+300000)
            Entry(0,app,sender,text,time,CaptureRules.notice(text),event)
        }
        val v=Vault.get(c)
        synchronized(v) { val db=v.writableDatabase;db.beginTransaction();try{entries.forEach{v.save(it.app,it.event,it.sender,it.text,it.time)};v.purge();db.setTransactionSuccessful()}finally{db.endTransaction()} }
        return entries.size
    }
}
@Composable fun BackupControls(ar:Boolean) {
    val c=LocalContext.current
    val scope=rememberCoroutineScope()
    var password by remember{mutableStateOf("")}
    var result by remember{mutableStateOf("")}
    var busy by remember{mutableStateOf(false)}
    val export=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")){uri->
        if(uri!=null){val pw=password;password="";busy=true;scope.launch{result=withContext(Dispatchers.IO){runCatching{Backup.write(c,uri,pw);if(ar)"تم حفظ نسخة مشفرة" else "Encrypted backup saved"}.getOrElse{if(ar)"فشل الحفظ" else "Backup failed"}};busy=false}}
    }
    val restore=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null){val pw=password;password="";busy=true;scope.launch{result=withContext(Dispatchers.IO){runCatching{val n=Backup.read(c,uri,pw);if(ar)"تمت معالجة $n سجل" else "Processed $n records"}.getOrElse{if(ar)"فشلت الاستعادة؛ تحقق من الملف وكلمة المرور" else "Restore failed: check file and password"}};busy=false}}
    }
    Text(if(ar)"نسخة مشفرة للرسائل فقط (دون الوسائط)" else "Encrypted message backup (excludes media)")
    OutlinedTextField(password,{password=it},label={Text(if(ar)"كلمة مرور 12 حرفاً على الأقل" else "Password: 12+ characters")},visualTransformation=PasswordVisualTransformation(),singleLine=true)
    Row{TextButton(enabled=password.length>=12&&!busy,onClick={export.launch("RecoverChat.rcb")}){Text(if(ar)"تصدير" else "Export")};TextButton(enabled=password.length>=12&&!busy,onClick={restore.launch(arrayOf("application/octet-stream","*/*"))}){Text(if(ar)"استعادة" else "Restore")}}
    if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    if(result.isNotEmpty()) Text(result)
}
