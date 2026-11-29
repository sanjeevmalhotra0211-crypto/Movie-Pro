package com.movieshorts.pro

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

val BG = Color(0xFF000000)
val CardC = Color(0xFF101A30)
val Blue = Color(0xFF1E90FF)
val Cyan = Color(0xFF22D3EE)
val Muted = Color(0xFF8FA3C8)

sealed class Screen {
    object Splash : Screen()
    object Auth : Screen()
    object Home : Screen()
    object Upload : Screen()
    object Projects : Screen()
    object Settings : Screen()
    object Wallet : Screen()
    object Notifications : Screen()
    data class Detail(val pid: Long) : Screen()
    data class Editor(val pid: Long, val no: Int) : Screen()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val req = PeriodicWorkRequestBuilder<NotifWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork("msp_notif", ExistingPeriodicWorkPolicy.KEEP, req)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Blue, background = BG, surface = CardC, onPrimary = Color.White)) {
                AppRoot()
            }
        }
    }
}

@Composable
fun AppRoot() {
    val ctx = LocalContext.current
    val store = remember { Store(ctx) }
    var stack by remember { mutableStateOf(listOf<Screen>(Screen.Splash)) }
    var tick by remember { mutableIntStateOf(0) }
    val bump: () -> Unit = { tick++ }
    val go = { s: Screen -> stack = stack + s }
    val tab = { s: Screen -> stack = listOf(s) }
    val back = { if (stack.size > 1) stack = stack.dropLast(1) }
    val top = stack.last()
    val isTab = top == Screen.Home || top == Screen.Upload || top == Screen.Projects || top == Screen.Settings
    BackHandler(enabled = stack.size > 1 && top != Screen.Splash) { back() }
    BackHandler(enabled = stack.size == 1 && isTab && top != Screen.Home) { stack = listOf(Screen.Home) }
    val items = listOf(
        Triple(Screen.Home as Screen, "🏠", "Home"),
        Triple(Screen.Upload as Screen, "➕", "Upload"),
        Triple(Screen.Projects as Screen, "🎬", "Projects"),
        Triple(Screen.Settings as Screen, "⚙️", "Settings")
    )
    Scaffold(
        containerColor = BG,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (isTab) NavigationBar(containerColor = Color(0xFF0A1020)) {
                for ((s, icon, label) in items) {
                    NavigationBarItem(selected = top == s, onClick = { stack = listOf(s) }, icon = { Text(icon, fontSize = 20.sp) }, label = { Text(label) })
                }
            }
        }
    ) { inner ->
        Box(Modifier.padding(inner)) {
            when (val s = top) {
                Screen.Splash -> SplashScreen { stack = listOf(if (store.token.isNotEmpty()) Screen.Home else Screen.Auth) }
                Screen.Auth -> AuthScreen(store) { stack = listOf(Screen.Home) }
                Screen.Home -> HomeScreen(store, tick, go, tab)
                Screen.Upload -> UploadScreen(store, go)
                Screen.Projects -> ProjectsScreen(store, tick, bump, { go(Screen.Detail(it)) }, { back() })
                Screen.Settings -> SettingsScreen(store, { back() }) { store.logout(); stack = listOf(Screen.Auth) }
                Screen.Wallet -> WalletScreen(store) { back() }
                Screen.Notifications -> NotificationsScreen(store) { back() }
                is Screen.Detail -> DetailScreen(store, s.pid, tick, bump, { go(Screen.Editor(s.pid, it)) }, { back() })
                is Screen.Editor -> EditorScreen(store, s.pid, s.no, bump) { back() }
            }
        }
    }
}
