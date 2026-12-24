package com.shourov.cipherpad.crypto

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import javax.crypto.SecretKey

object VaultSession {
    var key: SecretKey? = null
        private set

    var unlocked by mutableStateOf(false)
        private set

    fun unlock(newKey: SecretKey) {
        key = newKey
        unlocked = true
    }

    fun lock() {
        key = null
        unlocked = false
    }
}
