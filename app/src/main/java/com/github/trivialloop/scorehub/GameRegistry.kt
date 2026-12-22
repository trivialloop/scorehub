package com.github.trivialloop.scorehub

import com.github.trivialloop.scorehub.games.akropolis.AkropolisGameActivity
import com.github.trivialloop.scorehub.games.belote.BeloteTeamAssignmentActivity
import com.github.trivialloop.scorehub.games.cactus.CactusGameActivity
import com.github.trivialloop.scorehub.games.cribbage.CribbageGameActivity
import com.github.trivialloop.scorehub.games.escoba.EscobaGameActivity
import com.github.trivialloop.scorehub.games.farkle.FarkleGameActivity
import com.github.trivialloop.scorehub.games.flip7.Flip7GameActivity
import com.github.trivialloop.scorehub.games.forestshuffle.ForestShuffleGameActivity
import com.github.trivialloop.scorehub.games.freegame.FreeGameActivity
import com.github.trivialloop.scorehub.games.freegame.FreeGamePlayerSelectionActivity
import com.github.trivialloop.scorehub.games.hanginggardens.HangingGardensGameActivity
import com.github.trivialloop.scorehub.games.harmonies.HarmoniesGameActivity
import com.github.trivialloop.scorehub.games.ligretto.LigrettoGameActivity
import com.github.trivialloop.scorehub.games.ohhell.OhHellGameActivity
import com.github.trivialloop.scorehub.games.qwixx.QwixxGameActivity
import com.github.trivialloop.scorehub.games.scrabble.ScrabbleGameActivity
import com.github.trivialloop.scorehub.games.sevenwonders.SevenWondersGameActivity
import com.github.trivialloop.scorehub.games.skyjo.SkyjoGameActivity
import com.github.trivialloop.scorehub.games.tarot.TarotGameActivity
import com.github.trivialloop.scorehub.games.tickettoride.TicketToRideGameActivity
import com.github.trivialloop.scorehub.games.wingspan.WingspanGameActivity
import com.github.trivialloop.scorehub.games.yahtzee.YahtzeeGameActivity

/**
 * Types of physical equipment required to play a game.
 *
 * [CARDS]  — a standard deck of cards (or game-specific cards that most people own).
 * [DICE]   — standard six-sided dice.
 * [BOARD]  — a proprietary board game box is required (cannot be improvised).
 */
enum class Equipment {
    CARDS,
    DICE,
    BOARD
}

/**
 * Central registry of all games supported by ScoreHub.
 *
 * **How to add a new game:**
 * 1. Add a [GameDefinition] entry to [ALL_GAMES] below — that is the ONLY change
 *    needed here. The home screen, search, sort, and filter all pick it up automatically.
 * 2. Create the game package under `games/<gamename>/` (see CLAUDE.md and
 *    `docs/games/<gamename>.md` for the full checklist).
 */
object GameRegistry {

    data class GameDefinition(
        /** DB key stored in [com.github.trivialloop.scorehub.data.GameResult.gameType]. */
        val gameType: String,
        /** English name — used for locale-independent search. */
        val nameEnFallback: String,
        /** String resource id for the localised display name. */
        val nameResId: Int,
        /** Drawable resource id for the game icon. */
        val iconResId: Int,
        /**
         * Activity launched with the chosen players (`PLAYER_IDS`, `PLAYER_NAMES`, `PLAYER_COLORS`).
         * Usually the game screen itself; for Belote it is the team-assignment step.
         */
        val gameActivityClass: Class<*>,
        /**
         * Player-selection screen. Defaults to the shared [PlayerSelectionActivity];
         * only Free Game overrides it (it has no fixed player range or stats).
         */
        val playerSelectionClass: Class<*> = PlayerSelectionActivity::class.java,
        /** Minimum number of players supported. */
        val minPlayers: Int,
        /** Maximum number of players supported. */
        val maxPlayers: Int,
        /**
         * True if the game is played in teams.
         * False (the default) means every player plays for themselves.
         */
        val teamMode: Boolean = false,
        /** True when the lowest score wins (e.g. Skyjo). */
        val lowerIsBetter: Boolean = false,
        /** Physical equipment required to play. */
        val equipment: Set<Equipment>
    ) {
        /**
         * SharedPreferences file holding per-game settings (e.g. the last player order).
         * Same format for every game: `<gameType>_prefs`.
         */
        val prefsName: String get() = "${gameType}_prefs"

        /** Intent opening this game's player-selection screen. */
        fun createPlayerSelectionIntent(context: android.content.Context): android.content.Intent =
            android.content.Intent(context, playerSelectionClass)
                .putExtra(PlayerSelectionActivity.EXTRA_GAME_TYPE, gameType)

        /** Returns true if [playerCount] is within the supported range. */
        fun supportsPlayerCount(playerCount: Int): Boolean =
            playerCount in minPlayers..maxPlayers
    }

