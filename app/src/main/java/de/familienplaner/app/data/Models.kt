package de.familienplaner.app.data

import com.google.firebase.Timestamp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

val ZONE: ZoneId = ZoneId.systemDefault()

data class Member(val uid: String, val name: String, val color: Long)

data class Family(
    val code: String,
    val name: String,
    val members: List<Member>,
    val kids: List<String> = DEFAULT_KIDS,
) {
    fun member(uid: String?): Member? = members.firstOrNull { it.uid == uid }

    /** Everyone who can be tagged: the parents (app users), the kids, and the whole family. */
    val persons: List<String> get() = members.map { it.name } + kids + FAMILY

    companion object {
        const val FAMILY = "Familie"
        val DEFAULT_KIDS = listOf("Kind 1", "Kind 2")
    }
}

data class Subtask(
    val id: String = UUID.randomUUID().toString(),
    val text: String = "",
    val done: Boolean = false,
    val doneBy: String? = null,
) {
    fun toMap(): Map<String, Any?> = mapOf("id" to id, "text" to text, "done" to done, "doneBy" to doneBy)

    companion object {
        fun from(m: Map<*, *>): Subtask = Subtask(
            id = m["id"] as? String ?: UUID.randomUUID().toString(),
            text = m["text"] as? String ?: "",
            done = m["done"] as? Boolean ?: false,
            doneBy = m["doneBy"] as? String,
        )
    }
}

enum class Recurrence(val label: String) {
    NONE("Keine"), DAILY("Täglich"), WEEKLY("Wöchentlich"), MONTHLY("Monatlich"), YEARLY("Jährlich")
}

