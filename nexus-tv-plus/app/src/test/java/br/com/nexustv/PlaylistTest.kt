package br.com.nexustv

import org.junit.Assert.*
import org.junit.Test

class PlaylistTest {
    private val url = "https://demo.invalid/live.m3u8"
    private val station = Station("Teste", url, "Grupo")

    @Test fun metadataAndBom() {
        val source = "\uFEFF#EXTM3U\r\n#EXTINF:-1 group-title=\"Grupo\",Teste\r\n$url"
        assertEquals(listOf(station), Playlist.parse(source))
    }

    @Test fun rejectsUnsupportedInputsAndResetsMetadata() {
        val list = "#EXTINF:-1,Inválida\nfile:///a\nhttp://demo.invalid\nhttps://a:b@demo.invalid\n$url"
        assertEquals(listOf(Station("demo.invalid", url)), Playlist.parse(list))
    }

    @Test fun duplicateDoesNotLoseFavorite() {
        val original = Library().merge(listOf(station)).toggle(url)
        val result = original.merge(Playlist.parse("$url\n$url"))
        assertEquals(1, result.stations.size)
        assertTrue(result.favorites.contains(url))
        assertTrue(result.toggle(url).favorites.isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectEmptyReplacement() { Library(listOf(station)).merge(emptyList()) }

    @Test(expected = IllegalArgumentException::class)
    fun hlsIsNotAChannelList() { Playlist.parse("#EXTM3U\n#EXT-X-VERSION:3\n$url") }

    @Test(expected = IllegalArgumentException::class)
    fun boundedRead() { Playlist.read(ByteArray(Playlist.MAX_BYTES + 1).inputStream()) }

    @Test(expected = IllegalArgumentException::class)
    fun limitItems() { Playlist.parse((0..2000).joinToString("\n") { "$url?id=$it" }) }
}
