package de.familienplaner.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Euro
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.familienplaner.app.data.Event
import de.familienplaner.app.data.Family
import de.familienplaner.app.data.Health
import de.familienplaner.app.data.Occurrence
import de.familienplaner.app.data.Ride
import de.familienplaner.app.data.Trip
import de.familienplaner.app.data.expand
import de.familienplaner.app.data.startMillis
import de.familienplaner.app.data.toLocalDateTime
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(vm: AppViewModel) {
    val fam = vm.family
    val today = LocalDate.now()
    val (title, sub) = when (vm.tab) {
        Tab.HEUTE -> "Heute" to today.longLabel()
        Tab.KALENDER -> "Kalender" to vm.weekStart.format(fmtMonth).replaceFirstChar { it.uppercase() }
        Tab.LISTEN -> "Listen" to "Einkauf, To-dos und Essen"
        Tab.FAMILIE -> "Familie" to "Organisation für " + allOf(fam)
        Tab.CHAT -> "Familien-Chat" to (fam?.members?.joinToString(" und ") { it.name } ?: "")
    }
    Box(Modifier.fillMaxSize().background(Ui.Bg)) {
        Column(Modifier.fillMaxSize().imePadding()) {
            Header(title, sub, onSettings = { vm.navigate(Screen.Settings) }, onPlus = { vm.sheet = Sheet.Add })
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (vm.tab) {
                    Tab.HEUTE -> PanelsTab(vm, family = false)
                    Tab.FAMILIE -> PanelsTab(vm, family = true)
                    Tab.KALENDER -> CalendarTab(vm)
                    Tab.LISTEN -> ListsTab(vm)
                    Tab.CHAT -> ChatTab(vm)
                }
            }
            if (!WindowInsets.isImeVisible) BottomNav(vm.tab) { vm.go(it) }
        }
        Sheets(vm)
    }
}

private fun allOf(f: Family?): String {
    val n = (f?.members?.size ?: 0) + (f?.kids?.size ?: 0)
    val words = listOf("", "eine Person", "beide", "alle drei", "alle vier", "alle fünf", "alle sechs", "alle sieben")
    return if (n in 1 until words.size) words[n] else "alle"
}

@Composable
private fun Header(title: String, sub: String, onSettings: () -> Unit, onPlus: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 12.dp),
        verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(sub, style = txt(13, FontWeight.SemiBold, Ui.Muted), maxLines = 1)
            Text(title, style = txt(30, FontWeight.ExtraBold, lh = 33.sp).copy(letterSpacing = (-0.6).sp), maxLines = 1)
        }
        SquareButton(Icons.Outlined.Settings, "Einstellungen", Ui.CloseBg, Ui.Ink, onSettings)
        SquareButton(Icons.Outlined.Add, "Neu hinzufügen", Ui.Accent, Color.White, onPlus)
    }
}

@Composable
private fun SquareButton(icon: ImageVector, label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(bg)
            .clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = fg, modifier = Modifier.size(24.dp)) }
}

@Composable
private fun BottomNav(current: Tab, onGo: (Tab) -> Unit) {
    val items = listOf(
        Triple(Tab.HEUTE, "Heute", Icons.Outlined.Home),
        Triple(Tab.KALENDER, "Kalender", Icons.Outlined.CalendarMonth),
        Triple(Tab.LISTEN, "Listen", Icons.AutoMirrored.Outlined.List),
        Triple(Tab.FAMILIE, "Familie", Icons.Outlined.Groups),
        Triple(Tab.CHAT, "Chat", Icons.AutoMirrored.Outlined.Chat),
    )
    Column(Modifier.fillMaxWidth().background(Color.White)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Ui.Line))
        Row(Modifier.fillMaxWidth().navigationBarsPadding().height(74.dp).padding(start = 4.dp, end = 4.dp, bottom = 6.dp)) {
            items.forEach { (tab, label, icon) ->
                val on = tab == current
                val color = if (on) Ui.Accent else Ui.Muted
                Column(
                    Modifier.weight(1f).fillMaxSize().clickable(role = Role.Tab) { onGo(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier.size(52.dp, 30.dp).clip(RoundedCornerShape(15.dp)).background(if (on) Ui.AccentSoft else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) { Icon(icon, null, tint = color, modifier = Modifier.size(22.dp)) }
                    Spacer(Modifier.height(4.dp))
                    Text(label, style = txt(12, if (on) FontWeight.ExtraBold else FontWeight.SemiBold, color))
                }
            }
        }
    }
}

