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
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.birthdayheadsup.app.data.local.AppSettings
import com.birthdayheadsup.app.notifications.AlarmScheduler
import com.birthdayheadsup.app.notifications.NotificationHelper
import com.birthdayheadsup.app.ui.screens.calendar.CalendarScreen
import com.birthdayheadsup.app.ui.screens.detail.EventDetailScreen
import com.birthdayheadsup.app.ui.screens.editor.EventEditorScreen
import com.birthdayheadsup.app.ui.screens.home.HomeScreen
import com.birthdayheadsup.app.ui.screens.settings.SettingsScreen
import com.birthdayheadsup.app.ui.theme.BirthdayHeadsUpTheme
import com.birthdayheadsup.app.widget.WidgetUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private object Routes {
    const val MAIN = "main"
    const val DETAIL = "detail/{eventId}"
    const val EDITOR = "editor?eventId={eventId}&month={month}&day={day}"

    fun detail(eventId: Long) = "detail/$eventId"
    fun editor(eventId: Long = -1L, month: Int = -1, day: Int = -1) =
        "editor?eventId=$eventId&month=$month&day=$day"
}

private enum class MainTab(val index: Int, val label: String) {
    HOME(0, "Home"),
    CALENDAR(1, "Calendar"),
    SETTINGS(2, "Settings")
}