data class Event(
    val id: String = "",
    val title: String = "",
    val notes: String = "",
    val location: String = "",
    val start: Long = System.currentTimeMillis(),
    val end: Long = System.currentTimeMillis() + 3_600_000,
    val allDay: Boolean = false,
    val recurrence: Recurrence = Recurrence.NONE,
    val participants: List<String> = emptyList(),
    val subtasks: List<Subtask> = emptyList(),
    val reminderMinutes: Int? = null,
    val person: String = "",
    val createdBy: String = "",
    val createdByName: String = "",
    val createdAt: Long = 0,
    val updatedBy: String = "",
    val updatedByName: String = "",
    val updatedAt: Long = 0,
) {
    fun toMap(): Map<String, Any?> = mapOf(
        "title" to title,
        "notes" to notes,
        "location" to location,
        "start" to Timestamp(java.util.Date(start)),
        "end" to Timestamp(java.util.Date(end)),
        "allDay" to allDay,
        "recurrence" to recurrence.name,
        "participants" to participants,
        "subtasks" to subtasks.map { it.toMap() },
        "reminderMinutes" to reminderMinutes,
        "person" to person,
        "createdBy" to createdBy,
        "createdByName" to createdByName,
        "createdAt" to Timestamp(java.util.Date(createdAt)),
        "updatedBy" to updatedBy,
        "updatedByName" to updatedByName,
        "updatedAt" to Timestamp(java.util.Date(updatedAt)),
    )

    val durationMillis: Long get() = (end - start).coerceAtLeast(0)

    companion object {
        fun from(id: String, d: Map<String, Any?>): Event = Event(
            id = id,
            title = d["title"] as? String ?: "",
            notes = d["notes"] as? String ?: "",
            location = d["location"] as? String ?: "",
            start = (d["start"] as? Timestamp)?.toDate()?.time ?: 0,
            end = (d["end"] as? Timestamp)?.toDate()?.time ?: 0,
            allDay = d["allDay"] as? Boolean ?: false,
            recurrence = runCatching { Recurrence.valueOf(d["recurrence"] as? String ?: "NONE") }
                .getOrDefault(Recurrence.NONE),
            participants = (d["participants"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
            subtasks = (d["subtasks"] as? List<*>)?.filterIsInstance<Map<*, *>>()?.map { Subtask.from(it) }
                ?: emptyList(),
            reminderMinutes = (d["reminderMinutes"] as? Number)?.toInt(),
            person = d["person"] as? String ?: "",
            createdBy = d["createdBy"] as? String ?: "",
            createdByName = d["createdByName"] as? String ?: "",
            createdAt = (d["createdAt"] as? Timestamp)?.toDate()?.time ?: 0,
            updatedBy = d["updatedBy"] as? String ?: "",
            updatedByName = d["updatedByName"] as? String ?: "",
            updatedAt = (d["updatedAt"] as? Timestamp)?.toDate()?.time ?: 0,
        )
    }
}

/** One concrete appearance of an event (recurring events have many). */
data class Occurrence(val event: Event, val start: Long, val end: Long) {
    val startDate: LocalDate get() = Instant.ofEpochMilli(start).atZone(ZONE).toLocalDate()
    val endDate: LocalDate
        get() {
            val e = Instant.ofEpochMilli(end).atZone(ZONE)
            // An event ending exactly at midnight belongs to the previous day.
            return if (end > start && e.toLocalTime() == java.time.LocalTime.MIDNIGHT) e.toLocalDate().minusDays(1)
            else e.toLocalDate()
        }

    fun touches(day: LocalDate): Boolean = !day.isBefore(startDate) && !day.isAfter(endDate)
}

fun expand(event: Event, from: Long, to: Long): List<Occurrence> {
    val dur = event.durationMillis
    if (event.recurrence == Recurrence.NONE) {
        return if (event.start < to && event.start + dur >= from) listOf(Occurrence(event, event.start, event.start + dur))
        else emptyList()
    }
    val out = mutableListOf<Occurrence>()
    val base: ZonedDateTime = Instant.ofEpochMilli(event.start).atZone(ZONE)
    var i = 0L
    // Jump close to the range start for daily/weekly series to keep the loop short.
    if (from > event.start) {
        val daysAhead = (from - event.start) / 86_400_000L
        i = when (event.recurrence) {
            Recurrence.DAILY -> (daysAhead - 1).coerceAtLeast(0)
            Recurrence.WEEKLY -> (daysAhead / 7 - 1).coerceAtLeast(0)
            Recurrence.MONTHLY -> (daysAhead / 31 - 1).coerceAtLeast(0)
            Recurrence.YEARLY -> (daysAhead / 366 - 1).coerceAtLeast(0)
            Recurrence.NONE -> 0
        }
    }
    var guard = 0
    while (guard++ < 2000) {
        val z = when (event.recurrence) {
            Recurrence.DAILY -> base.plusDays(i)
            Recurrence.WEEKLY -> base.plusWeeks(i)
            Recurrence.MONTHLY -> base.plusMonths(i)
            Recurrence.YEARLY -> base.plusYears(i)
            Recurrence.NONE -> base
        }
        val s = z.toInstant().toEpochMilli()
        if (s >= to) break
        if (s + dur >= from) out.add(Occurrence(event, s, s + dur))
        i++
    }
    return out
}

fun LocalDate.startMillis(): Long = atStartOfDay(ZONE).toInstant().toEpochMilli()
fun Long.toLocalDateTime(): LocalDateTime = Instant.ofEpochMilli(this).atZone(ZONE).toLocalDateTime()

data class Activity(
    val id: String,
    val type: String,
    val eventId: String,
    val eventTitle: String,
    val actorUid: String,
    val actorName: String,
    val details: String,
    val at: Long,
) {
    fun sentence(): String {
        val t = "„$eventTitle“"
        val base = when (type) {
            "CREATED" -> "$actorName hat $t eingetragen"
            "UPDATED" -> "$actorName hat $t geändert"
            "DELETED" -> "$actorName hat $t gelöscht"
            "SUBTASK_DONE" -> "$actorName hat bei $t etwas abgehakt"
            "SUBTASK_UNDONE" -> "$actorName hat bei $t einen Unterpunkt wieder geöffnet"
            "JOINED" -> "$actorName ist der Familie beigetreten"
            else -> "$actorName hat $t bearbeitet"
        }
        return base
    }

    companion object {
        fun from(id: String, d: Map<String, Any?>) = Activity(
            id = id,
            type = d["type"] as? String ?: "",
            eventId = d["eventId"] as? String ?: "",
            eventTitle = d["eventTitle"] as? String ?: "",
            actorUid = d["actorUid"] as? String ?: "",
            actorName = d["actorName"] as? String ?: "",
            details = d["details"] as? String ?: "",
            at = (d["at"] as? Timestamp)?.toDate()?.time ?: 0,
        )
    }
}

val MEMBER_COLORS: List<Long> = listOf(
    0xFF2E7D5B, 0xFF1E88E5, 0xFFE0533D, 0xFF8E24AA, 0xFFF4A300, 0xFF00897B, 0xFFD81B60, 0xFF5D4037,
)
