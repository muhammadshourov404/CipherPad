package com.shourov.cipherpad

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import com.shourov.cipherpad.crypto.LockSettings
import com.shourov.cipherpad.crypto.VaultSession
import com.shourov.cipherpad.locale.LocaleHelper
import com.shourov.cipherpad.ui.CipherPadApp
import com.shourov.cipherpad.ui.theme.CipherPadTheme

class MainActivity : ComponentActivity() {

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            VaultSession.lock()
        }
    }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LockSettings.init(this)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        ContextCompat.registerReceiver(
            this,
            screenOffReceiver,
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        setContent {
            CipherPadTheme {
                CipherPadApp()
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val since = LockSettings.backgroundedAt
        if (since != 0L) {
            LockSettings.backgroundedAt = 0L
            val away = SystemClock.elapsedRealtime() - since
            if (away >= LockSettings.delayMs) {
                VaultSession.lock()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (isChangingConfigurations) return
        if (LockSettings.delayMs <= 0L) {
            VaultSession.lock()
        } else {
            LockSettings.backgroundedAt = SystemClock.elapsedRealtime()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(screenOffReceiver)
        } catch (e: IllegalArgumentException) {
        }
    }
}
