package com.fyno.nothing_island.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameModePolicyTest {

    @Test
    fun ignoresSystemUiAndSelfPackage() {
        assertTrue(GameModePolicy.shouldIgnoreWindowPackage(null, "com.fyno.nothing_island"))
        assertTrue(GameModePolicy.shouldIgnoreWindowPackage("", "com.fyno.nothing_island"))
        assertTrue(GameModePolicy.shouldIgnoreWindowPackage("com.android.systemui", "com.fyno.nothing_island"))
        assertTrue(GameModePolicy.shouldIgnoreWindowPackage("android", "com.fyno.nothing_island"))
        assertTrue(GameModePolicy.shouldIgnoreWindowPackage("com.fyno.nothing_island", "com.fyno.nothing_island"))
        assertFalse(GameModePolicy.shouldIgnoreWindowPackage("com.supercell.clashroyale", "com.fyno.nothing_island"))
    }

    @Test
    fun classifiesManualAndSystemGames() {
        val manual = setOf("com.custom.emulator")
        assertTrue(
            GameModePolicy.isGamePackage("com.custom.emulator", manual) { false }
        )
        assertTrue(
            GameModePolicy.isGamePackage("com.riotgames.league.wildrift", manual) { it.contains("riotgames") }
        )
        assertFalse(
            GameModePolicy.isGamePackage("com.whatsapp", manual) { false }
        )
    }
}
