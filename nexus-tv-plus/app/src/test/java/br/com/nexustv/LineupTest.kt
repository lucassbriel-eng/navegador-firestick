package br.com.nexustv

import org.junit.Assert.*
import org.junit.Test

class LineupTest {
    private fun entry(id: String, suffix: String) =
        "#EXTINF:-1 tvg-id=\"$id.br\",Teste\nhttps://media.invalid/$suffix.m3u8\n"

    @Test fun quickSearchSpansNetworksAndRegions() {
        val m3u = entry("Band","b") + entry("Record","r") + entry("TVGloboSaoPaulo","sp") +
            entry("SBTNacional","s") + entry("RedeGlobo","g") + entry("RedeGlobo","g")
        val passes = TuningCatalog.rounds(TuningCatalog.candidates(m3u), true)
        assertEquals(listOf("TV Globo", "SBT", "Record"), passes.first().map { it.title })
        assertEquals("Globo SP", passes.last().single().title)
    }

    @Test fun nativeIsPreferredAndCableKeysWrap() {
        val station = Station("TV Cultura", "https://test.invalid/show.m3u8")
        val guide = lineup(Library(listOf(station)))
        assertEquals(1, guide.count { it.title == "TV Cultura" })
        assertEquals(station, guide.first().station)
        assertEquals(guide.lastIndex, nextIndex(0, -1, guide.size))
        assertEquals(0, nextIndex(guide.lastIndex, 1, guide.size))
    }

    @Test fun rejectsNewsAndReligiousChannels() {
        val raw = entry("RecordNews","rn") + entry("SBTNews","sn") + entry("RedeVida","rv")
        assertTrue(TuningCatalog.candidates(raw).isEmpty())
    }

    @Test fun channelKeysKeepNativePlayerOpen() {
        val all = lineup(Library(listOf(Station("A", "https://test.invalid/a"), Station("B", "https://test.invalid/b"))))
        assertEquals(listOf("A", "B"), zapPool(all, all.first()).map { it.title })
        assertEquals(all, zapPool(all, all.last()))
    }
}