// ---- helpers shared by the tabs --------------------------------------------------------------------

fun eventPerson(e: Event, f: Family?): String {
    if (e.person.isNotBlank()) return e.person
    if (e.participants.size == 1) f?.member(e.participants[0])?.let { return it.name }
    return Family.FAMILY
}

fun occurrencesOn(events: List<Event>, day: LocalDate): List<Occurrence> =
    events.flatMap { expand(it, day.startMillis(), day.plusDays(1).startMillis()) }.filter { it.touches(day) }.sortedBy { it.start }

fun timeCol(o: Occurrence, day: LocalDate): String = when {
    o.event.allDay -> "ganz-\ntägig"
    o.startDate != o.endDate && day != o.startDate -> "bis\n" + o.end.time()
    else -> o.start.time()
}

/** Rides whose driver is away on that day. */
fun conflicts(rides: List<Ride>, trips: List<Trip>): List<Ride> =
    rides.filter { r -> r.driver.isNotBlank() && trips.any { it.who == r.driver && it.covers(r.day) } }

fun dayTime(d: LocalDate, time: String, today: LocalDate = LocalDate.now()): String =
    if (d == today) time else WEEKDAY_SHORT[d.dayOfWeek.value - 1] + "\n" + time

// ---- Heute / Familie -------------------------------------------------------------------------------

@Composable
private fun PanelsTab(vm: AppViewModel, family: Boolean) {
    val keys = if (family) listOf("wfahrt", "wgesund", "dok", "budget") else listOf("termine", "fahrt", "unterwegs", "gesund", "essen", "einkauf")
    val anyOpen = keys.any { it in vm.openPanels }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (family) "Bereiche antippen zum Öffnen" else "Dein Tag auf einen Blick", style = txt(13, color = Ui.Muted), modifier = Modifier.weight(1f))
            Text(
                if (anyOpen) "Alle zuklappen" else "Alle aufklappen", style = txt(13, FontWeight.Bold, Ui.Accent),
                modifier = Modifier.heightIn(min = 44.dp).clickable(role = Role.Button) { vm.setPanels(keys, !anyOpen) }
                    .padding(horizontal = 4.dp, vertical = 13.dp),
            )
        }
        if (family) FamilyPanels(vm) else TodayPanels(vm)
    }
}

@Composable
private fun Empty1(text: String) = PanelRow(null, text, "", first = true)

