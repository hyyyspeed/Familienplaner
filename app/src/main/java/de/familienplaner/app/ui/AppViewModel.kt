package de.familienplaner.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.familienplaner.app.FamilyApp
import de.familienplaner.app.data.Activity
import de.familienplaner.app.data.ChatMsg
import de.familienplaner.app.data.Cost
import de.familienplaner.app.data.DeviceCalendar
import de.familienplaner.app.data.Doc
import de.familienplaner.app.data.Event
import de.familienplaner.app.data.Family
import de.familienplaner.app.data.FamilyData
import de.familienplaner.app.data.Health
import de.familienplaner.app.data.Meal
import de.familienplaner.app.data.Ride
import de.familienplaner.app.data.ShopItem
import de.familienplaner.app.data.Todo
import de.familienplaner.app.data.Trip
import de.familienplaner.app.data.key
import de.familienplaner.app.notify.Notifier
import de.familienplaner.app.notify.Reminders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

sealed interface Screen {
    data object Onboarding : Screen
    data object Home : Screen
    data class Detail(val eventId: String) : Screen
    data class Edit(val eventId: String?, val date: LocalDate?) : Screen
    data object Settings : Screen
}

/** Bottom-sheet windows of the main screen. */
sealed interface Sheet {
    data object Add : Sheet
    data class TripForm(val trip: Trip?) : Sheet
    data class RideForm(val ride: Ride?) : Sheet
    data class HealthForm(val item: Health?, val kind: String) : Sheet
    data class DocForm(val doc: Doc?) : Sheet
    data class CostForm(val cost: Cost?) : Sheet
    data class TodoForm(val todo: Todo?) : Sheet
    data class MealForm(val day: LocalDate, val meal: Meal?) : Sheet
    data object OutlookPicker : Sheet
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val fam = app as FamilyApp
    val prefs = fam.prefs
    val repo = fam.repo

    var screen by mutableStateOf<Screen>(if (prefs.familyCode == null) Screen.Onboarding else Screen.Home)
        private set
    private val backStack = ArrayDeque<Screen>()

