@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package de.familienplaner.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import de.familienplaner.app.data.Occurrence
import de.familienplaner.app.data.Recurrence

@Composable
fun EventDetailScreen(vm: AppViewModel, eventId: String) {
    val e = vm.events.firstOrNull { it.id == eventId }
    var confirmDelete by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Termin") },
                navigationIcon = {
                    IconButton(onClick = { vm.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Zurück") }
                },
                actions = {
                    if (e != null) {
                        IconButton(onClick = { vm.navigate(Screen.Edit(e.id, null)) }) { Icon(Icons.Filled.Edit, "Bearbeiten") }
                        IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, "Löschen") }
                    }
                },
            )
        },
    ) { pad ->
        if (e == null) {
            Box(Modifier.padding(pad)) { Empty("Dieser Termin existiert nicht mehr oder wird noch geladen.") }
            return@Scaffold
        }
        val fam = vm.family
        val o = Occurrence(e, e.start, e.end)
        Column(
            Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(14.dp).clip(RoundedCornerShape(4.dp)).background(Color(eventColor(e, fam))))
                Text(
                    e.title.ifBlank { "(Ohne Titel)" }, style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(start = 10.dp),
                )
            }
            eventPerson(e, fam).let { p -> Tag(p, personDuo(p, fam)) }
            InfoRow(Icons.Filled.AccessTime, o.rangeLabel())
            if (e.recurrence != Recurrence.NONE) InfoRow(Icons.Filled.Repeat, "Wiederholt sich: ${e.recurrence.label}")
            if (e.location.isNotBlank()) InfoRow(Icons.Filled.Place, e.location)
            if (e.reminderMinutes != null) InfoRow(Icons.Filled.Notifications, "Erinnerung: " + reminderLabel(e.reminderMinutes))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.People, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(Modifier.padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val members = e.participants.mapNotNull { fam?.member(it) }
                    if (members.isEmpty()) Text("Ganze Familie")
                    members.forEach { m ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(m.name, m.color, 24)
                            Text(m.name, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
            if (e.notes.isNotBlank()) InfoRow(Icons.AutoMirrored.Filled.Notes, e.notes)

            if (e.subtasks.isNotEmpty()) {
                HorizontalDivider()
                val done = e.subtasks.count { it.done }
                Text("Unterpunkte ($done von ${e.subtasks.size} erledigt)", style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator(
                    progress = { done.toFloat() / e.subtasks.size },
                    modifier = Modifier.fillMaxWidth(),
                )
                Column {
                    e.subtasks.forEach { st ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { vm.toggleSubtask(e, st.id) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = st.done, onCheckedChange = { vm.toggleSubtask(e, st.id) })
                            Column(Modifier.weight(1f)) {
                                Text(
                                    st.text,
                                    textDecoration = if (st.done) TextDecoration.LineThrough else null,
                                    color = if (st.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                )
                                if (st.done && !st.doneBy.isNullOrBlank()) {
                                    Text("erledigt von ${st.doneBy}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()
            Text(
                "Erstellt von ${e.createdByName.ifBlank { "?" }} am ${e.createdAt.stamp()}" +
                    if (e.updatedAt > e.createdAt + 1000) "\nZuletzt geändert von ${e.updatedByName} am ${e.updatedAt.stamp()}" else "",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Termin löschen?") },
                text = { Text("„${e.title}“ wird für die ganze Familie gelöscht.") },
                confirmButton = { TextButton(onClick = { confirmDelete = false; vm.delete(e) }) { Text("Löschen") } },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Abbrechen") } },
            )
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 14.dp))
    }
}

fun reminderLabel(m: Int?): String = when (m) {
    null -> "Keine"
    0 -> "Zum Beginn"
    15 -> "15 Minuten vorher"
    30 -> "30 Minuten vorher"
    60 -> "1 Stunde vorher"
    120 -> "2 Stunden vorher"
    1440 -> "1 Tag vorher"
    else -> "$m Minuten vorher"
}

val REMINDER_OPTIONS: List<Int?> = listOf(null, 0, 15, 30, 60, 120, 1440)
