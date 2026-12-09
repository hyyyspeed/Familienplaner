@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package de.familienplaner.app.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import de.familienplaner.app.data.Repo

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(vm.prefs.myName) }
    var color by remember { mutableStateOf(vm.prefs.myColor) }
    var notif by remember { mutableStateOf(vm.prefs.notificationsEnabled) }
    var confirmLeave by remember { mutableStateOf(false) }
    val code = vm.prefs.familyCode ?: ""
    val pretty = Repo.prettyCode(code)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Einstellungen") },
                navigationIcon = { IconButton(onClick = { vm.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Zurück") } },
            )
        },
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Ich", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            ColorPicker(color) { color = it }
            Button(onClick = { vm.updateMe(name, color) }, enabled = name.isNotBlank() && !vm.busy) { Text("Speichern") }
            vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            HorizontalDivider()
            Text("Familie", style = MaterialTheme.typography.titleMedium)
            Text("Familien-Code: $pretty", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Text("Mit diesem Code tritt ein weiteres Familienmitglied in der App bei.", style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(onClick = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Tritt unserem Familienplaner bei! Öffne die App, wähle „Beitreten“ und gib diesen Code ein: $pretty",
                    )
                }
                ctx.startActivity(Intent.createChooser(send, "Code teilen"))
            }) {
                Icon(Icons.Filled.Share, null)
                Text("Code teilen", Modifier.padding(start = 8.dp))
            }
            vm.family?.members?.forEach { m ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(m.name, m.color, 28)
                    Text(m.name + if (m.uid == vm.myUid) " (ich)" else "", Modifier.padding(start = 10.dp))
                }
            }

            HorizontalDivider()
            Text("Kinder", style = MaterialTheme.typography.titleMedium)
            Text(
                "Die Kinder haben kein eigenes Konto, tauchen aber in Terminen, Fahrten und Erinnerungen auf.",
                style = MaterialTheme.typography.bodyMedium,
            )
            var kids by remember(vm.family?.kids) { mutableStateOf(vm.family?.kids?.joinToString(", ") ?: "") }
            OutlinedTextField(
                value = kids, onValueChange = { kids = it }, label = { Text("Namen, mit Komma getrennt") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(onClick = { vm.setKids(kids.split(',')) }, enabled = !vm.busy) { Text("Kinder speichern") }

            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Benachrichtigungen", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Bei Änderungen durch andere, neuen Chat-Nachrichten, Termin- und Medikamenten-Erinnerungen. Im Hintergrund wird etwa alle 15 Minuten geprüft.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = notif, onCheckedChange = { notif = it; vm.setNotifications(it) })
            }

            HorizontalDivider()
            TextButton(onClick = { confirmLeave = true }) {
                Text("Familie auf diesem Gerät verlassen", color = MaterialTheme.colorScheme.error)
            }
            Text("Version ${appVersion(ctx)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text("Familie verlassen?") },
            text = { Text("Die Termine bleiben für die anderen erhalten. Mit dem Code $pretty kannst du später wieder beitreten.") },
            confirmButton = { TextButton(onClick = { confirmLeave = false; vm.leaveFamily() }) { Text("Verlassen") } },
            dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text("Abbrechen") } },
        )
    }
}

private fun appVersion(ctx: android.content.Context): String =
    runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "?"
