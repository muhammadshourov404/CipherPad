package com.shourov.cipherpad.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shourov.cipherpad.R
import com.shourov.cipherpad.tools.SecurityTools
import com.shourov.cipherpad.tools.ToolFunctions
import com.shourov.cipherpad.ui.theme.Accent
import com.shourov.cipherpad.ui.theme.Obsidian
import com.shourov.cipherpad.ui.theme.OutlineColor
import com.shourov.cipherpad.ui.theme.TextMuted
import com.shourov.cipherpad.ui.theme.TextPrimary

private data class ToolDef(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val actions: List<Pair<Int, (String) -> String>>
)

private val toolDefs = listOf(
    ToolDef(
        "base64", R.string.tool_base64_title, R.string.tool_base64_desc,
        listOf(
            R.string.action_encode to ToolFunctions::base64Encode,
            R.string.action_decode to ToolFunctions::base64Decode
        )
    ),
    ToolDef(
        "hex", R.string.tool_hex_title, R.string.tool_hex_desc,
        listOf(
            R.string.action_encode to ToolFunctions::hexEncode,
            R.string.action_decode to ToolFunctions::hexDecode
        )
    ),
    ToolDef(
        "url", R.string.tool_url_title, R.string.tool_url_desc,
        listOf(
            R.string.action_encode to ToolFunctions::urlEncode,
            R.string.action_decode to ToolFunctions::urlDecode
        )
    ),
    ToolDef(
        "hash", R.string.tool_hash_title, R.string.tool_hash_desc,
        listOf(R.string.action_compute to ToolFunctions::hashes)
    ),
    ToolDef(
        "jwt", R.string.tool_jwt_title, R.string.tool_jwt_desc,
        listOf(R.string.action_decode to ToolFunctions::jwtDecode)
    ),
    ToolDef(
        "secrets", R.string.tool_secrets_title, R.string.tool_secrets_desc,
        listOf(R.string.action_scan to SecurityTools::scanSecrets)
    ),
    ToolDef(
        "redact", R.string.tool_redact_title, R.string.tool_redact_desc,
        listOf(R.string.action_redact to SecurityTools::redact)
    ),
    ToolDef(
        "defang", R.string.tool_defang_title, R.string.tool_defang_desc,
        listOf(
            R.string.action_defang to SecurityTools::defang,
            R.string.action_refang to SecurityTools::refang
        )
    ),
    ToolDef(
        "cidr", R.string.tool_cidr_title, R.string.tool_cidr_desc,
        listOf(R.string.action_calculate to SecurityTools::cidr)
    )
)

@Composable
fun ToolsHub() {
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(enabled = openId != null) { openId = null }
    val tool = toolDefs.firstOrNull { it.id == openId }

    if (tool == null) {
        ScreenColumn(
            stringResource(R.string.tools_title),
            stringResource(R.string.tools_subtitle)
        ) {
            items(toolDefs, key = { it.id }) { t ->
                InfoCard(
                    title = stringResource(t.titleRes),
                    body = stringResource(t.descRes),
                    tag = stringResource(R.string.tag_offline),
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
    val invalidMsg = stringResource(R.string.tool_invalid)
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
                Text(stringResource(R.string.editor_back), color = TextMuted)
            }
            Text(
                text = stringResource(tool.titleRes),
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Text(text = stringResource(tool.descRes), color = TextMuted, fontSize = 14.sp)

        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text(stringResource(R.string.tool_input)) },
            minLines = 4,
            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth(),
            colors = toolFieldColors()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tool.actions.forEach { (labelRes, action) ->
                Button(
                    onClick = {
                        try {
                            output = action(input)
                            failed = false
                        } catch (e: Exception) {
                            output = invalidMsg
                            failed = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Accent,
                        contentColor = Obsidian
                    )
                ) {
                    Text(stringResource(labelRes))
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
                Text(stringResource(R.string.action_clear), color = TextPrimary)
            }
        }

        OutlinedTextField(
            value = output,
            onValueChange = { },
            readOnly = true,
            label = { Text(stringResource(R.string.tool_output)) },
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
            Text(stringResource(R.string.action_copy_output), color = TextPrimary)
        }
    }
}
