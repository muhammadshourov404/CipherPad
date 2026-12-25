package com.shourov.cipherpad.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class NoteDraftData(val title: String, val body: String, val tag: String)

object NoteDraft {
    var pending by mutableStateOf<NoteDraftData?>(null)
        private set

    fun request(title: String, body: String, tag: String) {
        pending = NoteDraftData(title, body, tag)
    }

    fun clear() {
        pending = null
    }
}
