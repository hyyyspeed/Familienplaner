package de.familienplaner.app.data

import android.content.Context
import android.content.SharedPreferences

class Prefs(context: Context) {
    private val sp: SharedPreferences = context.getSharedPreferences("familienplaner", Context.MODE_PRIVATE)

    var familyCode: String?
        get() = sp.getString("familyCode", null)
        set(v) = sp.edit().putString("familyCode", v).apply()

    var myName: String
        get() = sp.getString("myName", "") ?: ""
        set(v) = sp.edit().putString("myName", v).apply()

    var myColor: Long
        get() = sp.getLong("myColor", MEMBER_COLORS[0])
        set(v) = sp.edit().putLong("myColor", v).apply()

    /** Timestamp of the newest activity entry the user has already been notified about. */
    var lastSeenActivity: Long
        get() = sp.getLong("lastSeenActivity", 0)
        set(v) = sp.edit().putLong("lastSeenActivity", v).apply()

    var notificationsEnabled: Boolean
        get() = sp.getBoolean("notificationsEnabled", true)
        set(v) = sp.edit().putBoolean("notificationsEnabled", v).apply()

    var scheduledReminders: Set<String>
        get() = sp.getStringSet("scheduledReminders", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("scheduledReminders", v).apply()

    var lastSeenChat: Long
        get() = sp.getLong("lastSeenChat", System.currentTimeMillis())
        set(v) = sp.edit().putLong("lastSeenChat", v).apply()

    /** Device calendar (e.g. Outlook „Unterwegs“) whose entries are copied into the family calendar as trips. */
    var outlookCalendarId: Long
        get() = sp.getLong("outlookCalendarId", -1)
        set(v) = sp.edit().putLong("outlookCalendarId", v).apply()

    var outlookCalendarName: String
        get() = sp.getString("outlookCalendarName", "") ?: ""
        set(v) = sp.edit().putString("outlookCalendarName", v).apply()

    var scheduledHealth: Set<String>
        get() = sp.getStringSet("scheduledHealth", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("scheduledHealth", v).apply()
}
