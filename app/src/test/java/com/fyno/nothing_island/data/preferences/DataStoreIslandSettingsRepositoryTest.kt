package com.fyno.nothing_island.data.preferences

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.fyno.nothing_island.data.model.AnimationStyle
import com.fyno.nothing_island.data.model.AppThemeMode
import com.fyno.nothing_island.data.model.CutoutAlignment
import com.fyno.nothing_island.data.model.IslandSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class DataStoreIslandSettingsRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun createRepository(scope: TestScope): DataStoreIslandSettingsRepository {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope.backgroundScope,
            produceFile = { File(tempFolder.newFolder(), "test_settings.preferences_pb") }
        )
        return DataStoreIslandSettingsRepository(dataStore)
    }

    @Test
    fun emitsDefaultsInitially() = runTest(UnconfinedTestDispatcher()) {
        val repository = createRepository(this)
        assertEquals(IslandSettings(), repository.settings.first())
    }

    @Test
    fun persistsThemeAndModuleToggles() = runTest(UnconfinedTestDispatcher()) {
        val repository = createRepository(this)

        repository.setThemeMode(AppThemeMode.LIGHT)
        repository.setIslandEnabled(false)
        repository.setAutoStartOnBoot(true)
        repository.updateModules(notificationsEnabled = false, timersEnabled = false)

        val updated = repository.settings.first()
        assertEquals(AppThemeMode.LIGHT, updated.themeMode)
        assertFalse(updated.islandEnabled)
        assertTrue(updated.autoStartOnBoot)
        assertFalse(updated.notificationsEnabled)
        assertFalse(updated.timersEnabled)
        assertTrue(updated.mediaEnabled)
    }

    @Test
    fun clampsGeometrySpeedAndTimeoutsToSafeRanges() = runTest(UnconfinedTestDispatcher()) {
        val repository = createRepository(this)

        repository.updateGeometry(
            offsetXdp = 999,
            offsetYdp = -50,
            pillWidthDp = 500,
            pillHeightDp = 4,
            cutoutAlignment = CutoutAlignment.LEFT
        )
        repository.setAnimationStyle(AnimationStyle.MINIMAL_POWER_SAVE)
        repository.setAnimationSpeed(9.5f)
        repository.updateTimeouts(
            notificationAutoHideSec = 100,
            systemEventAutoHideSec = 0,
            autoHideMediaWhenIdle = true,
            mediaAutoHideSec = 1
        )

        val updated = repository.settings.first()
        assertEquals(120, updated.offsetXdp)
        assertEquals(0, updated.offsetYdp)
        assertEquals(260, updated.pillWidthDp)
        assertEquals(24, updated.pillHeightDp)
        assertEquals(CutoutAlignment.LEFT, updated.cutoutAlignment)
        assertEquals(AnimationStyle.MINIMAL_POWER_SAVE, updated.animationStyle)
        assertEquals(2.0f, updated.animationSpeed)
        assertEquals(30, updated.notificationAutoHideSec)
        assertEquals(1, updated.systemEventAutoHideSec)
        assertTrue(updated.autoHideMediaWhenIdle)
        assertEquals(5, updated.mediaAutoHideSec)
    }

    @Test
    fun managesIgnoredPackagesAndResetsToDefaults() = runTest(UnconfinedTestDispatcher()) {
        val repository = createRepository(this)

        repository.setPackageIgnored("com.example.chat", true)
        repository.setPackageIgnored("com.example.mail", true)
        repository.setPackageIgnored("com.example.chat", false)

        assertEquals(setOf("com.example.mail"), repository.settings.first().ignoredPackages)

        repository.resetToDefaults()
        assertEquals(IslandSettings(), repository.settings.first())
    }

    @Test
    fun persistsPeekAndGameModeSettingsWithClamping() = runTest(UnconfinedTestDispatcher()) {
        val repository = createRepository(this)

        repository.setPeekDurationSec(99)
        repository.setPackagePeekEnabled("com.whatsapp", true)
        repository.setPackagePeekEnabled("org.telegram.messenger", true)
        repository.setPackagePeekEnabled("com.whatsapp", false)
        repository.updateVisibilityGuards(hideInGameMode = false)
        repository.setGameModePackage("com.supercell.brawlstars", true)

        val updated = repository.settings.first()
        assertEquals(8, updated.peekDurationSec)
        assertEquals(setOf("org.telegram.messenger"), updated.peekNotificationPackages)
        assertFalse(updated.hideInGameMode)
        assertEquals(setOf("com.supercell.brawlstars"), updated.gameModePackages)

        repository.setPeekDurationSec(0)
        assertEquals(1, repository.settings.first().peekDurationSec)
    }

    @Test
    fun persistsCustomThemeColorsAndMode() = runTest(UnconfinedTestDispatcher()) {
        val repository = createRepository(this)

        repository.setThemeMode(AppThemeMode.CUSTOM)
        repository.updateCustomThemeColors(
            backgroundColorArgb = 0xFF140E1F.toInt(),
            accentColorArgb = 0xFFA855F7.toInt()
        )

        val updated = repository.settings.first()
        assertEquals(AppThemeMode.CUSTOM, updated.themeMode)
        assertEquals(0xFF140E1F.toInt(), updated.customBackgroundColorArgb)
        assertEquals(0xFFA855F7.toInt(), updated.customAccentColorArgb)
    }
}
