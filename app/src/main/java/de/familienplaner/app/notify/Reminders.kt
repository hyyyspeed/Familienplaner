package de.familienplaner.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import de.familienplaner.app.data.Event
import de.familienplaner.app.data.Prefs
import de.familienplaner.app.data.expand
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    private fun pending(ctx: Context, code: Int, eventId: String, title: String, text: String): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java).apply {
            putExtra("eventId", eventId)
            putExtra("title", title)
            putExtra("text", text)
        }
        return PendingIntent.getBroadcast(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }
}
