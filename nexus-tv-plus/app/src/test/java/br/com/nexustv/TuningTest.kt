package br.com.nexustv

import org.junit.Assert.*
import org.junit.Test

class TuningTest {
    private fun entry(id: String, url: String) = "#EXTINF:-1 tvg-id=\"$id.br@SD\",Nome\n$url\n"
    private val example = "https://tv.invalid/live.m3u8"

    @Test fun filtersByIdentifier() {
        val list = listOf("TVSenado", "TVCamara", "TVAparecida", "RedeVida", "RedeMinas")
            .joinToString("") { entry(it, example) }
        val result = TuningCatalog.candidates(list).single().single()
        assertEquals("Rede Minas", result.title)
        assertTrue(result.tuned)
    }

    @Test fun restrictsSources() {
        val sources = listOf("http://tv.invalid/live.m3u8", "https://user@tv.invalid/a.m3u8",
            "file:///demo", "https://127.0.0.1/private.m3u8", "https://tv.invalid/page")
        assertTrue(TuningCatalog.candidates(sources.joinToString("") { entry("Band", it) }).isEmpty())
    }

    @Test fun groupsMirrorsWithoutDuplicateStreams() {
        val raw = entry("TVCultura", example)
        assertEquals(2, TuningCatalog.candidates(raw + raw + entry("TVCultura", example + "?alt=1")).single().size)
    }

    @Test fun replaceScanKeepsManualAndTransfersStars() {
        val old = Station("Teste", example, "Sintonia local", true)
        val manual = Station("Manual", example + "?mine=1")
        val library = Library(listOf(old, manual), setOf(old.url, manual.url))
        val fresh = old.copy(url = example + "?new=1")
        val updated = library.replaceTuned(listOf(fresh))
        assertEquals(listOf(manual, fresh), updated.stations)
        assertEquals(setOf(manual.url, fresh.url), updated.favorites)
    }

    @Test fun webNavigationIsBoundToOfficialHost() {
        for (channel in openTv) {
            assertTrue(channel.accepts(channel.url))
            assertFalse(channel.accepts(channel.url.replace("https:", "http:")))
            assertFalse(channel.accepts("https://other.invalid/"))
        }
    }
}
