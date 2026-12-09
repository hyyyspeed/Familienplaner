package de.familienplaner.app

import android.app.Application
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import de.familienplaner.app.data.Prefs
import de.familienplaner.app.data.Repo
import de.familienplaner.app.notify.Notifier
import de.familienplaner.app.notify.SyncWorker

open class FamilyApp : Application() {
    /** Tests switch off Firebase and background work. */
    protected open val startServices: Boolean = true

    lateinit var prefs: Prefs
        private set
    lateinit var repo: Repo
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        repo = Repo(prefs)
        if (!startServices) return
        FirebaseFirestore.getInstance().firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
            .build()
        Notifier.createChannels(this)
        SyncWorker.schedule(this)
    }
}
