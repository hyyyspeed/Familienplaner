package de.familienplaner.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.familienplaner.app.data.toLocalDateTime
import java.time.LocalDate

private data class Bubble(val key: String, val at: Long, val text: String, val who: String, val mine: Boolean, val sys: Boolean)

@Composable
fun ChatTab(vm: AppViewModel) {
    val me = vm.myUid
    val weekAgo = System.currentTimeMillis() - 7L * 86_400_000L
    val bubbles = remember(vm.data.chat, vm.activity, me) {
        (vm.data.chat.map { Bubble("c" + it.id, it.at, it.text, it.name, it.uid == me && !it.sys, it.sys) } +
            vm.activity.filter { it.at > weekAgo && it.type != "JOINED" }.map {
                Bubble("a" + it.id, it.at, it.sentence(), it.actorName, false, true)
            }).sortedBy { it.at }
    }
    val list = rememberLazyListState()
    LaunchedEffect(bubbles.size) { if (bubbles.isNotEmpty()) list.scrollToItem(bubbles.size - 1 + dayCount(bubbles)) }

    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(), state = list,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom),
        ) {
            if (bubbles.isEmpty()) item {
                Text(
                    "Hier schreibt ihr euch. Wenn jemand eine Fahrt übernimmt oder etwas auf die Liste setzt, erscheint hier ein kurzer Hinweis.",
                    style = txt(14, color = Ui.Muted), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp),
                )
            }
            var lastDay: LocalDate? = null
            val rows = mutableListOf<Any>()
            bubbles.forEach { b ->
                val d = b.at.toLocalDateTime().toLocalDate()
                if (d != lastDay) { rows += d; lastDay = d }
                rows += b
            }
            items(rows, key = { if (it is Bubble) it.key else "d$it" }) { r ->
                when (r) {
                    is LocalDate -> Text(
                        dayName(r), style = txt(12, FontWeight.SemiBold, Ui.Muted),
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                    )
                    is Bubble -> BubbleView(r)
                }
            }
        }
        InputBar { vm.sendChat(it) }
    }
}

private fun dayCount(b: List<Bubble>) = b.map { it.at.toLocalDateTime().toLocalDate() }.distinct().size

private fun dayName(d: LocalDate): String {
    val t = LocalDate.now()
    return when (d) {
        t -> "Heute"
        t.minusDays(1) -> "Gestern"
        else -> d.longLabel()
    }
}

@Composable
private fun BubbleView(b: Bubble) {
    Box(Modifier.fillMaxWidth()) {
        when {
            b.sys -> Text(
                b.text, style = txt(12, FontWeight.SemiBold, Color(0xFF3D4651)), textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).widthIn(max = 300.dp).clip(RoundedCornerShape(999.dp))
                    .background(Ui.Segment).padding(horizontal = 12.dp, vertical = 6.dp),
            )
            b.mine -> Column(Modifier.align(Alignment.CenterEnd).widthIn(max = 280.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Du · " + b.at.time(), style = txt(12, FontWeight.Bold, Ui.Muted))
                Text(
                    b.text, style = txt(15, color = Color.White, lh = 21.sp),
                    modifier = Modifier.clip(RoundedCornerShape(18.dp, 4.dp, 18.dp, 18.dp)).background(Ui.Accent)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
            else -> Column(Modifier.align(Alignment.CenterStart).widthIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(b.who + " · " + b.at.time(), style = txt(12, FontWeight.Bold, Color(0xFF0B5F55)))
                Text(
                    b.text, style = txt(15, lh = 21.sp),
                    modifier = Modifier.clip(RoundedCornerShape(4.dp, 18.dp, 18.dp, 18.dp)).background(Color.White)
                        .border(1.dp, Ui.Line, RoundedCornerShape(4.dp, 18.dp, 18.dp, 18.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun InputBar(onSend: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val send = { if (text.isNotBlank()) { onSend(text); text = "" } }
    Column(Modifier.fillMaxWidth().background(Color.White)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Ui.Line))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Field(null, text, { text = it }, "Nachricht an die Familie", Modifier.weight(1f), bg = Ui.Bg, round = true, onDone = send)
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Ui.Accent).clickable(role = Role.Button, onClick = send)
                    .semantics { contentDescription = "Senden" },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Outlined.Send, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
        }
    }
}
