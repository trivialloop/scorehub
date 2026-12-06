package com.github.trivialloop.scorehub

import android.content.Context
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.github.trivialloop.scorehub.data.AppDatabase
import com.github.trivialloop.scorehub.data.Player
import com.github.trivialloop.scorehub.databinding.ActivityGameStatsBinding
import com.github.trivialloop.scorehub.utils.LocaleHelper
import kotlinx.coroutines.launch

/**
 * Generic per-game statistics screen shared by every game (except Free Game).
 *
 * Behaviour is driven by [GameRegistry.GameDefinition]: when `lowerIsBetter` is true
 * (e.g. Skyjo) the "best" score is the minimum and the "worst" the maximum.
 */
class GameStatsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGameStatsBinding
    private lateinit var database: AppDatabase
    private lateinit var gameType: String
    private var lowerIsBetter = false

    companion object {
        const val EXTRA_GAME_TYPE = "GAME_TYPE"

        fun start(context: Context, gameType: String) {
            context.startActivity(
                Intent(context, GameStatsActivity::class.java).putExtra(EXTRA_GAME_TYPE, gameType)
            )
        }
    }

    override fun attachBaseContext(newBase: Context) {
        val language = LocaleHelper.getPersistedLocale(newBase)
        super.attachBaseContext(LocaleHelper.setLocale(newBase, language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val type = intent.getStringExtra(EXTRA_GAME_TYPE)
        val definition = type?.let { GameRegistry.findByType(it) }
        if (definition == null) {
            finish()
            return
        }
        gameType = definition.gameType
        lowerIsBetter = definition.lowerIsBetter

        binding = ActivityGameStatsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowCompat.setDecorFitsSystemWindows(window, false)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            binding.appBarLayout.setPadding(0, systemBars.top, 0, 0)
            binding.root.setPadding(systemBars.left, 0, systemBars.right, systemBars.bottom)
            insets
        }

        database = AppDatabase.getDatabase(this)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.game_statistics)

        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        loadStats()
    }

    private fun loadStats() {
        lifecycleScope.launch {
            val statsByPlayer = database.gameResultDao()
                .getPlayerGameStatsForGame(gameType)
                .associateBy { it.playerId }

            database.playerDao().getAllPlayers().collect { players ->
                val statsList = players.mapNotNull { player ->
                    val s = statsByPlayer[player.id] ?: return@mapNotNull null
                    val losses = s.countedGames - s.wins - s.draws
                    val counted = s.countedGames
                    GameStatsEntry(
                        player = player,
                        totalGames = s.totalGames,
                        countedGames = counted,
                        wins = s.wins,
                        losses = losses,
                        winPercentage = if (counted > 0) s.wins * 100f / counted else 0f,
                        drawPercentage = if (counted > 0) s.draws * 100f / counted else 0f,
                        lossPercentage = if (counted > 0) losses * 100f / counted else 0f,
                        bestScore = if (lowerIsBetter) s.minScore else s.maxScore,
                        worstScore = if (lowerIsBetter) s.maxScore else s.minScore
                    )
                }

                // Ranking: win %, draw %, wins, losses, best score, worst score, then player id.
                val base = compareByDescending<GameStatsEntry> { it.winPercentage }
                    .thenByDescending { it.drawPercentage }
                    .thenByDescending { it.wins }
                    .thenBy { it.losses }
                val sorted = if (lowerIsBetter) {
                    statsList.sortedWith(
                        base.thenBy { it.bestScore }
                            .thenByDescending { it.worstScore }
                            .thenBy { it.player.id }
                    )
                } else {
                    statsList.sortedWith(
                        base.thenByDescending { it.bestScore }
                            .thenByDescending { it.worstScore }
                            .thenBy { it.player.id }
                    )
                }

                binding.recyclerView.adapter = GameStatsAdapter(sorted)
            }
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> { finish(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }
}

data class GameStatsEntry(
    val player: Player,
    val totalGames: Int,
    val countedGames: Int,
    val wins: Int,
    val losses: Int,
    val winPercentage: Float,
    val drawPercentage: Float,
    val lossPercentage: Float,
    val bestScore: Int,
    val worstScore: Int
)

class GameStatsAdapter(private val stats: List<GameStatsEntry>) :
    RecyclerView.Adapter<GameStatsAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val textPosition: TextView = view.findViewById(R.id.textPosition)
        val colorIndicator: View = view.findViewById(R.id.colorIndicator)
        val textPlayerName: TextView = view.findViewById(R.id.textPlayerName)
        val textGamesInfo: TextView = view.findViewById(R.id.textGamesInfo)
        val textBestScore: TextView = view.findViewById(R.id.textBestScore)
        val textWorstScore: TextView = view.findViewById(R.id.textWorstScore)
        val barWin: View = view.findViewById(R.id.barWin)
        val barDraw: View = view.findViewById(R.id.barDraw)
        val barLoss: View = view.findViewById(R.id.barLoss)
        val textWinPercentage: TextView = view.findViewById(R.id.textWinPercentage)
        val textDrawPercentage: TextView = view.findViewById(R.id.textDrawPercentage)
        val textLossPercentage: TextView = view.findViewById(R.id.textLossPercentage)
    }

    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
        val view = android.view.LayoutInflater.from(parent.context)
            .inflate(R.layout.item_player_stats, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val stat = stats[position]
        val ctx = holder.itemView.context

        holder.textPosition.text = when (position) {
            0 -> "🥇"; 1 -> "🥈"; 2 -> "🥉"; else -> "${position + 1}"
        }
        (holder.colorIndicator.background as? GradientDrawable)?.setColor(stat.player.color)
        holder.textPlayerName.text = stat.player.name
        holder.textGamesInfo.text = ctx.getString(R.string.games_info, stat.totalGames, stat.countedGames)
        holder.textBestScore.text = ctx.getString(R.string.best_score_short, stat.bestScore)
        holder.textWorstScore.text = ctx.getString(R.string.worst_score_short, stat.worstScore)

        fun setWeight(view: View, w: Float) {
            (view.layoutParams as LinearLayout.LayoutParams).weight = w
            view.layoutParams = view.layoutParams
        }
        setWeight(holder.barWin, stat.winPercentage / 100f)
        setWeight(holder.barDraw, stat.drawPercentage / 100f)
        setWeight(holder.barLoss, stat.lossPercentage / 100f)

        holder.textWinPercentage.text = ctx.getString(R.string.win_percentage_short, stat.winPercentage)
        holder.textDrawPercentage.text = ctx.getString(R.string.draw_percentage_short, stat.drawPercentage)
        holder.textLossPercentage.text = ctx.getString(R.string.loss_percentage_short, stat.lossPercentage)
    }

    override fun getItemCount() = stats.size
}
