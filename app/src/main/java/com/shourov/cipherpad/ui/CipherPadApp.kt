package com.shourov.cipherpad.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.shourov.cipherpad.R
import com.shourov.cipherpad.crypto.VaultSession
import com.shourov.cipherpad.data.Note
import com.shourov.cipherpad.data.NoteRepository
import com.shourov.cipherpad.ui.theme.Accent
import com.shourov.cipherpad.ui.theme.Obsidian
import com.shourov.cipherpad.ui.theme.Surface1
import java.util.UUID

private enum class Tab(@StringRes val titleRes: Int, val icon: ImageVector) {
    Notes(R.string.tab_notes, Icons.Default.Edit),
    Tools(R.string.tab_tools, Icons.Default.Build),
    Vault(R.string.tab_vault, Icons.Default.Lock),
    Settings(R.string.tab_settings, Icons.Default.Settings)
}

@Composable
fun CipherPadApp() {
    val context = LocalContext.current
    val repo = remember { NoteRepository(context.applicationContext) }
    if (VaultSession.unlocked) {
        MainApp(repo)
    } else {
        LockScreen(repo)
    }
}

@Composable
private fun MainApp(repo: NoteRepository) {
    val key = VaultSession.key ?: return
    val notes = remember { mutableStateListOf<Note>().apply { addAll(repo.load(key)) } }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    val tabs = Tab.entries
    val isEditing = editingId != null

    fun persist() {
        val sorted = notes.sortedByDescending { it.updatedAt }
        notes.clear()
        notes.addAll(sorted)
        repo.save(key, sorted)
    }

    BackHandler(enabled = isEditing) { editingId = null }

    val draft = NoteDraft.pending
    if (draft != null) {
        LaunchedEffect(draft) {
            val note = Note(
                id = UUID.randomUUID().toString(),
                title = draft.title,
                body = draft.body,
                tag = draft.tag,
                updatedAt = System.currentTimeMillis()
            )
            notes.add(note)
            persist()
            NoteDraft.clear()
            selected = 0
            editingId = note.id
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (!isEditing && tabs[selected] == Tab.Notes) {
                FloatingActionButton(
                    onClick = { editingId = UUID.randomUUID().toString() },
                    containerColor = Accent,
                    contentColor = Obsidian
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = stringResource(R.string.cd_new_note)
                    )
                }
            }
        },
        bottomBar = {
            if (!isEditing) {
                NavigationBar(containerColor = Surface1) {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selected == index,
                            onClick = { selected = index },
                            icon = {
                                Icon(
                                    tab.icon,
                                    contentDescription = stringResource(tab.titleRes)
                                )
                            },
                            label = { Text(stringResource(tab.titleRes)) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            val id = editingId
            if (id != null) {
                val existing = notes.firstOrNull { it.id == id }
                val deleteAction: (() -> Unit)? = if (existing != null) {
                    {
                        notes.removeAll { it.id == id }
                        persist()
                        editingId = null
                    }
                } else {
                    null
                }
                NoteEditor(
                    existing = existing,
                    onSave = { title, body, tag ->
                        if (title.isBlank() && body.isBlank()) {
                            editingId = null
                        } else {
                            val note = Note(
                                id = id,
                                title = title.trim(),
                                body = body,
                                tag = tag.trim(),
                                updatedAt = System.currentTimeMillis()
                            )
                            val index = notes.indexOfFirst { it.id == id }
                            if (index >= 0) notes[index] = note else notes.add(note)
                            persist()
                            editingId = null
                        }
                    },
                    onDelete = deleteAction,
                    onClose = { editingId = null }
                )
            } else {
                when (tabs[selected]) {
                    Tab.Notes -> NotesScreen(notes = notes, onOpen = { editingId = it.id })
                    Tab.Tools -> ToolsRoot()
                    Tab.Vault -> VaultScreen()
                    Tab.Settings -> SettingsScreen()
                }
            }
        }
    }
}

@Composable
private fun VaultScreen() {
    ScreenColumn(
        stringResource(R.string.vault_title),
        stringResource(R.string.vault_subtitle)
    ) {
        item {
            InfoCard(
                stringResource(R.string.vault_card_title),
                stringResource(R.string.vault_card_body),
                stringResource(R.string.vault_tag)
            )
        }
        item {
            Button(
                onClick = { VaultSession.lock() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Accent,
                    contentColor = Obsidian
                )
            ) {
                Text(stringResource(R.string.vault_lock_now))
            }
        }
    }
}

@Composable
private fun SettingsScreen() {
    ScreenColumn(
        stringResource(R.string.settings_title),
        stringResource(R.string.settings_subtitle)
    ) {
        item { LanguageSection() }
        item { InfoCard(stringResource(R.string.settings_about), "CipherPad v0.4.0") }
        item { AccountSection() }
        item { AutoLockSection() }
    }
}
