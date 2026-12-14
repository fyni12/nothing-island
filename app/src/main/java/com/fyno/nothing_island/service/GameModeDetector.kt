package com.fyno.nothing_island.service

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import java.util.concurrent.ConcurrentHashMap

/**
 * Pure policy for deciding whether a foreground package event should update game-mode state
 * and whether a package is classified as a game.
 */
object GameModePolicy {

    private val TRANSIENT_SYSTEM_PACKAGES = setOf(
        "com.android.systemui",
        "android"
    )

    fun shouldIgnoreWindowPackage(
        eventPackage: String?,
        selfPackageName: String
    ): Boolean {
        if (eventPackage.isNullOrBlank()) return true
        if (eventPackage == selfPackageName) return true
        return eventPackage in TRANSIENT_SYSTEM_PACKAGES
    }

    fun isGamePackage(
        packageName: String?,
        manualGamePackages: Set<String>,
        isSystemClassifiedGame: (String) -> Boolean
    ): Boolean {
        if (packageName.isNullOrBlank()) return false
        if (packageName in manualGamePackages) return true
        return isSystemClassifiedGame(packageName)
    }
}

/**
 * Lightweight, cached, 100% offline game-mode detector backed by Android's
 * [ApplicationInfo.CATEGORY_GAME] (API 26+) and legacy [ApplicationInfo.FLAG_IS_GAME].
 */
class GameModeDetector(context: Context) {

    private val packageManager: PackageManager = context.applicationContext.packageManager
    private val categoryCache = ConcurrentHashMap<String, Boolean>()

    fun isGamePackage(packageName: String?, manualGamePackages: Set<String>): Boolean {
        return GameModePolicy.isGamePackage(
            packageName = packageName,
            manualGamePackages = manualGamePackages,
            isSystemClassifiedGame = ::isSystemClassifiedGame
        )
    }

    private fun isSystemClassifiedGame(packageName: String): Boolean {
        return categoryCache.computeIfAbsent(packageName) { pkg ->
            runCatching {
                val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.getApplicationInfo(pkg, 0)
                }
                val isCategoryGame = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    appInfo.category == ApplicationInfo.CATEGORY_GAME
                @Suppress("DEPRECATION")
                val isLegacyGame = (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0
                isCategoryGame || isLegacyGame
            }.getOrDefault(false)
        }
    }

    fun clearCache() {
        categoryCache.clear()
    }
}
