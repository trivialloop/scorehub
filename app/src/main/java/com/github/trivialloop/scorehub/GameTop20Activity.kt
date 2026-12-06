package com.github.trivialloop.scorehub

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.github.trivialloop.scorehub.data.AppDatabase
import com.github.trivialloop.scorehub.data.GameResult
import com.github.trivialloop.scorehub.databinding.ActivityGameTop20Binding
import com.github.trivialloop.scorehub.utils.LocaleHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generic Top 20 screen shared by every game (except Free Game).
 *
 * Order is ascending when [GameRegistry.GameDefinition.lowerIsBetter] is true
 * (e.g. Skyjo), descending otherwise.
 */
class GameTop20Activity : AppCompatActivity() {

    private lateinit var binding: ActivityGameTop20Binding
    private lateinit var database: AppDatabase
    private lateinit var gameType: String
    private var lowerIsBetter = false

    companion object {
        const val EXTRA_GAME_TYPE = "GAME_TYPE"

        fun start(context: Context, gameType: String) {
            context.startActivity(
                Intent(context, GameTop20Activity::class.java).putExtra(EXTRA_GAME_TYPE, gameType)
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

        binding = ActivityGameTop20Binding.inflate(layoutInflater)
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
        supportActionBar?.title = getString(R.string.top_20)

        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        loadTop20()
    }

    private fun loadTop20() {
        lifecycleScope.launch {
            val dao = database.gameResultDao()
            val results = if (lowerIsBetter) dao.getTop20ByGameTypeAsc(gameType)
            else dao.getTop20ByGameType(gameType)

            val entries = results.map { result ->
                val player = database.playerDao().getPlayerById(result.playerId)
                GameTop20Entry(result, player?.color ?: Color.GRAY)
            }
            binding.recyclerView.adapter = GameTop20Adapter(entries)
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> { finish(); true }
            else -> super.onOptionsItemSelected(item)
        }
    }
}

data class GameTop20Entry(val result: GameResult, val color: Int)

class GameTop20Adapter(private val entries: List<GameTop20Entry>) :
    RecyclerView.Adapter<GameTop20Adapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val textPosition: TextView = view.findViewById(R.id.textPosition)
        val colorIndicator: View = view.findViewById(R.id.colorIndicator)
        val textPlayerName: TextView = view.findViewById(R.id.textPlayerName)
        val textDate: TextView = view.findViewById(R.id.textDate)
        val textScore: TextView = view.findViewById(R.id.textScore)
    }

    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
        val view = android.view.LayoutInflater.from(parent.context)
            .inflate(R.layout.item_top20, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val entry = entries[position]
        holder.textPosition.text = when (position) {
            0 -> "🥇"; 1 -> "🥈"; 2 -> "🥉"; else -> "${position + 1}"
        }
        (holder.colorIndicator.background as? GradientDrawable)?.setColor(entry.color)
        holder.textPlayerName.text = entry.result.playerName
        holder.textDate.text = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            .format(Date(entry.result.playedAt))
        holder.textScore.text = entry.result.score.toString()
    }

    override fun getItemCount() = entries.size
}
