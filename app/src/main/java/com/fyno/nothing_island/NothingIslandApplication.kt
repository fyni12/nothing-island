package com.fyno.nothing_island

import android.app.Application
import com.fyno.nothing_island.data.preferences.DataStoreIslandSettingsRepository
import com.fyno.nothing_island.island.IslandRuntime
import com.fyno.nothing_island.service.ServiceStartupCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Application entry point that hydrates [IslandRuntime] with persisted offline settings
 * as soon as the process starts (e.g. after reboot or system service rebind).
 */
class NothingIslandApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val repository = DataStoreIslandSettingsRepository(this)
        appScope.launch {
            runCatching {
                val settings = repository.settings.first()
                IslandRuntime.manager.updateSettings(settings)
                ServiceStartupCoordinator.syncBootReceiverComponent(
                    context = this@NothingIslandApplication,
                    enabled = settings.autoStartOnBoot
                )
            }
        }
    }
}
