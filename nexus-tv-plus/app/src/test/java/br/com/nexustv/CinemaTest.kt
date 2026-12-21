package br.com.nexustv
import org.junit.Test
import org.junit.Assert.*
class CinemaTest {
 @Test fun groups(){
  val items=Playlist.parse("""#EXTM3U
#EXTINF:-1 group-title="Doramas" tvg-logo="https://example.org/a.jpg" description="Azul, verde",Teste S01E02
https://example.org/a.mp4
#EXTINF:-1 group-title="Futebol" start="1700000000" stop="1700007200",A x B
https://example.org/b.m3u8""")
  assertEquals("Doramas",items.first().kind())
  assertEquals("Teste S01E02",items.first().title)
  assertEquals("Azul, verde",items.first().synopsis)
  assertEquals("Jogos",items.last().kind())
  assertEquals("Em andamento",items.last().period(1700000010000))
  assertEquals("Encerrados",items.last().period(1700007200000))
  assertEquals("Séries",Station("Mar S02E03","https://example.org/a.mp4").kind())
  assertEquals("Filmes",Station("Mar","https://example.org/a.mp4").kind())
 }
}
