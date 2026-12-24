package com.shourov.cipherpad.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shourov.cipherpad.ui.theme.Accent
import com.shourov.cipherpad.ui.theme.Obsidian
import com.shourov.cipherpad.ui.theme.OutlineColor
import com.shourov.cipherpad.ui.theme.Surface1
import com.shourov.cipherpad.ui.theme.Surface2
import com.shourov.cipherpad.ui.theme.TextMuted
import com.shourov.cipherpad.ui.theme.TextPrimary

private enum class Tab(val title: String, val icon: ImageVector) {
    Notes("Notes", Icons.Default.Edit),
    Tools("Tools", Icons.Default.Build),
    Vault("Vault", Icons.Default.Lock),
    Settings("Settings", Icons.Default.Settings)
}

private data class SampleNote(val title: String, val preview: String, val tag: String)

private val sampleNotes = listOf(
    SampleNote("Recon checklist", "Scope, subdomains, ports, notes for the engagement.", "playbook"),
    SampleNote("JWT debug snippet", "Decode header and payload, check exp and alg.", "snippet"),
    SampleNote("Release notes v0.1", "Dark UI, bottom navigation, note list skeleton.", "changelog")
)

@Composable
fun CipherPadApp() {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val tabs = Tab.entries

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (tabs[selected] == Tab.Notes) {
                FloatingActionButton(
                    onClick = { },
                    containerColor = Accent,
                    contentColor = Obsidian
                ) {
                    Icon(Icons.Default.Add, contentDescription = "New note")
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = Surface1) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selected == index,
                        onClick = { selected = index },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title) }
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            when (tabs[selected]) {
                Tab.Notes -> NotesScreen()
                Tab.Tools -> ToolsScreen()
                Tab.Vault -> VaultScreen()
                Tab.Settings -> SettingsScreen()
            }
        }
    }
}

@Composable
private fun ScreenColumn(
    title: String,
    subtitle: String,
    content: LazyListScope.() -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = subtitle,
                    color = TextMuted,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
        content()
    }
}

@Composable
private fun InfoCard(title: String, body: String, tag: String? = null) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Surface2),
        border = BorderStroke(1.dp, OutlineColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = body, color = TextMuted, fontSize = 14.sp)
            if (tag != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = tag.uppercase(),
                    color = Accent,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

@Composable
private fun NotesScreen() {
    ScreenColumn("Notes", "Sample notes. Real storage comes next.") {
        items(sampleNotes) { note ->
            InfoCard(note.title, note.preview, note.tag)
        }
    }
}

@Composable
private fun ToolsScreen() {
    ScreenColumn("Tools", "Offline utilities. Coming in later steps.") {
        item { InfoCard("Base64 / Hex / URL", "Encode and decode text.", "planned") }
        item { InfoCard("Hash generator", "SHA-256 and SHA-512 checksums.", "planned") }
        item { InfoCard("JWT inspector", "Decode tokens locally.", "planned") }
    }
}

@Composable
private fun VaultScreen() {
    ScreenColumn("Vault", "Encrypted local storage.") {
        item {
            InfoCard(
                "Vault is not set up yet",
                "AES-GCM encryption and master password setup arrive in a later step.",
                "locked"
            )
        }
    }
}

@Composable
private fun SettingsScreen() {
    ScreenColumn("Settings", "App preferences.") {
        item { InfoCard("Language", "English (default).") }
        item { InfoCard("About", "CipherPad v0.1.0") }
    }
}