@Composable
private fun TodayPanels(vm: AppViewModel) {
    val f = vm.family
    val d = vm.data
    val today = LocalDate.now()
    val now = System.currentTimeMillis()

    // Termine heute
    val occ = occurrencesOn(vm.events, today)
    val next = occ.firstOrNull { it.start >= now && !it.event.allDay }
    Panel(
        "Termine heute",
        if (occ.isEmpty()) "Keine Termine heute"
        else "${occ.size} ${if (occ.size == 1) "Termin" else "Termine"}" + (next?.let { " · nächster um ${it.start.time()}" } ?: ""),
        Icons.Outlined.CalendarMonth, Duos.Blau, "termine" in vm.openPanels, { vm.togglePanel("termine") },
        link = "Ganzen Kalender öffnen" to { vm.showDay(today) },
    ) {
        if (occ.isEmpty()) Empty1("Heute steht nichts an")
        occ.forEachIndexed { i, o ->
            val p = eventPerson(o.event, f)
            PanelRow(
                timeCol(o, today), o.event.title.ifBlank { "(Ohne Titel)" },
                listOf(if (p != Family.FAMILY) p else "", o.event.location).filter { it.isNotBlank() }.joinToString(" · "),
                tag = p to personDuo(p, f), first = i == 0,
                onClick = { vm.navigate(Screen.Detail(o.event.id)) },
            )
        }
    }

    // Fahrdienst
    val rides = d.rides.filter { it.day == today }.sortedBy { it.start }
    val open = rides.count { it.open }
    Panel(
        "Fahrdienst",
        when {
            rides.isEmpty() -> "Heute keine Fahrten"
            open == 0 -> "${rides.size} ${if (rides.size == 1) "Fahrt" else "Fahrten"} · alle verteilt"
            else -> "${rides.size} ${if (rides.size == 1) "Fahrt" else "Fahrten"} · $open noch offen"
        },
        Icons.Outlined.DirectionsCar, Duos.Orange, "fahrt" in vm.openPanels, { vm.togglePanel("fahrt") },
        alert = open > 0, link = "Fahrt eintragen" to { vm.sheet = Sheet.RideForm(null) },
    ) {
        if (rides.isEmpty()) Empty1("Keine Fahrten eingetragen")
        rides.forEachIndexed { i, r -> RideRow(vm, r, i == 0, today) }
    }

    // Unterwegs diese Woche
    val weekEnd = today.plusDays(6)
    val trips = d.trips.filter { !it.toDay.isBefore(today) && !it.fromDay.isAfter(weekEnd) }.sortedBy { it.from }
    val conf = conflicts(d.rides.filter { !it.day.isBefore(today) && !it.day.isAfter(weekEnd) }, d.trips)
    Panel(
        "Unterwegs diese Woche",
        when {
            conf.isNotEmpty() -> "${conf.size} ${if (conf.size == 1) "Überschneidung" else "Überschneidungen"} prüfen"
            trips.isNotEmpty() -> "Arbeit und Übernachtungen"
            else -> "Niemand unterwegs"
        },
        Icons.Outlined.Luggage, Duos.Gelb, "unterwegs" in vm.openPanels, { vm.togglePanel("unterwegs") },
        alert = conf.isNotEmpty(),
        link = "Im Kalender ansehen" to { vm.showDay(conf.firstOrNull()?.day ?: trips.firstOrNull()?.fromDay?.coerceAtLeast(today) ?: today) },
    ) {
        if (trips.isEmpty()) PanelRow(null, "Niemand unterwegs", "nichts eingetragen", first = true)
        trips.forEachIndexed { i, t ->
            PanelRow(
                t.fromDay.shortLabel().replace(" ", "\n"), t.who + " · " + t.place,
                "bis " + t.toDay.shortLabel() + " · " + tripStay(t), tag = t.who to personDuo(t.who, f), first = i == 0,
                onClick = { vm.sheet = Sheet.TripForm(t) },
            )
        }
    }

    // Medikamente & Ärzte
    val doses = d.health.filter { it.activeOn(today) }
        .flatMap { h -> h.times.map { t -> Triple(h, t, Health.doseKey(today, t) in h.given) } }
        .sortedBy { it.second }
    val pending = doses.count { !it.third }
    val appts = d.health.filter { !it.isMed && it.at >= today.startMillis() && it.at < today.plusDays(14).startMillis() }.sortedBy { it.at }
    val nextAppt = appts.firstOrNull()
    Panel(
        "Medikamente & Ärzte",
        listOfNotNull(
            when {
                doses.isEmpty() -> null
                pending == 0 -> "Heute alles gegeben"
                else -> "$pending ${if (pending == 1) "Erinnerung" else "Erinnerungen"} heute" +
                    (doses.firstOrNull { !it.third }?.let { " um ${it.second}" } ?: "")
            },
            nextAppt?.let {
                val ad = it.at.toLocalDateTime().toLocalDate()
                "Arzt " + if (ad == today) "heute" else "am " + WEEKDAY_LONG[ad.dayOfWeek.value - 1]
            },
        ).joinToString(" · ").ifEmpty { "Nichts eingetragen" },
        Icons.Outlined.Medication, Duos.Rose, "gesund" in vm.openPanels, { vm.togglePanel("gesund") },
        link = "Alle Erinnerungen" to { vm.setPanels(listOf("wgesund"), true); vm.go(Tab.FAMILIE) },
    ) {
        if (doses.isEmpty() && appts.isEmpty()) Empty1("Keine Erinnerungen")
        doses.forEachIndexed { i, (h, t, given) ->
            PanelRow(
                t, h.title, listOf(h.person, h.note).filter { it.isNotBlank() }.joinToString(" · "),
                tag = if (given) "Gegeben" to Duos.Ok else null,
                action = if (!given) "Gegeben" to { vm.markGiven(h, today, t) } else null,
                first = i == 0,
            )
        }
        appts.forEachIndexed { i, h ->
            val ad = h.at.toLocalDateTime().toLocalDate()
            PanelRow(
                dayTime(ad, h.at.time(), today), h.title,
                listOf(h.person, h.note).filter { it.isNotBlank() }.joinToString(" · "),
                tag = h.person.takeIf { it.isNotBlank() }?.let { it to personDuo(it, f) },
                first = i == 0 && doses.isEmpty(), onClick = { vm.sheet = Sheet.HealthForm(h, h.kind) },
            )
        }
    }

    // Essen heute
    val meal = d.meals.firstOrNull { it.day == today }
    Panel(
        "Essen heute", meal?.dish?.takeIf { it.isNotBlank() }?.let { "Heute: $it" } ?: "Noch nichts geplant",
        Icons.Outlined.Restaurant, Duos.Gruen, "essen" in vm.openPanels, { vm.togglePanel("essen") },
        link = "Wochenplan öffnen" to { vm.listSeg = 2; vm.go(Tab.LISTEN) },
    ) {
        if (meal == null) PanelRow(null, "Noch nichts geplant", "Im Wochenplan eintragen", first = true, onClick = { vm.sheet = Sheet.MealForm(today, null) })
        else PanelRow(
            null, meal.dish.ifBlank { "(ohne Gericht)" },
            if (meal.missing.isEmpty()) "alles da" else "fehlt: " + meal.missing.joinToString(", "),
            first = true, onClick = { vm.sheet = Sheet.MealForm(today, meal) },
        )
    }

    // Einkaufsliste
    val openShop = d.shop.filter { !it.done }.sortedBy { it.createdAt }
    Panel(
        "Einkaufsliste", if (openShop.isEmpty()) "Alles erledigt" else "${openShop.size} ${if (openShop.size == 1) "Artikel" else "Artikel"} offen",
        Icons.Outlined.ShoppingCart, Duos.Lila, "einkauf" in vm.openPanels, { vm.togglePanel("einkauf") },
        link = "Ganze Liste öffnen" to { vm.listSeg = 0; vm.go(Tab.LISTEN) },
    ) {
        if (openShop.isEmpty()) Empty1("Nichts offen")
        openShop.take(4).forEachIndexed { i, s -> PanelRow(null, s.text, s.note.ifBlank { "ohne Menge" }, first = i == 0) }
    }
}

