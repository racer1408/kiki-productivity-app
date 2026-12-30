package com.kiki.app

import android.app.Application
import com.kiki.app.data.local.KikiDatabase
import com.kiki.app.data.local.SettingsDataStore
import com.kiki.app.data.repository.KikiRepository
import com.kiki.app.notifications.ReminderReceiver
import com.kiki.app.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    private val database: KikiDatabase = KikiDatabase.getInstance(application)
    val settingsDataStore: SettingsDataStore = SettingsDataStore(application)
    val reminderScheduler: ReminderScheduler = ReminderScheduler(application)
    val repository: KikiRepository = KikiRepository(
        taskDao = database.taskDao(),
        subtaskDao = database.subtaskDao(),
        categoryDao = database.categoryDao(),
        focusSessionDao = database.focusSessionDao(),
        scheduleDao = database.scheduleDao(),
        aiMessageDao = database.aiMessageDao()
    )
}

class KikiApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        ReminderReceiver.ensureChannel(this)
        container = AppContainer(this)
        appScope.launch {
            container.repository.ensureDefaultCategories()
        }
    }
}
