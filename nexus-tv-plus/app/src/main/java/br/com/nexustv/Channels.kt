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
val shorts=listOf("Big Buck Bunny","Sintel","Tears of Steel").map { title ->
    Station(title,"https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/"+title.replace(" ","")+".mp4",
        "Curtas • Blender Studio",synopsis="Curta independente do Blender Studio • áudio original")
}
