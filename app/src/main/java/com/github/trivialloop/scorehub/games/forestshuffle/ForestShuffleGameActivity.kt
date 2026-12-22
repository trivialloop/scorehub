package com.github.trivialloop.scorehub.games.forestshuffle

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputFilter
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.addCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.github.trivialloop.scorehub.R
import com.github.trivialloop.scorehub.data.AppDatabase
import com.github.trivialloop.scorehub.data.GameResult
import com.github.trivialloop.scorehub.databinding.ActivityForestshuffleGameBinding
import com.github.trivialloop.scorehub.ui.GameResultsDialog
import com.github.trivialloop.scorehub.ui.HelpDialogs
import com.github.trivialloop.scorehub.utils.GameSymbols
import com.github.trivialloop.scorehub.utils.LocaleHelper
import com.github.trivialloop.scorehub.utils.ScoreColorRole
import com.github.trivialloop.scorehub.utils.ScoreSheetManager
import com.github.trivialloop.scorehub.utils.ScoreSheetPrefs
import kotlinx.coroutines.launch

class ForestShuffleGameActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForestshuffleGameBinding
    private lateinit var database: AppDatabase
    private lateinit var playerIds: LongArray
    private lateinit var playerNames: Array<String>
    private lateinit var playerColors: IntArray
    private lateinit var players: List<ForestShufflePlayerScore>

    private var gameOver = false

    companion object {
        const val GAME_TYPE = "forest_shuffle"
        /** Wider than the other one-shot games: tree species are written out. */
        private const val LABEL_COL_DP = 76
        private const val ROW_HEIGHT_DP = 44
        private const val ENTRY_ROW_HEIGHT_DP = 38
        private const val SECTION_HEIGHT_DP = 28
        private const val MAX_TREES = 20
        private const val MAX_SAPLINGS = 40
        private const val MAX_SILVER_FIR_CARDS = 40
        private const val MAX_CAVE_CARDS = 100
    }

    override fun attachBaseContext(newBase: Context) {
        val language = LocaleHelper.getPersistedLocale(newBase)
        super.attachBaseContext(LocaleHelper.setLocale(newBase, language))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityForestshuffleGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        WindowCompat.setDecorFitsSystemWindows(window, false)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->

            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())

            binding.appBarLayout.setPadding(
                0,
                systemBars.top,
                0,
                0
            )

            binding.root.setPadding(
                systemBars.left,
                0,
                systemBars.right,
                systemBars.bottom
            )

            insets
        }

        database = AppDatabase.getDatabase(this)
        playerIds = intent.getLongArrayExtra("PLAYER_IDS") ?: longArrayOf()
        playerNames = intent.getStringArrayExtra("PLAYER_NAMES") ?: arrayOf()
        playerColors = intent.getIntArrayExtra("PLAYER_COLORS") ?: intArrayOf()

        players = playerIds.indices.map { i ->
            ForestShufflePlayerScore(playerIds[i], playerNames[i], playerColors[i])
        }

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.forestshuffle_game)

        binding.btnFinishGame.setOnClickListener { confirmFinishGame() }

        buildTable()

        onBackPressedDispatcher.addCallback(this) {
            showQuitGameDialog()
        }
    }

    private fun treeName(species: TreeSpecies): String = getString(
        when (species) {
            TreeSpecies.LINDEN         -> R.string.forestshuffle_linden
            TreeSpecies.OAK            -> R.string.forestshuffle_oak
            TreeSpecies.SILVER_FIR     -> R.string.forestshuffle_silver_fir
            TreeSpecies.BIRCH          -> R.string.forestshuffle_birch
            TreeSpecies.BEECH          -> R.string.forestshuffle_beech
            TreeSpecies.SYCAMORE       -> R.string.forestshuffle_sycamore
            TreeSpecies.DOUGLAS_FIR    -> R.string.forestshuffle_douglas_fir
            TreeSpecies.HORSE_CHESTNUT -> R.string.forestshuffle_horse_chestnut
        }
    )

    private fun groupStyle(group: CardGroup) = when (group) {
        CardGroup.TOP_BIRDS, CardGroup.SIDE_BIRDS        -> GameSymbols.BIRD
        CardGroup.BOTTOM_MUSHROOMS                       -> GameSymbols.MUSHROOM
        CardGroup.BOTTOM_INSECTS, CardGroup.SIDE_INSECTS -> GameSymbols.BUG
        CardGroup.BOTTOM_OTHERS, CardGroup.SIDE_OTHERS   -> GameSymbols.FOX
        CardGroup.BOTTOM_PLANTS                          -> GameSymbols.HERB
    }

    private fun countedStyle(card: CountedCard) = when (card) {
        CountedCard.FIREFLIES   -> GameSymbols.BEE
        CountedCard.SALAMANDERS -> GameSymbols.LIZARD
        CountedCard.TOADS       -> GameSymbols.FROG
        CountedCard.DIGITALIS   -> GameSymbols.HIBISCUS
        CountedCard.HARES       -> GameSymbols.RABBIT
        CountedCard.BATS        -> GameSymbols.BAT
    }

    private fun sectionTitle(position: CardPosition): String = getString(
        when (position) {
            CardPosition.TOP    -> R.string.forestshuffle_section_top
            CardPosition.BOTTOM -> R.string.forestshuffle_section_bottom
            CardPosition.SIDES  -> R.string.forestshuffle_section_sides
        }
    )

    // ─── Table construction ────────────────────────────────────────────────────

    /** The sheet is long: rebuilding it keeps the current scroll position. */
    private fun buildTable() {
        binding.headerContainer.removeAllViews()
        binding.headerContainer.addView(buildHeaderRow())

        val table = binding.tableContainer
        table.removeAllViews()

        table.addView(buildSectionRow(getString(R.string.forestshuffle_section_trees)))
        TreeSpecies.entries.forEach { table.addView(buildTreeRow(it)) }
        table.addView(buildSaplingsRow())
        table.addView(buildSectionTotalRow { it.getTreesTotal(players) })

        for (position in CardPosition.entries) {
            table.addView(buildSectionRow(sectionTitle(position)))
            CountedCard.entries.filter { it.position == position }.forEach { table.addView(buildCountedRow(it)) }
            CardGroup.entries.filter { it.position == position }.forEach { group ->
                table.addView(buildGroupRow(group))
                val slots = players.maxOf { it.entries.getValue(group).size }
                for (slot in 0 until slots) table.addView(buildEntryRow(group, slot))
            }
            if (position == CardPosition.TOP) {
                table.addView(buildButterfliesRow())
                val slots = players.maxOf { it.butterflySets.size }
                for (slot in 0 until slots) table.addView(buildButterflySetRow(slot))
            }
            table.addView(buildSectionTotalRow { it.getPositionTotal(position) })
        }

        table.addView(buildSectionRow(getString(R.string.forestshuffle_section_cave)))
        table.addView(buildCaveRow())
        table.addView(buildTotalRow())

        binding.btnFinishGame.isEnabled = !gameOver
        binding.btnFinishGame.alpha = if (gameOver) 0.5f else 1f
    }

    // ─── Rows ─────────────────────────────────────────────────────────────────

    private fun buildHeaderRow(): LinearLayout {
        val row = makeRow(ROW_HEIGHT_DP)
        row.addView(makeLabelCell("", ROW_HEIGHT_DP, ContextCompat.getColor(this, R.color.header_cell_background)))
        for (player in players) {
            val cell = makeCell(player.playerName, ROW_HEIGHT_DP, bold = true)
            cell.background = cellDrawable(player.playerColor)
            cell.setTextColor(Color.WHITE)
            cell.maxLines = 1
            cell.ellipsize = TextUtils.TruncateAt.END
            row.addView(cell)
        }
        return row
    }

    /** Full-width separator between two parts of the sheet. */
    private fun buildSectionRow(title: String): TextView = TextView(this).apply {
        text = title
        gravity = Gravity.CENTER
        textSize = 13f
        setTypeface(null, Typeface.BOLD)
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(SECTION_HEIGHT_DP))
        background = cellDrawable(ContextCompat.getColor(this@ForestShuffleGameActivity, R.color.header_cell_background))
        setTextColor(ContextCompat.getColor(this@ForestShuffleGameActivity, R.color.header_cell_text))
    }

    /**
     * Cell with a centered score, an optional detail (quantities) in the bottom-right corner and
     * an optional "+" on the right.
     */
    private fun makeScoreCell(
        heightDp: Int,
        score: String,
        detail: String? = null,
        role: ScoreColorRole = ScoreColorRole.NEUTRAL,
        bgColor: Int = R.color.score_cell_background,
        showAdd: Boolean = false
    ): FrameLayout = FrameLayout(this).apply {
        layoutParams = LinearLayout.LayoutParams(0, dpToPx(heightDp), 1f)
        background = cellDrawable(ContextCompat.getColor(this@ForestShuffleGameActivity, bgColor))

        fun addText(value: String, size: Float, gravity: Int, configure: TextView.() -> Unit = {}) {
            addView(TextView(this@ForestShuffleGameActivity).apply {
                text = value
                textSize = size
                setTextColor(ContextCompat.getColor(this@ForestShuffleGameActivity, R.color.score_cell_text))
                val fill = gravity == Gravity.CENTER
                val dimension = if (fill) FrameLayout.LayoutParams.MATCH_PARENT else FrameLayout.LayoutParams.WRAP_CONTENT
                layoutParams = FrameLayout.LayoutParams(dimension, dimension, gravity).also {
                    if (!fill) {
                        it.marginEnd = dpToPx(4)
                        it.bottomMargin = dpToPx(2)
                    }
                }
                if (fill) this.gravity = Gravity.CENTER
                configure()
            })
        }

        addText(score, 15f, Gravity.CENTER) {
            if (role != ScoreColorRole.NEUTRAL) {
                setTypeface(null, Typeface.BOLD)
                setTextColor(role.toColor(this@ForestShuffleGameActivity))
            }
        }
        if (detail != null) addText(detail, 10f, Gravity.BOTTOM or Gravity.END) { alpha = 0.45f }
        if (showAdd) addText("+", 18f, Gravity.CENTER_VERTICAL or Gravity.END) { setTypeface(null, Typeface.BOLD) }
    }

    private fun editableBackground(filled: Boolean): Int = when {
        gameOver -> R.color.score_cell_background
        filled -> R.color.cell_editable_filled_bg
        else -> R.color.cell_editable_bg
    }

    private fun makeNameLabel(name: String, color: Int): TextView =
        makeLabelCell(name, ROW_HEIGHT_DP, color, textSize = 11f).apply {
            setTextColor(Color.WHITE)
            maxLines = 2
        }

    /**
     * A row with one score per player (null: not filled), colored best / worst, with the
     * quantities it comes from in the corner of each cell.
     */
    private fun buildValueRow(
        label: TextView,
        points: List<Int?>,
        details: List<String?>,
        onClick: (ForestShufflePlayerScore) -> Unit
    ): LinearLayout {
        val row = makeRow(ROW_HEIGHT_DP)
        row.addView(label)
        players.forEachIndexed { i, player ->
            val value = points[i]
            val cell = makeScoreCell(
                ROW_HEIGHT_DP,
                score = value?.toString() ?: "",
                detail = details[i],
                role = if (value == null) ScoreColorRole.NEUTRAL
                       else ScoreColorRole(value, points, higherIsBetter = true),
                bgColor = editableBackground(value != null)
            )
            if (!gameOver) cell.setOnClickListener { onClick(player) }
            row.addView(cell)
        }
        return row
    }

    private fun buildTreeRow(species: TreeSpecies): LinearLayout = buildValueRow(
        makeNameLabel(treeName(species), GameSymbols.DECIDUOUS_TREE.color),
        players.map { p -> p.trees[species]?.let { p.getTreePoints(species, players) } },
        players.map { p ->
            p.trees[species]?.let { count ->
                if (species == TreeSpecies.SILVER_FIR) "$count (${p.silverFirCards})" else count.toString()
            }
        }
    ) { showTreeCountPicker(it, species) }

    private fun buildCountedRow(card: CountedCard): LinearLayout = buildValueRow(
        makeLabelCell(countedStyle(card).emoji, ROW_HEIGHT_DP, countedStyle(card).color),
        players.map { p -> p.counts[card]?.let { p.getCountedPoints(card) } },
        players.map { p ->
            p.counts[card]?.let { count ->
                if (card.maxVariety != null) "$count (${p.variety[card] ?: 0})" else count.toString()
            }
        }
    ) { showCountedPicker(it, card) }

    /** Saplings score nothing by themselves: only their quantity is shown. */
    private fun buildSaplingsRow(): LinearLayout {
        val row = makeRow(ROW_HEIGHT_DP)
        row.addView(makeNameLabel(getString(R.string.forestshuffle_saplings), GameSymbols.DECIDUOUS_TREE.color))
        for (player in players) {
            val cell = makeScoreCell(
                ROW_HEIGHT_DP,
                score = "",
                detail = player.saplings?.toString(),
                bgColor = editableBackground(player.saplings != null)
            )
            if (!gameOver) cell.setOnClickListener {
                showCountPicker("${player.playerName} — ${getString(R.string.forestshuffle_saplings)}",
                    MAX_SAPLINGS, player.saplings) { player.saplings = it; buildTable() }
            }
            row.addView(cell)
        }
        return row
    }

    /**
     * Line of a list of entries: each cell shows the subtotal of the player, colored best / worst,
     * and a "+" adding an entry.
     */
    private fun buildListRow(
        emoji: String,
        color: Int,
        entriesOf: (ForestShufflePlayerScore) -> List<Int>,
        totalOf: (ForestShufflePlayerScore) -> Int,
        onAdd: (ForestShufflePlayerScore) -> Unit
    ): LinearLayout {
        val row = makeRow(ROW_HEIGHT_DP)
        row.addView(makeLabelCell(emoji, ROW_HEIGHT_DP, color))
        // Once anyone has an entry, the others are compared with a score of 0
        val used = players.any { entriesOf(it).isNotEmpty() }
        val totals = players.map(totalOf)
        players.forEachIndexed { i, player ->
            val cell = makeScoreCell(
                ROW_HEIGHT_DP,
                score = if (used) totals[i].toString() else "",
                role = if (used) ScoreColorRole(totals[i], totals, higherIsBetter = true)
                       else ScoreColorRole.NEUTRAL,
                bgColor = editableBackground(entriesOf(player).isNotEmpty()),
                showAdd = !gameOver
            )
            if (!gameOver) cell.setOnClickListener { onAdd(player) }
            row.addView(cell)
        }
        return row
    }

    private fun buildGroupRow(group: CardGroup): LinearLayout {
        val style = groupStyle(group)
        return buildListRow(style.emoji, style.color, { it.entries.getValue(group) }, { it.getGroupTotal(group) }) { player ->
            showScoreInput("${player.playerName} — ${style.emoji} +", null) {
                player.entries.getValue(group).add(it)
                buildTable()
            }
        }
    }

    private fun buildEntryRow(group: CardGroup, slot: Int): LinearLayout {
        val row = makeRow(ENTRY_ROW_HEIGHT_DP)
        row.addView(makeLabelCell("", ENTRY_ROW_HEIGHT_DP, groupStyle(group).color))
        for (player in players) {
            val value = player.entries.getValue(group).getOrNull(slot)
            val cell = makeScoreCell(ENTRY_ROW_HEIGHT_DP, score = value?.toString() ?: "")
            if (!gameOver && value != null) {
                cell.setOnClickListener { showEditEntryDialog(player, group, slot) }
            }
            row.addView(cell)
        }
        return row
    }

    private fun buildButterfliesRow(): LinearLayout = buildListRow(
        GameSymbols.BUTTERFLY.emoji, GameSymbols.BUTTERFLY.color,
        { it.butterflySets }, { it.getButterfliesTotal() }
    ) { player ->
        showButterflySetPicker("${player.playerName} — ${GameSymbols.BUTTERFLY.emoji} +", null) {
            player.butterflySets.add(it)
            buildTable()
        }
    }

    /** One butterfly collection per player: points, and number of species in the corner. */
    private fun buildButterflySetRow(slot: Int): LinearLayout {
        val row = makeRow(ENTRY_ROW_HEIGHT_DP)
        row.addView(makeLabelCell("", ENTRY_ROW_HEIGHT_DP, GameSymbols.BUTTERFLY.color))
        for (player in players) {
            val size = player.butterflySets.getOrNull(slot)
            val cell = makeScoreCell(
                ENTRY_ROW_HEIGHT_DP,
                score = size?.let { butterflySetPoints(it).toString() } ?: "",
                detail = size?.toString()
            )
            if (!gameOver && size != null) {
                cell.setOnClickListener { showEditButterflySetDialog(player, slot) }
            }
            row.addView(cell)
        }
        return row
    }

    /** "=" row closing a section, colored best / worst. */
    private fun buildSectionTotalRow(totalOf: (ForestShufflePlayerScore) -> Int): LinearLayout {
        val row = makeRow(ROW_HEIGHT_DP)
        row.addView(makeLabelCell(GameSymbols.SUBTOTAL, ROW_HEIGHT_DP, GameSymbols.SUBTOTAL_ACCENT).apply {
            setTextColor(Color.WHITE)
        })
        val totals = players.map(totalOf)
        for (total in totals) {
            val cell = makeCell(total.toString(), ROW_HEIGHT_DP, bold = true)
            cell.background = cellDrawable(ContextCompat.getColor(this, R.color.cell_calculated_bg))
            val role = ScoreColorRole(total, totals, higherIsBetter = true)
            cell.setTextColor(
                if (role != ScoreColorRole.NEUTRAL) role.toColor(this)
                else ContextCompat.getColor(this, R.color.score_calculated_cell_text)
            )
            row.addView(cell)
        }
        return row
    }

    private fun buildCaveRow(): LinearLayout = buildValueRow(
        makeLabelCell(GameSymbols.ROCK.emoji, ROW_HEIGHT_DP, GameSymbols.ROCK.color),
        players.map { it.cave },
        players.map { null }
    ) { player ->
        showCountPicker("${player.playerName} — ${GameSymbols.ROCK.emoji}", MAX_CAVE_CARDS, player.cave) {
            player.cave = it
            buildTable()
        }
    }

    private fun buildTotalRow(): LinearLayout {
        val row = makeRow(ROW_HEIGHT_DP)
        row.addView(makeLabelCell(GameSymbols.TOTAL, ROW_HEIGHT_DP, ContextCompat.getColor(this, R.color.cell_calculated_bg), calc = true))
        val allTotals = players.map { it.getTotal(players) }
        for (total in allTotals) {
            val cell = makeCell(total.toString(), ROW_HEIGHT_DP, bold = true, textSize = 16f)
            cell.background = cellDrawable(ContextCompat.getColor(this, R.color.cell_calculated_bg))
            var textColor = ContextCompat.getColor(this, R.color.score_calculated_cell_text)
            if (gameOver) {
                val role = ScoreColorRole(total, allTotals, higherIsBetter = true)
                if (role != ScoreColorRole.NEUTRAL) textColor = role.toColor(this)
            }
            cell.setTextColor(textColor)
            row.addView(cell)
        }
        return row
    }

    // ─── Dialogs ───────────────────────────────────────────────────────────────

    /** Drop-down list from 0 to [max]. */
    private fun showCountPicker(
        title: String,
        max: Int,
        current: Int?,
        onPicked: (Int) -> Unit
    ) {
        val dialog = AlertDialog.Builder(this)
            .setTitle(if (current != null) "✏️ $title" else title)
            .setItems((0..max).map { it.toString() }.toTypedArray()) { _, which -> onPicked(which) }
            .create()
        dialog.show()
        if (current != null) dialog.listView?.post { dialog.listView?.setSelection(current) }
    }

    private fun showTreeCountPicker(player: ForestShufflePlayerScore, species: TreeSpecies) {
        showCountPicker("${player.playerName} — ${treeName(species)}", MAX_TREES, player.trees[species]) { count ->
            player.trees[species] = count
            if (species == TreeSpecies.SILVER_FIR) {
                if (count == 0) player.silverFirCards = 0 else showSilverFirCardsPicker(player)
            }
            buildTable()
        }
    }

    private fun showSilverFirCardsPicker(player: ForestShufflePlayerScore) {
        showCountPicker(
            "${player.playerName} — ${getString(R.string.forestshuffle_silver_fir_cards)}",
            MAX_SILVER_FIR_CARDS,
            player.silverFirCards
        ) {
            player.silverFirCards = it
            buildTable()
        }
    }

    private fun showCountedPicker(player: ForestShufflePlayerScore, card: CountedCard) {
        val emoji = countedStyle(card).emoji
        val title = "${player.playerName} — $emoji"
        showCountPicker(title, card.maxCount, player.counts[card]) { count ->
            player.counts[card] = count
            val maxVariety = card.maxVariety
            if (maxVariety != null) {
                if (count == 0) player.variety[card] = 0
                else showCountPicker(
                    "$title ${getString(
                        if (card == CountedCard.BATS) R.string.forestshuffle_bat_species
                        else R.string.forestshuffle_plant_species
                    )}",
                    maxVariety,
                    player.variety[card]
                ) { player.variety[card] = it; buildTable() }
            }
            buildTable()
        }
    }

    private fun showButterflySetPicker(title: String, current: Int?, onPicked: (Int) -> Unit) {
        val labels = BUTTERFLY_SET_SIZES.map { it.toString() }.toTypedArray()
        val dialog = AlertDialog.Builder(this)
            .setTitle("$title ${getString(R.string.forestshuffle_butterfly_species)}")
            .setItems(labels) { _, which -> onPicked(BUTTERFLY_SET_SIZES[which]) }
            .create()
        dialog.show()
        if (current != null) dialog.listView?.post { dialog.listView?.setSelection(BUTTERFLY_SET_SIZES.indexOf(current)) }
    }

    private fun showEditButterflySetDialog(player: ForestShufflePlayerScore, slot: Int) {
        val current = player.butterflySets.getOrNull(slot) ?: return
        val title = "✏️ ${player.playerName} — ${GameSymbols.BUTTERFLY.emoji}"

        AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(arrayOf(
                getString(R.string.edit_entry, butterflySetPoints(current)),
                getString(R.string.delete)
            )) { _, which ->
                when (which) {
                    0 -> showButterflySetPicker(title, current) { player.butterflySets[slot] = it; buildTable() }
                    1 -> { player.butterflySets.removeAt(slot); buildTable() }
                }
            }
            .show()
    }

    /** Free score input. */
    private fun showScoreInput(title: String, current: Int?, onEntered: (Int) -> Unit) {
        val editText = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            filters = arrayOf(InputFilter.LengthFilter(3))
            setText(current?.toString() ?: "")
            selectAll()
        }
        val dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setView(editText)
            .setPositiveButton(R.string.ok) { _, _ -> editText.text.toString().toIntOrNull()?.let(onEntered) }
            .setNegativeButton(R.string.cancel, null)
            .create()
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
        dialog.show()
        editText.requestFocus()
    }

    private fun showEditEntryDialog(player: ForestShufflePlayerScore, group: CardGroup, slot: Int) {
        val values = player.entries.getValue(group)
        val current = values.getOrNull(slot) ?: return
        val title = "✏️ ${player.playerName} — ${groupStyle(group).emoji}"

        AlertDialog.Builder(this)
            .setTitle(title)
            .setItems(arrayOf(getString(R.string.edit_entry, current), getString(R.string.delete))) { _, which ->
                when (which) {
                    0 -> showScoreInput(title, current) { values[slot] = it; buildTable() }
                    1 -> { values.removeAt(slot); buildTable() }
                }
            }
            .show()
    }

    private fun confirmFinishGame() {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.finish_game_title))
            .setMessage(getString(R.string.finish_game_message))
            .setPositiveButton(getString(R.string.yes)) { _, _ ->
                gameOver = true
                buildTable()
                saveResultsAndShowSummary()
            }
            .setNegativeButton(getString(R.string.no), null)
            .show()
    }

    // ─── Save results ──────────────────────────────────────────────────────────

    private fun saveResultsAndShowSummary() {
        val isSoloGame = players.size == 1
        val totals = players.associate { it to it.getTotal(players) }
        val maxScore = totals.values.maxOrNull() ?: 0
        val winners = totals.filter { it.value == maxScore }.keys
        val isDraw = winners.size > 1
        val playedAt = System.currentTimeMillis()
        ScoreSheetManager.captureAndSave(
            this, GAME_TYPE, playedAt, binding.headerContainer, binding.tableContainer,
            minWidthDp = ScoreSheetManager.minSheetWidthDp(LABEL_COL_DP, players.size, 56)
        )
        lifecycleScope.launch {
            database.gameResultDao().insertGameResults(players.map { player ->
                GameResult(
                    gameType = GAME_TYPE, playerId = player.playerId,
                    playerName = player.playerName, score = player.getTotal(players),
                    isWinner = if (isSoloGame) false else (!isDraw && player in winners),
                    isDraw = if (isSoloGame) false else (isDraw && player in winners),
                    playedAt = playedAt
                )
            })
            val sorted = totals.entries.sortedByDescending { it.value }
            var rank = 1
            val entries = sorted.mapIndexed { i, (p, s) ->
                val r = if (i > 0 && s == sorted[i - 1].value) rank else { rank = i + 1; rank }
                GameResultsDialog.PlayerResult(p.playerName, p.playerColor, s, r)
            }
            GameResultsDialog.show(this@ForestShuffleGameActivity, entries, isDraw && !isSoloGame, " pts") { finish() }
        }
    }

    // ─── Cell builders ─────────────────────────────────────────────────────────

    private fun makeRow(heightDp: Int): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(heightDp))
        // Without this, LinearLayout aligns children on the text baseline of the tallest/most
        // prominent child. Rows mixing empty cells (no card entered yet) with filled/bold ones
        // then render each cell at a slightly different vertical offset.
        isBaselineAligned = false
    }

    private fun makeLabelCell(text: String, heightDp: Int, bgColor: Int, calc: Boolean = false, textSize: Float? = null): TextView = TextView(this).apply {
        this.text = text
        gravity = Gravity.CENTER
        this.textSize = textSize ?: if (calc) 16f else 22f
        setTypeface(null, Typeface.BOLD)
        maxLines = 1
        layoutParams = LinearLayout.LayoutParams(dpToPx(LABEL_COL_DP), dpToPx(heightDp))
        background = cellDrawable(bgColor)
        setTextColor(ContextCompat.getColor(this@ForestShuffleGameActivity,
            if (calc) R.color.score_calculated_cell_text else R.color.header_cell_text))
    }

    private fun makeCell(text: String, heightDp: Int, bold: Boolean, textSize: Float = 14f): TextView = TextView(this).apply {
        this.text = text
        gravity = Gravity.CENTER
        this.textSize = textSize
        if (bold) setTypeface(null, Typeface.BOLD)
        layoutParams = LinearLayout.LayoutParams(0, dpToPx(heightDp), 1f)
        background = cellDrawable(ContextCompat.getColor(this@ForestShuffleGameActivity, R.color.score_cell_background))
        setTextColor(ContextCompat.getColor(this@ForestShuffleGameActivity, R.color.score_cell_text))
    }

    private fun cellDrawable(bgColor: Int): GradientDrawable = GradientDrawable().apply {
        setColor(bgColor)
        setStroke(1, ContextCompat.getColor(this@ForestShuffleGameActivity, R.color.cell_border))
    }

    private fun dpToPx(dp: Int): Int = (dp * resources.displayMetrics.density).toInt()

    private fun showQuitGameDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.quit_game)
            .setMessage(R.string.quit_game_message)
            .setPositiveButton(R.string.yes) { _, _ -> finish() }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_forestshuffle_game, menu); return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> { showQuitGameDialog(); true }
            R.id.action_help -> { HelpDialogs.showAppHelp(this, GAME_TYPE); true }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
