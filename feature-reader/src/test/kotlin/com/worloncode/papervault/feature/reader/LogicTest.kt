package com.worloncode.papervault.feature.reader

import com.worloncode.papervault.core.model.ReadingPlace
import com.worloncode.papervault.core.model.engine.PageSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {
    @Test fun tabsKeepTheirOrderAndDropTheOldest() {
        var tabs = emptyList<String>()
        repeat(MAX_TABS + 2) { tabs = withTab(tabs, "/a/$it.pdf") }
        assertEquals(MAX_TABS, tabs.size)
        assertEquals("/a/2.pdf", tabs.first())
        assertEquals(tabs, withTab(tabs, "/a/5.pdf"))
    }

    @Test fun tabsSurviveStoringEvenWithOddNames() {
        val tabs = listOf("/a/one two.pdf", "/a/line\nbreak.pdf", "/a/50%.pdf")
        assertEquals(tabs, decodeTabs(encodeTabs(tabs)))
        assertEquals(emptyList<String>(), decodeTabs(null))
    }

    @Test fun bookmarksToggleAndStaySorted() {
        val place = ReadingPlace(bookmarks = listOf(4)).bookmarked(1)
        assertEquals(listOf(1, 4), place.bookmarks)
        assertEquals(listOf(1), place.bookmarked(4).bookmarks)
    }

    @Test fun aSavedPageBeyondTheEndIsClamped() {
        assertEquals(2, resumePage(ReadingPlace(page = 9), 3))
        assertEquals(0, resumePage(ReadingPlace(page = -1), 3))
    }

    @Test fun goToPageCountsFromOne() {
        assertEquals(0, pageAsked(" 1 ", 5))
        assertNull(pageAsked("0", 5))
        assertNull(pageAsked("6", 5))
        assertNull(pageAsked("x", 5))
    }

    @Test fun pagesAreNeverDrawnPastTheLimits() {
        val a4 = PageSize(595f, 842f)
        assertEquals(1080, renderWidth(1080, a4))
        val wide = renderWidth(10_000, a4)
        assertTrue(wide <= MAX_RENDER_WIDTH)
        assertTrue(wide.toLong() * (wide * 842 / 595) <= MAX_RENDER_PIXELS)
        val strip = renderWidth(1080, PageSize(100f, 100_000f))
        assertTrue(strip.toLong() * strip * 1000 <= MAX_RENDER_PIXELS)
    }

    @Test fun findGoesRound() {
        assertEquals(0, stepHit(6, 7, 1))
        assertEquals(6, stepHit(0, 7, -1))
        assertEquals(-1, stepHit(0, 0, 1))
    }

    @Test fun textIsSplitIntoSentencesWithinTheLimit() {
        val text = "One. Two is 2.5 long!  Three"
        assertEquals(listOf("One.", "Two is 2.5 long!", "Three"), sentences(text, 100).map { text.substring(it) })
        val long = "alpha beta gamma delta"
        val parts = sentences(long, 12).map { long.substring(it) }
        assertEquals(listOf("alpha beta", "gamma delta"), parts)
        assertEquals(listOf("abcd", "efgh"), sentences("abcdefgh", 4).map { "abcdefgh".substring(it) })
    }

    @Test fun skippingCrossesSentences() {
        val lengths = listOf(10, 10, 10)
        assertEquals(1 to 5, skipFrom(lengths, 0, 0, 15))
        assertEquals(0 to 0, skipFrom(lengths, 1, 2, -40))
        assertNull(skipFrom(lengths, 2, 0, 15))
    }

    @Test fun highlightsAreListedByPage() {
        val marks = listOf(Marked(2, "later", null), Marked(0, "closing\nbalance", "check"))
        assertEquals(
            "# Highlights from a.pdf\n\n## Page 1\n\n- closing balance (note: check)\n\n## Page 3\n\n- later\n",
            exportHighlights("a.pdf", marks, markdown = true),
        )
        assertEquals(
            "Highlights from a.pdf\n\nPage 1\nclosing balance (note: check)\n\nPage 3\nlater\n",
            exportHighlights("a.pdf", marks, markdown = false),
        )
    }

    @Test fun onlyWebAndMailLinksLeaveTheApp() {
        assertTrue(opensOutside("HTTPS://example.com"))
        assertTrue(opensOutside("mailto:a@example.com"))
        assertFalse(opensOutside("file:///data/x"))
        assertFalse(opensOutside("javascript:alert(1)"))
        assertFalse(opensOutside("example.com"))
    }

    @Test
    fun viewChoicesSurviveAndBadTextIsIgnored() {
        val chosen = ViewSettings(ViewMode.Two, dark = true, lockBrightness = true, keepScreenOn = false)
        assertEquals(chosen, viewSettings(chosen.encoded()))
        assertEquals(ViewSettings(), viewSettings(null))
        assertEquals(ViewSettings(), viewSettings("Two,true"))
        assertEquals(ViewMode.Continuous, viewSettings("Sideways,false,false,true").mode)
    }

    @Test
    fun printingALongFileUsesSmallerPictures() {
        val a4 = PageSize(595f, 842f)
        assertEquals(1190, printWidth(a4, 1))
        val long = printWidth(a4, MAX_PRINTED_PICTURES)
        assertTrue(long in 300..600)
        assertTrue(long.toLong() * (long * 842 / 595) * MAX_PRINTED_PICTURES <= 101_000_000)
    }
}
