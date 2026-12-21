package br.com.nexustv

import org.junit.Assert.*
import org.junit.Test

class AutomaticTest {
    private fun signal(title: String, path: String) =
        Station(title, "https://example.invalid/$path.m3u8", "Sintonia local", true)
    private val globo = signal("TV Globo", "g")
    private val record = signal("Record", "r")
    private val manual = signal("Particular", "m").copy(tuned=false)
    private val original = Library(listOf(globo,record,manual), setOf(globo.url,manual.url))

    @Test fun bootAndRefreshSchedule() {
        val now = 20 * REFRESH_MS
        assertTrue(needsUpdate(now, now - 1, false))
        assertFalse(needsUpdate(now, now - REFRESH_MS + 1, true))
        assertTrue(needsUpdate(now, now - REFRESH_MS, true))
        assertTrue(needsUpdate(now, now + 60000, true))
        assertTrue(needsUpdate(now, 0, true))
    }

    @Test fun emptyResultDoesNotLoseTheSavedLineup() {
        assertEquals(original, original.withSignals(emptyList(), true))
    }

    @Test fun newEndpointKeepsStarsAndUntestedChannels() {
        val changed = signal("TV Globo","alternate")
        val refresh = original.withSignals(listOf(changed),false)
        assertEquals(setOf(manual.url,changed.url),refresh.favorites)
        assertTrue(record in refresh.stations)
        assertFalse(globo in refresh.stations)
        assertEquals(3,refresh.stations.size)
    }

    @Test fun finalUpdateKeepsManualAndDropsDiscontinuedServices() {
        val updated = original.withSignals(listOf(globo,globo),true)
        assertEquals(setOf(manual,globo),updated.stations.toSet())
        assertEquals(original.favorites,updated.favorites)
    }

    @Test fun tabsShowOnlyRelevantChannels() {
        val regional=Service("Globo RJ",signal("Globo RJ","rio"))
        val national=Service(globo.title,globo)
        val culture=Service("TV Cultura",signal("TV Cultura","culture"))
        assertTrue(inSection(regional,2,emptySet()))
        assertFalse(inSection(national,2,emptySet()))
        assertTrue(inSection(culture,3,emptySet()))
        assertFalse(inSection(culture,2,emptySet()))
        assertTrue(inSection(national,1,original.favorites))
        assertFalse(inSection(culture,1,original.favorites))
    }

    @Test fun addingAffiliatesDoesNotPushSbtOrRecordDown() {
        val networks=listOf(globo,signal("SBT","s"),record)
        val variants=listOf(signal("Globo RJ","rio"),signal("SBT Interior","sp"))
        val channels=lineup(Library(networks+variants))
        assertEquals(networks,channels.take(3).map { it.station })
        assertEquals(variants,channels.drop(3).take(2).map { it.station })
    }
}
