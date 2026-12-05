package de.familienplaner.app

import android.app.Application
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import de.familienplaner.app.data.Prefs
import de.familienplaner.app.data.Repo
import de.familienplaner.app.notify.Notifier
import de.familienplaner.app.notify.SyncWorker

class FamilyApp : Application() {
    lateinit var prefs: Prefs
        private set
    lateinit var repo: Repo
        private set

    override fun onCreate() {
        super.onCreate()
        FirebaseFirestore.getInstance().firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
            .build()
        prefs = Prefs(this)
        repo = Repo(prefs)
        Notifier.createChannels(this)
        SyncWorker.schedule(this)
    }
}
