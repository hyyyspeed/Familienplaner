@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package de.familienplaner.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import de.familienplaner.app.data.Event
import de.familienplaner.app.data.Recurrence
import de.familienplaner.app.data.Subtask
import de.familienplaner.app.data.ZONE
import de.familienplaner.app.data.toLocalDateTime
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventEditScreen(vm: AppViewModel, eventId: String?, presetDate: LocalDate?) {
    val old = remember(eventId) { eventId?.let { id -> vm.events.firstOrNull { it.id == id } } }
    val me = vm.myUid
    val initial = remember(eventId) {
        old ?: run {
            val day = presetDate ?: LocalDate.now()
            val hour = if (presetDate == null || presetDate == LocalDate.now())
                (LocalTime.now().hour + 1).coerceAtMost(23) else 9
            val s = LocalDateTime.of(day, LocalTime.of(hour, 0)).atZone(ZONE).toInstant().toEpochMilli()
            Event(
                start = s, end = s + 3_600_000,
                participants = vm.family?.members?.map { it.uid } ?: listOfNotNull(me),
                reminderMinutes = 60,
            )
        }
    }

    var title by remember { mutableStateOf(initial.title) }
    var allDay by remember { mutableStateOf(initial.allDay) }
    val s0 = initial.start.toLocalDateTime()
    val e0 = initial.end.toLocalDateTime().let {
        // all-day events are stored with exclusive end at midnight
        if (initial.allDay && it.toLocalTime() == LocalTime.MIDNIGHT && it.isAfter(s0)) it.minusDays(1) else it
    }
    var startDate by remember { mutableStateOf(s0.toLocalDate()) }
    var startTime by remember { mutableStateOf(s0.toLocalTime()) }
    var endDate by remember { mutableStateOf(e0.toLocalDate()) }
    var endTime by remember { mutableStateOf(if (initial.allDay) s0.toLocalTime().plusHours(1) else e0.toLocalTime()) }
    var location by remember { mutableStateOf(initial.location) }
    var notes by remember { mutableStateOf(initial.notes) }
    var recurrence by remember { mutableStateOf(initial.recurrence) }
    var reminder by remember { mutableStateOf(initial.reminderMinutes) }
    var person by remember { mutableStateOf(initial.person) }
    val participants = remember { mutableStateListOf<String>().apply { addAll(initial.participants) } }
    val subtasks = remember { mutableStateListOf<Subtask>().apply { addAll(initial.subtasks) } }
    var newSubtask by remember { mutableStateOf("") }
    var picker by remember { mutableStateOf<String?>(null) }
    var titleError by remember { mutableStateOf(false) }

    fun buildEvent(): Event {
        val s: Long
        val e: Long
        if (allDay) {
            s = startDate.atStartOfDay(ZONE).toInstant().toEpochMilli()
            val ed = if (endDate.isBefore(startDate)) startDate else endDate
            e = ed.plusDays(1).atStartOfDay(ZONE).toInstant().toEpochMilli()
        } else {
            s = LocalDateTime.of(startDate, startTime).atZone(ZONE).toInstant().toEpochMilli()
            var en = LocalDateTime.of(endDate, endTime).atZone(ZONE).toInstant().toEpochMilli()
            if (en < s) en = s + 3_600_000
            e = en
        }
        val pending = newSubtask.trim()
        val allSubs = subtasks.toList() + if (pending.isNotEmpty()) listOf(Subtask(text = pending)) else emptyList()
        return initial.copy(
            title = title.trim(), notes = notes.trim(), location = location.trim(),
            start = s, end = e, allDay = allDay, recurrence = recurrence,
            participants = participants.toList(), subtasks = allSubs.filter { it.text.isNotBlank() },
            reminderMinutes = reminder, person = person,
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (old == null) "Neuer Termin" else "Termin bearbeiten") },
                navigationIcon = { IconButton(onClick = { vm.back() }) { Icon(Icons.Filled.Close, "Abbrechen") } },
                actions = {
                    TextButton(onClick = {
                        if (title.isBlank()) titleError = true else vm.save(buildEvent(), old)
                    }) { Text("Speichern") }
                },
            )
        },
    ) { pad ->
        Column(
            Modifier.padding(pad).fillMaxSize().imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = title, onValueChange = { title = it; titleError = false },
                label = { Text("Titel") }, isError = titleError,
                supportingText = { if (titleError) Text("Bitte einen Titel eingeben") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Ganztägig", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = allDay, onCheckedChange = { allDay = it })
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Beginn", Modifier.weight(0.6f))
                OutlinedButton(onClick = { picker = "sd" }, Modifier.weight(1.2f)) { Text(startDate.format(fmtDate)) }
                if (!allDay) OutlinedButton(onClick = { picker = "st" }, Modifier.weight(0.8f)) { Text(startTime.format(fmtTime)) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ende", Modifier.weight(0.6f))
                OutlinedButton(onClick = { picker = "ed" }, Modifier.weight(1.2f)) { Text(endDate.format(fmtDate)) }
                if (!allDay) OutlinedButton(onClick = { picker = "et" }, Modifier.weight(0.8f)) { Text(endTime.format(fmtTime)) }
            }

            OutlinedTextField(
                value = location, onValueChange = { location = it }, label = { Text("Ort") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )

            val members = vm.family?.members ?: emptyList()
            if (members.isNotEmpty()) {
                Text("Teilnehmer", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    members.forEach { m ->
                        val sel = m.uid in participants
                        FilterChip(
                            selected = sel,
                            onClick = { if (sel) participants.remove(m.uid) else participants.add(m.uid) },
                            label = { Text(m.name) },
                            leadingIcon = { Avatar(m.name, m.color, 20) },
                        )
                    }
                }
            }

            vm.family?.let { fam ->
                Text("Für wen (Farbe im Kalender)", style = MaterialTheme.typography.titleSmall)
                PersonPicker(fam.persons, person, fam, allowNone = false) { person = if (person == it) "" else it }
            }

            Choice("Wiederholung", recurrence.label, Recurrence.entries.map { it.label }) { recurrence = Recurrence.entries[it] }
            Choice("Erinnerung", reminderLabel(reminder), REMINDER_OPTIONS.map { reminderLabel(it) }) { reminder = REMINDER_OPTIONS[it] }

            HorizontalDivider()
            Text("Unterpunkte", style = MaterialTheme.typography.titleSmall)
            subtasks.forEachIndexed { i, st ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = st.text, onValueChange = { subtasks[i] = st.copy(text = it) },
                        singleLine = true, modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { subtasks.removeAt(i) }) { Icon(Icons.Filled.Close, "Unterpunkt entfernen") }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val add = {
                    if (newSubtask.isNotBlank()) {
                        subtasks.add(Subtask(text = newSubtask.trim())); newSubtask = ""
                    }
                }
                OutlinedTextField(
                    value = newSubtask, onValueChange = { newSubtask = it },
                    placeholder = { Text("z. B. Geschenk besorgen") }, label = { Text("Neuer Unterpunkt") },
                    singleLine = true, modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, capitalization = KeyboardCapitalization.Sentences),
                    keyboardActions = KeyboardActions(onDone = { add() }),
                )
                IconButton(onClick = add) { Icon(Icons.Filled.Add, "Unterpunkt hinzufügen") }
            }

            HorizontalDivider()
            OutlinedTextField(
                value = notes, onValueChange = { notes = it }, label = { Text("Notizen") },
                minLines = 3, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Spacer(Modifier.height(80.dp))
        }
    }

    when (picker) {
        "sd" -> DateDialog(startDate, { picker = null }) {
            val diff = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate)
            startDate = it; endDate = it.plusDays(diff.coerceAtLeast(0))
        }
        "ed" -> DateDialog(endDate, { picker = null }) { endDate = it }
        "st" -> TimeDialog(startTime, { picker = null }) {
            val dur = java.time.Duration.between(LocalDateTime.of(startDate, startTime), LocalDateTime.of(endDate, endTime))
            startTime = it
            val newEnd = LocalDateTime.of(startDate, it).plus(if (dur.isNegative) java.time.Duration.ofHours(1) else dur)
            endDate = newEnd.toLocalDate(); endTime = newEnd.toLocalTime()
        }
        "et" -> TimeDialog(endTime, { picker = null }) { endTime = it }
    }
}

@Composable
private fun Choice(label: String, value: String, options: List<String>, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Box {
            OutlinedButton(onClick = { open = true }) { Text(value) }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEachIndexed { i, o ->
                    DropdownMenuItem(text = { Text(o) }, onClick = { open = false; onPick(i) })
                }
            }
        }
    }
}

@Composable
fun DateDialog(initial: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let {
                    onPick(java.time.Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                }
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
    ) { DatePicker(state = state) }
}

@Composable
fun TimeDialog(initial: LocalTime, onDismiss: () -> Unit, onPick: (LocalTime) -> Unit) {
    val state = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onPick(LocalTime.of(state.hour, state.minute)); onDismiss() }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
        text = { TimePicker(state = state) },
    )
}
