package com.github.trivialloop.scorehub

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameRegistryTest {

    @Test
    fun `game types are unique`() {
        val types = GameRegistry.ALL_GAMES.map { it.gameType }
        assertEquals(types.size, types.toSet().size)
    }

    @Test
    fun `prefs names follow the uniform gameType_prefs format and are unique`() {
        GameRegistry.ALL_GAMES.forEach { assertEquals("${it.gameType}_prefs", it.prefsName) }
        val names = GameRegistry.ALL_GAMES.map { it.prefsName }
        assertEquals(names.size, names.toSet().size)
    }

    @Test
    fun `player ranges are valid`() {
        GameRegistry.ALL_GAMES.forEach {
            assertTrue("${it.gameType} min", it.minPlayers >= 1)
            assertTrue("${it.gameType} range", it.minPlayers <= it.maxPlayers)
        }
    }

    @Test
    fun `only free game has its own player selection screen`() {
        val custom = GameRegistry.ALL_GAMES.filter { it.playerSelectionClass != PlayerSelectionActivity::class.java }
        assertEquals(listOf("freegame"), custom.map { it.gameType })
    }
}
