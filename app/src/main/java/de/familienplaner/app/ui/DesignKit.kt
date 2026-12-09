package de.familienplaner.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.familienplaner.app.data.Family

/* Building blocks of Stil A. Sizes and colours follow the design file 1:1 (CSS px = dp). */

fun txt(size: Int, weight: FontWeight = FontWeight.Normal, color: Color = Ui.Ink, lh: TextUnit = TextUnit.Unspecified) =
    TextStyle(fontFamily = Jakarta, fontSize = size.sp, fontWeight = weight, color = color, lineHeight = lh)

/** Colours for a person tag: parents first, then the kids, then „Familie“. */
fun personDuo(name: String, family: Family?): Duo {
    if (name == Family.FAMILY || family == null) return Duos.Family
    val m = family.members.indexOfFirst { it.name == name }
    if (m == 0) return Duos.Parent1
    if (m == 1) return Duos.Parent2
    if (m > 1) return Duos.Kid3
    return when (family.kids.indexOf(name)) {
        0 -> Duos.Kid1
        1 -> Duos.Kid2
        -1 -> Duos.Family
        else -> Duos.Kid3
    }
}

@Composable
fun Tag(text: String, duo: Duo, small: Boolean = false) {
    Text(
        text, maxLines = 1,
        style = txt(if (small) 11 else 12, FontWeight.Bold, duo.fg),
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(duo.bg)
            .padding(horizontal = if (small) 8.dp else 10.dp, vertical = if (small) 3.dp else 4.dp),
    )
}

@Composable
fun IconTile(icon: ImageVector, duo: Duo, size: Int = 40) {
    Box(
        Modifier.size(size.dp).clip(RoundedCornerShape(12.dp)).background(duo.bg),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = duo.fg, modifier = Modifier.size(21.dp)) }
}

/** White rounded card with a hairline border. */
@Composable
fun CardBox(modifier: Modifier = Modifier, padding: PaddingValues = PaddingValues(0.dp), content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Ui.Card)
            .border(1.dp, Ui.Line, RoundedCornerShape(18.dp)).padding(padding),
        content = content,
    )
}

/** Collapsible card of „Heute“ and „Familie“. */
@Composable
fun Panel(
    title: String, summary: String, icon: ImageVector, duo: Duo, open: Boolean, onToggle: () -> Unit,
    alert: Boolean = false, link: Pair<String, () -> Unit>? = null, rows: @Composable ColumnScope.() -> Unit,
) {
    val rot by animateFloatAsState(if (open) 180f else 0f, label = "chev")
    CardBox {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = Role.Button, onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconTile(icon, duo)
            Column(Modifier.weight(1f)) {
                Text(title, style = txt(16, FontWeight.Bold))
                Text(summary, style = txt(13, color = if (alert) Ui.Alert else Ui.Muted))
            }
            Icon(
                Icons.Outlined.KeyboardArrowDown, if (open) "Zuklappen" else "Aufklappen",
                tint = Ui.Muted, modifier = Modifier.size(22.dp).rotate(rot),
            )
        }
        AnimatedVisibility(open) {
            Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 6.dp)) {
                rows()
                if (link != null) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(Ui.Divider))
                    Text(
                        link.first, style = txt(14, FontWeight.Bold, Ui.Accent),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).clickable(onClick = link.second)
                            .padding(top = 13.dp),
                    )
                }
            }
        }
    }
}

