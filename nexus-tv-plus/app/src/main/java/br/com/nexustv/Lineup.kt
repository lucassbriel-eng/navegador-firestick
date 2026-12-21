package br.com.nexustv

data class Service(val title: String, val station: Station? = null, val web: Channel? = null) {
    val key: String get() = station?.url ?: requireNotNull(web).url
    val subtitle: String get() = when {
        web != null -> web.info
        station?.tuned == true -> "TV aberta"
        else -> station?.group?.ifBlank { "Minha lista" } ?: "Minha lista"
    }
}

fun lineup(library: Library): List<Service> {
    val stations = library.stations.filterNot { TuningCatalog.excluded(it.title) || TuningCatalog.excluded(it.url) }.sortedBy {
        when (TuningCatalog.network(it.title)) {
            "Globo" -> 0
            "SBT" -> 1
            "Record" -> 2
            else -> if (it.tuned) 3 else 4
        }
    }
    val native = stations.map { Service(it.title, station = it) }
    return native + openTv.filter { ch ->
        native.none { it.key == ch.url || it.title.equals(ch.name, ignoreCase = true) }
    }.map { Service(it.name, web = it) }
}

fun nextIndex(index: Int, delta: Int, count: Int): Int {
    require(count > 0)
    return ((index + delta) % count + count) % count
}

fun zapPool(channels: List<Service>, current: Service?): List<Service> {
    val direct = channels.filter { it.station != null }
    return if (current?.station != null && direct.size >= 2) direct else channels
}
