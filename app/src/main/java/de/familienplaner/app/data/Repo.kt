package de.familienplaner.app.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Repo(private val prefs: Prefs) {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    val uid: String? get() = auth.currentUser?.uid

    suspend fun ensureSignedIn(): String {
        auth.currentUser?.let { return it.uid }
        val res = auth.signInAnonymously().await()
        return res.user?.uid ?: error("Anmeldung fehlgeschlagen")
    }

    private fun family(code: String) = db.collection("families").document(code)

    suspend fun createFamily(familyName: String): String {
        val me = ensureSignedIn()
        val code = newCode()
        family(code).set(
            mapOf(
                "name" to familyName,
                "members" to listOf(me),
                "memberInfo" to mapOf(me to mapOf("name" to prefs.myName, "color" to prefs.myColor)),
                "createdAt" to Timestamp.now(),
            )
        ).await()
        prefs.familyCode = code
        prefs.lastSeenActivity = System.currentTimeMillis()
        return code
    }

    suspend fun joinFamily(rawCode: String) {
        val me = ensureSignedIn()
        val code = normalizeCode(rawCode)
        if (code.length != 10) throw IllegalArgumentException("Der Code hat 10 Zeichen.")
        val snap = try {
            family(code).get().await()
        } catch (e: Exception) {
            throw IllegalStateException("Familie nicht gefunden. Bitte Code und Internetverbindung prüfen.")
        }
        if (!snap.exists()) throw IllegalStateException("Familie mit diesem Code nicht gefunden.")
        val members = (snap.get("members") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
        if (me !in members) {
            family(code).update(
                mapOf(
                    "members" to FieldValue.arrayUnion(me),
                    "memberInfo.$me" to mapOf("name" to prefs.myName, "color" to prefs.myColor),
                )
            ).await()
        }
        prefs.familyCode = code
        prefs.lastSeenActivity = System.currentTimeMillis()
        logActivity(code, "JOINED", "", "", "")
    }

    suspend fun updateMe(name: String, color: Long) {
        prefs.myName = name
        prefs.myColor = color
        val code = prefs.familyCode ?: return
        val me = ensureSignedIn()
        family(code).update("memberInfo.$me", mapOf("name" to name, "color" to color)).await()
    }

    fun familyFlow(code: String): Flow<Family?> = callbackFlow {
        val reg = family(code).addSnapshotListener { snap, _ ->
            if (snap == null || !snap.exists()) {
                trySend(null); return@addSnapshotListener
            }
            val info = snap.get("memberInfo") as? Map<*, *> ?: emptyMap<String, Any>()
            val ids = (snap.get("members") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
            val members = ids.mapIndexed { i, id ->
                val m = info[id] as? Map<*, *>
                Member(
                    uid = id,
                    name = m?.get("name") as? String ?: "Mitglied ${i + 1}",
                    color = (m?.get("color") as? Number)?.toLong() ?: MEMBER_COLORS[i % MEMBER_COLORS.size],
                )
            }
            trySend(Family(code, snap.getString("name") ?: "Familie", members))
        }
        awaitClose { reg.remove() }
    }

    fun eventsFlow(code: String): Flow<List<Event>> = callbackFlow {
        val reg = family(code).collection("events").addSnapshotListener { snap, _ ->
            if (snap != null) trySend(snap.documents.map { Event.from(it.id, it.data ?: emptyMap()) })
        }
        awaitClose { reg.remove() }
    }

    fun activityFlow(code: String): Flow<List<Activity>> = callbackFlow {
        val reg = family(code).collection("activity")
            .orderBy("at", Query.Direction.DESCENDING).limit(150)
            .addSnapshotListener { snap, _ ->
                if (snap != null) trySend(snap.documents.map { Activity.from(it.id, it.data ?: emptyMap()) })
            }
        awaitClose { reg.remove() }
    }

    suspend fun fetchEvents(code: String): List<Event> =
        family(code).collection("events").get().await().documents.map { Event.from(it.id, it.data ?: emptyMap()) }

    suspend fun fetchActivitySince(code: String, since: Long): List<Activity> =
        family(code).collection("activity")
            .whereGreaterThan("at", Timestamp(Date(since)))
            .orderBy("at", Query.Direction.ASCENDING).limit(30)
            .get().await().documents.map { Activity.from(it.id, it.data ?: emptyMap()) }

    /** Creates or updates an event and writes an activity entry describing the change. */
    fun saveEvent(code: String, edited: Event, old: Event?): String {
        val me = uid ?: error("Nicht angemeldet")
        val now = System.currentTimeMillis()
        val col = family(code).collection("events")
        val ref = if (old == null || edited.id.isBlank()) col.document() else col.document(edited.id)
        val toSave = edited.copy(
            id = ref.id,
            createdBy = old?.createdBy ?: me,
            createdByName = old?.createdByName ?: prefs.myName,
            createdAt = old?.createdAt ?: now,
            updatedBy = me,
            updatedByName = prefs.myName,
            updatedAt = now,
        )
        val batch = db.batch()
        batch.set(ref, toSave.toMap())
        val act = family(code).collection("activity").document()
        batch.set(act, activityMap(if (old == null) "CREATED" else "UPDATED", ref.id, toSave.title, describeChanges(old, toSave)))
        batch.commit() // offline-safe: completes when synced, local cache updates immediately
        return ref.id
    }

    fun deleteEvent(code: String, event: Event) {
        val batch = db.batch()
        batch.delete(family(code).collection("events").document(event.id))
        batch.set(family(code).collection("activity").document(), activityMap("DELETED", event.id, event.title, ""))
        batch.commit()
    }

    fun toggleSubtask(code: String, event: Event, subtaskId: String) {
        val me = uid ?: return
        var nowDone = false
        var text = ""
        val list = event.subtasks.map {
            if (it.id == subtaskId) {
                nowDone = !it.done; text = it.text
                it.copy(done = nowDone, doneBy = if (nowDone) prefs.myName else null)
            } else it
        }
        val batch = db.batch()
        batch.update(
            family(code).collection("events").document(event.id),
            mapOf(
                "subtasks" to list.map { it.toMap() },
                "updatedBy" to me, "updatedByName" to prefs.myName, "updatedAt" to Timestamp.now(),
            )
        )
        batch.set(
            family(code).collection("activity").document(),
            activityMap(if (nowDone) "SUBTASK_DONE" else "SUBTASK_UNDONE", event.id, event.title, text)
        )
        batch.commit()
    }

    private fun logActivity(code: String, type: String, eventId: String, title: String, details: String) {
        family(code).collection("activity").document().set(activityMap(type, eventId, title, details))
    }

    private fun activityMap(type: String, eventId: String, title: String, details: String) = mapOf(
        "type" to type,
        "eventId" to eventId,
        "eventTitle" to title,
        "actorUid" to (uid ?: ""),
        "actorName" to prefs.myName,
        "details" to details,
        "at" to Timestamp.now(),
    )

    companion object {
        private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

        fun newCode(): String {
            val r = SecureRandom()
            return (1..10).map { ALPHABET[r.nextInt(ALPHABET.length)] }.joinToString("")
        }

        fun normalizeCode(raw: String) = raw.uppercase().filter { it.isLetterOrDigit() }

        fun prettyCode(code: String) = if (code.length == 10) code.substring(0, 5) + "-" + code.substring(5) else code

        fun describeChanges(old: Event?, new: Event): String {
            if (old == null) {
                val f = SimpleDateFormat(if (new.allDay) "EEE, dd.MM.yyyy" else "EEE, dd.MM.yyyy 'um' HH:mm", Locale.GERMANY)
                return f.format(Date(new.start))
            }
            val parts = mutableListOf<String>()
            if (old.title != new.title) parts += "Titel"
            if (old.start != new.start || old.end != new.end || old.allDay != new.allDay) parts += "Zeit"
            if (old.location != new.location) parts += "Ort"
            if (old.notes != new.notes) parts += "Notizen"
            if (old.participants.toSet() != new.participants.toSet()) parts += "Teilnehmer"
            if (old.subtasks != new.subtasks) parts += "Unterpunkte"
            if (old.recurrence != new.recurrence) parts += "Wiederholung"
            if (old.reminderMinutes != new.reminderMinutes) parts += "Erinnerung"
            return if (parts.isEmpty()) "" else parts.joinToString(", ") + " geändert"
        }
    }
}
