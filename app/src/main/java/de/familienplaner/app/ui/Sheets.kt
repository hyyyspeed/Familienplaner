@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package de.familienplaner.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.familienplaner.app.data.Cost
import de.familienplaner.app.data.DeviceCalendar
import de.familienplaner.app.data.Doc
import de.familienplaner.app.data.Family
import de.familienplaner.app.data.Health
import de.familienplaner.app.data.Ride
import de.familienplaner.app.data.Todo
import de.familienplaner.app.data.Trip
import de.familienplaner.app.data.ZONE
import de.familienplaner.app.data.key
import de.familienplaner.app.data.parseDay
import de.familienplaner.app.data.toLocalDateTime
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Composable
fun Sheets(vm: AppViewModel) {
    val s = vm.sheet ?: return
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { vm.sheet = null }, sheetState = state,
        containerColor = Color.White, shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        scrimColor = Ui.Scrim,
    ) {
        Column(
            Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 26.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (s) {
                Sheet.Add -> AddSheet(vm)
                is Sheet.TripForm -> TripForm(vm, s.trip)
                is Sheet.RideForm -> RideForm(vm, s.ride)
                is Sheet.HealthForm -> HealthForm(vm, s.item, s.kind)
                is Sheet.DocForm -> DocForm(vm, s.doc)
                is Sheet.CostForm -> CostForm(vm, s.cost)
                is Sheet.TodoForm -> TodoForm(vm, s.todo)
                is Sheet.MealForm -> MealForm(vm, s.day, s.meal)
                Sheet.OutlookPicker -> OutlookPicker(vm)
            }
        }
    }
}

@Composable
private fun SheetTitle(title: String, onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = txt(20, FontWeight.ExtraBold), modifier = Modifier.weight(1f))
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(Ui.CloseBg).clickable(role = Role.Button, onClick = onClose)
                .semantics { contentDescription = "Schließen" },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Outlined.Close, null, tint = Ui.Ink, modifier = Modifier.size(20.dp)) }
    }
}

@Composable
private fun DeleteLink(label: String = "Löschen", onClick: () -> Unit) {
    Text(
        label, style = txt(14, FontWeight.Bold, Ui.Alert),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
    )
}

// ---- „Neu hinzufügen“ -----------------------------------------------------------------------------

@Composable
private fun ColumnScope.AddSheet(vm: AppViewModel) {
    SheetTitle("Neu hinzufügen") { vm.sheet = null }
    BigButton("Arbeit & Übernachtung", bg = Color(0xFFFBF1CC), fg = Color(0xFF4A3800)) { vm.sheet = Sheet.TripForm(null) }
    val quick: List<Triple<String, Pair<ImageVector, Duo>, () -> Unit>> = listOf(
        Triple("Termin", Icons.Outlined.CalendarMonth to Duos.Blau) { vm.sheet = null; vm.navigate(Screen.Edit(null, if (vm.tab == Tab.KALENDER) vm.selectedDay else null)) },
        Triple("Fahrt", Icons.Outlined.DirectionsCar to Duos.Orange) { vm.sheet = Sheet.RideForm(null) },
        Triple("Einkauf", Icons.Outlined.ShoppingCart to Duos.Lila) { vm.listSeg = 0; vm.go(Tab.LISTEN) },
        Triple("To-do", Icons.Outlined.TaskAlt to Duos.Gruen) { vm.sheet = Sheet.TodoForm(null) },
        Triple("Erinnerung", Icons.Outlined.Medication to Duos.Rose) { vm.sheet = Sheet.HealthForm(null, Health.MED) },
        Triple("Dokument", Icons.Outlined.Folder to Duos.Petrol) { vm.sheet = Sheet.DocForm(null) },
    )
    quick.chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            row.forEach { (label, look, go) ->
                Column(
                    Modifier.weight(1f).heightIn(min = 92.dp).clip(RoundedCornerShape(16.dp)).background(Ui.Quick)
                        .border(1.dp, Ui.Line, RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = go),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                ) {
                    IconTile(look.first, look.second)
                    Text(label, style = txt(13, FontWeight.Bold))
                }
            }
        }
    }
}