class MainActivity : ComponentActivity() {
    private val pendingEventIdState = androidx.compose.runtime.mutableLongStateOf(-1L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingEventIdState.longValue = intent?.getLongExtra(NotificationHelper.EXTRA_EVENT_ID, -1L) ?: -1L
        com.birthdayheadsup.app.notifications.ReminderFallbackWorker.enqueuePeriodic(this)

        setContent {
            val app = application as BirthdayHeadsUpApp
            val settings by app.settingsRepository.settings.collectAsState(initial = AppSettings())
            BirthdayHeadsUpTheme(
                themeMode = settings.themeMode,
                accentColor = settings.accentColor
            ) {
                BirthdayHeadsUpRoot(
                    app = app,
                    settings = settings,
                    pendingEventId = pendingEventIdState.longValue,
                    onConsumePendingEventId = { pendingEventIdState.longValue = -1L }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val eventId = intent.getLongExtra(NotificationHelper.EXTRA_EVENT_ID, -1L)
        if (eventId > 0L) {
            pendingEventIdState.longValue = eventId
        }
    }
}

@Composable
private fun BirthdayHeadsUpRoot(
    app: BirthdayHeadsUpApp,
    settings: AppSettings,
    pendingEventId: Long,
    onConsumePendingEventId: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val lifecycleOwner = LocalLifecycleOwner.current

    val events by app.repository.allEvents.collectAsState(initial = emptyList())
    val customRelationships by app.repository.customRelationships.collectAsState(initial = emptyList())
    val customLabels = remember(customRelationships) { customRelationships.map { it.label } }

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(MainTab.HOME.index) }
    var previousTabIndex by rememberSaveable { mutableIntStateOf(MainTab.HOME.index) }
    var warmCalendar by remember { mutableStateOf(false) }
    var warmSettings by remember { mutableStateOf(false) }

    // Silently pre-warm Calendar & Settings right after Home renders so the very first tap is instant
    LaunchedEffect(Unit) {
        delay(220L)
        warmCalendar = true
        delay(120L)
        warmSettings = true
    }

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

    // Deep-link from notification or Glance widget click (both cold launch and singleTop resume)
    LaunchedEffect(pendingEventId) {
        if (pendingEventId > 0L) {
            navController.navigate(Routes.detail(pendingEventId)) {
                launchSingleTop = true
            }
            onConsumePendingEventId()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isMainRoute = currentRoute == null || currentRoute == Routes.MAIN
    val showFab = isMainRoute && (selectedTabIndex == MainTab.HOME.index || selectedTabIndex == MainTab.CALENDAR.index)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (isMainRoute) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    MainTab.entries.forEach { tab ->
                        val isSelected = selectedTabIndex == tab.index
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                if (selectedTabIndex != tab.index) {
                                    previousTabIndex = selectedTabIndex
                                    if (tab == MainTab.CALENDAR) warmCalendar = true
                                    if (tab == MainTab.SETTINGS) warmSettings = true
                                    selectedTabIndex = tab.index
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = when (tab) {
                                        MainTab.HOME -> Icons.Rounded.Home
                                        MainTab.CALENDAR -> Icons.Rounded.CalendarMonth
                                        MainTab.SETTINGS -> Icons.Rounded.Settings
                                    },
                                    contentDescription = null
                                )
                            },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (showFab) {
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
        val navSlideSpec = tween<androidx.compose.ui.unit.IntOffset>(
            durationMillis = 200,
            easing = FastOutSlowInEasing
        )
        val navFadeSpec = tween<Float>(
            durationMillis = 160,
            easing = FastOutSlowInEasing
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.MAIN,
                enterTransition = {
                    slideInHorizontally(animationSpec = navSlideSpec) { it / 8 } + fadeIn(navFadeSpec)
                },
                exitTransition = {
                    slideOutHorizontally(animationSpec = navSlideSpec) { -it / 12 } + fadeOut(navFadeSpec)
                },
                popEnterTransition = {
                    slideInHorizontally(animationSpec = navSlideSpec) { -it / 12 } + fadeIn(navFadeSpec)
                },
                popExitTransition = {
                    slideOutHorizontally(animationSpec = navSlideSpec) { it / 8 } + fadeOut(navFadeSpec)
                }
            ) {
                composable(Routes.MAIN) {
                    RetainedTabsContainer(
                        selectedTab = selectedTabIndex,
                        previousTab = previousTabIndex,
                        warmCalendar = warmCalendar,
                        warmSettings = warmSettings,
                        homeContent = {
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
                        },
                        calendarContent = {
                            CalendarScreen(
                                events = events,
                                onEventClick = { id -> navController.navigate(Routes.detail(id)) },
                                onAddForDate = { month, day ->
                                    navController.navigate(Routes.editor(month = month, day = day))
                                }
                            )
                        },
                        settingsContent = {
                            SettingsScreen(
                                themeMode = settings.themeMode,
                                accentColor = settings.accentColor,
                                customRelationships = customRelationships,
                                importExportManager = app.importExportManager,
                                needsNotificationPermission = needsNotificationPerm,
                                needsExactAlarmPermission = needsExactAlarmPerm,
                                onThemeModeChange = { mode ->
                                    scope.launch { app.settingsRepository.setThemeMode(mode) }
                                },
                                onAccentColorChange = { accent ->
                                    scope.launch {
                                        app.settingsRepository.setAccentColor(accent)
                                        WidgetUpdater.refreshAll(context)
                                    }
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

/**
 * Keeps visited tabs mounted in memory so tab switches never tear down or re-inflate screens.
 * Inactive tabs are skipped during layout/draw once their 150ms GPU fade+shift completes,
 * eliminating jank and preserving scroll/filter/calendar state instantaneously.
 */
@Composable
private fun RetainedTabsContainer(
    selectedTab: Int,
    previousTab: Int,
    warmCalendar: Boolean,
    warmSettings: Boolean,
    homeContent: @Composable () -> Unit,
    calendarContent: @Composable () -> Unit,
    settingsContent: @Composable () -> Unit
) {
    val shiftPx = with(LocalDensity.current) { 14.dp.toPx() }
    val direction = if (selectedTab >= previousTab) 1f else -1f

    Box(modifier = Modifier.fillMaxSize()) {
        TabSlot(
            isSelected = selectedTab == MainTab.HOME.index,
            shiftPx = shiftPx,
            direction = direction,
            content = homeContent
        )
        if (warmCalendar || selectedTab == MainTab.CALENDAR.index) {
            TabSlot(
                isSelected = selectedTab == MainTab.CALENDAR.index,
                shiftPx = shiftPx,
                direction = direction,
                content = calendarContent
            )
        }
        if (warmSettings || selectedTab == MainTab.SETTINGS.index) {
            TabSlot(
                isSelected = selectedTab == MainTab.SETTINGS.index,
                shiftPx = shiftPx,
                direction = direction,
                content = settingsContent
            )
        }
    }
}

@Composable
private fun TabSlot(
    isSelected: Boolean,
    shiftPx: Float,
    direction: Float,
    content: @Composable () -> Unit
) {
    val progress by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "tab_progress"
    )

    val isVisible = isSelected || progress > 0.01f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(if (isSelected) 1f else 0f)
            .layout { measurable, constraints ->
                if (!isVisible) {
                    // Keep slot table / remembered state alive with zero measure, draw, or touch cost
                    layout(0, 0) {}
                } else {
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) {
                        placeable.placeRelative(0, 0)
                    }
                }
            }
            .graphicsLayer {
                alpha = progress
                translationX = if (isSelected) {
                    (1f - progress) * direction * shiftPx
                } else {
                    -(1f - progress) * direction * shiftPx * 0.5f
                }
            }
    ) {
        content()
    }
}
