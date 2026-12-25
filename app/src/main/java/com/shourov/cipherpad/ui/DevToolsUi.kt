package com.shourov.cipherpad.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shourov.cipherpad.R
import com.shourov.cipherpad.tools.DiffEngine
import com.shourov.cipherpad.tools.DiffKind
import com.shourov.cipherpad.tools.DiffLine
import com.shourov.cipherpad.ui.theme.Accent
import com.shourov.cipherpad.ui.theme.Obsidian
import com.shourov.cipherpad.ui.theme.OutlineColor
import com.shourov.cipherpad.ui.theme.Surface1
import com.shourov.cipherpad.ui.theme.TextMuted
import com.shourov.cipherpad.ui.theme.TextPrimary

@Composable
fun ToolsRoot() {
    var section by rememberSaveable { mutableIntStateOf(0) }
    val labels = listOf(
        stringResource(R.string.tools_utilities),
        stringResource(R.string.tools_editor),
        stringResource(R.string.tools_diff)
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            labels.forEachIndexed { index, label ->
                if (index == section) {
                    Button(
                        onClick = { section = index },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Accent,
                            contentColor = Obsidian
                        )
                    ) {
                        Text(label)
                    }
                } else {
                    OutlinedButton(
                        onClick = { section = index },
                        border = BorderStroke(1.dp, OutlineColor)
                    ) {
                        Text(label, color = TextPrimary)
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (section) {
                0 -> ToolsHub()
                1 -> CodeEditor()
                else -> DiffViewer()
            }
        }
    }
}

private class SyntaxTransformation(private val language: String) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText =
        TransformedText(highlightCode(text.text, language), OffsetMapping.Identity)
}

@Composable
fun CodeEditor() {
    val clipboard = rememberSecureClipboard()
    var language by rememberSaveable { mutableStateOf("kotlin") }
    var code by rememberSaveable { mutableStateOf("") }
    val transformation = remember(language) { SyntaxTransformation(language) }
    val textStyle = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        color = TextPrimary
    )
    val sep = System.lineSeparator()
    val lineCount = code.split(sep).size
    val gutter = (1..lineCount).joinToString(sep)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            codeLanguages.forEach { name ->
                if (name == language) {
                    Button(
                        onClick = { language = name },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Accent,
                            contentColor = Obsidian
                        )
                    ) {
                        Text(name)
                    }
                } else {
                    OutlinedButton(
                        onClick = { language = name },
                        border = BorderStroke(1.dp, OutlineColor)
                    ) {
                        Text(name, color = TextMuted)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Surface1)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = gutter,
                style = textStyle.copy(color = TextMuted),
                textAlign = TextAlign.End,
                modifier = Modifier
                    .widthIn(min = 36.dp)
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
            ) {
                BasicTextField(
                    value = code,
                    onValueChange = { code = it },
                    textStyle = textStyle,
                    cursorBrush = SolidColor(Accent),
                    visualTransformation = transformation,
                    modifier = Modifier
                        .widthIn(min = 400.dp)
                        .heightIn(min = 240.dp)
                        .padding(vertical = 8.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { clipboard.setText(AnnotatedString(code)) },
                enabled = code.isNotEmpty(),
                border = BorderStroke(1.dp, OutlineColor)
            ) {
                Text(stringResource(R.string.editor_copy), color = TextPrimary)
            }
            OutlinedButton(
                onClick = { code = "" },
                border = BorderStroke(1.dp, OutlineColor)
            ) {
                Text(stringResource(R.string.action_clear), color = TextPrimary)
            }
            OutlinedButton(
                onClick = { NoteDraft.request("Snippet (" + language + ")", code, language) },
                enabled = code.isNotEmpty(),
                border = BorderStroke(1.dp, OutlineColor)
            ) {
                Text(stringResource(R.string.editor_to_note), color = TextPrimary)
            }
            Text(
                text = stringResource(R.string.editor_lines, lineCount),
                color = TextMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
private fun diffFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedBorderColor = Accent,
    unfocusedBorderColor = OutlineColor,
    cursorColor = Accent,
    focusedLabelColor = Accent,
    unfocusedLabelColor = TextMuted
)

@Composable
fun DiffViewer() {
    var original by rememberSaveable { mutableStateOf("") }
    var changed by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf<List<DiffLine>?>(null) }
    var failed by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = original,
            onValueChange = { original = it },
            label = { Text(stringResource(R.string.diff_original)) },
            minLines = 4,
            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth(),
            colors = diffFieldColors()
        )
        OutlinedTextField(
            value = changed,
            onValueChange = { changed = it },
            label = { Text(stringResource(R.string.diff_changed)) },
            minLines = 4,
            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth(),
            colors = diffFieldColors()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    try {
                        result = DiffEngine.diff(
                            DiffEngine.splitLines(original),
                            DiffEngine.splitLines(changed)
                        )
                        failed = false
                    } catch (e: Exception) {
                        result = null
                        failed = true
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Accent,
                    contentColor = Obsidian
                )
            ) {
                Text(stringResource(R.string.diff_compare))
            }
            OutlinedButton(
                onClick = {
                    original = ""
                    changed = ""
                    result = null
                    failed = false
                },
                border = BorderStroke(1.dp, OutlineColor)
            ) {
                Text(stringResource(R.string.action_clear), color = TextPrimary)
            }
        }

        if (failed) {
            Text(
                text = stringResource(R.string.diff_failed),
                color = Color(0xFFF85149),
                fontSize = 13.sp
            )
        }

        val lines = result
        if (lines != null) {
            val added = lines.count { it.kind == DiffKind.ADDED }
            val removed = lines.count { it.kind == DiffKind.REMOVED }
            Text(
                text = if (added == 0 && removed == 0) {
                    stringResource(R.string.diff_none)
                } else {
                    stringResource(R.string.diff_summary, added, removed)
                },
                color = TextMuted,
                fontSize = 13.sp
            )
            Column(modifier = Modifier.fillMaxWidth()) {
                lines.forEach { line ->
                    val prefix: String
                    val background: Color
                    val textColor: Color
                    when (line.kind) {
                        DiffKind.ADDED -> {
                            prefix = "+ "
                            background = Color(0xFF12261E)
                            textColor = Color(0xFF3FB950)
                        }
                        DiffKind.REMOVED -> {
                            prefix = "- "
                            background = Color(0xFF2D1517)
                            textColor = Color(0xFFF85149)
                        }
                        DiffKind.SAME -> {
                            prefix = "  "
                            background = Color.Transparent
                            textColor = TextMuted
                        }
                    }
                    Text(
                        text = prefix + line.text,
                        color = textColor,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(background)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }
    }
}
