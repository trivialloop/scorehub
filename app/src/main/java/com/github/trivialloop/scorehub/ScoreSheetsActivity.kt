package com.github.trivialloop.scorehub

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.github.trivialloop.scorehub.data.AppDatabase
import com.github.trivialloop.scorehub.data.ScoreSheet
import com.github.trivialloop.scorehub.databinding.ActivityScoreSheetsBinding
import com.github.trivialloop.scorehub.utils.LocaleHelper
import com.github.trivialloop.scorehub.utils.ScoreSheetManager
import com.github.trivialloop.scorehub.utils.ScoreSheetPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

/** A sheet + the players of its session (derived from game_results, always up to date). */
data class SheetItem(val sheet: ScoreSheet, val players: List<Pair<Long, String>>)

class ScoreSheetsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityScoreSheetsBinding
    private lateinit var database: AppDatabase

    private var items: List<SheetItem> = emptyList()
    private var gameValues: List<String?> = listOf(null)
    private var playerValues: List<Long?> = listOf(null)
    private var gameFilter: String? = null
    private var playerFilter: Long? = null
    /** Sheets matching the filters: the ones listed, and the ones the delete button removes. */
    private var shownItems: List<SheetItem> = emptyList()
    private val fixedGame: String? get() = intent.getStringExtra(EXTRA_GAME_TYPE)

    companion object {
        /** Optional: restrict the list to one game (used by the "History" button of each game). */
        const val EXTRA_GAME_TYPE = "GAME_TYPE"

        fun start(context: Context, gameType: String? = null) {
            context.startActivity(Intent(context, ScoreSheetsActivity::class.java).apply {
                if (gameType != null) putExtra(EXTRA_GAME_TYPE, gameType)
            })
        }
    }

    override fun attachBaseContext(newBase: Context) {
        val language = LocaleHelper.getPersistedLocale(newBase)
        super.attachBaseContext(LocaleHelper.setLocale(newBase, language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityScoreSheetsBinding.inflate(layoutInflater)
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
        supportActionBar?.title = getString(R.string.score_sheets_title)

        binding.recyclerView.layoutManager = LinearLayoutManager(this)

        // Opened from a game: the game filter is fixed
        intent.getStringExtra(EXTRA_GAME_TYPE)?.let {
            gameFilter = it
            binding.spinnerGameFilter.isEnabled = false
            supportActionBar?.title = GameRegistry.findByType(it)?.let { d -> getString(d.nameResId) }
                ?: getString(R.string.score_sheets_title)
        }

        binding.spinnerGameFilter.onItemSelectedListener = selectionListener { pos ->
            gameFilter = gameValues.getOrNull(pos); applyFilter()
        }
        binding.spinnerPlayerFilter.onItemSelectedListener = selectionListener { pos ->
            playerFilter = playerValues.getOrNull(pos); applyFilter()
        }
    }

    // Reloaded on resume so a deletion made in the viewer is reflected immediately
    override fun onResume() {
        super.onResume()
        reload()
    }

    private fun reload() {
        lifecycleScope.launch {
            val dao = database.scoreSheetDao()
            val all = dao.getAll()

            // Files can be missing (e.g. after a restore): drop the orphan rows
            val (present, orphans) = all.partition { ScoreSheetManager.fileOf(this@ScoreSheetsActivity, it).exists() }
            orphans.forEach { dao.deleteById(it.id) }

            val resultsBySession = database.gameResultDao().getAllResults()
                .groupBy { it.gameType to it.playedAt }
            items = present.map { sheet ->
                val players = resultsBySession[sheet.gameType to sheet.playedAt].orEmpty()
                    .map { it.playerId to it.playerName }.distinctBy { it.first }
                SheetItem(sheet, players)
            }
            refreshSpinners()
            applyFilter()
        }
    }

    private fun gameName(type: String) =
        GameRegistry.findByType(type)?.let { getString(it.nameResId) } ?: type

    private fun refreshSpinners() {
        val fixed = fixedGame

        // Opened from a game: the spinner only offers that game, even without any sheet
        val games = if (fixed != null) listOf(fixed)
        else items.map { it.sheet.gameType }.distinct().sortedBy { gameName(it) }
        gameValues = if (fixed != null) games else listOf<String?>(null) + games
        // The filtered game may have no sheet left after a deletion
        if (gameFilter !in gameValues) gameFilter = null
        binding.spinnerGameFilter.adapter = spinnerAdapter(
            (if (fixed != null) emptyList() else listOf(getString(R.string.filter_all_games))) +
                games.map { gameName(it) })
        binding.spinnerGameFilter.setSelection(gameValues.indexOf(gameFilter).coerceAtLeast(0))

        // Players: only those who played this game when opened from a game
        val scoped = if (fixed != null) items.filter { it.sheet.gameType == fixed } else items
        val players = scoped.flatMap { it.players }.distinctBy { it.first }.sortedBy { it.second.lowercase() }
        playerValues = listOf<Long?>(null) + players.map { it.first }
        if (playerFilter !in playerValues) playerFilter = null
        binding.spinnerPlayerFilter.adapter = spinnerAdapter(
            listOf(getString(R.string.filter_all_players)) + players.map { it.second })
        binding.spinnerPlayerFilter.setSelection(playerValues.indexOf(playerFilter).coerceAtLeast(0))
    }

    private fun applyFilter() {
        val shown = items.filter { item ->
            (gameFilter == null || item.sheet.gameType == gameFilter) &&
                (playerFilter == null || item.players.any { it.first == playerFilter })
        }
        shownItems = shown
        invalidateOptionsMenu()
        binding.recyclerView.adapter = ScoreSheetAdapter(shown) { sheet ->
            startActivity(Intent(this, ScoreSheetViewerActivity::class.java)
                .putExtra(ScoreSheetViewerActivity.EXTRA_SHEET_ID, sheet.id)
                .putExtra(ScoreSheetViewerActivity.EXTRA_SHEET_IDS, shown.map { it.sheet.id }.toLongArray()))
        }
        binding.textEmpty.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
        binding.textEmpty.setText(
            when {
                !ScoreSheetPrefs.isEnabled(this) -> R.string.score_sheets_disabled
                fixedGame != null -> R.string.score_sheets_empty_game
                else -> R.string.score_sheets_empty
            }
        )
    }

    private fun spinnerAdapter(labels: List<String>) =
        ArrayAdapter(this, android.R.layout.simple_spinner_item, labels).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

    private fun selectionListener(onSelected: (Int) -> Unit) = object : AdapterView.OnItemSelectedListener {
        override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = onSelected(position)
        override fun onNothingSelected(parent: AdapterView<*>?) {}
    }

    /** Asks before deleting the listed sheets, spelling out the active filters. */
    private fun confirmDeleteShown() {
        val targets = shownItems.map { it.sheet }
        if (targets.isEmpty()) return

        val gameLabel = gameFilter?.let { gameName(it) } ?: getString(R.string.filter_all_games)
        val playerLabel = playerFilter?.let { id ->
            shownItems.flatMap { it.players }.firstOrNull { it.first == id }?.second
        } ?: getString(R.string.filter_all_players)

        val message = listOfNotNull(
            resources.getQuantityString(R.plurals.score_sheets_delete_shown_message, targets.size, targets.size),
            getString(R.string.score_sheets_delete_filters, gameLabel, playerLabel),
            // A sheet is a picture of the whole grid: the other players' columns go with it
            if (playerFilter != null) getString(R.string.score_sheets_delete_shared_note) else null,
            getString(R.string.score_sheets_delete_stats_note)
        ).joinToString("\n\n")

        AlertDialog.Builder(this)
            .setTitle(R.string.score_sheets_delete_shown)
            .setMessage(message)
            .setPositiveButton(R.string.yes) { _, _ -> deleteSheets(targets) }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    private fun deleteSheets(sheets: List<ScoreSheet>) {
        lifecycleScope.launch {
            // NonCancellable: leaving the screen must not stop halfway through
            withContext(Dispatchers.IO + NonCancellable) {
                sheets.forEach { ScoreSheetManager.delete(applicationContext, it) }
            }
            Toast.makeText(
                this@ScoreSheetsActivity,
                resources.getQuantityString(R.plurals.score_sheets_deleted_count, sheets.size, sheets.size),
                Toast.LENGTH_SHORT
            ).show()
            reload()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_score_sheets, menu)
        return true
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        menu.findItem(R.id.action_delete_shown_sheets).isVisible = shownItems.isNotEmpty()
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        android.R.id.home -> { finish(); true }
        R.id.action_delete_shown_sheets -> { confirmDeleteShown(); true }
        else -> super.onOptionsItemSelected(item)
    }
}

class ScoreSheetAdapter(
    private val items: List<SheetItem>,
    private val onClick: (ScoreSheet) -> Unit
) : RecyclerView.Adapter<ScoreSheetAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.imageGameIcon)
        val name: TextView = view.findViewById(R.id.textGameName)
        val meta: TextView = view.findViewById(R.id.textGameMeta)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ViewHolder(
        LayoutInflater.from(parent.context).inflate(R.layout.item_game_card, parent, false)
    )

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val sheet = item.sheet
        val def = GameRegistry.findByType(sheet.gameType)
        if (def != null) {
            holder.icon.setImageResource(def.iconResId)
            holder.name.text = holder.itemView.context.getString(def.nameResId)
        } else {
            holder.name.text = sheet.gameType
        }
        val date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(sheet.playedAt))
        holder.meta.text = if (item.players.isEmpty()) date
        else "$date\n${item.players.joinToString(", ") { it.second }}"
        holder.itemView.setOnClickListener { onClick(sheet) }
    }

    override fun getItemCount() = items.size
}
