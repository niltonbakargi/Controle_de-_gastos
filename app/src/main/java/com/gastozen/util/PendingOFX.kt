package com.gastozen.util

import android.net.Uri

object PendingOFX {
    @Volatile private var uri: Uri? = null

    fun set(u: Uri) { uri = u }
    fun consume(): Uri? = uri.also { uri = null }
    fun hasPending(): Boolean = uri != null
}
