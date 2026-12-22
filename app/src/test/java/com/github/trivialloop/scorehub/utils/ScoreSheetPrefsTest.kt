package com.github.trivialloop.scorehub.utils

import org.junit.Assert.*
import org.junit.Test

class ScoreSheetPrefsTest {

    @Test fun `unlimited never deletes anything`() =
        assertEquals(0, ScoreSheetPrefs.excess(500, ScoreSheetPrefs.UNLIMITED))

    @Test fun `below the limit nothing is deleted`() =
        assertEquals(0, ScoreSheetPrefs.excess(4, 5))

    @Test fun `exactly at the limit nothing is deleted`() =
        assertEquals(0, ScoreSheetPrefs.excess(5, 5))

    @Test fun `above the limit the excess is deleted`() =
        assertEquals(3, ScoreSheetPrefs.excess(8, 5))

    @Test fun `limit of one keeps only the newest`() =
        assertEquals(9, ScoreSheetPrefs.excess(10, 1))

    @Test fun `steps are the expected ones`() =
        assertEquals(listOf(0, 1, 2, 3, 5, 10, 20, 30, 50, 100, ScoreSheetPrefs.UNLIMITED), ScoreSheetPrefs.LIMITS)

    @Test fun `unknown stored value falls back to the default index`() =
        assertEquals(ScoreSheetPrefs.LIMITS.indexOf(ScoreSheetPrefs.DEFAULT_LIMIT), ScoreSheetPrefs.indexOf(7))

    @Test fun `sheet width grows with the number of players`() =
        assertEquals(1073, ScoreSheetManager.minSheetWidthDp(65, 18, 56))

    @Test fun `screen sized sheet is still limited to 800 px wide`() =
        assertEquals(800f / 1080, ScoreSheetManager.sheetScale(1080, 2000, 2.75f, false), 0.001f)

    @Test fun `wide sheet keeps 2 px per dp`() =
        assertEquals(2f / 2.75f, ScoreSheetManager.sheetScale(2950, 3000, 2.75f, true), 0.001f)

    @Test fun `very wide sheet is capped at 2400 px`() =
        assertEquals(2400f / 5500, ScoreSheetManager.sheetScale(5500, 3000, 2.75f, true), 0.001f)

    @Test fun `long sheet is limited by its height`() =
        assertEquals(0.5f, ScoreSheetManager.sheetScale(1000, 16384, 2f, true), 0.001f)

    @Test fun `feature is disabled by default`() = 
        assertEquals(0, ScoreSheetPrefs.DEFAULT_LIMIT)
}
