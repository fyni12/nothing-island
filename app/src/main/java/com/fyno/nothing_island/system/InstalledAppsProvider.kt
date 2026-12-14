package com.fyno.nothing_island.system

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isSystemGame: Boolean = false
)

/**
 * 100% offline local query for launchable apps installed on the device.
 * Relies on the `<queries>` declaration in AndroidManifest.xml (no QUERY_ALL_PACKAGES needed).
 */
object InstalledAppsProvider {

    val KNOWN_MESSAGING_PACKAGES: Set<String> = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "org.telegram.messenger.web",
        "org.thunderdog.challegram",
        "org.thoughtcrime.securesms",
        "com.discord",
        "com.facebook.orca",
        "com.instagram.android",
        "com.google.android.apps.messaging",
        "com.snapchat.android",
        "com.Slack",
        "com.microsoft.teams",
        "com.viber.voip",
        "jp.naver.line.android"
    )

    fun filterInstalledMessagingPackages(apps: List<InstalledAppInfo>): Set<String> {
        return apps.mapNotNull { app ->
            app.packageName.takeIf { it in KNOWN_MESSAGING_PACKAGES }
        }.toSet()
    }

    fun loadLaunchableApps(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val selfPackage = context.packageName
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        val resolveInfos = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(
                    launcherIntent,
                    PackageManager.ResolveInfoFlags.of(0L)
                )
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(launcherIntent, 0)
            }
        }.getOrDefault(emptyList())

        return resolveInfos
            .mapNotNull { info ->
                val activityInfo = info.activityInfo ?: return@mapNotNull null
                val pkg = activityInfo.packageName ?: return@mapNotNull null
                if (pkg == selfPackage) return@mapNotNull null
                val label = runCatching { info.loadLabel(pm).toString().trim() }
                    .getOrDefault("")
                    .ifEmpty { pkg }
                val appInfo = activityInfo.applicationInfo
                val isCategoryGame = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    appInfo?.category == ApplicationInfo.CATEGORY_GAME
                @Suppress("DEPRECATION")
                val isLegacyGame = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
                InstalledAppInfo(
                    packageName = pkg,
                    label = label,
                    isSystemGame = isCategoryGame || isLegacyGame
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }
}
