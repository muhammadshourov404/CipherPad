package com.shourov.cipherpad.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.shourov.cipherpad.R
import com.shourov.cipherpad.data.Note
import com.shourov.cipherpad.ui.theme.Accent
import com.shourov.cipherpad.ui.theme.Obsidian
import com.shourov.cipherpad.ui.theme.OutlineColor
import com.shourov.cipherpad.ui.theme.TextMuted
import com.shourov.cipherpad.ui.theme.TextPrimary

private val Danger = Color(0xFFF85149)

@Composable
fun NotesScreen(notes: List<Note>, onOpen: (Note) -> Unit) {
    val untitled = stringResource(R.string.note_untitled)
    ScreenColumn(
        stringResource(R.string.notes_title),
        stringResource(R.string.notes_count, notes.size)
    ) {
        if (notes.isEmpty()) {
            item {
                InfoCard(
                    title = stringResource(R.string.notes_empty_title),
                    body = stringResource(R.string.notes_empty_body)
                )
            }
        } else {
            items(notes, key = { it.id }) { note ->
                InfoCard(
                    title = note.title.ifBlank { untitled },
                    body = note.body.take(120),
                    tag = note.tag,
                    onClick = { onOpen(note) }
                )
            }
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedBorderColor = Accent,
    unfocusedBorderColor = OutlineColor,
    cursorColor = Accent,
    focusedLabelColor = Accent,
    unfocusedLabelColor = TextMuted
)

@Composable
fun NoteEditor(
    existing: Note?,
    onSave: (title: String, body: String, tag: String) -> Unit,
    onDelete: (() -> Unit)?,
    onClose: () -> Unit
) {
    var title by rememberSaveable { mutableStateOf(existing?.title ?: "") }
    var tag by rememberSaveable { mutableStateOf(existing?.tag ?: "") }
    var body by rememberSaveable { mutableStateOf(existing?.body ?: "") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onClose) {
                Text(stringResource(R.string.editor_back), color = TextMuted)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(stringResource(R.string.editor_delete), color = Danger)
                    }
                }
                Button(
                    onClick = { onSave(title, body, tag) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Accent,
                        contentColor = Obsidian
                    )
                ) {
                    Text(stringResource(R.string.editor_save))
                }
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.editor_title)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = fieldColors()
        )
        OutlinedTextField(
            value = tag,
            onValueChange = { tag = it },
            label = { Text(stringResource(R.string.editor_tag)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = fieldColors()
        )
        OutlinedTextField(
            value = body,
            onValueChange = { body = it },
            label = { Text(stringResource(R.string.editor_content)) },
            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            colors = fieldColors()
        )
    }
}