// ---- Arbeit & Übernachtung ------------------------------------------------------------------------

@Composable
private fun ColumnScope.TripForm(vm: AppViewModel, old: Trip?) {
    val names = vm.family?.members?.map { it.name }?.ifEmpty { null } ?: listOf(vm.myName)
    var who by remember { mutableStateOf(old?.who ?: vm.myName) }
    var from by remember { mutableStateOf(old?.fromDay ?: vm.selectedDay.coerceAtLeast(LocalDate.now())) }
    var to by remember { mutableStateOf(old?.toDay ?: from) }
    var place by remember { mutableStateOf(old?.place ?: "") }
    var stay by remember { mutableStateOf(old?.stay ?: "") }
    var pick by remember { mutableStateOf<String?>(null) }

    SheetTitle("Arbeit & Übernachtung") { vm.sheet = null }
    if (old?.src == "Outlook") SectionLabel("Aus Outlook übernommen. Änderungen in Outlook überschreiben diesen Eintrag.")
    ChoiceRow(names, who) { who = it }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PickBox("Von", from.shortLabel(), Modifier.weight(1f)) { pick = "from" }
        PickBox("Bis", to.shortLabel(), Modifier.weight(1f)) { pick = "to" }
    }
    Field("Standort", place, { place = it }, "Wo bist du?")
    Field("Unterkunft (leer = ohne Übernachtung)", stay, { stay = it }, "Hotel, Adresse")
    BigButton(if (old == null) "In den Familienkalender eintragen" else "Speichern") {
        val t = Trip(
            id = old?.id ?: "", who = who, from = from.key(), to = (if (to.isBefore(from)) from else to).key(),
            place = place.trim().ifBlank { "unterwegs" }, stay = stay.trim(), src = old?.src ?: "App",
            extId = old?.extId ?: "", ownerUid = old?.ownerUid ?: "",
        )
        vm.saveTrip(t)
        vm.sheet = null
        if (old == null) vm.showDay(from)
    }
    if (old != null) DeleteLink { vm.deleteTrip(old); vm.sheet = null }

    when (pick) {
        "from" -> DateDialog(from, { pick = null }) { from = it; if (to.isBefore(it)) to = it }
        "to" -> DateDialog(to, { pick = null }) { to = it; if (from.isAfter(it)) from = it }
    }
}

// ---- Fahrdienst -----------------------------------------------------------------------------------

@Composable
private fun ColumnScope.RideForm(vm: AppViewModel, old: Ride?) {
    val f = vm.family
    val start = old?.start?.toLocalDateTime()
    var title by remember { mutableStateOf(old?.title ?: "") }
    var kids by remember { mutableStateOf(old?.kids ?: "") }
    var day by remember { mutableStateOf(start?.toLocalDate() ?: vm.selectedDay.coerceAtLeast(LocalDate.now())) }
    var time by remember { mutableStateOf(start?.toLocalTime() ?: LocalTime.of(7, 30)) }
    var driver by remember { mutableStateOf(old?.driver ?: "") }
    var repeat by remember { mutableStateOf("Einmal") }
    var pick by remember { mutableStateOf<String?>(null) }
    var err by remember { mutableStateOf(false) }

    SheetTitle(if (old == null) "Fahrt eintragen" else "Fahrt bearbeiten") { vm.sheet = null }
    Field("Was", title, { title = it; err = false }, "z. B. Turnen abholen")
    if (err) Text("Bitte eintragen, was zu fahren ist.", style = txt(13, color = Ui.Alert))
    Field("Wer wird gefahren", kids, { kids = it }, (f?.kids ?: Family.DEFAULT_KIDS).joinToString(" und "))
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        (f?.kids ?: Family.DEFAULT_KIDS).forEach { k ->
            Box(Modifier.clickable { kids = if (kids.isBlank()) k else if (kids.contains(k)) kids else "$kids und $k" }) { Tag("+ $k", personDuo(k, f)) }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PickBox("Tag", day.shortLabel() + " " + day.monthValue + ".", Modifier.weight(1f)) { pick = "d" }
        PickBox("Uhrzeit", time.format(fmtTime), Modifier.weight(1f)) { pick = "t" }
    }
    Text("Wer fährt", style = txt(12, FontWeight.Bold, Ui.Muted))
    PersonPicker(f?.members?.map { it.name } ?: listOf(vm.myName), driver, f, allowNone = true) { driver = it }
    if (old == null) {
        Text("Wiederholen", style = txt(12, FontWeight.Bold, Ui.Muted))
        ChoiceRow(listOf("Einmal", "4 Wochen", "8 Wochen"), repeat) { repeat = it }
    }
    BigButton("Speichern") {
        if (title.isBlank()) { err = true; return@BigButton }
        val weeks = when (repeat) { "4 Wochen" -> 4; "8 Wochen" -> 8; else -> 1 }
        for (w in 0 until weeks) {
            val at = LocalDateTime.of(day.plusWeeks(w.toLong()), time).atZone(ZONE).toInstant().toEpochMilli()
            vm.saveRide(Ride(if (w == 0) old?.id ?: "" else "", at, title.trim(), kids.trim(), driver))
        }
        vm.sheet = null
    }
    if (old != null) DeleteLink { vm.deleteRide(old); vm.sheet = null }

    when (pick) {
        "d" -> DateDialog(day, { pick = null }) { day = it }
        "t" -> TimeDialog(time, { pick = null }) { time = it }
    }
}

