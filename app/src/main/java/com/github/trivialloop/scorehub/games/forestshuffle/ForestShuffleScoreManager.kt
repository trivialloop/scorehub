package com.github.trivialloop.scorehub.games.forestshuffle

/**
 * Forest Shuffle (Lookout Games, 2023) base game scoring — one tally per player at the end of the game.
 *
 * Trees and a few species are entered as quantities and scored by the app. All other cards are
 * entered as free point values, one line per card (or group of cards).
 */
data class ForestShufflePlayerScore(
    val playerId: Long,
    val playerName: String,
    val playerColor: Int,
    val trees: MutableMap<TreeSpecies, Int> = mutableMapOf(),
    /** Cards played face down as trees: they count as trees, but not as a species. */
    var saplings: Int? = null,
    /** Total number of cards attached to all Silver Firs. */
    var silverFirCards: Int = 0,
    val entries: Map<CardGroup, MutableList<Int>> = CardGroup.entries.associateWith { mutableListOf<Int>() },
    var cave: Int? = null,
    val counts: MutableMap<CountedCard, Int> = mutableMapOf(),
    /** Second quantity of the species scored from two numbers (see [CountedCard]). */
    val variety: MutableMap<CountedCard, Int> = mutableMapOf(),
    /** Number of different species in each butterfly collection. */
    val butterflySets: MutableList<Int> = mutableListOf()
) {
    fun getTreeCount(): Int = trees.values.sum() + (saplings ?: 0)

    fun getSpeciesCount(): Int = trees.values.count { it > 0 }

    /** Points of one tree species. [players] is needed because Lindens are compared between players. */
    fun getTreePoints(species: TreeSpecies, players: List<ForestShufflePlayerScore>): Int {
        val count = trees[species] ?: 0
        if (count == 0) return 0
        return when (species) {
            TreeSpecies.LINDEN -> {
                val most = players.maxOfOrNull { it.trees[species] ?: 0 } ?: 0
                if (count >= most) count * 3 else count
            }
            TreeSpecies.OAK -> if (getSpeciesCount() == TreeSpecies.entries.size) count * 10 else 0
            TreeSpecies.SILVER_FIR -> silverFirCards * 2
            TreeSpecies.BIRCH -> count
            TreeSpecies.BEECH -> if (count >= 4) count * 5 else 0
            TreeSpecies.SYCAMORE -> count * getTreeCount()
            TreeSpecies.DOUGLAS_FIR -> count * 5
            TreeSpecies.HORSE_CHESTNUT -> minOf(count, 7).let { it * it }
        }
    }

    fun getTreesTotal(players: List<ForestShufflePlayerScore>): Int =
        TreeSpecies.entries.sumOf { getTreePoints(it, players) }

    fun getCountedPoints(card: CountedCard): Int {
        val count = counts[card] ?: 0
        if (count == 0) return 0
        val variety = variety[card] ?: 0
        return when (card) {
            CountedCard.FIREFLIES   -> listOf(0, 10, 15, 20)[minOf(count, 4) - 1]
            CountedCard.SALAMANDERS -> listOf(5, 15, 25)[minOf(count, 3) - 1]
            CountedCard.TOADS       -> count * 5
            CountedCard.DIGITALIS   -> count * (listOf(1, 3, 6, 10, 15).getOrNull(minOf(variety, 5) - 1) ?: 0)
            CountedCard.HARES       -> count * count
            CountedCard.BATS        -> if (variety >= 3) count * 5 else 0
        }
    }

    fun getButterfliesTotal(): Int = butterflySets.sumOf { butterflySetPoints(it) }

    fun getGroupTotal(group: CardGroup): Int = entries.getValue(group).sum()

    /** Subtotal of the cards above, below or beside the trees. */
    fun getPositionTotal(position: CardPosition): Int =
        CountedCard.entries.filter { it.position == position }.sumOf { getCountedPoints(it) } +
                CardGroup.entries.filter { it.position == position }.sumOf { getGroupTotal(it) } +
                if (position == CardPosition.TOP) getButterfliesTotal() else 0

    fun getTotal(players: List<ForestShufflePlayerScore>): Int =
        getTreesTotal(players) + CardPosition.entries.sumOf { getPositionTotal(it) } + (cave ?: 0)
}

enum class TreeSpecies {
    LINDEN,
    OAK,
    SILVER_FIR,
    BIRCH,
    BEECH,
    SYCAMORE,
    DOUGLAS_FIR,
    HORSE_CHESTNUT
}

/** Position of a card around the trees. */
enum class CardPosition { TOP, BOTTOM, SIDES }

/** Species scored by the app. [maxVariety] is set when a second quantity is needed. */
enum class CountedCard(val position: CardPosition, val maxCount: Int, val maxVariety: Int? = null) {
    FIREFLIES(CardPosition.BOTTOM, 5),
    SALAMANDERS(CardPosition.BOTTOM, 4),
    /** Only the toads sharing a spot with another toad. */
    TOADS(CardPosition.BOTTOM, 6),
    /** Second quantity: number of different plants. */
    DIGITALIS(CardPosition.BOTTOM, 4, maxVariety = 5),
    HARES(CardPosition.SIDES, 15),
    /** Second quantity: number of different bat species. */
    BATS(CardPosition.SIDES, 20, maxVariety = 6)
}

/** Selectable sizes of a butterfly collection. */
val BUTTERFLY_SET_SIZES: List<Int> = (1..8).toList()

fun butterflySetPoints(speciesCount: Int): Int =
    listOf(0, 3, 6, 12, 20, 35, 55, 80).getOrElse(speciesCount - 1) { 0 }

/** One "free score" line of the sheet. */
enum class CardGroup(val position: CardPosition) {
    TOP_BIRDS(CardPosition.TOP),
    BOTTOM_MUSHROOMS(CardPosition.BOTTOM),
    BOTTOM_INSECTS(CardPosition.BOTTOM),
    BOTTOM_PLANTS(CardPosition.BOTTOM),
    BOTTOM_OTHERS(CardPosition.BOTTOM),
    SIDE_BIRDS(CardPosition.SIDES),
    SIDE_INSECTS(CardPosition.SIDES),
    SIDE_OTHERS(CardPosition.SIDES)
}
