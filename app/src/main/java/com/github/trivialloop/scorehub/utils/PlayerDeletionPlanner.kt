package com.github.trivialloop.scorehub.utils

import com.github.trivialloop.scorehub.data.GameResult

/** What deleting all the games of a player removes (shown in the confirmation dialog). */
object PlayerDeletionPlanner {

    data class Plan(
        /** Number of sessions to delete, per game type. */
        val sessionsByGame: Map<String, Int>,
        /** Other players who lose results because they shared one of those sessions. */
        val otherPlayerIds: Set<Long>
    ) {
        val totalSessions: Int get() = sessionsByGame.values.sum()
    }

    /** A session is identified by (gameType, playedAt) and is deleted as a whole. */
    fun plan(results: List<GameResult>, playerId: Long): Plan {
        val sessions = results.groupBy { it.gameType to it.playedAt }
            .filterValues { rows -> rows.any { it.playerId == playerId } }
        return Plan(
            sessionsByGame = sessions.keys.groupingBy { it.first }.eachCount(),
            otherPlayerIds = sessions.values.flatten().map { it.playerId }.toSet() - playerId
        )
    }
}
