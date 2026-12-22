package com.github.trivialloop.scorehub.games.forestshuffle

import org.junit.Assert.assertEquals
import org.junit.Test

class ForestShuffleScoreManagerTest {

    private fun player(vararg trees: Pair<TreeSpecies, Int>) =
        ForestShufflePlayerScore(1L, "Alice", 0xFF0000, mutableMapOf(*trees))

    private fun points(ps: ForestShufflePlayerScore, species: TreeSpecies) = ps.getTreePoints(species, listOf(ps))

    @Test
    fun `birch and douglas fir score per tree`() {
        val ps = player(TreeSpecies.BIRCH to 3, TreeSpecies.DOUGLAS_FIR to 2)
        assertEquals(3, points(ps, TreeSpecies.BIRCH))
        assertEquals(10, points(ps, TreeSpecies.DOUGLAS_FIR))
    }

    @Test
    fun `beeches need at least four`() {
        assertEquals(0, points(player(TreeSpecies.BEECH to 3), TreeSpecies.BEECH))
        assertEquals(20, points(player(TreeSpecies.BEECH to 4), TreeSpecies.BEECH))
    }

    @Test
    fun `horse chestnuts are capped at seven`() {
        assertEquals(9, points(player(TreeSpecies.HORSE_CHESTNUT to 3), TreeSpecies.HORSE_CHESTNUT))
        assertEquals(49, points(player(TreeSpecies.HORSE_CHESTNUT to 9), TreeSpecies.HORSE_CHESTNUT))
    }

    @Test
    fun `sycamores count every tree and sapling`() {
        val ps = player(TreeSpecies.SYCAMORE to 2, TreeSpecies.BIRCH to 3)
        ps.saplings = 1
        assertEquals(12, points(ps, TreeSpecies.SYCAMORE))
    }

    @Test
    fun `oaks need the eight species`() {
        val ps = player(TreeSpecies.OAK to 2)
        ps.saplings = 10
        assertEquals(0, points(ps, TreeSpecies.OAK))
        TreeSpecies.entries.filter { it != TreeSpecies.OAK }.forEach { ps.trees[it] = 1 }
        assertEquals(20, points(ps, TreeSpecies.OAK))
    }

    @Test
    fun `lindens score triple for the leaders including ties`() {
        val a = player(TreeSpecies.LINDEN to 3)
        val b = player(TreeSpecies.LINDEN to 3)
        val c = player(TreeSpecies.LINDEN to 2)
        val all = listOf(a, b, c)
        assertEquals(9, a.getTreePoints(TreeSpecies.LINDEN, all))
        assertEquals(9, b.getTreePoints(TreeSpecies.LINDEN, all))
        assertEquals(2, c.getTreePoints(TreeSpecies.LINDEN, all))
    }

    @Test
    fun `silver firs score their attached cards`() {
        val ps = player(TreeSpecies.SILVER_FIR to 2)
        ps.silverFirCards = 5
        assertEquals(10, points(ps, TreeSpecies.SILVER_FIR))
    }

    @Test
    fun `total adds trees, card lines and cave`() {
        val ps = player(TreeSpecies.DOUGLAS_FIR to 1)
        ps.entries.getValue(CardGroup.TOP_BIRDS).addAll(listOf(5, 3))
        ps.entries.getValue(CardGroup.SIDE_OTHERS).add(15)
        ps.cave = 4
        assertEquals(32, ps.getTotal(listOf(ps)))
    }

    @Test
    fun `empty sheet scores zero`() {
        val ps = player()
        assertEquals(0, ps.getTotal(listOf(ps)))
    }

    private fun counted(card: CountedCard, count: Int, variety: Int = 0): Int {
        val ps = player()
        ps.counts[card] = count
        ps.variety[card] = variety
        return ps.getCountedPoints(card)
    }

    @Test
    fun `fireflies and salamanders follow their tables`() {
        assertEquals(0, counted(CountedCard.FIREFLIES, 1))
        assertEquals(20, counted(CountedCard.FIREFLIES, 5))
        assertEquals(15, counted(CountedCard.SALAMANDERS, 2))
        assertEquals(25, counted(CountedCard.SALAMANDERS, 4))
    }

    @Test
    fun `toads and hares`() {
        assertEquals(20, counted(CountedCard.TOADS, 4))
        assertEquals(16, counted(CountedCard.HARES, 4))
    }

    @Test
    fun `each digitalis scores by number of different plants`() {
        assertEquals(12, counted(CountedCard.DIGITALIS, 2, variety = 3))
        assertEquals(0, counted(CountedCard.DIGITALIS, 2))
    }

    @Test
    fun `bats need three different species`() {
        assertEquals(0, counted(CountedCard.BATS, 6, variety = 2))
        assertEquals(30, counted(CountedCard.BATS, 6, variety = 3))
    }

    @Test
    fun `total includes counted species and butterfly collections`() {
        val ps = player()
        ps.counts[CountedCard.HARES] = 3
        ps.butterflySets.addAll(listOf(4, 2))
        assertEquals(24, ps.getTotal(listOf(ps)))
    }

    @Test
    fun `position subtotals gather counted species, free lines and butterflies`() {
        val ps = player()
        ps.entries.getValue(CardGroup.TOP_BIRDS).add(5)
        ps.butterflySets.add(3)
        ps.counts[CountedCard.TOADS] = 2
        ps.counts[CountedCard.HARES] = 3
        ps.entries.getValue(CardGroup.SIDE_OTHERS).add(4)
        assertEquals(11, ps.getPositionTotal(CardPosition.TOP))
        assertEquals(10, ps.getPositionTotal(CardPosition.BOTTOM))
        assertEquals(13, ps.getPositionTotal(CardPosition.SIDES))
        assertEquals(34, ps.getTotal(listOf(ps)))
    }
}
