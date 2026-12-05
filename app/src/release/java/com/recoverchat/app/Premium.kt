package com.recoverchat.app
import android.app.Activity
/** No billing SDK or payment flow in the offline internal-test release. */
class Premium(activity: Activity) {
    companion object { const val CONFIGURED = false }
    val owned = false
    val status = "Not configured"
    val price = ""
    fun connect() = Unit
    fun buy() = Unit
    fun restore() = Unit
    fun close() = Unit
}
