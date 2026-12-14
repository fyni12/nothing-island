package com.fyno.nothing_island.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.service.notification.NotificationListenerService
import com.fyno.nothing_island.data.model.IslandSettings
import com.fyno.nothing_island.island.IslandRuntime
import com.fyno.nothing_island.system.PermissionStatusChecker

/**
 * Pure policy decisions for boot auto-start and service rebind behavior.
 */
object ServiceStartupPolicy {

    const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
    const val ACTION_HTC_QUICKBOOT_POWERON = "com.htc.intent.action.QUICKBOOT_POWERON"

    val supportedBootActions: Set<String> = setOf(
        Intent.ACTION_BOOT_COMPLETED,
        Intent.ACTION_MY_PACKAGE_REPLACED,
        ACTION_QUICKBOOT_POWERON,
        ACTION_HTC_QUICKBOOT_POWERON
    )

    fun isSupportedBootAction(action: String?): Boolean {
        return action != null && action in supportedBootActions
    }

    fun shouldAutoStartOnBoot(
        islandEnabled: Boolean,
        autoStartOnBoot: Boolean
    ): Boolean {
        return islandEnabled && autoStartOnBoot
    }

    fun shouldRebindNotificationListener(
        islandEnabled: Boolean,
        notificationListenerEnabled: Boolean
    ): Boolean {
        return islandEnabled && notificationListenerEnabled
    }
}

/**
 * Coordinates process startup, opt-in boot recovery, and NotificationListenerService rebinding
 * while strictly respecting [IslandSettings.islandEnabled] and [IslandSettings.autoStartOnBoot].
 */
object ServiceStartupCoordinator {

    fun ensureBootServicesReady(context: Context, settings: IslandSettings): Boolean {
        IslandRuntime.manager.updateSettings(settings)
        if (!ServiceStartupPolicy.shouldAutoStartOnBoot(settings.islandEnabled, settings.autoStartOnBoot)) {
            return false
        }
        return requestNotificationListenerRebindIfNeeded(
            context = context,
            islandEnabled = true
        )
    }

    fun syncBootReceiverComponent(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        val component = ComponentName(appContext, BootCompletedReceiver::class.java)
        val desiredState = if (enabled) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        runCatching {
            appContext.packageManager.setComponentEnabledSetting(
                component,
                desiredState,
                PackageManager.DONT_KILL_APP
            )
        }
    }

    fun requestNotificationListenerRebindIfNeeded(
        context: Context,
        islandEnabled: Boolean
    ): Boolean {
        val listenerEnabled = PermissionStatusChecker.isNotificationListenerEnabled(context)
        if (!ServiceStartupPolicy.shouldRebindNotificationListener(islandEnabled, listenerEnabled)) {
            return false
        }

        val component = ComponentName(
            context.applicationContext,
            NothingIslandNotificationListenerService::class.java
        )
        return runCatching {
            NotificationListenerService.requestRebind(component)
            true
        }.getOrDefault(false)
    }
}
