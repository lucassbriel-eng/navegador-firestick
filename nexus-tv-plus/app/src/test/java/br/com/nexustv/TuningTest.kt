package br.com.nexustv

import org.junit.Assert.*
import org.junit.Test

class TuningTest {
    private fun entry(id: String, url: String) = "#EXTINF:-1 tvg-id=\"$id.br@SD\",Nome\n$url\n"
    private val example = "https://tv.invalid/live.m3u8"

    @Test fun filtersByIdentifier() {
        val list = listOf("TVSenado", "TVCamara", "TVAparecida", "RedeVida", "RedeMinas", "BandMinas", "TVCultura")
            .joinToString("") { entry(it, example) }
        val result = TuningCatalog.candidates(list).single().single()
        assertEquals("TV Cultura", result.title)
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

    @Test fun requiresEveryPriorityNetworkPerSource() {
        val two = entry("Globorj", example) + entry("SBTNacional", example)
        assertFalse(TuningCatalog.eligible(two))
        assertTrue(TuningCatalog.eligible(two + entry("Record", example)))
    }

    @Test fun omittedAffiliatesCannotReappear() {
        val rows = listOf("REDE MINAS HD", "Band Minas", "Band MG", "Band Rio", "Band")
            .mapIndexed { i, name -> Station(name, "https://tv.invalid/$i.m3u8") }
        assertEquals(listOf("Band Rio", "Band"), lineup(Library(rows)).filter { it.station != null }.map { it.title })
        assertTrue(TuningCatalog.candidates(entry("Band", "https://tv.invalid/band-minas.m3u8")).isEmpty())
        val generic = entry("Band", example).replace(",Nome", ",Band Minas HD")
        assertTrue(TuningCatalog.candidates(generic).isEmpty())
    }
}
