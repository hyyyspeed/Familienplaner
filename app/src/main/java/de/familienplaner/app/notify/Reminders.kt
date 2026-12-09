package de.familienplaner.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import de.familienplaner.app.data.Event
import de.familienplaner.app.data.Health
import de.familienplaner.app.data.ZONE
import de.familienplaner.app.data.Prefs
import de.familienplaner.app.data.expand
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.time.LocalDate
import java.time.LocalTime

/** Plans local reminder alarms for the next 3 days for events I take part in. */
object Reminders {
    private const val HORIZON = 3L * 86_400_000L

    fun reschedule(ctx: Context, prefs: Prefs, myUid: String?, events: List<Event>) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        // Cancel everything planned before, then plan again from the current data.
        for (key in prefs.scheduledReminders) {
            am.cancel(pending(ctx, key.toInt(), "", "", ""))
        }
        val now = System.currentTimeMillis()
        val planned = mutableSetOf<String>()
        if (myUid != null && prefs.notificationsEnabled) {
            for (e in events) {
                val mins = e.reminderMinutes ?: continue
                if (e.participants.isNotEmpty() && myUid !in e.participants) continue
                for (o in expand(e, now, now + HORIZON + mins * 60_000L)) {
                    val fireAt = o.start - mins * 60_000L
                    if (fireAt <= now || fireAt > now + HORIZON) continue
                    val code = (e.id + o.start).hashCode()
                    val whenText = if (e.allDay) "Heute ganztägig"
                    else SimpleDateFormat("EEE, HH:mm 'Uhr'", Locale.GERMANY).format(Date(o.start))
                    val text = whenText + if (e.location.isNotBlank()) " · ${e.location}" else ""
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, fireAt, pending(ctx, code, e.id, e.title, text))
                    planned += code.toString()
                }
            }
        }
        prefs.scheduledReminders = planned
    }

    /** Medication doses (at their times) and doctor appointments (one day before) of the next 3 days. */
    fun rescheduleHealth(ctx: Context, prefs: Prefs, items: List<Health>) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        for (key in prefs.scheduledHealth) am.cancel(pending(ctx, key.toInt(), "", "", ""))
        val now = System.currentTimeMillis()
        val planned = mutableSetOf<String>()
        if (prefs.notificationsEnabled && prefs.familyCode != null) {
            val today = LocalDate.now()
            for (h in items) {
                if (h.isMed) {
                    for (d in 0..2) {
                        val day = today.plusDays(d.toLong())
                        if (!h.activeOn(day)) continue
                        for (t in h.times) {
                            val lt = runCatching { LocalTime.parse(t) }.getOrNull() ?: continue
                            if (Health.doseKey(day, t) in h.given) continue
                            val at = day.atTime(lt).atZone(ZONE).toInstant().toEpochMilli()
                            if (at <= now) continue
                            val code = ("med" + h.id + day + t).hashCode()
                            val who = if (h.person.isNotBlank()) h.person + " · " else ""
                            am.setAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP, at,
                                pending(ctx, code, "", "Medikament: " + h.title, who + t + " Uhr" + if (h.note.isNotBlank()) " · " + h.note else ""),
                            )
                            planned += code.toString()
                        }
                    }
                } else {
                    val fireAt = h.at - 86_400_000L
                    if (fireAt <= now || fireAt > now + HORIZON) continue
                    val code = ("arzt" + h.id + h.at).hashCode()
                    val whenText = SimpleDateFormat("'Morgen,' EEE, HH:mm 'Uhr'", Locale.GERMANY).format(Date(h.at))
                    am.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, fireAt,
                        pending(ctx, code, "", h.title, whenText + if (h.person.isNotBlank()) " · " + h.person else ""),
                    )
                    planned += code.toString()
                }
            }
        }
        prefs.scheduledHealth = planned
    }

    private fun pending(ctx: Context, code: Int, eventId: String, title: String, text: String): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java).apply {
            putExtra("eventId", eventId)
            putExtra("title", title)
            putExtra("text", text)
        }
        return PendingIntent.getBroadcast(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}
