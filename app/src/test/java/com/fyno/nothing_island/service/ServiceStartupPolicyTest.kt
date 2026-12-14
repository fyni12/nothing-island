package com.fyno.nothing_island.service

import android.content.Intent
import com.fyno.nothing_island.data.model.IslandSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ServiceStartupPolicyTest {

    @Test
    fun `supported boot and package update actions are accepted`() {
        assertTrue(ServiceStartupPolicy.isSupportedBootAction(Intent.ACTION_BOOT_COMPLETED))
        assertTrue(ServiceStartupPolicy.isSupportedBootAction(Intent.ACTION_MY_PACKAGE_REPLACED))
        assertTrue(ServiceStartupPolicy.isSupportedBootAction(ServiceStartupPolicy.ACTION_QUICKBOOT_POWERON))
        assertTrue(ServiceStartupPolicy.isSupportedBootAction(ServiceStartupPolicy.ACTION_HTC_QUICKBOOT_POWERON))
    }

    @Test
    fun `null or unrelated actions are rejected`() {
        assertFalse(ServiceStartupPolicy.isSupportedBootAction(null))
        assertFalse(ServiceStartupPolicy.isSupportedBootAction(""))
        assertFalse(ServiceStartupPolicy.isSupportedBootAction(Intent.ACTION_SCREEN_ON))
        assertFalse(ServiceStartupPolicy.isSupportedBootAction("com.example.SPOOFED_BOOT"))
    }

    @Test
    fun `autoStartOnBoot is disabled by default`() {
        assertFalse(IslandSettings().autoStartOnBoot)
    }

    @Test
    fun `boot auto-start runs only when both islandEnabled and autoStartOnBoot are true`() {
        assertTrue(
            ServiceStartupPolicy.shouldAutoStartOnBoot(
                islandEnabled = true,
                autoStartOnBoot = true
            )
        )
        assertFalse(
            ServiceStartupPolicy.shouldAutoStartOnBoot(
                islandEnabled = true,
                autoStartOnBoot = false
            )
        )
        assertFalse(
            ServiceStartupPolicy.shouldAutoStartOnBoot(
                islandEnabled = false,
                autoStartOnBoot = true
            )
        )
        assertFalse(
            ServiceStartupPolicy.shouldAutoStartOnBoot(
                islandEnabled = false,
                autoStartOnBoot = false
            )
        )
    }

    @Test
    fun `rebind is requested only when island is enabled and listener permission is granted`() {
        assertTrue(
            ServiceStartupPolicy.shouldRebindNotificationListener(
                islandEnabled = true,
                notificationListenerEnabled = true
            )
        )
        assertFalse(
            ServiceStartupPolicy.shouldRebindNotificationListener(
                islandEnabled = false,
                notificationListenerEnabled = true
            )
        )
        assertFalse(
            ServiceStartupPolicy.shouldRebindNotificationListener(
                islandEnabled = true,
                notificationListenerEnabled = false
            )
        )
        assertFalse(
            ServiceStartupPolicy.shouldRebindNotificationListener(
                islandEnabled = false,
                notificationListenerEnabled = false
            )
        )
    }
}
