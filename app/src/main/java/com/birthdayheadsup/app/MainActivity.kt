package com.birthdayheadsup.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.birthdayheadsup.app.notifications.AlarmScheduler
import com.birthdayheadsup.app.notifications.NotificationHelper
import com.birthdayheadsup.app.ui.screens.calendar.CalendarScreen
import com.birthdayheadsup.app.ui.screens.detail.EventDetailScreen
import com.birthdayheadsup.app.ui.screens.editor.EventEditorScreen
import com.birthdayheadsup.app.ui.screens.home.HomeScreen
import com.birthdayheadsup.app.ui.screens.settings.SettingsScreen
import com.birthdayheadsup.app.ui.theme.BirthdayHeadsUpTheme
import kotlinx.coroutines.launch

private object Routes {
    const val HOME = "home"
    const val CALENDAR = "calendar"
    const val SETTINGS = "settings"
    const val DETAIL = "detail/{eventId}"
    const val EDITOR = "editor?eventId={eventId}&month={month}&day={day}"

    fun detail(eventId: Long) = "detail/$eventId"
    fun editor(eventId: Long = -1L, month: Int = -1, day: Int = -1) =
        "editor?eventId=$eventId&month=$month&day=$day"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialEventId = intent?.getLongExtra(NotificationHelper.EXTRA_EVENT_ID, -1L) ?: -1L

        setContent {
            val app = application as BirthdayHeadsUpApp
            val settings by app.settingsRepository.settings.collectAsState(
                initial = com.birthdayheadsup.app.data.local.AppSettings()
            )
            BirthdayHeadsUpTheme(themeMode = settings.themeMode) {
                BirthdayHeadsUpRoot(
                    app = app,
                    settings = settings,
                    initialEventId = initialEventId
                )
            }
        }
    }
}

@Composable
private fun BirthdayHeadsUpRoot(
    app: BirthdayHeadsUpApp,
    settings: com.birthdayheadsup.app.data.local.AppSettings,
    initialEventId: Long
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val lifecycleOwner = LocalLifecycleOwner.current

    val events by app.repository.allEvents.collectAsState(initial = emptyList())
    val customRelationships by app.repository.customRelationships.collectAsState(initial = emptyList())
    val customLabels = remember(customRelationships) { customRelationships.map { it.label } }

    var needsNotificationPerm by remember {
        mutableStateOf(!NotificationHelper.hasNotificationPermission(context))
    }
    var needsExactAlarmPerm by remember {
        mutableStateOf(!AlarmScheduler.canScheduleExactAlarms(context))
    }

    // Re-check permissions whenever returning from Android System Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                needsNotificationPerm = !NotificationHelper.hasNotificationPermission(context)
                needsExactAlarmPerm = !AlarmScheduler.canScheduleExactAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        needsNotificationPerm = !granted
    }

    fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            runCatching { context.startActivity(intent) }
        }
    }

    // Cleanly prompt POST_NOTIFICATIONS on first launch (Android 13+)
    LaunchedEffect(Unit) {
        if (!settings.permissionsPromptedOnce) {
            app.settingsRepository.setPermissionsPromptedOnce(true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && needsNotificationPerm) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Deep-link from notification or Glance widget click
    LaunchedEffect(initialEventId) {
        if (initialEventId > 0L) {
            navController.navigate(Routes.detail(initialEventId))
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in setOf(Routes.HOME, Routes.CALENDAR, Routes.SETTINGS)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    NavigationBarItem(
                        selected = currentRoute == Routes.HOME,
                        onClick = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.HOME) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                        icon = { Icon(Icons.Rounded.Home, contentDescription = null) },
                        label = { Text("Home") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.CALENDAR,
                        onClick = {
                            navController.navigate(Routes.CALENDAR) {
                                popUpTo(Routes.HOME)
                                launchSingleTop = true
                            }
                        },
                        icon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                        label = { Text("Calendar") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == Routes.SETTINGS,
                        onClick = {
                            navController.navigate(Routes.SETTINGS) {
                                popUpTo(Routes.HOME)
                                launchSingleTop = true
                            }
                        },
                        icon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                        label = { Text("Settings") }
                    )
                }
            }
        },
        floatingActionButton = {
            if (currentRoute == Routes.HOME || currentRoute == Routes.CALENDAR) {
                FloatingActionButton(
                    onClick = { navController.navigate(Routes.editor()) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add celebration")
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        events = events,
                        customRelationshipLabels = customLabels,
                        needsNotificationPermission = needsNotificationPerm,
                        needsExactAlarmPermission = needsExactAlarmPerm,
                        onRequestNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onRequestExactAlarms = { openExactAlarmSettings() },
                        onEventClick = { id -> navController.navigate(Routes.detail(id)) },
                        onAddClick = { navController.navigate(Routes.editor()) }
                    )
                }

                composable(Routes.CALENDAR) {
                    CalendarScreen(
                        events = events,
                        onEventClick = { id -> navController.navigate(Routes.detail(id)) },
                        onAddForDate = { month, day ->
                            navController.navigate(Routes.editor(month = month, day = day))
                        }
                    )
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        themeMode = settings.themeMode,
                        customRelationships = customRelationships,
                        importExportManager = app.importExportManager,
                        needsNotificationPermission = needsNotificationPerm,
                        needsExactAlarmPermission = needsExactAlarmPerm,
                        onThemeModeChange = { mode ->
                            scope.launch { app.settingsRepository.setThemeMode(mode) }
                        },
                        onDeleteCustomRelationship = { id ->
                            scope.launch { app.repository.deleteCustomRelationship(id) }
                        },
                        onRequestNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onRequestExactAlarms = { openExactAlarmSettings() }
                    )
                }

                composable(
                    route = Routes.DETAIL,
                    arguments = listOf(navArgument("eventId") { type = NavType.LongType })
                ) { entry ->
                    val eventId = entry.arguments?.getLong("eventId") ?: -1L
                    val item = events.firstOrNull { it.event.id == eventId }
                    EventDetailScreen(
                        item = item,
                        onBack = { navController.popBackStack() },
                        onEdit = { id -> navController.navigate(Routes.editor(eventId = id)) },
                        onDelete = { toDelete ->
                            scope.launch {
                                app.repository.deleteEvent(toDelete.event)
                                navController.popBackStack()
                            }
                        },
                        onToggleFavourite = { id, fav ->
                            scope.launch { app.repository.toggleFavourite(id, fav) }
                        }
                    )
                }

                composable(
                    route = Routes.EDITOR,
                    arguments = listOf(
                        navArgument("eventId") { type = NavType.LongType; defaultValue = -1L },
                        navArgument("month") { type = NavType.IntType; defaultValue = -1 },
                        navArgument("day") { type = NavType.IntType; defaultValue = -1 }
                    )
                ) { entry ->
                    val eventId = entry.arguments?.getLong("eventId") ?: -1L
                    val prefillMonth = entry.arguments?.getInt("month")?.takeIf { it in 1..12 }
                    val prefillDay = entry.arguments?.getInt("day")?.takeIf { it in 1..31 }
                    val existing = if (eventId > 0L) events.firstOrNull { it.event.id == eventId } else null

                    EventEditorScreen(
                        existing = existing,
                        prefillMonth = prefillMonth,
                        prefillDay = prefillDay,
                        savedCustomRelationships = customLabels,
                        onSave = { entity, reminders, previousPhotoPath ->
                            scope.launch {
                                app.repository.upsertEvent(entity, reminders, previousPhotoPath)
                                navController.popBackStack()
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
