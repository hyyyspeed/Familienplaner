package de.familienplaner.app.data

import com.google.firebase.Timestamp
import java.time.LocalDate

/* Shared family data beyond calendar events. Each type lives in its own sub-collection of families/{code}. */

private fun Map<String, Any?>.str(k: String) = this[k] as? String ?: ""
private fun Map<String, Any?>.bool(k: String) = this[k] as? Boolean ?: false
private fun Map<String, Any?>.long(k: String) = (this[k] as? Number)?.toLong()
    ?: (this[k] as? Timestamp)?.toDate()?.time ?: 0L
private fun Map<String, Any?>.strings(k: String) = (this[k] as? List<*>)?.filterIsInstance<String>() ?: emptyList()

fun LocalDate.key(): String = toString()
fun parseDay(s: String): LocalDate? = runCatching { LocalDate.parse(s) }.getOrNull()

data class ShopItem(
    val id: String = "", val text: String = "", val note: String = "", val done: Boolean = false,
    val fromMeal: Boolean = false, val createdAt: Long = 0,
) {
    fun toMap() = mapOf("text" to text, "note" to note, "done" to done, "fromMeal" to fromMeal, "createdAt" to createdAt)

    companion object {
        const val COL = "shopping"
        fun from(id: String, d: Map<String, Any?>) =
            ShopItem(id, d.str("text"), d.str("note"), d.bool("done"), d.bool("fromMeal"), d.long("createdAt"))
    }
}

data class Todo(
    val id: String = "", val text: String = "", val who: String = "", val due: String = "",
    val done: Boolean = false, val createdAt: Long = 0,
) {
    fun toMap() = mapOf("text" to text, "who" to who, "due" to due, "done" to done, "createdAt" to createdAt)

    companion object {
        const val COL = "todos"
        fun from(id: String, d: Map<String, Any?>) =
            Todo(id, d.str("text"), d.str("who"), d.str("due"), d.bool("done"), d.long("createdAt"))
    }
}

/** One meal plan entry; the document id is the ISO date. */
data class Meal(val id: String = "", val dish: String = "", val missing: List<String> = emptyList(), val added: Boolean = false) {
    val day: LocalDate? get() = parseDay(id)
    fun toMap() = mapOf("dish" to dish, "missing" to missing, "added" to added)

    companion object {
        const val COL = "meals"
        fun from(id: String, d: Map<String, Any?>) = Meal(id, d.str("dish"), d.strings("missing"), d.bool("added"))
    }
}

/** A drive for the kids. driver == "" means nobody has taken it yet. */
data class Ride(
    val id: String = "", val start: Long = 0, val title: String = "", val kids: String = "", val driver: String = "",
) {
    val day: LocalDate get() = start.toLocalDateTime().toLocalDate()
    val open: Boolean get() = driver.isBlank()
    fun toMap() = mapOf("start" to start, "title" to title, "kids" to kids, "driver" to driver)

    companion object {
        const val COL = "rides"
        fun from(id: String, d: Map<String, Any?>) = Ride(id, d.long("start"), d.str("title"), d.str("kids"), d.str("driver"))
    }
}

/** Work trip / overnight stay. Dates are inclusive ISO dates. */
data class Trip(
    val id: String = "", val who: String = "", val from: String = "", val to: String = "",
    val place: String = "", val stay: String = "", val src: String = "App", val extId: String = "", val ownerUid: String = "",
) {
    val fromDay: LocalDate get() = parseDay(from) ?: LocalDate.MIN
    val toDay: LocalDate get() = (parseDay(to) ?: fromDay).let { if (it.isBefore(fromDay)) fromDay else it }
    fun covers(d: LocalDate) = !d.isBefore(fromDay) && !d.isAfter(toDay)
    fun toMap() = mapOf(
        "who" to who, "from" to from, "to" to to, "place" to place, "stay" to stay,
        "src" to src, "extId" to extId, "ownerUid" to ownerUid,
    )

    companion object {
        const val COL = "trips"
        fun from(id: String, d: Map<String, Any?>) = Trip(
            id, d.str("who"), d.str("from"), d.str("to"), d.str("place"), d.str("stay"),
            d.str("src").ifBlank { "App" }, d.str("extId"), d.str("ownerUid"),
        )
    }
}

/** Medication (kind MED, daily at [times] until [until]) or doctor appointment (kind ARZT at [at]). */
data class Health(
    val id: String = "", val kind: String = MED, val title: String = "", val person: String = "",
    val times: List<String> = emptyList(), val until: String = "", val at: Long = 0, val note: String = "",
    val given: List<String> = emptyList(),
) {
    val isMed: Boolean get() = kind == MED
    fun activeOn(d: LocalDate): Boolean = isMed && (parseDay(until)?.let { !d.isAfter(it) } ?: true)
    fun toMap() = mapOf(
        "kind" to kind, "title" to title, "person" to person, "times" to times, "until" to until,
        "at" to at, "note" to note, "given" to given,
    )

    companion object {
        const val COL = "health"
        const val MED = "MED"
        const val ARZT = "ARZT"
        fun from(id: String, d: Map<String, Any?>) = Health(
            id, d.str("kind").ifBlank { MED }, d.str("title"), d.str("person"), d.strings("times"),
            d.str("until"), d.long("at"), d.str("note"), d.strings("given"),
        )
        fun doseKey(day: LocalDate, time: String) = "${day.key()} $time"
    }
}

data class Doc(val id: String = "", val folder: String = "", val name: String = "", val url: String = "") {
    fun toMap() = mapOf("folder" to folder, "name" to name, "url" to url)

    companion object {
        const val COL = "docs"
        fun from(id: String, d: Map<String, Any?>) = Doc(id, d.str("folder"), d.str("name"), d.str("url"))
    }
}

data class Cost(val id: String = "", val name: String = "", val note: String = "", val cents: Long = 0) {
    fun toMap() = mapOf("name" to name, "note" to note, "cents" to cents)

    companion object {
        const val COL = "costs"
        fun from(id: String, d: Map<String, Any?>) = Cost(id, d.str("name"), d.str("note"), d.long("cents"))
    }
}

data class ChatMsg(
    val id: String = "", val text: String = "", val uid: String = "", val name: String = "",
    val at: Long = 0, val sys: Boolean = false,
) {
    companion object {
        const val COL = "chat"
        fun from(id: String, d: Map<String, Any?>) =
            ChatMsg(id, d.str("text"), d.str("uid"), d.str("name"), d.long("at"), d.bool("sys"))
    }
}

/** Everything shown in the app besides events. */
data class FamilyData(
    val shop: List<ShopItem> = emptyList(),
    val todos: List<Todo> = emptyList(),
    val meals: List<Meal> = emptyList(),
    val rides: List<Ride> = emptyList(),
    val trips: List<Trip> = emptyList(),
    val health: List<Health> = emptyList(),
    val docs: List<Doc> = emptyList(),
    val costs: List<Cost> = emptyList(),
    val chat: List<ChatMsg> = emptyList(),
)
