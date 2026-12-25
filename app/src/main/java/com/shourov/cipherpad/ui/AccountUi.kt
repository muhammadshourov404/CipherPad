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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shourov.cipherpad.R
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

    val msgEnterBoth = stringResource(R.string.account_enter_both)
    val msgSignedIn = stringResource(R.string.account_signed_in_msg)
    val msgNeedValid = stringResource(R.string.account_need_valid)
    val msgCreated = stringResource(R.string.account_created)
    val msgUploaded = stringResource(R.string.account_uploaded)
    val msgRestored = stringResource(R.string.account_restored)
    val msgNoBackup = stringResource(R.string.account_no_backup)
    val msgGeneric = stringResource(R.string.account_generic_error)

    fun launchTask(block: suspend () -> String) {
        if (busy) return
        busy = true
        message = null
        scope.launch {
            message = try {
                block()
            } catch (e: CloudException) {
                e.message ?: msgGeneric
            } catch (e: Exception) {
                msgGeneric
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
                text = stringResource(R.string.account_title),
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.account_desc),
                color = TextMuted,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (session == null) {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(stringResource(R.string.account_email)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                    colors = accountFieldColors()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.account_password)) },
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
                                    msgEnterBoth
                                } else {
                                    CloudAccount.signIn(email.trim(), password)
                                    password = ""
                                    msgSignedIn
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Accent,
                            contentColor = Obsidian
                        )
                    ) {
                        Text(stringResource(R.string.account_sign_in))
                    }
                    OutlinedButton(
                        enabled = !busy,
                        onClick = {
                            launchTask {
                                if (email.isBlank() || password.length < 8) {
                                    msgNeedValid
                                } else {
                                    CloudAccount.signUp(email.trim(), password)
                                    password = ""
                                    msgCreated
                                }
                            }
                        },
                        border = BorderStroke(1.dp, OutlineColor)
                    ) {
                        Text(stringResource(R.string.account_create), color = TextPrimary)
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.account_signed_in_as, session.email),
                    color = TextPrimary,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    enabled = !busy,
                    onClick = {
                        launchTask {
                            CloudAccount.uploadVault(context)
                            msgUploaded
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Accent,
                        contentColor = Obsidian
                    )
                ) {
                    Text(stringResource(R.string.account_upload))
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    enabled = !busy,
                    onClick = { confirmRestore = true },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, OutlineColor)
                ) {
                    Text(stringResource(R.string.account_restore), color = TextPrimary)
                }
                TextButton(
                    enabled = !busy,
                    onClick = {
                        CloudAccount.signOut()
                        message = null
                    }
                ) {
                    Text(stringResource(R.string.account_sign_out), color = TextMuted)
                }
            }

            if (busy) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.lock_btn_working),
                    color = TextMuted,
                    fontSize = 13.sp
                )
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
            title = {
                Text(stringResource(R.string.account_restore_title), color = TextPrimary)
            },
            text = {
                Text(
                    text = stringResource(R.string.account_restore_body),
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
                                msgRestored
                            } else {
                                msgNoBackup
                            }
                        }
                    }
                ) {
                    Text(stringResource(R.string.account_restore_confirm), color = Accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestore = false }) {
                    Text(stringResource(R.string.account_cancel), color = TextMuted)
                }
            }
        )
    }
}
