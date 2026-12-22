package br.com.nexustv
import org.junit.Assert.*
import org.junit.Test
class ProviderTest{
 @Test fun providers(){
    assertEquals(2,animeLists.size)
    assertTrue(animeLists.all{it.url.startsWith("https://www.youtube.com/playlist?list=")})
    assertTrue(shorts.all{it.kind()=="Filmes"})
    assertEquals(3,shorts.size)
    assertTrue(openTv.filter{it.name in listOf("SporTV","GloboNews","Globo Minas")}.size==3)
    val direct=Station("Canal do Boi","https://test.invalid/live.m3u8",tuned=true)
    assertEquals(direct,lineup(Library(listOf(direct))).single{it.title==direct.title}.station)
 }
}
