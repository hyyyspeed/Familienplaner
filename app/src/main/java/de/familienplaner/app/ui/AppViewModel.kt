package de.familienplaner.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.familienplaner.app.FamilyApp
import de.familienplaner.app.data.Activity
import de.familienplaner.app.data.Event
import de.familienplaner.app.data.Family
import de.familienplaner.app.notify.Notifier
import de.familienplaner.app.notify.Reminders
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed interface Screen {
    data object Onboarding : Screen
    data object Home : Screen
    data class Detail(val eventId: String) : Screen
    data class Edit(val eventId: String?, val date: LocalDate?) : Screen
    data object Settings : Screen
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val fam = app as FamilyApp
    val prefs = fam.prefs
    val repo = fam.repo

    var screen by mutableStateOf<Screen>(if (prefs.familyCode == null) Screen.Onboarding else Screen.Home)
        private set
    private val backStack = ArrayDeque<Screen>()

    var family by mutableStateOf<Family?>(null)
        private set
    var events by mutableStateOf<List<Event>>(emptyList())
        private set
    var activity by mutableStateOf<List<Activity>>(emptyList())
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)

    var homeTab by mutableStateOf(0)
    var selectedDay by mutableStateOf(LocalDate.now())

    val myUid: String? get() = repo.uid

    private var jobs = listOf<Job>()

    init {
        if (prefs.familyCode != null) startListening()
    }

    fun navigate(s: Screen) {
        backStack.addLast(screen)
        screen = s
    }

    /** Returns false when there is nothing to go back to. */
    fun back(): Boolean {
        val prev = backStack.removeLastOrNull() ?: return false
        screen = prev
        return true
    }

    private fun resetTo(s: Screen) {
        backStack.clear()
        screen = s
    }

    fun openEventFromNotification(eventId: String?) {
        if (eventId.isNullOrBlank() || prefs.familyCode == null) return
        resetTo(Screen.Home)
        navigate(Screen.Detail(eventId))
    }

    private fun startListening() {
        val code = prefs.familyCode ?: return
        jobs.forEach { it.cancel() }
        jobs = listOf(
            viewModelScope.launch {
                runCatching { repo.ensureSignedIn() }
                repo.familyFlow(code).collect { family = it }
            },
            viewModelScope.launch {
                runCatching { repo.ensureSignedIn() }
                repo.eventsFlow(code).collect {
                    events = it
                    Reminders.reschedule(getApplication(), prefs, repo.uid, it)
                }
            },
            viewModelScope.launch {
                runCatching { repo.ensureSignedIn() }
                repo.activityFlow(code).collect { list ->
                    activity = list
                    notifyNew(list)
                }
            },
        )
    }

    private fun notifyNew(list: List<Activity>) {
        val since = prefs.lastSeenActivity
        val me = repo.uid
        val fresh = list.filter { it.at > since }
        if (fresh.isEmpty()) return
        if (prefs.notificationsEnabled) {
            fresh.filter { it.actorUid != me }.sortedBy { it.at }.forEach { Notifier.showActivity(getApplication(), it) }
        }
        prefs.lastSeenActivity = fresh.maxOf { it.at }
    }

    fun createFamily(name: String, color: Long, familyName: String) = runBusy {
        prefs.myName = name.trim()
        prefs.myColor = color
        repo.createFamily(familyName.trim().ifBlank { "Unsere Familie" })
        startListening()
        resetTo(Screen.Home)
    }

    fun joinFamily(name: String, color: Long, code: String) = runBusy {
        prefs.myName = name.trim()
        prefs.myColor = color
        repo.joinFamily(code)
        startListening()
        resetTo(Screen.Home)
    }

    fun updateMe(name: String, color: Long) = runBusy { repo.updateMe(name.trim(), color) }

    fun setNotifications(on: Boolean) {
        prefs.notificationsEnabled = on
        Reminders.reschedule(getApplication(), prefs, repo.uid, events)
    }

    fun leaveFamily() {
        jobs.forEach { it.cancel() }
        prefs.familyCode = null
        family = null; events = emptyList(); activity = emptyList()
        Reminders.reschedule(getApplication(), prefs, null, emptyList())
        resetTo(Screen.Onboarding)
    }

    fun save(edited: Event, old: Event?) {
        val code = prefs.familyCode ?: return
        try {
            val id = repo.saveEvent(code, edited, old)
            back()
            if (old == null) navigate(Screen.Detail(id))
        } catch (e: Exception) {
            error = e.message ?: "Speichern fehlgeschlagen"
        }
    }

    fun delete(e: Event) {
        val code = prefs.familyCode ?: return
        repo.deleteEvent(code, e)
        resetTo(Screen.Home)
    }

    fun toggleSubtask(e: Event, subtaskId: String) {
        val code = prefs.familyCode ?: return
        repo.toggleSubtask(code, e, subtaskId)
    }

    private fun runBusy(block: suspend () -> Unit) {
        viewModelScope.launch {
            busy = true
            error = null
            try {
                block()
            } catch (e: Exception) {
                error = e.message ?: "Etwas ist schiefgelaufen. Bitte Internetverbindung prüfen."
            } finally {
                busy = false
            }
        }
    }
}