    var family by mutableStateOf<Family?>(null)
        internal set
    var events by mutableStateOf<List<Event>>(emptyList())
        internal set
    var activity by mutableStateOf<List<Activity>>(emptyList())
        internal set
    var data by mutableStateOf(FamilyData())
        internal set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)

    // Main screen state
    var tab by mutableStateOf(Tab.HEUTE)
    var listSeg by mutableStateOf(0)
    var openPanels by mutableStateOf(setOf("termine", "fahrt", "unterwegs", "wfahrt"))
    var sheet by mutableStateOf<Sheet?>(null)
    var selectedDay by mutableStateOf(LocalDate.now())
    var weekStart by mutableStateOf(LocalDate.now())
    var mealsJustAdded by mutableStateOf(0)
    var outlookOn by mutableStateOf(prefs.outlookCalendarId >= 0)
        private set

    val myUid: String? get() = repo.uid
    val myName: String get() = family?.member(myUid)?.name ?: prefs.myName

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
        if (sheet != null) {
            sheet = null; return true
        }
        val prev = backStack.removeLastOrNull()
        if (prev == null) {
            if (screen == Screen.Home && tab != Tab.HEUTE) {
                tab = Tab.HEUTE; return true
            }
            return false
        }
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

    fun openChatFromNotification() {
        if (prefs.familyCode == null) return
        resetTo(Screen.Home)
        tab = Tab.CHAT
    }

    fun go(t: Tab) {
        sheet = null
        tab = t
    }

    fun togglePanel(key: String) {
        openPanels = if (key in openPanels) openPanels - key else openPanels + key
    }

    fun setPanels(keys: List<String>, open: Boolean) {
        openPanels = if (open) openPanels + keys else openPanels - keys.toSet()
    }

    fun showDay(d: LocalDate) {
        selectedDay = d
        if (d.isBefore(weekStart) || !d.isBefore(weekStart.plusDays(7))) weekStart = d
        go(Tab.KALENDER)
    }

    private fun <T> listen(col: String, parse: (String, Map<String, Any?>) -> T, apply: (List<T>) -> Unit): Job {
        val code = prefs.familyCode!!
        return viewModelScope.launch {
            runCatching { repo.ensureSignedIn() }
            repo.listFlow(code, col, parse).collect { apply(it) }
        }
    }

    private fun startListening() {
        val code = prefs.familyCode ?: return
        jobs.forEach { it.cancel() }
        jobs = listOf(
            viewModelScope.launch {
                runCatching { repo.ensureSignedIn() }
                repo.familyFlow(code).collect {
                    family = it
                    syncOutlook()
                }
            },
            viewModelScope.launch {
                runCatching { repo.ensureSignedIn() }
                repo.eventsFlow(code).collect {
                    events = it
                    reschedule()
                }
            },
            viewModelScope.launch {
                runCatching { repo.ensureSignedIn() }
                repo.activityFlow(code).collect { list ->
                    activity = list
                    notifyNew(list)
                }
            },
            listen(ShopItem.COL, ShopItem.Companion::from) { data = data.copy(shop = it) },
            listen(Todo.COL, Todo.Companion::from) { data = data.copy(todos = it) },
            listen(Meal.COL, Meal.Companion::from) { data = data.copy(meals = it) },
            listen(Ride.COL, Ride.Companion::from) { data = data.copy(rides = it) },
            listen(Trip.COL, Trip.Companion::from) { data = data.copy(trips = it) },
            listen(Health.COL, Health.Companion::from) {
                data = data.copy(health = it)
                reschedule()
            },
            listen(Doc.COL, Doc.Companion::from) { data = data.copy(docs = it) },
            listen(Cost.COL, Cost.Companion::from) { data = data.copy(costs = it) },
            listen(ChatMsg.COL, ChatMsg.Companion::from) {
                data = data.copy(chat = it.sortedBy { m -> m.at })
                notifyChat(it)
            },
        )
    }

    private fun reschedule() {
        Reminders.reschedule(getApplication(), prefs, repo.uid, events)
        Reminders.rescheduleHealth(getApplication(), prefs, data.health)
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

    private fun notifyChat(list: List<ChatMsg>) {
        val since = prefs.lastSeenChat
        val fresh = list.filter { it.at > since }
        if (fresh.isEmpty()) return
        if (prefs.notificationsEnabled) {
            fresh.filter { it.uid != repo.uid }.sortedBy { it.at }.forEach { Notifier.showChat(getApplication(), it) }
        }
        prefs.lastSeenChat = fresh.maxOf { it.at }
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

    fun setKids(kids: List<String>) = runBusy {
        val code = prefs.familyCode ?: return@runBusy
        repo.setKids(code, kids.map { it.trim() }.filter { it.isNotEmpty() }.distinct())
    }

    fun setNotifications(on: Boolean) {
        prefs.notificationsEnabled = on
        reschedule()
    }

    fun leaveFamily() {
        jobs.forEach { it.cancel() }
        prefs.familyCode = null
        family = null; events = emptyList(); activity = emptyList(); data = FamilyData()
        Reminders.reschedule(getApplication(), prefs, null, emptyList())
        Reminders.rescheduleHealth(getApplication(), prefs, emptyList())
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

    // ---- Family data -------------------------------------------------------------------------

    private inline fun withCode(block: (String) -> Unit) {
        val code = prefs.familyCode ?: return
        try {
            block(code)
        } catch (e: Exception) {
            error = e.message ?: "Speichern fehlgeschlagen"
        }
    }

    private fun hint(code: String, text: String) = repo.sendChat(code, text, sys = true)

    fun addShop(text: String, note: String = "") = withCode {
        if (text.isBlank()) return@withCode
        repo.put(it, ShopItem.COL, "", ShopItem(text = text.trim(), note = note.trim(), createdAt = System.currentTimeMillis()).toMap())
    }

    fun toggleShop(i: ShopItem) = withCode { repo.patch(it, ShopItem.COL, i.id, mapOf("done" to !i.done)) }

    fun clearDoneShop() = withCode { code -> data.shop.filter { it.done }.forEach { repo.remove(code, ShopItem.COL, it.id) } }

    fun saveTodo(t: Todo) = withCode {
        repo.put(it, Todo.COL, t.id, t.copy(createdAt = t.createdAt.takeIf { c -> c > 0 } ?: System.currentTimeMillis()).toMap())
    }

    fun toggleTodo(t: Todo) = withCode { repo.patch(it, Todo.COL, t.id, mapOf("done" to !t.done)) }

    fun deleteTodo(t: Todo) = withCode { repo.remove(it, Todo.COL, t.id) }

    fun saveMeal(day: LocalDate, dish: String, missing: List<String>) = withCode {
        val old = data.meals.firstOrNull { m -> m.id == day.key() }
        if (dish.isBlank() && missing.isEmpty()) {
            repo.remove(it, Meal.COL, day.key())
        } else {
            val same = old != null && old.missing == missing
            repo.put(it, Meal.COL, day.key(), Meal(day.key(), dish.trim(), missing, added = same && old!!.added).toMap())
        }
    }

    /** Puts every missing ingredient of the coming week on the shopping list. */
    fun addMissingToShop(days: List<LocalDate>) = withCode { code ->
        val keys = days.map { it.key() }.toSet()
        val meals = data.meals.filter { it.id in keys && !it.added && it.missing.isNotEmpty() }
        var n = 0
        val now = System.currentTimeMillis()
        meals.forEach { m ->
            val day = m.day
            val label = m.dish.ifBlank { "Essensplan" } + (day?.let { d -> ", " + WEEKDAY_SHORT[d.dayOfWeek.value - 1] } ?: "")
            m.missing.forEach { t ->
                repo.put(code, ShopItem.COL, "", ShopItem(text = t, note = label, fromMeal = true, createdAt = now + n).toMap())
                n++
            }
            repo.patch(code, Meal.COL, m.id, mapOf("added" to true))
        }
        mealsJustAdded = n
        if (n > 0) hint(code, "$n ${if (n == 1) "Zutat" else "Zutaten"} aus dem Essensplan auf der Einkaufsliste")
    }

    fun saveRide(r: Ride) = withCode { repo.put(it, Ride.COL, r.id, r.toMap()) }

    fun deleteRide(r: Ride) = withCode { repo.remove(it, Ride.COL, r.id) }

    fun takeRide(r: Ride, who: String = myName) = withCode {
        repo.patch(it, Ride.COL, r.id, mapOf("driver" to who))
        val d = r.day
        val dayText = if (d == LocalDate.now()) "" else ", " + WEEKDAY_SHORT[d.dayOfWeek.value - 1] + " " + d.dayOfMonth + "."
        hint(it, "$who übernimmt „${r.title}, ${r.start.time()}“$dayText")
    }

    fun saveTrip(t: Trip) = withCode {
        val isNew = t.id.isBlank()
        repo.put(it, Trip.COL, t.id, t.copy(ownerUid = t.ownerUid.ifBlank { myUid ?: "" }).toMap())
        if (isNew) hint(it, "${t.who} unterwegs ${tripRange(t)} steht im Kalender")
    }

    fun deleteTrip(t: Trip) = withCode { repo.remove(it, Trip.COL, t.id) }

    fun saveHealth(h: Health) = withCode { repo.put(it, Health.COL, h.id, h.toMap()) }

    fun deleteHealth(h: Health) = withCode { repo.remove(it, Health.COL, h.id) }

    fun markGiven(h: Health, day: LocalDate, time: String) = withCode {
        val k = Health.doseKey(day, time)
        val keep = h.given.filter { g -> g >= day.minusDays(14).key() } + k
        repo.patch(it, Health.COL, h.id, mapOf("given" to keep.distinct()))
    }

    fun saveDoc(d: Doc) = withCode { repo.put(it, Doc.COL, d.id, d.toMap()) }

    fun deleteDoc(d: Doc) = withCode { repo.remove(it, Doc.COL, d.id) }

    fun saveCost(c: Cost) = withCode { repo.put(it, Cost.COL, c.id, c.toMap()) }

    fun deleteCost(c: Cost) = withCode { repo.remove(it, Cost.COL, c.id) }

    fun sendChat(text: String) = withCode { if (text.isNotBlank()) repo.sendChat(it, text.trim()) }

    // ---- Outlook („Unterwegs“ calendar on the phone) -------------------------------------------

    fun chooseOutlookCalendar(cal: DeviceCalendar.Cal) {
        prefs.outlookCalendarId = cal.id
        prefs.outlookCalendarName = cal.name
        outlookOn = true
        sheet = null
        syncOutlook()
    }

    fun outlookOff() = withCode { code ->
        prefs.outlookCalendarId = -1
        outlookOn = false
        val me = myUid
        data.trips.filter { it.src == "Outlook" && it.ownerUid == me }.forEach { repo.remove(code, Trip.COL, it.id) }
    }

    /** Copies the chosen phone calendar into the family calendar as trips of mine. */
    fun syncOutlook() {
        val calId = prefs.outlookCalendarId
        val code = prefs.familyCode ?: return
        if (calId < 0 || family == null) return
        viewModelScope.launch {
            val entries = withContext(Dispatchers.IO) { DeviceCalendar.entries(getApplication(), calId) }
            if (!DeviceCalendar.allowed(getApplication())) return@launch
            val me = myUid ?: return@launch
            val mine = data.trips.filter { it.src == "Outlook" && it.ownerUid == me }
            val byExt = mine.associateBy { it.extId }
            val seen = mutableSetOf<String>()
            entries.forEach { e ->
                seen += e.extId
                val t = Trip(
                    id = byExt[e.extId]?.id ?: "${me}_${e.extId}", who = myName, from = e.from.key(), to = e.to.key(),
                    place = e.location.ifBlank { e.title }.ifBlank { "unterwegs" },
                    stay = if (e.to.isAfter(e.from)) e.title.takeIf { e.location.isNotBlank() } ?: "" else "",
                    src = "Outlook", extId = e.extId, ownerUid = me,
                )
                if (byExt[e.extId]?.copy(id = "") != t.copy(id = "")) repo.put(code, Trip.COL, t.id, t.toMap())
            }
            mine.filter { it.extId !in seen }.forEach { repo.remove(code, Trip.COL, it.id) }
        }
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

enum class Tab { HEUTE, KALENDER, LISTEN, FAMILIE, CHAT }