    /**
     * ════════════════════════════════════════════════════
     *  ADD NEW GAMES HERE
     * ════════════════════════════════════════════════════
     */
    val ALL_GAMES: List<GameDefinition> = listOf(
        GameDefinition(
            gameType       = "akropolis",
            nameEnFallback = "Akropolis",
            nameResId      = R.string.akropolis_game,
            iconResId      = R.drawable.ic_akropolis_game,
            gameActivityClass = AkropolisGameActivity::class.java,
            minPlayers     = 2,
            maxPlayers     = 4,
            teamMode       = false,
            equipment      = setOf(Equipment.BOARD)
        ),
        GameDefinition(
            gameType       = "belote",
            nameEnFallback = "Belote",
            nameResId      = R.string.belote_game,
            iconResId      = R.drawable.ic_belote_game,
            gameActivityClass = BeloteTeamAssignmentActivity::class.java,
            minPlayers     = 4,
            maxPlayers     = 4,
            teamMode       = true,
            equipment      = setOf(Equipment.CARDS)
        ),
        GameDefinition(
            gameType       = "cactus",
            nameEnFallback = "Cactus",
            nameResId      = R.string.cactus_game,
            iconResId      = R.drawable.ic_cactus_game,
            gameActivityClass = CactusGameActivity::class.java,
            minPlayers     = 2,
            maxPlayers     = 8,
            teamMode       = false,
            equipment      = setOf(Equipment.CARDS)
        ),
        GameDefinition(
            gameType       = "cribbage",
            nameEnFallback = "Cribbage",
            nameResId      = R.string.cribbage_game,
            iconResId      = R.drawable.ic_cribbage_game,
            gameActivityClass = CribbageGameActivity::class.java,
            minPlayers     = 2,
            maxPlayers     = 2,
            teamMode       = false,
            equipment      = setOf(Equipment.CARDS)
        ),
        GameDefinition(
            gameType       = "escoba",
            nameEnFallback = "Escoba",
            nameResId      = R.string.escoba_game,
            iconResId      = R.drawable.ic_escoba_game,
            gameActivityClass = EscobaGameActivity::class.java,
            minPlayers     = 2,
            maxPlayers     = 2,
            teamMode       = false,
            equipment      = setOf(Equipment.CARDS)
        ),
        GameDefinition(
            gameType       = "farkle",
            nameEnFallback = "Farkle",
            nameResId      = R.string.farkle_game,
            iconResId      = R.drawable.ic_farkle_game,
            gameActivityClass = FarkleGameActivity::class.java,
            minPlayers     = 2,
            maxPlayers     = 8,
            teamMode       = false,
            equipment      = setOf(Equipment.DICE)
        ),
        GameDefinition(
            gameType       = "flip7",
            nameEnFallback = "Flip 7",
            nameResId      = R.string.flip7_game,
            iconResId      = R.drawable.ic_flip7_game,
            gameActivityClass = Flip7GameActivity::class.java,
            minPlayers     = 3,
            maxPlayers     = 18,
            teamMode       = false,
            equipment      = setOf(Equipment.BOARD)
        ),
        GameDefinition(
            gameType       = "forest_shuffle",
            nameEnFallback = "Forest Shuffle",
            nameResId      = R.string.forestshuffle_game,
            iconResId      = R.drawable.ic_forestshuffle_game,
            gameActivityClass = ForestShuffleGameActivity::class.java,
            minPlayers     = 2,
            maxPlayers     = 5,
            teamMode       = false,
            equipment      = setOf(Equipment.BOARD)
        ),
        GameDefinition(
            gameType       = "freegame",
            nameEnFallback = "Free Game",
            nameResId      = R.string.freegame_game,
            iconResId      = R.drawable.ic_freegame_game,
            gameActivityClass = FreeGameActivity::class.java,
            playerSelectionClass = FreeGamePlayerSelectionActivity::class.java,
            minPlayers     = 1,
            maxPlayers     = 10,
            teamMode       = false,
            equipment      = setOf(Equipment.CARDS, Equipment.DICE, Equipment.BOARD)
        ),
        GameDefinition(
            gameType       = "hanginggardens",
            nameEnFallback = "Hanging Gardens",
            nameResId      = R.string.hanginggardens_game,
            iconResId      = R.drawable.ic_hanginggardens_game,
            gameActivityClass = HangingGardensGameActivity::class.java,
            minPlayers     = 1,
            maxPlayers     = 5,
            teamMode       = false,
            equipment      = setOf(Equipment.BOARD)
        ),
        GameDefinition(
            gameType       = "harmonies",
            nameEnFallback = "Harmonies",
            nameResId      = R.string.harmonies_game,
            iconResId      = R.drawable.ic_harmonies_game,
            gameActivityClass = HarmoniesGameActivity::class.java,
            minPlayers     = 1,
            maxPlayers     = 4,
            teamMode       = false,
            equipment      = setOf(Equipment.BOARD)
        ),
        GameDefinition(
            gameType       = "ligretto",
            nameEnFallback = "Ligretto",
            nameResId      = R.string.ligretto_game,
            iconResId      = R.drawable.ic_ligretto_game,
            gameActivityClass = LigrettoGameActivity::class.java,
            minPlayers     = 2,
            maxPlayers     = 12,
            teamMode       = false,
            equipment      = setOf(Equipment.BOARD)
        ),
        GameDefinition(
            gameType       = "oh_hell",
            nameEnFallback = "Oh Hell",
            nameResId      = R.string.ohhell_game,
            iconResId      = R.drawable.ic_ohhell_game,
            gameActivityClass = OhHellGameActivity::class.java,
            minPlayers     = 3,
            maxPlayers     = 8,
            teamMode       = false,
            equipment      = setOf(Equipment.CARDS)
        ),
        GameDefinition(
            gameType       = "qwixx",
            nameEnFallback = "Qwixx",
            nameResId      = R.string.qwixx_game,
            iconResId      = R.drawable.ic_qwixx_game,
            gameActivityClass = QwixxGameActivity::class.java,
            minPlayers     = 2,
            maxPlayers     = 5,
            teamMode       = false,
            equipment      = setOf(Equipment.BOARD)
        ),
        GameDefinition(
            gameType       = "scrabble",
            nameEnFallback = "Scrabble",
            nameResId      = R.string.scrabble_game,
            iconResId      = R.drawable.ic_scrabble_game,
            gameActivityClass = ScrabbleGameActivity::class.java,
            minPlayers     = 2,
            maxPlayers     = 4,
            teamMode       = false,
            equipment      = setOf(Equipment.BOARD)
        ),
        GameDefinition(
            gameType       = "sevenwonders",
            nameEnFallback = "7 Wonders",
            nameResId      = R.string.sevenwonders_game,
            iconResId      = R.drawable.ic_sevenwonders_game,   // à créer (vector 64dp)
            gameActivityClass = SevenWondersGameActivity::class.java,
            minPlayers     = 3,
            maxPlayers     = 7,
            teamMode       = false,
            equipment      = setOf(Equipment.BOARD)
        ),
        GameDefinition(
            gameType       = "skyjo",
            nameEnFallback = "Skyjo",
            nameResId      = R.string.skyjo_game,
            iconResId      = R.drawable.ic_skyjo_game,
            gameActivityClass = SkyjoGameActivity::class.java,
            minPlayers     = 2,
            maxPlayers     = 8,
            teamMode       = false,
            lowerIsBetter  = true,
            equipment      = setOf(Equipment.BOARD)
        ),
        GameDefinition(
            gameType       = "tarot",
            nameEnFallback = "Tarot",
            nameResId      = R.string.tarot_game,
            iconResId      = R.drawable.ic_tarot_game,
            gameActivityClass = TarotGameActivity::class.java,
            minPlayers     = 3,
            maxPlayers     = 5,
            teamMode       = false,
            equipment      = setOf(Equipment.BOARD)
        ),
        GameDefinition(
            gameType       = "ticket_to_ride",
            nameEnFallback = "Ticket to Ride",
            nameResId      = R.string.tickettoride_game,
            iconResId      = R.drawable.ic_tickettoride_game,
            gameActivityClass = TicketToRideGameActivity::class.java,
            minPlayers     = 2,
            maxPlayers     = 5,
            teamMode       = false,
            equipment      = setOf(Equipment.BOARD)
        ),
        GameDefinition(
            gameType       = "wingspan",
            nameEnFallback = "Wingspan",
            nameResId      = R.string.wingspan_game,
            iconResId      = R.drawable.ic_wingspan_game,
            gameActivityClass = WingspanGameActivity::class.java,
            minPlayers     = 2,
            maxPlayers     = 5,
            teamMode       = false,
            equipment      = setOf(Equipment.BOARD)
        ),
        GameDefinition(
            gameType       = "yahtzee",
            nameEnFallback = "Yahtzee",
            nameResId      = R.string.yahtzee_game,
            iconResId      = R.drawable.ic_yahtzee_game,
            gameActivityClass = YahtzeeGameActivity::class.java,
            minPlayers     = 1,
            maxPlayers     = 8,
            teamMode       = false,
            equipment      = setOf(Equipment.DICE)
        ),
    )

    /** Convenience lookup by gameType string. */
    fun findByType(gameType: String): GameDefinition? =
        ALL_GAMES.firstOrNull { it.gameType == gameType }
}
