package de.familienplaner.app.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Reads calendars synced to the phone (the Outlook app can sync its calendars there).
 * Entries of the chosen calendar become „Unterwegs“ trips in the family calendar.
 */
object DeviceCalendar {
    data class Cal(val id: Long, val name: String, val account: String)
    data class Entry(val extId: String, val title: String, val location: String, val from: LocalDate, val to: LocalDate)

    fun allowed(ctx: Context) =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun calendars(ctx: Context): List<Cal> {
        if (!allowed(ctx)) return emptyList()
        val out = mutableListOf<Cal>()
        val proj = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
        )
        runCatching {
            ctx.contentResolver.query(CalendarContract.Calendars.CONTENT_URI, proj, null, null, null)?.use { c ->
                while (c.moveToNext()) out += Cal(c.getLong(0), c.getString(1) ?: "Kalender", c.getString(2) ?: "")
            }
        }
        return out.sortedWith(compareBy({ it.account }, { it.name }))
    }

    /** Entries of the next 60 days (and the last 7). */
    fun entries(ctx: Context, calendarId: Long): List<Entry> {
        if (!allowed(ctx) || calendarId < 0) return emptyList()
        val now = System.currentTimeMillis()
        val b = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(b, now - 7L * 86_400_000L)
        ContentUris.appendId(b, now + 60L * 86_400_000L)
        val proj = arrayOf(
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.ALL_DAY,
        )
        val out = mutableListOf<Entry>()
        runCatching {
            ctx.contentResolver.query(
                b.build(), proj, "${CalendarContract.Instances.CALENDAR_ID} = ?", arrayOf(calendarId.toString()), null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val begin = c.getLong(1)
                    val end = c.getLong(2)
                    val allDay = c.getInt(5) == 1
                    // All-day entries are stored in UTC with an exclusive end.
                    val from: LocalDate
                    val to: LocalDate
                    if (allDay) {
                        from = Instant.ofEpochMilli(begin).atZone(ZoneOffset.UTC).toLocalDate()
                        to = Instant.ofEpochMilli(end).atZone(ZoneOffset.UTC).toLocalDate().minusDays(1)
                    } else {
                        from = Instant.ofEpochMilli(begin).atZone(ZONE).toLocalDate()
                        to = Instant.ofEpochMilli((end - 1).coerceAtLeast(begin)).atZone(ZONE).toLocalDate()
                    }
                    out += Entry(
                        extId = "ol-${c.getLong(0)}-$begin",
                        title = c.getString(3) ?: "",
                        location = c.getString(4) ?: "",
                        from = from,
                        to = if (to.isBefore(from)) from else to,
                    )
                }
            }
        }
        return out
    }
}
