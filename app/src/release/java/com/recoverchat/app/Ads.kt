package com.recoverchat.app
import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
/** Offline internal-test release: advertising SDK intentionally absent. */
class Ads(activity: Activity) {
    fun start() = Unit
    fun stop() = Unit
    fun privacy() = Unit
    fun reward(onReward: () -> Unit): Boolean = false
    @Composable fun Banner(modifier: Modifier = Modifier) {}
    @Composable fun Native(modifier: Modifier = Modifier) {}
}
