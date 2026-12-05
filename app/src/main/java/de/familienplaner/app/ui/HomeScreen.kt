@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package de.familienplaner.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.familienplaner.app.data.Event
import de.familienplaner.app.data.Family
import de.familienplaner.app.data.Occurrence
import de.familienplaner.app.data.Recurrence
import de.familienplaner.app.data.expand
import de.familienplaner.app.data.startMillis
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: AppViewModel) {
    val family = vm.family
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(family?.name ?: "Familienplaner", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                actions = {
                    IconButton(onClick = { vm.navigate(Screen.Settings) }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Einstellungen")
                    }
                },
            )
        },
        floatingActionButton = {
            if (vm.homeTab != 2) {
                FloatingActionButton(onClick = {
                    vm.navigate(Screen.Edit(null, if (vm.homeTab == 1) vm.selectedDay else null))
                }) { Icon(Icons.Filled.Add, contentDescription = "Neuer Termin") }
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = vm.homeTab == 0, onClick = { vm.homeTab = 0 },
                    icon = { Icon(Icons.AutoMirrored.Filled.ViewList, null) }, label = { Text("Termine") },
                )
                NavigationBarItem(
                    selected = vm.homeTab == 1, onClick = { vm.homeTab = 1 },
                    icon = { Icon(Icons.Filled.CalendarMonth, null) }, label = { Text("Monat") },
                )
                NavigationBarItem(
                    selected = vm.homeTab == 2, onClick = { vm.homeTab = 2 },
                    icon = { Icon(Icons.Filled.History, null) }, label = { Text("Aktivität") },
                )
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (vm.homeTab) {
                0 -> AgendaView(vm)
                1 -> MonthView(vm)
                else -> ActivityView(vm)
            }
        }
    }
}

@Composable
private fun AgendaView(vm: AppViewModel) {
    val today = LocalDate.now()
    val from = today.startMillis()
    val to = today.plusDays(400).startMillis()
    val occ = remember(vm.events) {
        vm.events.flatMap { expand(it, from, to) }.sortedBy { it.start }
    }
    if (occ.isEmpty()) {
        Empty("Noch keine Termine.\nTippe auf + um den ersten einzutragen.")
        return
    }
    val grouped = occ.groupBy { if (it.startDate.isBefore(today)) today else it.startDate }
    LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp)) {
        grouped.forEach { (day, list) ->
            item(key = "h$day") {
                Text(
                    dayHeader(day), style = MaterialTheme.typography.titleSmall,
                    color = if (day == today) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 6.dp),
                )
            }
            items(list, key = { it.event.id + it.start }) { o ->
                OccurrenceCard(o, vm.family, day) { vm.navigate(Screen.Detail(o.event.id)) }
            }
        }
    }
}

