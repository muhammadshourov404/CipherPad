package com.shourov.cipherpad.data

data class Note(
    val id: String,
    val title: String,
    val body: String,
    val tag: String,
    val updatedAt: Long
)
