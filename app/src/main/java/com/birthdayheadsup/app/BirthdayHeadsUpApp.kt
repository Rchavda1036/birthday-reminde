package com.birthdayheadsup.app

import android.app.Application
import com.birthdayheadsup.app.backup.ImportExportManager
import com.birthdayheadsup.app.data.local.AppDatabase
import com.birthdayheadsup.app.data.local.SettingsRepository
import com.birthdayheadsup.app.data.repository.EventRepository
import com.birthdayheadsup.app.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BirthdayHeadsUpApp : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
    val repository: EventRepository by lazy { EventRepository(this, database.eventDao()) }
    val importExportManager: ImportExportManager by lazy {
        ImportExportManager(this, repository, settingsRepository)
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannels(this)
        // Warm up encrypted DB & keep alarms in sync safely in background
        applicationScope.launch {
            runCatching {
                repository.rescheduleAllAlarmsAndRefreshWidget()
            }
        }
    }
}
