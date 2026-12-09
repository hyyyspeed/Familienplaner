package de.familienplaner.app

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import de.familienplaner.app.data.Activity
import de.familienplaner.app.data.ChatMsg
import de.familienplaner.app.data.Cost
import de.familienplaner.app.data.Doc
import de.familienplaner.app.data.Event
import de.familienplaner.app.data.Family
import de.familienplaner.app.data.FamilyData
import de.familienplaner.app.data.Health
import de.familienplaner.app.data.Meal
import de.familienplaner.app.data.Member
import de.familienplaner.app.data.Ride
import de.familienplaner.app.data.ShopItem
import de.familienplaner.app.data.Todo
import de.familienplaner.app.data.Trip
import de.familienplaner.app.data.ZONE
import de.familienplaner.app.data.key
import de.familienplaner.app.ui.AppViewModel
import de.familienplaner.app.ui.FamilyTheme
import de.familienplaner.app.ui.HomeScreen
import de.familienplaner.app.ui.Sheet
import de.familienplaner.app.ui.Tab
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class TestApp : FamilyApp() {
    override val startServices: Boolean = false
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = TestApp::class, sdk = [34], qualifiers = "w390dp-h844dp-xxhdpi")
class ScreensTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private val today = LocalDate.now()
    private fun at(d: Long, h: Int, m: Int = 0) =
        LocalDateTime.of(today.plusDays(d), LocalTime.of(h, m)).atZone(ZONE).toInstant().toEpochMilli()

    private fun demoVm(): AppViewModel {
        val app = ApplicationProvider.getApplicationContext<TestApp>()
        app.prefs.myName = "Papa"
        val vm = AppViewModel(app)
        vm.family = Family("ABCDE12345", "Familie", listOf(Member("m", "Mama", 0), Member("p", "Papa", 0)), listOf("Kind 1", "Kind 2"))
        vm.events = listOf(
            Event(id = "e1", title = "Schwimmkurs", location = "Hallenbad", start = at(0, 10), end = at(0, 11), person = "Kind 1"),
            Event(id = "e2", title = "Kindergeburtstag", location = "bis 18:00", start = at(0, 15, 30), end = at(0, 18), person = "Kind 2"),
            Event(id = "e3", title = "Spieleabend", location = "zu Hause", start = at(0, 19), end = at(0, 21)),
        )
        vm.activity = listOf(Activity("a1", "CREATED", "e3", "Spieleabend", "m", "Mama", "", System.currentTimeMillis() - 3_600_000))
        vm.data = FamilyData(
            shop = listOf(
                ShopItem("s1", "Milch", "2 Liter", createdAt = 1), ShopItem("s2", "Vollkornbrot", "1 Laib", createdAt = 2),
                ShopItem("s3", "Äpfel", "für die Brotdosen", createdAt = 3), ShopItem("s4", "Mozzarella", "für die Pizza", createdAt = 4),
                ShopItem("s5", "Geschenkpapier", "Kindergeburtstag", done = true, createdAt = 5),
                ShopItem("s6", "Reis", "Gemüse-Curry", fromMeal = true, createdAt = 6),
            ),
            todos = listOf(
                Todo("t1", "Geschenk einpacken", "Papa", "heute, vor 15:00", createdAt = 1),
                Todo("t2", "Kita-Formular unterschreiben", "Mama", "bis Montag", createdAt = 2),
                Todo("t3", "Versicherungspost ablegen", "Mama", "", done = true, createdAt = 3),
            ),
            meals = listOf(
                Meal(today.key(), "Pizza selbstgemacht", listOf("Mozzarella")),
                Meal(today.plusDays(1).key(), "Kürbissuppe", listOf("Kürbis", "Kokosmilch")),
                Meal(today.plusDays(2).key(), "Nudeln mit Tomatensauce"),
            ),
            rides = listOf(
                Ride("r1", at(0, 9, 40), "Kind 1 zum Schwimmen", "Kind 1", "Papa"),
                Ride("r2", at(0, 18), "Kind 2 abholen", "Kind 2", ""),
                Ride("r3", at(2, 7, 30), "Schule & Kita bringen", "Kind 1 und Kind 2", "Papa"),
                Ride("r4", at(3, 16), "Turnen abholen", "Kind 1", ""),
            ),
            trips = listOf(Trip("tr1", "Papa", today.plusDays(2).key(), today.plusDays(3).key(), "Baustelle Köln", "Hotel am Dom", "Outlook")),
            health = listOf(
                Health("h1", Health.MED, "Fiebersaft", "Kind 2", listOf("08:00", "19:00"), today.plusDays(3).key(), given = listOf(Health.doseKey(today, "08:00"))),
                Health("h2", Health.ARZT, "Kinderarzt · Vorsorge", "Kind 1", at = at(3, 14, 30)),
            ),
            docs = listOf(Doc("d1", "Gesundheit", "Impfpässe", "https://drive.google.com/x"), Doc("d2", "Verträge", "Mietvertrag", "https://onedrive.live.com/y")),
            costs = listOf(Cost("c1", "Miete", "zum 1.", 120000), Cost("c2", "Strom & Gas", "Abschlag", 14250)),
            chat = listOf(
                ChatMsg("c1", "Guten Morgen! Ich fahre Kind 2 um 15:15 zum Geburtstag.", "m", "Mama", System.currentTimeMillis() - 7_200_000),
                ChatMsg("c2", "Papa übernimmt „Kind 2 abholen, 18:00“", "p", "Papa", System.currentTimeMillis() - 3_000_000, sys = true),
            ),
        )
        return vm
    }

    private fun shot(name: String) {
        rule.waitForIdle()
        val view = rule.activity.findViewById<android.view.View>(android.R.id.content)
        val bmp = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bmp))
        val dir = File("build/screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun allTabs() {
        val vm = demoVm()
        rule.setContent { FamilyTheme { HomeScreen(vm) } }
        shot("1_heute")
        rule.onNodeWithText("Alle zuklappen").performClick()
        shot("1b_heute_zugeklappt")
        rule.onNodeWithText("Alle aufklappen").performClick()
        rule.onNodeWithText("Übernehmen").performClick()
        vm.tab = Tab.KALENDER; vm.selectedDay = today.plusDays(3)
        shot("2_kalender")
        vm.tab = Tab.LISTEN; vm.listSeg = 0
        shot("3a_einkauf")
        vm.listSeg = 1
        shot("3b_todos")
        vm.listSeg = 2
        shot("3c_essensplan")
        vm.tab = Tab.FAMILIE; vm.setPanels(listOf("wfahrt", "wgesund", "dok", "budget"), true)
        shot("4_familie")
        vm.tab = Tab.CHAT
        shot("5_chat")
    }

    @Test
    fun sheetsOpen() {
        val vm = demoVm()
        rule.setContent { FamilyTheme { HomeScreen(vm) } }
        val sheets = listOf(
            Sheet.Add to "Neu hinzufügen",
            Sheet.TripForm(null) to "In den Familienkalender eintragen",
            Sheet.RideForm(vm.data.rides[1]) to "Fahrt bearbeiten",
            Sheet.HealthForm(null, Health.MED) to "Erinnerung eintragen",
            Sheet.HealthForm(vm.data.health[1], Health.ARZT) to "Erinnerung bearbeiten",
            Sheet.DocForm(null) to "Dokument-Link",
            Sheet.CostForm(vm.data.costs[0]) to "Fixkosten bearbeiten",
            Sheet.TodoForm(null) to "To-do eintragen",
            Sheet.MealForm(today, vm.data.meals[0]) to "Gericht",
            Sheet.OutlookPicker to "Kalender wählen",
        )
        sheets.forEach { (s, text) ->
            vm.sheet = s
            rule.waitForIdle()
            check(rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()) { "Fenster $s zeigt „$text“ nicht" }
            vm.sheet = null
            rule.waitForIdle()
        }
    }
}
