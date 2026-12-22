package br.com.nexustv

import java.io.InputStream
import java.net.URI

data class Station(val title: String, val url: String, val group: String = "", val tuned: Boolean = false,
    val cover:String="", val start:Long=0, val end:Long=0, val source:String="", val synopsis:String="")
data class Library(val stations: List<Station> = emptyList(), val favorites: Set<String> = emptySet()) {
    fun merge(newItems: List<Station>): Library {
        require(newItems.isNotEmpty()) { "Nenhum endereço HTTPS válido. Sua lista foi mantida." }
        val merged = (stations + newItems).associateBy { it.url }.values.toList()
        require(merged.size <= 2000) { "O limite desta versão é de 2.000 itens." }
        return copy(stations = merged)
    }

    fun replaceTuned(items: List<Station>): Library {
        require(items.all { it.tuned })
        val manual = stations.filterNot { it.tuned }
        val updated = (manual + items).distinctBy { it.url }
        require(updated.size <= 2000)
        val oldStars = stations.filter { it.tuned && it.url in favorites }.map { it.title }.toSet()
        return Library(updated, updated.filter {
            it.url in favorites || (it.tuned && it.title in oldStars)
        }.map { it.url }.toSet())
    }

    fun toggle(url: String): Library {
        require(stations.any { it.url == url })
        return copy(favorites = if (url in favorites) favorites - url else favorites + url)
    }
}

object Playlist {
    const val MAX_BYTES = 1024 * 1024

    fun read(input: InputStream): String {
        val data = ByteArray(MAX_BYTES + 1)
        var count = 0
        while (count < data.size) {
            val n = input.read(data, count, data.size - count)
            if (n < 0) break
            count += n
        }
        require(count <= MAX_BYTES) { "Escolha um arquivo de até 1 MiB." }
        return String(data, 0, count, Charsets.UTF_8)
    }

    private val groupTag = Regex("group-title=\"([^\"]*)\"", RegexOption.IGNORE_CASE)

    fun parse(text: String): List<Station> {
        require(text.toByteArray().size <= MAX_BYTES) { "Escolha uma lista de até 1 MiB." }
        val items = linkedMapOf<String, Station>()
        var meta = ""
        var title = ""
        var group = ""
        for (raw in text.removePrefix("\uFEFF").lineSequence()) {
            val line = Brazuca.direct(raw.trim())
            if (line.startsWith("#EXT-X-", true)) {
                throw IllegalArgumentException("Para HLS, cole o endereço HTTPS do manifesto.")
            }
            if (line.startsWith("#EXTINF:", true)) {
                meta = line
                title = line.replace(Regex("\"[^\"]*\""), "").substringAfter(',',  "").trim().take(120)
                group = groupTag.find(line)?.groupValues?.get(1)?.take(60).orEmpty()
                continue
            }
            if (line.isEmpty() && raw.isNotBlank()){title="";meta="";group="";continue}
            if (line.isBlank() || line.startsWith('#')) continue
            val uri = if (line.length <= 4096) runCatching { URI(line) }.getOrNull() else null
            if (uri != null && uri.scheme == "https" && !uri.host.isNullOrBlank() &&
                uri.userInfo == null && (uri.port == -1 || uri.port in 1..65535)) {
                fun tag(key:String)=Regex("""(?:^|\s)$key="([^"]*)""""+ "",RegexOption.IGNORE_CASE).find(meta)?.groupValues?.get(1).orEmpty()
                fun time(key:String)=tag(key).toLongOrNull()?.let { if(it in 1..9999999999L) it*1000 else it } ?: 0L
                val art=tag("tvg-logo").takeIf { it.startsWith("https://") && it.length<=1024 }.orEmpty()
                items[line] = Station(Brazuca.clean(title).ifBlank { uri.host }, line, group,cover=art,start=time("start"),end=time("stop"),synopsis=tag("description").take(400))
                require(items.size <= 2000) { "Divida a lista em até 2.000 itens." }
            }
            meta = ""
            title = ""
            group = ""
        }
        return items.values.toList()
    }
}
