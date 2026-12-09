package de.familienplaner.app.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import de.familienplaner.app.notify.Notifier
import de.familienplaner.app.notify.SyncWorker

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()
    private val askNotif = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE),
        )
        if (Build.VERSION.SDK_INT >= 33) askNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
        if (savedInstanceState == null) handleIntent(intent)
        setContent { FamilyTheme { Root(vm) { finish() } } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        vm.syncOutlook()
    }

    override fun onStop() {
        super.onStop()
        SyncWorker.schedule(this)
    }

    private fun handleIntent(i: Intent?) {
        if (i?.getBooleanExtra(Notifier.EXTRA_CHAT, false) == true) vm.openChatFromNotification()
        else vm.openEventFromNotification(i?.getStringExtra(Notifier.EXTRA_EVENT_ID))
    }
}

@Composable
fun Root(vm: AppViewModel, exit: () -> Unit) {
    BackHandler { if (!vm.back()) exit() }
    when (val s = vm.screen) {
        Screen.Onboarding -> OnboardingScreen(vm)
        Screen.Home -> HomeScreen(vm)
        is Screen.Detail -> EventDetailScreen(vm, s.eventId)
        is Screen.Edit -> EventEditScreen(vm, s.eventId, s.date)
        Screen.Settings -> SettingsScreen(vm)
    }
}