@Composable
private fun MonthView(vm: AppViewModel) {
    var month by remember { mutableStateOf(YearMonth.from(vm.selectedDay)) }
    val first = month.atDay(1)
    val gridStart = first.minusDays((first.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())
    val days = (0 until 42).map { gridStart.plusDays(it.toLong()) }
    val from = gridStart.startMillis()
    val to = gridStart.plusDays(42).startMillis()
    val occ = remember(vm.events, month) { vm.events.flatMap { expand(it, from, to) }.sortedBy { it.start } }
    val today = LocalDate.now()

    LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { month = month.minusMonths(1) }) { Icon(Icons.Filled.ChevronLeft, "Vorheriger Monat") }
                Text(
                    month.format(fmtMonth).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                )
                IconButton(onClick = { month = month.plusMonths(1) }) { Icon(Icons.Filled.ChevronRight, "Nächster Monat") }
            }
            TextButton(
                onClick = { month = YearMonth.now(); vm.selectedDay = today },
                modifier = Modifier.padding(start = 8.dp),
            ) { Text("Heute") }
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So").forEach {
                    Text(
                        it, Modifier.weight(1f), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(Modifier.padding(horizontal = 8.dp)) {
                days.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { d ->
                            val dayOcc = occ.filter { it.touches(d) }
                            DayCell(
                                d, inMonth = d.month == month.month, isToday = d == today,
                                selected = d == vm.selectedDay, dots = dotColors(dayOcc, vm.family),
                                modifier = Modifier.weight(1f),
                            ) { vm.selectedDay = d }
                        }
                    }
                }
            }
            HorizontalDivider(Modifier.padding(top = 8.dp))
            Text(
                dayHeader(vm.selectedDay), style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 6.dp),
            )
        }
        val sel = vm.events.flatMap { expand(it, vm.selectedDay.startMillis(), vm.selectedDay.plusDays(1).startMillis()) }
            .filter { it.touches(vm.selectedDay) }.sortedBy { it.start }
        if (sel.isEmpty()) {
            item {
                Text(
                    "Keine Termine an diesem Tag.", color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
        items(sel, key = { it.event.id + it.start }) { o ->
            Box(Modifier.padding(horizontal = 12.dp)) {
                OccurrenceCard(o, vm.family, vm.selectedDay) { vm.navigate(Screen.Detail(o.event.id)) }
            }
        }
    }
}

private fun dotColors(list: List<Occurrence>, family: Family?): List<Long> =
    list.take(4).map { eventColor(it.event, family) }

fun eventColor(e: Event, family: Family?): Long {
    val uid = e.participants.firstOrNull() ?: e.createdBy
    return family?.member(uid)?.color ?: 0xFF2E7D5B
}

@Composable
private fun DayCell(
    d: LocalDate, inMonth: Boolean, isToday: Boolean, selected: Boolean, dots: List<Long>,
    modifier: Modifier, onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier
            .aspectRatio(0.9f)
            .padding(2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) cs.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(28.dp).background(if (isToday) cs.primary else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                d.dayOfMonth.toString(),
                color = when {
                    isToday -> cs.onPrimary
                    !inMonth -> cs.onSurface.copy(alpha = 0.35f)
                    else -> cs.onSurface
                },
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(Modifier.height(3.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.height(6.dp)) {
            dots.forEach { Box(Modifier.size(6.dp).background(Color(it), CircleShape)) }
        }
    }
}

@Composable
fun OccurrenceCard(o: Occurrence, family: Family?, day: LocalDate?, onClick: () -> Unit) {
    val e = o.event
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(6.dp).fillMaxHeight().background(Color(eventColor(e, family))))
            Column(Modifier.padding(12.dp).weight(1f)) {
                Text(e.title.ifBlank { "(Ohne Titel)" }, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(o.timeLabel(day), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (e.recurrence != Recurrence.NONE) {
                        Icon(Icons.Filled.Repeat, null, Modifier.padding(start = 6.dp).size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (e.location.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Place, null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            e.location, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 2.dp),
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 6.dp),
                ) {
                    e.participants.mapNotNull { family?.member(it) }.forEach { Avatar(it.name, it.color, 22) }
                    if (e.subtasks.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Filled.CheckBox, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${e.subtasks.count { it.done }}/${e.subtasks.size}",
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityView(vm: AppViewModel) {
    if (vm.activity.isEmpty()) {
        Empty("Hier erscheint, wer wann welchen Termin eingetragen oder geändert hat.")
        return
    }
    LazyColumn(contentPadding = PaddingValues(12.dp)) {
        items(vm.activity, key = { it.id }) { a ->
            val m = vm.family?.member(a.actorUid)
            val clickable = a.type != "DELETED" && a.eventId.isNotBlank() && vm.events.any { it.id == a.eventId }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = clickable) { vm.navigate(Screen.Detail(a.eventId)) }
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Avatar(m?.name ?: a.actorName, m?.color ?: 0xFF888888, 36)
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(a.sentence(), style = MaterialTheme.typography.bodyLarge)
                    if (a.details.isNotBlank()) {
                        Text(a.details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(relativeTime(a.at), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun Empty(text: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
    }
}
