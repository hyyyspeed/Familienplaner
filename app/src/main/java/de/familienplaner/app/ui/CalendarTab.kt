package de.familienplaner.app.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.familienplaner.app.data.DeviceCalendar
import de.familienplaner.app.data.Family
import de.familienplaner.app.data.toLocalDateTime
import java.time.LocalDate

private val TripBg = Color(0xFFFBF1CC)
private val TripFg = Color(0xFF4A3800)
private val ConfBg = Color(0xFFFDE6DF)
private val ConfFg = Color(0xFF7A2412)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarTab(vm: AppViewModel) {
    val f = vm.family
    val d = vm.data
    val ctx = LocalContext.current
    val today = LocalDate.now()
    val sel = vm.selectedDay
    val askCal = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) vm.sheet = Sheet.OutlookPicker
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Outlook card
        CardBox(padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Aus Outlook übernehmen", style = txt(15, FontWeight.Bold))
                    Text(
                        if (vm.outlookOn) "Kalender „${vm.prefs.outlookCalendarName}“" else "ausgeschaltet",
                        style = txt(13, color = Ui.Muted),
                    )
                }
                val on = vm.outlookOn
                Box(
                    Modifier.width(60.dp).heightIn(min = 44.dp).clip(RoundedCornerShape(22.dp))
                        .background(if (on) Duos.Ok.bg else Color.White).border(1.dp, Ui.InputLine, RoundedCornerShape(22.dp))
                        .clickable(role = Role.Switch) {
                            when {
                                on -> vm.outlookOff()
                                DeviceCalendar.allowed(ctx) -> vm.sheet = Sheet.OutlookPicker
                                else -> askCal.launch(Manifest.permission.READ_CALENDAR)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) { Text(if (on) "An" else "Aus", style = txt(13, FontWeight.Bold, if (on) Duos.Ok.fg else Ui.Soft)) }
            }
            Spacer(Modifier.height(10.dp))
            BigButton("Arbeit & Übernachtung eintragen", Modifier.heightIn(max = 44.dp)) { vm.sheet = Sheet.TripForm(null) }
        }

        // Week navigation + strip
        Row(verticalAlignment = Alignment.CenterVertically) {
            ArrowButton(true) { vm.weekStart = vm.weekStart.minusDays(7); vm.selectedDay = vm.weekStart }
            Text(
                if (vm.weekStart == today) "Diese Woche" else "ab " + vm.weekStart.shortLabel(),
                style = txt(13, FontWeight.Bold, Ui.Muted), modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            if (vm.weekStart != today) {
                Text(
                    "Heute", style = txt(13, FontWeight.Bold, Ui.Accent),
                    modifier = Modifier.clickable { vm.weekStart = today; vm.selectedDay = today }.padding(horizontal = 8.dp, vertical = 12.dp),
                )
            }
            ArrowButton(false) { vm.weekStart = vm.weekStart.plusDays(7); vm.selectedDay = vm.weekStart }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (0 until 7).map { vm.weekStart.plusDays(it.toLong()) }.forEach { day ->
                val on = day == sel
                val hasEv = occurrencesOn(vm.events, day).isNotEmpty() || d.rides.any { it.day == day } ||
                    d.health.any { !it.isMed && it.at.toLocalDateTime().toLocalDate() == day }
                val away = d.trips.any { it.covers(day) }
                Column(
                    Modifier.weight(1f).heightIn(min = 64.dp).clip(RoundedCornerShape(14.dp))
                        .background(if (on) Ui.Accent else Color.White).border(1.dp, Ui.Line, RoundedCornerShape(14.dp))
                        .clickable(role = Role.Tab) { vm.selectedDay = day }.padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                ) {
                    val fg = if (on) Color.White else Ui.Ink
                    Text(WEEKDAY_SHORT[day.dayOfWeek.value - 1], style = txt(12, FontWeight.SemiBold, fg))
                    Text(day.dayOfMonth.toString(), style = txt(18, FontWeight.ExtraBold, if (day == today && !on) Ui.Accent else fg))
                    Box(Modifier.size(5.dp).clip(CircleShape).background(if (!hasEv) Color.Transparent else if (on) Color.White else Ui.Accent))
                    Box(
                        Modifier.size(26.dp, 4.dp).clip(RoundedCornerShape(2.dp))
                            .background(if (!away) Color.Transparent else if (on) Color(0xFFFFD866) else Color(0xFFC99A06)),
                    )
                }
            }
        }

        Text(
            (if (sel == today) "Heute · " else "") + sel.longLabel(), style = txt(17, FontWeight.ExtraBold),
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
        )

        // Trips that day
        d.trips.filter { it.covers(sel) }.sortedBy { it.from }.forEach { t ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(TripBg)
                    .clickable { vm.sheet = Sheet.TripForm(t) }.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(t.who + " unterwegs · " + t.place, style = txt(15, FontWeight.Bold, TripFg))
                    Text(tripRange(t) + " · " + tripStay(t), style = txt(13, color = TripFg))
                }
                Text(
                    t.src, style = txt(12, FontWeight.Bold, TripFg),
                    modifier = Modifier.border(1.dp, Color(0xFF6A5000), RoundedCornerShape(999.dp)).padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }
        }

        // Conflicts that day
        val dayRides = d.rides.filter { it.day == sel }.sortedBy { it.start }
        conflicts(dayRides, d.trips).forEach { r ->
            val other = f?.members?.map { it.name }?.firstOrNull { it != r.driver }
            val otherAway = other == null || d.trips.any { it.who == other && it.covers(sel) }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(ConfBg).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("${r.start.time()} ${r.title}: ${r.driver} ist unterwegs", style = txt(13, FontWeight.SemiBold, ConfFg), modifier = Modifier.weight(1f))
                if (!otherAway && other != null) SmallButton("$other übernimmt", bg = ConfFg) { vm.takeRide(r, other) }
            }
        }

        // Events, rides and doctor appointments of the day
        val occ = occurrencesOn(vm.events, sel)
        val appts = d.health.filter { !it.isMed && it.at.toLocalDateTime().toLocalDate() == sel }
        data class Line(val sort: Long, val time: String, val title: String, val meta: String, val who: String, val click: () -> Unit)
        val lines = occ.map { o ->
            val p = eventPerson(o.event, f)
            Line(
                if (o.event.allDay) 0 else o.start, timeCol(o, sel).replace("\n", " ").let { if (o.event.allDay) "ganzt." else it },
                o.event.title.ifBlank { "(Ohne Titel)" }, o.event.location, p,
            ) { vm.navigate(Screen.Detail(o.event.id)) }
        } + dayRides.map { r ->
            Line(r.start, r.start.time(), r.title, if (r.open) "Fahrdienst · noch offen" else "${r.driver} fährt" + if (r.kids.isNotBlank()) " · ${r.kids}" else "", if (r.open) "" else r.driver) {
                vm.sheet = Sheet.RideForm(r)
            }
        } + appts.map { h ->
            Line(h.at, h.at.time(), h.title, listOf("Arzt", h.note).filter { it.isNotBlank() }.joinToString(" · "), h.person) {
                vm.sheet = Sheet.HealthForm(h, h.kind)
            }
        }
        CardBox(padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 2.dp)) {
            if (lines.isEmpty()) Text("Keine Termine an diesem Tag.", style = txt(14, color = Ui.Muted), modifier = Modifier.padding(vertical = 18.dp))
            lines.sortedBy { it.sort }.forEachIndexed { i, l ->
                val duo = if (l.who.isBlank()) Duos.Open else personDuo(l.who, f)
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Ui.Divider))
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(onClick = l.click),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(l.time, style = txt(13, FontWeight.Bold), modifier = Modifier.width(46.dp))
                    Box(Modifier.width(4.dp).height(40.dp).clip(RoundedCornerShape(2.dp)).background(duo.fg))
                    Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                        Text(l.title, style = txt(15, FontWeight.SemiBold))
                        if (l.meta.isNotBlank()) Text(l.meta, style = txt(13, color = Ui.Muted))
                    }
                    Tag(l.who.ifBlank { "offen" }, duo)
                }
            }
        }
        BigButton("Termin an diesem Tag eintragen", bg = Ui.AccentSoft, fg = Ui.Accent) { vm.navigate(Screen.Edit(null, sel)) }

        FlowRow(Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            (f?.persons ?: listOf(Family.FAMILY)).forEach { Tag(it, personDuo(it, f)) }
        }
    }
}

@Composable
private fun ArrowButton(left: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (left) Icons.AutoMirrored.Outlined.KeyboardArrowLeft else Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            if (left) "Vorherige Woche" else "Nächste Woche", tint = Ui.Ink,
        )
    }
}
