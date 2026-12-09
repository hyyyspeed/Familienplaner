package de.familienplaner.app.notify

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import de.familienplaner.app.FamilyApp
import de.familienplaner.app.data.Health
import java.util.concurrent.TimeUnit

/** Runs about every 15 minutes: notifies about changes by others and refreshes reminders. */
class SyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as FamilyApp
        val prefs = app.prefs
        val repo = app.repo
        val code = prefs.familyCode ?: return Result.success()
        return try {
            val me = repo.ensureSignedIn()
            val since = prefs.lastSeenActivity
            val news = repo.fetchActivitySince(code, since)
            var newest = since
            for (a in news) {
                if (a.at > newest) newest = a.at
                if (a.actorUid != me && prefs.notificationsEnabled) Notifier.showActivity(applicationContext, a)
            }
            prefs.lastSeenActivity = newest
            val chatSince = prefs.lastSeenChat
            var newestChat = chatSince
            for (m in repo.fetchChatSince(code, chatSince)) {
                if (m.at > newestChat) newestChat = m.at
                if (m.uid != me && prefs.notificationsEnabled) Notifier.showChat(applicationContext, m)
            }
            prefs.lastSeenChat = newestChat
            Reminders.reschedule(applicationContext, prefs, me, repo.fetchEvents(code))
            Reminders.rescheduleHealth(applicationContext, prefs, repo.fetchList(code, Health.COL, Health.Companion::from))
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        private val net = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        fun schedule(ctx: Context) {
            val req = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES).setConstraints(net).build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("sync", ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun runOnce(ctx: Context) {
            WorkManager.getInstance(ctx).enqueue(OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(net).build())
        }
    }
}