/** One line inside a panel: time column, title + meta, then a tag or an action button. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PanelRow(
    time: String?, title: String, meta: String, tag: Pair<String, Duo>? = null,
    action: Pair<String, () -> Unit>? = null, first: Boolean = false,
    onClick: (() -> Unit)? = null, onLongClick: (() -> Unit)? = null,
) {
    Column {
        if (!first) Box(Modifier.fillMaxWidth().height(1.dp).background(Ui.Divider))
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .then(if (onClick != null || onLongClick != null) Modifier.combinedClickable(onClick = { onClick?.invoke() }, onLongClick = onLongClick) else Modifier),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!time.isNullOrEmpty()) {
                Text(time, style = txt(13, FontWeight.Bold, lh = 16.sp), modifier = Modifier.width(46.dp))
            }
            Column(Modifier.weight(1f).padding(vertical = 7.dp)) {
                Text(title, style = txt(15, FontWeight.SemiBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (meta.isNotEmpty()) Text(meta, style = txt(13, color = Ui.Muted), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (tag != null) Tag(tag.first, tag.second)
            if (action != null) SmallButton(action.first, onClick = action.second)
        }
    }
}

@Composable
fun SmallButton(label: String, bg: Color = Ui.Accent, fg: Color = Color.White, border: Color? = null, onClick: () -> Unit) {
    Box(
        Modifier.defaultMinSize(minHeight = 40.dp).clip(RoundedCornerShape(12.dp)).background(bg)
            .then(if (border != null) Modifier.border(1.dp, border, RoundedCornerShape(12.dp)) else Modifier)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = txt(13, FontWeight.Bold, fg)) }
}

@Composable
fun BigButton(label: String, modifier: Modifier = Modifier, bg: Color = Ui.Accent, fg: Color = Color.White, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(14.dp))
            .background(if (enabled) bg else bg.copy(alpha = 0.45f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = txt(15, FontWeight.Bold, fg)) }
}

/** Square check box (lists) or round one (to-dos). */
@Composable
fun CheckMark(done: Boolean, round: Boolean = false) {
    val shape = if (round) CircleShape else RoundedCornerShape(8.dp)
    Box(
        Modifier.size(24.dp).clip(shape).background(if (done) Ui.Accent else Color.White)
            .border(2.dp, if (done) Ui.Accent else Color(0xFFAEB5BF), shape),
        contentAlignment = Alignment.Center,
    ) { if (done) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
}

/** List line with a check box (shopping, to-dos). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CheckRow(
    text: String, note: String, done: Boolean, round: Boolean, first: Boolean, onToggle: () -> Unit,
    onLongClick: (() -> Unit)? = null, trailing: @Composable RowScope.() -> Unit = {},
) {
    Column {
        if (!first) Box(Modifier.fillMaxWidth().height(1.dp).background(Ui.Divider))
        Row(
            Modifier.fillMaxWidth().heightIn(min = if (round) 60.dp else 52.dp)
                .combinedClickable(onClick = onToggle, onLongClick = onLongClick).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CheckMark(done, round)
            Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                Text(
                    text, style = txt(15, FontWeight.SemiBold, if (done) Color(0xFF6B737E) else Ui.Ink)
                        .copy(textDecoration = if (done) TextDecoration.LineThrough else null),
                )
                if (note.isNotEmpty()) Text(note, style = txt(12, color = Ui.Muted))
            }
            trailing()
        }
    }
}

/** Text field in the look of the design: 46 high, 12 radius, light border, label above. */
@Composable
fun Field(
    label: String?, value: String, onChange: (String) -> Unit, placeholder: String = "",
    modifier: Modifier = Modifier, keyboard: KeyboardType = KeyboardType.Text,
    caps: KeyboardCapitalization = KeyboardCapitalization.Sentences, onDone: (() -> Unit)? = null,
    bg: Color = Color.White, round: Boolean = false, singleLine: Boolean = true,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (label != null) Text(label, style = txt(12, FontWeight.Bold, Ui.Muted))
        val shape = RoundedCornerShape(if (round) 22.dp else 12.dp)
        BasicTextField(
            value = value, onValueChange = onChange, singleLine = singleLine,
            textStyle = txt(15), cursorBrush = SolidColor(Ui.Accent),
            keyboardOptions = KeyboardOptions(
                capitalization = caps, keyboardType = keyboard,
                imeAction = if (onDone != null) ImeAction.Done else ImeAction.Default,
            ),
            keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box(
                    Modifier.fillMaxWidth().heightIn(min = if (round) 44.dp else 46.dp).clip(shape).background(bg)
                        .border(1.dp, Ui.InputLine, shape).padding(horizontal = if (round) 16.dp else 14.dp, vertical = 11.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) Text(placeholder, style = txt(15, color = Color(0xFF8A929C)))
                    inner()
                }
            },
        )
    }
}

/** A selectable box used for date / time / choice buttons inside forms. */
@Composable
fun PickBox(label: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = txt(12, FontWeight.Bold, Ui.Muted))
        Box(
            Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
                .border(1.dp, Ui.InputLine, RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) { Text(value, style = txt(15)) }
    }
}

/** Two-or-more option toggle (dark when chosen), as in the „Arbeit & Übernachtung“ window. */
@Composable
fun ChoiceRow(options: List<String>, selected: String, onPick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o ->
            val on = o == selected
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (on) Ui.Ink else Color.White).border(1.dp, Ui.InputLine, RoundedCornerShape(12.dp))
                    .clickable(role = Role.RadioButton) { onPick(o) }.padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) { Text(o, style = txt(14, FontWeight.Bold, if (on) Color.White else Ui.Ink), maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

/** Wrapping chips for picking a person. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun PersonPicker(persons: List<String>, selected: String, family: Family?, allowNone: Boolean = false, onPick: (String) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        (if (allowNone) listOf("") + persons else persons).forEach { p ->
            val on = p == selected
            val duo = if (p.isEmpty()) Duos.Open else personDuo(p, family)
            Box(
                Modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(999.dp))
                    .background(if (on) duo.fg else duo.bg)
                    .clickable(role = Role.RadioButton) { onPick(p) }.padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) { Text(p.ifEmpty { "noch offen" }, style = txt(13, FontWeight.Bold, if (on) Color.White else duo.fg)) }
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = txt(13, color = Ui.Muted), modifier = modifier.padding(horizontal = 4.dp))
}

@Composable
fun OutlineSurface(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Ui.Card)
            .border(BorderStroke(1.dp, Ui.Line), RoundedCornerShape(18.dp)),
        content = content,
    )
}