@Composable
fun RideRow(vm: AppViewModel, r: Ride, first: Boolean, today: LocalDate = LocalDate.now()) {
    val f = vm.family
    PanelRow(
        dayTime(r.day, r.start.time(), today), r.title,
        listOf(r.kids, if (r.open) "noch niemand eingeteilt" else "fährt " + r.driver).filter { it.isNotBlank() }.joinToString(" · "),
        tag = if (!r.open) r.driver to personDuo(r.driver, f) else null,
        action = if (r.open) "Übernehmen" to { vm.takeRide(r) } else null,
        first = first, onClick = { vm.sheet = Sheet.RideForm(r) },
    )
}

@Composable
private fun FamilyPanels(vm: AppViewModel) {
    val f = vm.family
    val d = vm.data
    val today = LocalDate.now()
    val ctx = LocalContext.current

    val rides = d.rides.filter { !it.day.isBefore(today) && it.day.isBefore(today.plusDays(7)) }.sortedBy { it.start }
    val open = rides.count { it.open }
    Panel(
        "Fahrdienst · diese Woche",
        when {
            rides.isEmpty() -> "Keine Fahrten eingetragen"
            open == 0 -> "Alle Fahrten verteilt"
            else -> "$open ${if (open == 1) "Fahrt" else "Fahrten"} noch offen"
        },
        Icons.Outlined.DirectionsCar, Duos.Orange, "wfahrt" in vm.openPanels, { vm.togglePanel("wfahrt") },
        alert = open > 0, link = "Fahrt eintragen" to { vm.sheet = Sheet.RideForm(null) },
    ) {
        if (rides.isEmpty()) Empty1("Noch keine Fahrten")
        rides.forEachIndexed { i, r -> RideRow(vm, r, i == 0, LocalDate.MIN) }
    }

    val meds = d.health.filter { it.isMed && it.activeOn(today) }
    val appts = d.health.filter { !it.isMed && it.at >= today.startMillis() }.sortedBy { it.at }
    Panel(
        "Gesundheit",
        "${meds.size} ${if (meds.size == 1) "Medikament" else "Medikamente"} · ${appts.size} ${if (appts.size == 1) "Arzttermin" else "Arzttermine"}",
        Icons.Outlined.Medication, Duos.Rose, "wgesund" in vm.openPanels, { vm.togglePanel("wgesund") },
        link = "Medikament oder Arzttermin eintragen" to { vm.sheet = Sheet.HealthForm(null, Health.MED) },
    ) {
        if (meds.isEmpty() && appts.isEmpty()) Empty1("Noch nichts eingetragen")
        meds.forEachIndexed { i, h ->
            val until = h.until.takeIf { it.isNotBlank() }?.let { de.familienplaner.app.data.parseDay(it) }
            PanelRow(
                null, h.title,
                listOfNotNull(
                    h.person.takeIf { it.isNotBlank() }, h.times.joinToString(" und ").takeIf { it.isNotBlank() },
                    until?.let { "bis ${it.dayOfMonth}.${it.monthValue}." },
                ).joinToString(" · "),
                tag = h.person.takeIf { it.isNotBlank() }?.let { it to personDuo(it, f) },
                first = i == 0, onClick = { vm.sheet = Sheet.HealthForm(h, h.kind) },
            )
        }
        appts.forEachIndexed { i, h ->
            val ad = h.at.toLocalDateTime().toLocalDate()
            PanelRow(
                "${ad.dayOfMonth}.${ad.monthValue}.", h.title, h.at.time() + " · Erinnerung 1 Tag vorher",
                tag = h.person.takeIf { it.isNotBlank() }?.let { it to personDuo(it, f) },
                first = i == 0 && meds.isEmpty(), onClick = { vm.sheet = Sheet.HealthForm(h, h.kind) },
            )
        }
    }

    val docs = d.docs.sortedWith(compareBy({ it.folder.lowercase() }, { it.name.lowercase() }))
    val folders = docs.map { it.folder }.filter { it.isNotBlank() }.distinct().size
    Panel(
        "Dokumente",
        if (docs.isEmpty()) "Links zu Cloud-Ordnern" else "In der Cloud · $folders ${if (folders == 1) "Ordner" else "Ordner"} · ${docs.size} ${if (docs.size == 1) "Link" else "Links"}",
        Icons.Outlined.Folder, Duos.Petrol, "dok" in vm.openPanels, { vm.togglePanel("dok") },
        link = "Dokument-Link hinzufügen" to { vm.sheet = Sheet.DocForm(null) },
    ) {
        if (docs.isEmpty()) PanelRow(null, "Noch keine Dokumente", "Link aus Google Drive, OneDrive oder Dropbox einfügen", first = true)
        docs.forEachIndexed { i, doc ->
            val host = runCatching { Uri.parse(doc.url).host?.removePrefix("www.") }.getOrNull() ?: ""
            PanelRow(
                null, doc.name, listOf(doc.folder, host).filter { it.isNotBlank() }.joinToString(" · "),
                first = i == 0,
                onClick = {
                    if (doc.url.isNotBlank()) runCatching {
                        val u = if (doc.url.contains("://")) doc.url else "https://" + doc.url
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)))
                    }
                },
                onLongClick = { vm.sheet = Sheet.DocForm(doc) },
            )
        }
        if (docs.isNotEmpty()) Text(
            "Lange drücken zum Bearbeiten", style = txt(12, color = Ui.Muted),
            modifier = Modifier.padding(top = 2.dp, bottom = 6.dp),
        )
    }

    val costs = d.costs.sortedBy { it.name.lowercase() }
    val sum = costs.sumOf { it.cents }
    Panel(
        "Budget · Fixkosten", if (costs.isEmpty()) "pro Monat · noch leer" else "pro Monat · ${euro(sum)}",
        Icons.Outlined.Euro, Duos.Gelb, "budget" in vm.openPanels, { vm.togglePanel("budget") },
        link = "Fixkosten eintragen" to { vm.sheet = Sheet.CostForm(null) },
    ) {
        if (costs.isEmpty()) Empty1("Noch keine Fixkosten")
        costs.forEachIndexed { i, c ->
            PanelRow(null, c.name, c.note, tag = euro(c.cents) to Duos.Family, first = i == 0, onClick = { vm.sheet = Sheet.CostForm(c) })
        }
        if (costs.isNotEmpty()) PanelRow(null, "Summe Fixkosten", "pro Monat", tag = euro(sum) to Duos.Open)
    }
}

@Composable
fun Empty(text: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, textAlign = TextAlign.Center, style = txt(15, color = Ui.Muted))
    }
}

fun eventColor(e: Event, family: Family?): Long {
    val duo = personDuo(eventPerson(e, family), family)
    return duo.fg.toArgb().toLong() and 0xFFFFFFFFL
}
