package com.fyno.nothing_island.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.fyno.nothing_island.data.preferences.DataStoreIslandSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Restores Nothing Island automatically after device reboot or app update.
 *
 * Strictly respects [com.fyno.nothing_island.data.model.IslandSettings.islandEnabled]:
 * if the user disabled the island, no service rebind is requested.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        val appContext = context?.applicationContext ?: return
        if (!ServiceStartupPolicy.isSupportedBootAction(intent?.action)) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repository = DataStoreIslandSettingsRepository(appContext)
                val settings = withTimeoutOrNull(BOOT_READ_TIMEOUT_MS) {
                    repository.settings.first()
                }
                if (settings != null) {
                    ServiceStartupCoordinator.ensureBootServicesReady(appContext, settings)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val BOOT_READ_TIMEOUT_MS = 4_000L
    }
}
