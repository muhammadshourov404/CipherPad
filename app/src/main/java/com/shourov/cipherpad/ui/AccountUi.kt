package com.shourov.cipherpad.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shourov.cipherpad.cloud.CloudAccount
import com.shourov.cipherpad.cloud.CloudException
import com.shourov.cipherpad.crypto.VaultSession
import com.shourov.cipherpad.ui.theme.Accent
import com.shourov.cipherpad.ui.theme.Obsidian
import com.shourov.cipherpad.ui.theme.OutlineColor
import com.shourov.cipherpad.ui.theme.Surface2
import com.shourov.cipherpad.ui.theme.TextMuted
import com.shourov.cipherpad.ui.theme.TextPrimary
import kotlinx.coroutines.launch

@Composable
private fun accountFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedBorderColor = Accent,
    unfocusedBorderColor = OutlineColor,
    cursorColor = Accent,
    focusedLabelColor = Accent,
    unfocusedLabelColor = TextMuted
)

@Composable
fun AccountSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { CloudAccount.init(context) }

    val session = CloudAccount.session
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmRestore by remember { mutableStateOf(false) }

    fun launchTask(block: suspend () -> String) {
        if (busy) return
        busy = true
        message = null
        scope.launch {
            message = try {
                block()
            } catch (e: CloudException) {
                e.message ?: "Request failed."
            } catch (e: Exception) {
                "Something went wrong."
            }
            busy = false
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Surface2),
        border = BorderStroke(1.dp, OutlineColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Cloud account",
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Only your encrypted vault is uploaded. Your master password never leaves this device.",
                color = TextMuted,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (session == null) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                    colors = accountFieldColors()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Account password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    colors = accountFieldColors()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = !busy,
                        onClick = {
                            launchTask {
                                if (email.isBlank() || password.isEmpty()) {
                                    "Enter email and password."
                                } else {
                                    CloudAccount.signIn(email.trim(), password)
                                    password = ""
                                    "Signed in."
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Accent,
                            contentColor = Obsidian
                        )
                    ) {
                        Text("Sign in")
                    }
                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            launchTask {
                                if (email.isBlank() || password.length < 8) {
                                    "Use a valid email and at least 8 characters."
                                } else {
                                    CloudAccount.signUp(email.trim(), password)
                                    password = ""
                                    "Account created and signed in."
                                }
                            }
                        },
                        border = BorderStroke(1.dp, OutlineColor)
                    ) {
                        Text("Create account", color = TextPrimary)
                    }
                }
            } else {
                Text(
                    text = "Signed in as ${session.email}",
                    color = TextPrimary,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    enabled = !busy,
                    onClick = {
                        launchTask {
                            CloudAccount.uploadVault(context)
                            "Encrypted backup uploaded."
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Accent,
                        contentColor = Obsidian
                    )
                ) {
                    Text("Upload encrypted backup")
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    enabled = !busy,
                    onClick = { confirmRestore = true },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, OutlineColor)
                ) {
                    Text("Restore from cloud", color = TextPrimary)
                }
                TextButton(
                    enabled = !busy,
                    onClick = {
                        CloudAccount.signOut()
                        message = null
                    }
                ) {
                    Text("Sign out", color = TextMuted)
                }
            }

            if (busy) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "Working...", color = TextMuted, fontSize = 13.sp)
            }
            if (message != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = message ?: "", color = TextPrimary, fontSize = 13.sp)
            }
        }
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            containerColor = Surface2,
            title = { Text("Restore from cloud?", color = TextPrimary) },
            text = {
                Text(
                    text = "This replaces the vault on this device with the cloud copy. The current local vault is kept as a backup file. You will need the master password used when the cloud backup was made.",
                    color = TextMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmRestore = false
                        launchTask {
                            if (CloudAccount.restoreVault(context)) {
                                VaultSession.lock()
                                "Restored. Unlock with the backup's master password."
                            } else {
                                "No backup found in the cloud."
                            }
                        }
                    }
                ) {
                    Text("Restore", color = Accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestore = false }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }
}
