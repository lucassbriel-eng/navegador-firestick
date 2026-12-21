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
    Channel("Rede Minas", "Minas Gerais", "https://redeminas.tv/aovivo/"),
    Channel("Band Minas", "Minas Gerais", "https://www.band.com.br/ao-vivo/band-minas-gerais")
)
