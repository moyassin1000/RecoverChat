package com.recoverchat.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable fun RcIcon(id:Int, description:String?=null, modifier:Modifier=Modifier.size(24.dp), tint:Color=LocalContentColor.current) {
    Icon(painterResource(id), description, modifier, tint)
}
@Composable fun RcStat(label:String,value:String,icon:Int,onClick:()->Unit,modifier:Modifier=Modifier) {
    Card(onClick=onClick, modifier=modifier, shape=RoundedCornerShape(20.dp), colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Surface(shape=RoundedCornerShape(12.dp),color=MaterialTheme.colorScheme.primaryContainer){Box(Modifier.padding(10.dp)){RcIcon(icon,tint=MaterialTheme.colorScheme.onPrimaryContainer)}}
            Text(value,fontSize=28.sp,fontWeight=FontWeight.Bold)
            Text(label,style=MaterialTheme.typography.labelLarge)
        }
    }
}
@Composable fun RcSection(title:String,icon:Int,initial:Boolean=false,content:@Composable ColumnScope.()->Unit) {
    var expanded by remember(title){mutableStateOf(initial)}
    Card(Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp)){
        TextButton(onClick={expanded=!expanded},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp)){
            RcIcon(icon);Spacer(Modifier.width(10.dp));Text(title,Modifier.weight(1f),fontWeight=FontWeight.SemiBold);Text(if(expanded)"−" else "+",fontSize=22.sp)
        }
        AnimatedVisibility(expanded){Column(Modifier.padding(start=16.dp,end=16.dp,bottom=16.dp),verticalArrangement=Arrangement.spacedBy(9.dp),content=content)}
    }
}
@Composable fun RcEmpty(title:String,subtitle:String,icon:Int) {
    Column(Modifier.fillMaxWidth().padding(28.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
        Surface(shape=RoundedCornerShape(22.dp),color=MaterialTheme.colorScheme.primaryContainer){Box(Modifier.padding(20.dp)){RcIcon(icon,modifier=Modifier.size(36.dp),tint=MaterialTheme.colorScheme.onPrimaryContainer)}}
        Text(title,style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
        Text(subtitle,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
    }
}
