package com.qi.player

import com.qi.player.data.Song
import com.qi.player.util.LrcParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {
    @Test
    fun multipleTimestampsAndOffsetAreApplied() {
        val lines = LrcParser.parse("[offset:+100]\n[00:10.20][00:20.30]副歌")
        assertEquals(2, lines.size)
        assertEquals(10_100L, lines[0].timeMs)
        assertEquals(20_200L, lines[1].timeMs)
        assertEquals("副歌", lines[0].text)
    }

    @Test
    fun binarySearchFindsCurrentLyric() {
        val lines = LrcParser.parse("[00:01]一\n[00:03]三\n[00:05]五")
        assertEquals(-1, LrcParser.indexAt(lines, 500))
        assertEquals(1, LrcParser.indexAt(lines, 3_500))
        assertEquals(2, LrcParser.indexAt(lines, 60_000))
    }

    @Test
    fun qualityLabelsDoNotGuessUnknownAudio() {
        val song = Song(1, "content://test", "Title", "Artist", "Album", 0, 3_725_000, "", "audio/mpeg")
        assertTrue(!song.isHiRes)
        assertEquals("--:--", Song.formatDuration(0))
        assertEquals("62:05", Song.formatDuration(3_725_000))
    }
}
