package com.shourov.cipherpad.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shourov.cipherpad.crypto.VaultSession
import com.shourov.cipherpad.data.NoteRepository
import com.shourov.cipherpad.ui.theme.Accent
import com.shourov.cipherpad.ui.theme.Obsidian
import com.shourov.cipherpad.ui.theme.OutlineColor
import com.shourov.cipherpad.ui.theme.TextMuted
import com.shourov.cipherpad.ui.theme.TextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ErrorColor = Color(0xFFF85149)

@Composable
private fun lockFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedBorderColor = Accent,
    unfocusedBorderColor = OutlineColor,
    cursorColor = Accent,
    focusedLabelColor = Accent,
    unfocusedLabelColor = TextMuted
)

@Composable
fun LockScreen(repo: NoteRepository) {
    val scope = rememberCoroutineScope()
    val vaultExists = remember { repo.vaultExists() }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var understood by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        if (busy) return
        error = null
        if (vaultExists) {
            if (password.isEmpty()) return
        } else {
            if (password.length < 8) {
                error = "Use at least 8 characters."
                return
            }
            if (password != confirm) {
                error = "Passwords do not match."
                return
            }
            if (!understood) {
                error = "Please confirm the warning above."
                return
            }
        }
        busy = true
        val chars = password.toCharArray()
        scope.launch {
            try {
                val key = withContext(Dispatchers.Default) {
                    try {
                        if (vaultExists) repo.unlock(chars) else repo.createVault(chars)
                    } finally {
                        chars.fill(Char.MIN_VALUE)
                    }
                }
                if (key != null) {
                    password = ""
                    confirm = ""
                    VaultSession.unlock(key)
                } else {
                    error = "Wrong password."
                }
            } catch (e: Exception) {
                error = "Vault could not be opened."
            }
            busy = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Obsidian)
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "CipherPad",
            color = TextPrimary,
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = if (vaultExists) "Vault locked" else "Create your vault",
            color = TextMuted,
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace
        )
        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Master password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
            colors = lockFieldColors()
        )

        if (!vaultExists) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = confirm,
                onValueChange = { confirm = it },
                label = { Text("Confirm password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
                colors = lockFieldColors()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = understood,
                    onCheckedChange = { understood = it },
                    colors = CheckboxDefaults.colors(
                        checkedColor = Accent,
                        checkmarkColor = Obsidian,
                        uncheckedColor = TextMuted
                    )
                )
                Text(
                    text = "If I forget this password, my notes cannot be recovered.",
                    color = TextMuted,
                    fontSize = 13.sp
                )
            }
        }

        if (error != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = error ?: "", color = ErrorColor, fontSize = 13.sp)
        }

        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = { submit() },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Accent,
                contentColor = Obsidian
            )
        ) {
            Text(
                when {
                    busy -> "Working..."
                    vaultExists -> "Unlock"
                    else -> "Create vault"
                }
            )
        }
    }
}
