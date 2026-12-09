package de.familienplaner.app.ui

import de.familienplaner.app.data.Occurrence
import de.familienplaner.app.data.ZONE
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

val DE: Locale = Locale.GERMANY
val fmtTime: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", DE)
val fmtDate: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", DE)
val fmtDayLong: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d. MMMM", DE)
val fmtDayLongYear: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, d. MMMM yyyy", DE)
val fmtMonth: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", DE)
val fmtStamp: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm", DE)

fun Long.time(): String = Instant.ofEpochMilli(this).atZone(ZONE).format(fmtTime)
fun Long.stamp(): String = Instant.ofEpochMilli(this).atZone(ZONE).format(fmtStamp)

fun dayHeader(d: LocalDate): String {
    val today = LocalDate.now()
    val base = if (d.year == today.year) d.format(fmtDayLong) else d.format(fmtDayLongYear)
    return when (d) {
        today -> "Heute · $base"
        today.plusDays(1) -> "Morgen · $base"
        else -> base.replaceFirstChar { it.uppercase() }
    }
}

fun Occurrence.timeLabel(day: LocalDate? = null): String {
    if (event.allDay) return "Ganztägig"
    if (day != null && startDate != endDate) {
        return when (day) {
            startDate -> "ab ${start.time()}"
            endDate -> "bis ${end.time()}"
            else -> "Ganztägig"
        }
    }
    return "${start.time()} – ${end.time()}"
}

fun Occurrence.rangeLabel(): String {
    val s = Instant.ofEpochMilli(start).atZone(ZONE)
    val e = Instant.ofEpochMilli(end).atZone(ZONE)
    return if (event.allDay) {
        if (startDate == endDate) s.format(fmtDayLongYear) + ", ganztägig"
        else s.format(fmtDate) + " – " + endDate.format(fmtDate) + ", ganztägig"
    } else if (startDate == endDate) {
        s.format(fmtDayLongYear) + "\n" + s.format(fmtTime) + " – " + e.format(fmtTime) + " Uhr"
    } else {
        s.format(fmtStamp) + " – " + e.format(fmtStamp)
    }
}

fun relativeTime(at: Long): String {
    val diff = System.currentTimeMillis() - at
    val min = diff / 60_000
    return when {
        min < 1 -> "gerade eben"
        min < 60 -> "vor $min Min."
        min < 24 * 60 -> "vor ${min / 60} Std."
        min < 7 * 24 * 60 -> "vor ${min / (24 * 60)} Tagen"
        else -> at.stamp()
    }
}

val WEEKDAY_SHORT = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")
val WEEKDAY_LONG = listOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag")

/** „Mi 9.“ */
fun LocalDate.shortLabel(): String = WEEKDAY_SHORT[dayOfWeek.value - 1] + " " + dayOfMonth + "."

/** „Mittwoch, 9. Dezember“ */
fun LocalDate.longLabel(): String = format(fmtDayLong).replaceFirstChar { it.uppercase() }

fun tripRange(t: de.familienplaner.app.data.Trip): String =
    if (t.fromDay == t.toDay) t.fromDay.shortLabel() else t.fromDay.shortLabel() + " – " + t.toDay.shortLabel()

fun tripStay(t: de.familienplaner.app.data.Trip): String =
    if (t.stay.isNotBlank()) "Übernachtung: " + t.stay else "ohne Übernachtung"

fun euro(cents: Long): String {
    val abs = kotlin.math.abs(cents)
    val whole = java.text.NumberFormat.getIntegerInstance(DE).format(abs / 100)
    return (if (cents < 0) "−" else "") + whole + "," + (abs % 100).toString().padStart(2, '0') + " €"
}

fun parseEuro(s: String): Long? {
    var t = s.replace("€", "").replace(" ", "").trim()
    t = if (',' in t) t.replace(".", "").replace(',', '.')
    else if (Regex("\\.\\d{1,2}$").containsMatchIn(t) && t.count { it == '.' } == 1) t
    else t.replace(".", "")
    if (t.isEmpty()) return 0
    return t.toDoubleOrNull()?.let { kotlin.math.round(it * 100).toLong() }
}
