package br.com.nexustv

import java.net.URI

data class Channel(val name: String, val info: String, val url: String, val embedded: Boolean = false) {
    private val host = URI(url).host
    fun accepts(destination: String): Boolean = runCatching {
        val target = URI(destination)
        target.scheme == "https" && target.host == host && target.userInfo == null &&
            target.port in listOf(-1, 443)
    }.getOrDefault(false)
}

// Only first-party players and official viewing pages. No stream extraction.
val openTv = listOf(
    Channel("TV Cultura", "Cultura e educação", "https://culturaplay.tvcultura.com.br/channels/14/embed", true),
    Channel("Canal do Boi","SBA • página oficial","https://sba1.com/aovivo/canaldoboi"),
    Channel("Globo Minas","Globoplay • programas de Minas, sem sinal ao vivo garantido","https://globoplay.globo.com/categorias/globo-minas/"),
    Channel("SporTV","Globoplay • requer plano com o canal","https://globoplay.globo.com/sportv/ao-vivo/7339108/"),
    Channel("GloboNews","Globoplay • requer plano com o canal","https://globoplay.globo.com/globonews/ao-vivo/7339101/"),
)

val animeLists=listOf(
    Channel("Episódios dublados","YouTube","https://www.youtube.com/playlist?list=PLvdPoYtCK3rOY0PZs68GMsc0jFHNn0IXT"),
    Channel("Episódios completos","YouTube","https://www.youtube.com/playlist?list=PLvdPoYtCK3rNsMQ4zL-OpuWd0cwKZqbSN")
)
val shorts=listOf(
    "Big Buck Bunny" to "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8",
    "Sintel" to "https://storage.googleapis.com/shaka-demo-assets/sintel/dash.mpd",
    "Tears of Steel" to "https://download.blender.org/demo/movies/ToS/tears_of_steel_720p.mov"
).map { (title,url) ->
    Station(title,url,"Filmes • Blender Studio",synopsis="Curta independente do Blender Studio • áudio original")
}