// ---- Gesundheit ------------------------------------------------------------------------------------

@Composable
private fun ColumnScope.HealthForm(vm: AppViewModel, old: Health?, kind0: String) {
    val f = vm.family
    var kind by remember { mutableStateOf(old?.kind ?: kind0) }
    var title by remember { mutableStateOf(old?.title ?: "") }
    var person by remember { mutableStateOf(old?.person ?: "") }
    var times by remember { mutableStateOf(old?.times?.joinToString(", ") ?: "08:00") }
    var until by remember { mutableStateOf(old?.until?.let { parseDay(it) }) }
    val at0 = old?.at?.takeIf { it > 0 }?.toLocalDateTime()
    var day by remember { mutableStateOf(at0?.toLocalDate() ?: LocalDate.now().plusDays(1)) }
    var time by remember { mutableStateOf(at0?.toLocalTime() ?: LocalTime.of(9, 0)) }
    var note by remember { mutableStateOf(old?.note ?: "") }
    var pick by remember { mutableStateOf<String?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    val isMed = kind == Health.MED

    SheetTitle(if (old == null) "Erinnerung eintragen" else "Erinnerung bearbeiten") { vm.sheet = null }
    if (old == null) ChoiceRow(listOf("Medikament", "Arzttermin"), if (isMed) "Medikament" else "Arzttermin") {
        kind = if (it == "Medikament") Health.MED else Health.ARZT
    }
    Field(if (isMed) "Medikament" else "Arzt / Anlass", title, { title = it; err = null }, if (isMed) "z. B. Fiebersaft" else "z. B. Kinderarzt · Vorsorge")
    Text("Für wen", style = txt(12, FontWeight.Bold, Ui.Muted))
    PersonPicker(f?.persons?.filter { it != Family.FAMILY } ?: emptyList(), person, f) { person = if (person == it) "" else it }
    if (isMed) {
        Field("Uhrzeiten", times, { times = it; err = null }, "08:00, 19:00", keyboard = KeyboardType.Text, caps = KeyboardCapitalization.None)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            PickBox("Bis einschließlich", until?.let { it.shortLabel() + " " + it.monthValue + "." } ?: "ohne Ende", Modifier.weight(1f)) { pick = "u" }
            if (until != null) SmallButton("ohne Ende", bg = Ui.CloseBg, fg = Ui.Ink) { until = null }
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PickBox("Tag", day.shortLabel() + " " + day.monthValue + ".", Modifier.weight(1f)) { pick = "d" }
            PickBox("Uhrzeit", time.format(fmtTime), Modifier.weight(1f)) { pick = "t" }
        }
        SectionLabel("Ihr bekommt einen Tag vorher eine Erinnerung.")
    }
    Field("Notiz", note, { note = it }, if (isMed) "z. B. Abenddosis, 5 ml" else "z. B. Impfpass mitnehmen")
    err?.let { Text(it, style = txt(13, color = Ui.Alert)) }
    BigButton("Speichern") {
        if (title.isBlank()) { err = "Bitte einen Namen eintragen."; return@BigButton }
        val parsed = times.split(',', ';', ' ', '/').map { it.trim().replace('.', ':') }.filter { it.isNotEmpty() }
            .mapNotNull { t -> runCatching { LocalTime.parse(if (t.length == 4 && t[1] == ':') "0$t" else if (':' !in t) t.padStart(2, '0') + ":00" else t) }.getOrNull() }
            .distinct().sorted().map { it.format(fmtTime) }
        if (isMed && parsed.isEmpty()) { err = "Bitte mindestens eine Uhrzeit wie 08:00 eintragen."; return@BigButton }
        vm.saveHealth(
            Health(
                id = old?.id ?: "", kind = kind, title = title.trim(), person = person,
                times = if (isMed) parsed else emptyList(), until = if (isMed) until?.key() ?: "" else "",
                at = if (isMed) 0 else LocalDateTime.of(day, time).atZone(ZONE).toInstant().toEpochMilli(),
                note = note.trim(), given = old?.given ?: emptyList(),
            )
        )
        vm.sheet = null
    }
    if (old != null) DeleteLink { vm.deleteHealth(old); vm.sheet = null }

    when (pick) {
        "u" -> DateDialog(until ?: LocalDate.now().plusDays(7), { pick = null }) { until = it }
        "d" -> DateDialog(day, { pick = null }) { day = it }
        "t" -> TimeDialog(time, { pick = null }) { time = it }
    }
}

