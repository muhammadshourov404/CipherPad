package com.shourov.cipherpad.crypto

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import com.shourov.cipherpad.R

object LockSettings {
    private const val PREFS = "cipherpad_prefs"
    private const val KEY = "lock_delay_ms"
    private var loaded = false

    val options: List<Pair<Int, Long>> = listOf(
        R.string.lock_delay_now to 0L,
        R.string.lock_delay_30s to 30_000L,
        R.string.lock_delay_1m to 60_000L,
        R.string.lock_delay_5m to 300_000L
    )

    var delayMs by mutableLongStateOf(0L)
        private set

    var backgroundedAt: Long = 0L

    fun init(context: Context) {
        if (loaded) return
        loaded = true
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        delayMs = prefs.getLong(KEY, 0L)
    }

    fun set(context: Context, value: Long) {
        delayMs = value
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY, value)
            .apply()
    }
}
