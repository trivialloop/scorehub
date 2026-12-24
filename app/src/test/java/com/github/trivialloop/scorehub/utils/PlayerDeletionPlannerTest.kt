package com.github.trivialloop.scorehub.utils

import com.github.trivialloop.scorehub.data.GameResult
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerDeletionPlannerTest {

    private fun result(game: String, playedAt: Long, playerId: Long) = GameResult(
        gameType = game, playerId = playerId, playerName = "P$playerId",
        score = 10, isWinner = false, isDraw = false, playedAt = playedAt
    )

    @Test
    fun `counts whole sessions per game and lists the other players`() {
        val results = listOf(
            result("flip7", 1, 1), result("flip7", 1, 2),
            result("flip7", 2, 1),
            result("skyjo", 3, 1), result("skyjo", 3, 3),
            result("skyjo", 4, 2), result("skyjo", 4, 4)
        )

        val plan = PlayerDeletionPlanner.plan(results, playerId = 1)

        assertEquals(mapOf("flip7" to 2, "skyjo" to 1), plan.sessionsByGame)
        assertEquals(3, plan.totalSessions)
        assertEquals(setOf(2L, 3L), plan.otherPlayerIds)
    }

    @Test
    fun `same timestamp in another game is a different session`() {
        val results = listOf(result("flip7", 1, 1), result("skyjo", 1, 2))

        val plan = PlayerDeletionPlanner.plan(results, playerId = 1)

        assertEquals(mapOf("flip7" to 1), plan.sessionsByGame)
        assertEquals(emptySet<Long>(), plan.otherPlayerIds)
    }

    @Test
    fun `player without results deletes nothing`() {
        val plan = PlayerDeletionPlanner.plan(listOf(result("flip7", 1, 2)), playerId = 1)

        assertEquals(0, plan.totalSessions)
    }
}
