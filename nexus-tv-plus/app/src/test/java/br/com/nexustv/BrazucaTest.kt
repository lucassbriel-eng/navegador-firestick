package br.com.nexustv
import org.junit.Assert.*
import org.junit.Test
class BrazucaTest {
    @Test fun index(){
        val names=Brazuca.names(listOf("GLOBO RJ","BAND MINAS","SBT","TV APARECIDA","RECORD","TV SENADO").joinToString("\n"){
            """#EXTINF:-1 group-title="CANAIS ABERTOS",[B][COLOR white]$it[/COLOR] [COLOR gold]HD[/COLOR][/B]"""
        })
        assertEquals(setOf("Globo RJ","SBT","Record"),names)
        assertTrue(Brazuca.matches("TV Globo",names))
        assertFalse(Brazuca.matches("Globo SP",names))
    }
    @Test fun links(){
        val prefix="plugin://plugin.video.f4mTester/?streamtype=TSDOWNLOADER&url="
        assertEquals("",Brazuca.direct(prefix+"http://media.invalid/a.m3u8"))
        val s=Playlist.parse("#EXTINF:-1,[B]Teste[/B]\n"+prefix+"https%3A%2F%2Fmedia.invalid%2Fa.m3u8&name=one").single()
        assertEquals("Teste",s.title)
        assertEquals("https://media.invalid/a.m3u8",s.url)
    }
}
