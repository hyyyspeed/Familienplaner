package de.familienplaner.app.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import de.familienplaner.app.R
import de.familienplaner.app.data.Activity
import de.familienplaner.app.data.ChatMsg
import de.familienplaner.app.ui.MainActivity

object Notifier {
    const val CH_CHANGES = "changes"
    const val CH_REMINDERS = "reminders"
    const val EXTRA_EVENT_ID = "eventId"
    const val EXTRA_CHAT = "openChat"
    const val CH_CHAT = "chat"

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_CHANGES, "Änderungen der Familie", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Wenn jemand einen Termin einträgt, ändert oder löscht"
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_CHAT, "Familien-Chat", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Neue Nachrichten und Hinweise im Familien-Chat"
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_REMINDERS, "Termin-Erinnerungen", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Erinnerung vor Beginn eines Termins"
            }
        )
    }

    private fun canPost(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun openIntent(ctx: Context, eventId: String?, requestCode: Int): PendingIntent {
        val i = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!eventId.isNullOrBlank()) putExtra(EXTRA_EVENT_ID, eventId)
        }
        return PendingIntent.getActivity(ctx, requestCode, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun showActivity(ctx: Context, a: Activity) {
        if (!canPost(ctx)) return
        val id = a.id.hashCode()
        val n = NotificationCompat.Builder(ctx, CH_CHANGES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(a.sentence())
            .setContentText(a.details.ifBlank { "Tippen zum Ansehen" })
            .setStyle(NotificationCompat.BigTextStyle().bigText(a.details.ifBlank { "Tippen zum Ansehen" }))
            .setContentIntent(openIntent(ctx, if (a.type == "DELETED") null else a.eventId, id))
            .setAutoCancel(true)
            .setGroup("changes")
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(id, n)
        } catch (_: SecurityException) {
        }
    }

    fun showChat(ctx: Context, m: ChatMsg) {
        if (!canPost(ctx)) return
        val id = m.id.hashCode()
        val i = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_CHAT, true)
        }
        val pi = PendingIntent.getActivity(ctx, id, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(ctx, CH_CHAT)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (m.sys) "Familien-Hinweis" else m.name.ifBlank { "Familien-Chat" })
            .setContentText(m.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(m.text))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setGroup("chat")
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(id, n)
        } catch (_: SecurityException) {
        }
    }

    fun showReminder(ctx: Context, eventId: String, title: String, text: String) {
        if (!canPost(ctx)) return
        val id = (eventId + text).hashCode()
        val n = NotificationCompat.Builder(ctx, CH_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openIntent(ctx, eventId, id))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(id, n)
        } catch (_: SecurityException) {
        }
    }
}
