package com.shourov.cipherpad.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shourov.cipherpad.tools.SecurityTools
import com.shourov.cipherpad.tools.ToolFunctions
import com.shourov.cipherpad.ui.theme.Accent
import com.shourov.cipherpad.ui.theme.Obsidian
import com.shourov.cipherpad.ui.theme.OutlineColor
import com.shourov.cipherpad.ui.theme.TextMuted
import com.shourov.cipherpad.ui.theme.TextPrimary

private data class ToolDef(
    val id: String,
    val title: String,
    val description: String,
    val actions: List<Pair<String, (String) -> String>>
)

private val toolDefs = listOf(
    ToolDef(
        "base64", "Base64", "Encode or decode text.",
        listOf(
            "Encode" to ToolFunctions::base64Encode,
            "Decode" to ToolFunctions::base64Decode
        )
    ),
    ToolDef(
        "hex", "Hex", "Convert text to hex and back.",
        listOf(
            "Encode" to ToolFunctions::hexEncode,
            "Decode" to ToolFunctions::hexDecode
        )
    ),
    ToolDef(
        "url", "URL encode", "Percent-encode or decode URL text.",
        listOf(
            "Encode" to ToolFunctions::urlEncode,
            "Decode" to ToolFunctions::urlDecode
        )
    ),
    ToolDef(
        "hash", "Hash generator", "SHA-256, SHA-512, SHA-1 and MD5 of text.",
        listOf("Compute" to ToolFunctions::hashes)
    ),
    ToolDef(
        "jwt", "JWT inspector", "Decode header and payload. No signature check.",
        listOf("Decode" to ToolFunctions::jwtDecode)
    ),
    ToolDef(
        "secrets", "Secret scanner", "Find API keys, tokens and private keys in text.",
        listOf("Scan" to SecurityTools::scanSecrets)
    ),
    ToolDef(
        "redact", "Log redactor", "Mask IPs, emails, tokens, cookies and auth headers.",
        listOf("Redact" to SecurityTools::redact)
    ),
    ToolDef(
        "defang", "Defang / Refang", "Make links and indicators safe to share.",
        listOf(
            "Defang" to SecurityTools::defang,
            "Refang" to SecurityTools::refang
        )
    ),
    ToolDef(
        "cidr", "CIDR calculator", "IPv4 range from CIDR, for example 192.168.1.0/24.",
        listOf("Calculate" to SecurityTools::cidr)
    )
)

@Composable
fun ToolsHub() {
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = openId != null) { openId = null }
    val tool = toolDefs.firstOrNull { it.id == openId }

    if (tool == null) {
        ScreenColumn("Tools", "Offline. Nothing leaves your device.") {
            items(toolDefs, key = { it.id }) { t ->
                InfoCard(
                    title = t.title,
                    body = t.description,
                    tag = "offline",
                    onClick = { openId = t.id }
                )
            }
        }
    } else {
        ToolRunner(tool = tool, onBack = { openId = null })
    }
}

@Composable
private fun toolFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedBorderColor = Accent,
    unfocusedBorderColor = OutlineColor,
    cursorColor = Accent,
    focusedLabelColor = Accent,
    unfocusedLabelColor = TextMuted
)

@Composable
private fun ToolRunner(tool: ToolDef, onBack: () -> Unit) {
        val clipboard = rememberSecureClipboard()
    var input by remember(tool.id) { mutableStateOf("") }
    var output by remember(tool.id) { mutableStateOf("") }
    var failed by remember(tool.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) {
                Text("Back", color = TextMuted)
            }
            Text(
                text = tool.title,
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
        Text(text = tool.description, color = TextMuted, fontSize = 14.sp)

        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text("Input") },
            minLines = 4,
            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth(),
            colors = toolFieldColors()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tool.actions.forEach { (label, action) ->
                Button(
                    onClick = {
                        try {
                            output = action(input)
                            failed = false
                        } catch (e: Exception) {
                            output = "Invalid input for this operation."
                            failed = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Accent,
                        contentColor = Obsidian
                    )
                ) {
                    Text(label)
                }
            }
            OutlinedButton(
                onClick = {
                    input = ""
                    output = ""
                    failed = false
                },
                border = BorderStroke(1.dp, OutlineColor)
            ) {
                Text("Clear", color = TextPrimary)
            }
        }

        OutlinedTextField(
            value = output,
            onValueChange = { },
            readOnly = true,
            label = { Text("Output") },
            minLines = 4,
            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth(),
            colors = toolFieldColors()
        )

        OutlinedButton(
            onClick = { clipboard.setText(AnnotatedString(output)) },
            enabled = output.isNotEmpty() && !failed,
            border = BorderStroke(1.dp, OutlineColor)
        ) {
            Text("Copy output", color = TextPrimary)
        }
    }
}