// ---- Dokumente, Budget, To-do, Essensplan ----------------------------------------------------------

@Composable
private fun ColumnScope.DocForm(vm: AppViewModel, old: Doc?) {
    val folders = vm.data.docs.map { it.folder }.filter { it.isNotBlank() }.distinct()
    var folder by remember { mutableStateOf(old?.folder ?: "") }
    var name by remember { mutableStateOf(old?.name ?: "") }
    var url by remember { mutableStateOf(old?.url ?: "") }
    SheetTitle(if (old == null) "Dokument-Link" else "Dokument bearbeiten") { vm.sheet = null }
    SectionLabel("Lege die Datei in eure Cloud (Google Drive, OneDrive, Dropbox) und füge hier den Freigabe-Link ein.")
    Field("Name", name, { name = it }, "z. B. Impfpässe")
    Field("Ordner", folder, { folder = it }, "z. B. Gesundheit")
    if (folders.isNotEmpty()) androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        folders.forEach { fo -> Box(Modifier.clickable { folder = fo }) { Tag(fo, Duos.Petrol) } }
    }
    Field("Link", url, { url = it.trim() }, "https://…", keyboard = KeyboardType.Uri, caps = KeyboardCapitalization.None)
    BigButton("Speichern", enabled = name.isNotBlank()) {
        vm.saveDoc(Doc(old?.id ?: "", folder.trim(), name.trim(), url.trim())); vm.sheet = null
    }
    if (old != null) DeleteLink { vm.deleteDoc(old); vm.sheet = null }
}

