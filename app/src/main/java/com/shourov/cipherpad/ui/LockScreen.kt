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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shourov.cipherpad.R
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

    val errMin = stringResource(R.string.lock_err_min)
    val errMismatch = stringResource(R.string.lock_err_mismatch)
    val errConfirm = stringResource(R.string.lock_err_confirm)
    val errWrong = stringResource(R.string.lock_err_wrong)
    val errOpen = stringResource(R.string.lock_err_open)

    fun submit() {
        if (busy) return
        error = null
        if (vaultExists) {
            if (password.isEmpty()) return
        } else {
            if (password.length < 8) {
                error = errMin
                return
            }
            if (password != confirm) {
                error = errMismatch
                return
            }
            if (!understood) {
                error = errConfirm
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
                    error = errWrong
                }
            } catch (e: Exception) {
                error = errOpen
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
            text = if (vaultExists) {
                stringResource(R.string.lock_locked)
            } else {
                stringResource(R.string.lock_create)
            },
            color = TextMuted,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(stringResource(R.string.lock_master_password)) },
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
                label = { Text(stringResource(R.string.lock_confirm_password)) },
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
                    text = stringResource(R.string.lock_warning_forget),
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
                    busy -> stringResource(R.string.lock_btn_working)
                    vaultExists -> stringResource(R.string.lock_btn_unlock)
                    else -> stringResource(R.string.lock_btn_create)
                }
            )
        }
    }
}
