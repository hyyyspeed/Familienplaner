package de.familienplaner.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.familienplaner.app.data.key
import java.time.LocalDate

@Composable
fun ListsTab(vm: AppViewModel) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ui.Segment).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf("Einkauf", "To-dos", "Essensplan").forEachIndexed { i, label ->
                val on = vm.listSeg == i
                Box(
                    Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(11.dp))
                        .background(if (on) Color.White else Color.Transparent)
                        .clickable(role = Role.Tab) { vm.listSeg = i },
                    contentAlignment = Alignment.Center,
                ) { Text(label, style = txt(14, FontWeight.Bold, if (on) Ui.Ink else Ui.Soft)) }
            }
        }
        when (vm.listSeg) {
            0 -> ShopList(vm)
            1 -> TodoList(vm)
            else -> MealPlan(vm)
        }
    }
}

@Composable
private fun ShopList(vm: AppViewModel) {
    var draft by rememberSaveable { mutableStateOf("") }
    val add = { vm.addShop(draft); draft = "" }
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Field("Artikel hinzufügen", draft, { draft = it }, "z. B. Butter", Modifier.weight(1f), onDone = add)
        SmallButton("Hinzufügen", onClick = add)
    }
    val items = vm.data.shop.sortedWith(compareBy({ it.done }, { it.createdAt }))
    val open = items.count { !it.done }
    val done = items.size - open
    Row(verticalAlignment = Alignment.CenterVertically) {
        SectionLabel("$open offen · $done erledigt · Antippen zum Abhaken", Modifier.weight(1f))
        if (done > 0) Text(
            "Erledigte löschen", style = txt(13, FontWeight.Bold, Ui.Accent),
            modifier = Modifier.clickable { vm.clearDoneShop() }.padding(horizontal = 4.dp, vertical = 10.dp),
        )
    }
    if (items.isEmpty()) return
    OutlineSurface(Modifier.padding(0.dp)) {
        Column(Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
            items.forEachIndexed { i, it ->
                CheckRow(it.text, it.note, it.done, round = false, first = i == 0, onToggle = { vm.toggleShop(it) }) {
                    if (it.fromMeal) Tag("aus Essensplan", Duos.Ok, small = true)
                }
            }
        }
    }
}

@Composable
private fun TodoList(vm: AppViewModel) {
    val todos = vm.data.todos.sortedWith(compareBy({ it.done }, { it.createdAt }))
    val open = todos.count { !it.done }
    val names = vm.family?.members?.joinToString(" und ") { it.name } ?: ""
    Row(verticalAlignment = Alignment.CenterVertically) {
        SectionLabel("$open offen" + if (names.isNotBlank()) " · für $names" else "", Modifier.weight(1f))
        Text(
            "+ To-do", style = txt(13, FontWeight.Bold, Ui.Accent),
            modifier = Modifier.clickable { vm.sheet = Sheet.TodoForm(null) }.padding(horizontal = 4.dp, vertical = 10.dp),
        )
    }
    if (todos.isEmpty()) {
        BigButton("Erstes To-do eintragen", bg = Ui.AccentSoft, fg = Ui.Accent) { vm.sheet = Sheet.TodoForm(null) }
        return
    }
    OutlineSurface {
        Column(Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
            todos.forEachIndexed { i, t ->
                CheckRow(
                    t.text, if (t.done) "erledigt" else t.due, t.done, round = true, first = i == 0,
                    onToggle = { vm.toggleTodo(t) }, onLongClick = { vm.sheet = Sheet.TodoForm(t) },
                ) { if (t.who.isNotBlank()) Tag(t.who, personDuo(t.who, vm.family)) }
            }
        }
    }
    SectionLabel("Lange drücken zum Bearbeiten oder Löschen")
}

@Composable
private fun MealPlan(vm: AppViewModel) {
    val today = LocalDate.now()
    val days = (0 until 7).map { today.plusDays(it.toLong()) }
    val meals = vm.data.meals.associateBy { it.id }
    OutlineSurface {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 2.dp)) {
            days.forEachIndexed { i, d ->
                val m = meals[d.key()]
                if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Ui.Divider))
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 58.dp).clickable { vm.sheet = Sheet.MealForm(d, m) },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        if (i == 0) WEEKDAY_SHORT[d.dayOfWeek.value - 1] + "\nheute" else d.shortLabel(),
                        style = txt(13, FontWeight.ExtraBold, if (i == 0) Ui.Accent else Ui.Ink, lh = 16.sp),
                        modifier = Modifier.width(46.dp),
                    )
                    Column(Modifier.weight(1f).padding(vertical = 7.dp)) {
                        Text(m?.dish?.ifBlank { null } ?: "Noch offen", style = txt(15, FontWeight.SemiBold, if (m == null) Ui.Muted else Ui.Ink))
                        Text(
                            when {
                                m == null -> "Antippen zum Planen"
                                m.missing.isEmpty() -> "alles da"
                                m.added -> "auf der Einkaufsliste: " + m.missing.joinToString(", ")
                                else -> "fehlt: " + m.missing.joinToString(", ")
                            },
                            style = txt(12, color = Ui.Muted),
                        )
                    }
                }
            }
        }
    }
    val pending = days.mapNotNull { meals[it.key()] }.filter { !it.added }.sumOf { it.missing.size }
    if (pending > 0) {
        BigButton("Fehlende Zutaten auf die Einkaufsliste") { vm.addMissingToShop(days) }
    } else if (vm.mealsJustAdded > 0) {
        val n = vm.mealsJustAdded
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Duos.Ok.bg).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "$n ${if (n == 1) "Zutat wurde" else "Zutaten wurden"} zur Einkaufsliste hinzugefügt.",
                style = txt(14, FontWeight.SemiBold, Color(0xFF22501B)), modifier = Modifier.weight(1f),
            )
            SmallButton("Ansehen", bg = Color.Transparent, fg = Color(0xFF22501B), border = Color(0xFF22501B)) {
                vm.mealsJustAdded = 0; vm.listSeg = 0
            }
        }
    }
}