@Composable
private fun ColumnScope.CostForm(vm: AppViewModel, old: Cost?) {
    var name by remember { mutableStateOf(old?.name ?: "") }
    var note by remember { mutableStateOf(old?.note ?: "") }
    var amount by remember { mutableStateOf(old?.let { euro(it.cents).removeSuffix(" €") } ?: "") }
    val cents = parseEuro(amount)
    SheetTitle(if (old == null) "Fixkosten eintragen" else "Fixkosten bearbeiten") { vm.sheet = null }
    Field("Was", name, { name = it }, "z. B. Strom & Gas")
    Field("Betrag pro Monat in €", amount, { amount = it }, "z. B. 120,00", keyboard = KeyboardType.Decimal)
    if (amount.isNotBlank() && cents == null) Text("Bitte eine Zahl wie 120,50 eintragen.", style = txt(13, color = Ui.Alert))
    Field("Notiz", note, { note = it }, "z. B. Abschlag zum 15.")
    BigButton("Speichern", enabled = name.isNotBlank() && cents != null) {
        vm.saveCost(Cost(old?.id ?: "", name.trim(), note.trim(), cents ?: 0)); vm.sheet = null
    }
    if (old != null) DeleteLink { vm.deleteCost(old); vm.sheet = null }
}

@Composable
private fun ColumnScope.TodoForm(vm: AppViewModel, old: Todo?) {
    val f = vm.family
    var text by remember { mutableStateOf(old?.text ?: "") }
    var who by remember { mutableStateOf(old?.who ?: vm.myName) }
    var due by remember { mutableStateOf(old?.due ?: "") }
    SheetTitle(if (old == null) "To-do eintragen" else "To-do bearbeiten") { vm.sheet = null }
    Field("Was", text, { text = it }, "z. B. Kita-Formular unterschreiben")
    Text("Wer", style = txt(12, FontWeight.Bold, Ui.Muted))
    PersonPicker((f?.members?.map { it.name } ?: listOf(vm.myName)) + Family.FAMILY, who, f) { who = it }
    Field("Bis wann", due, { due = it }, "z. B. bis Montag")
    BigButton("Speichern", enabled = text.isNotBlank()) {
        vm.saveTodo((old ?: Todo()).copy(text = text.trim(), who = who, due = due.trim())); vm.sheet = null
    }
    if (old != null) DeleteLink { vm.deleteTodo(old); vm.sheet = null }
}

@Composable
private fun ColumnScope.MealForm(vm: AppViewModel, day: LocalDate, old: de.familienplaner.app.data.Meal?) {
    var dish by remember { mutableStateOf(old?.dish ?: "") }
    var missing by remember { mutableStateOf(old?.missing?.joinToString(", ") ?: "") }
    SheetTitle("Essen · " + day.longLabel()) { vm.sheet = null }
    Field("Gericht", dish, { dish = it }, "z. B. Gemüse-Curry mit Reis")
    Field("Was fehlt noch (mit Komma getrennt)", missing, { missing = it }, "z. B. Reis, Kokosmilch")
    BigButton("Speichern") {
        vm.saveMeal(day, dish, missing.split(',', ';', '\n').map { it.trim() }.filter { it.isNotEmpty() })
        vm.sheet = null
    }
    if (old != null) DeleteLink("Eintrag entfernen") { vm.saveMeal(day, "", emptyList()); vm.sheet = null }
}

// ---- Outlook ---------------------------------------------------------------------------------------

@Composable
private fun ColumnScope.OutlookPicker(vm: AppViewModel) {
    val ctx = LocalContext.current
    val cals = remember { DeviceCalendar.calendars(ctx) }
    SheetTitle("Kalender wählen") { vm.sheet = null }
    SectionLabel(
        "Wähle den Kalender, in dem deine Dienstreisen stehen (z. B. „Unterwegs“ aus Outlook). " +
            "Damit er hier erscheint, muss in der Outlook-App „Kalender synchronisieren“ eingeschaltet sein.",
    )
    if (cals.isEmpty()) {
        Text("Keine Kalender auf diesem Handy gefunden.", style = txt(15, FontWeight.SemiBold))
    }
    OutlineSurface {
        Column(Modifier.padding(horizontal = 14.dp)) {
            cals.forEachIndexed { i, c ->
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Ui.Divider))
                Column(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { vm.chooseOutlookCalendar(c) }.padding(vertical = 9.dp)) {
                    Text(c.name, style = txt(15, FontWeight.SemiBold))
                    if (c.account.isNotBlank()) Text(c.account, style = txt(13, color = Ui.Muted))
                }
            }
        }
    }
    Spacer(Modifier.width(1.dp))
}
