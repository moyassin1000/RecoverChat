package com.recoverchat.app
import android.graphics.BitmapFactory
import android.widget.VideoView
import android.widget.MediaController
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable fun MediaPreview(item: MediaItem, vault: MediaVault, close: ()->Unit) {
    val c=LocalContext.current
    val uri=remember(item.id){vault.uri(item)}
    AlertDialog(onDismissRequest=close,title={Text(item.name)},text={
        if(item.mime.startsWith("image/")) {
            val bitmap by produceState<android.graphics.Bitmap?>(null,uri) {
                value=withContext(Dispatchers.IO){runCatching{
                    val opt=BitmapFactory.Options().apply{inJustDecodeBounds=true}
                    c.contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,opt)}
                    var sample=1
                    while(opt.outWidth/sample>1600 || opt.outHeight/sample>1600) sample*=2
                    c.contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it,null,BitmapFactory.Options().apply{inSampleSize=sample})}
                }.getOrNull()}
            }
            if(bitmap!=null) Image(bitmap!!.asImageBitmap(),contentDescription=item.name,modifier=Modifier.fillMaxWidth().heightIn(max=360.dp)) else Text("Preview unavailable / المعاينة غير متاحة")
        } else {
            val view=remember(uri){VideoView(c).apply{
                setMediaController(MediaController(c).also{it.setAnchorView(this)})
                setVideoURI(uri)
                setOnPreparedListener{start()}
            }}
            DisposableEffect(view){onDispose{view.stopPlayback()}}
            AndroidView(factory={view},modifier=Modifier.fillMaxWidth().height(if(item.mime.startsWith("audio/")) 100.dp else 260.dp))
        }
    },confirmButton={TextButton(onClick=close){Text("Close / إغلاق")}})
}
