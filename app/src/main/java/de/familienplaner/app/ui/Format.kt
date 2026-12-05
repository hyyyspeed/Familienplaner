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
