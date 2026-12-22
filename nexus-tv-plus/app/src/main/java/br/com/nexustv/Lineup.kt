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
    val allowed = library.stations.filterNot {
        it.kind() !in listOf("Ao vivo","Jogos") || TuningCatalog.excluded(it.title) || TuningCatalog.excluded(it.url)
    }
    val leaders = TuningCatalog.networks.mapNotNull { network ->
        allowed.firstOrNull { it.tuned && TuningCatalog.network(it.title)==network }
            ?: allowed.firstOrNull { TuningCatalog.network(it.title)==network }
    }
    val stations = leaders + allowed.filterNot { it in leaders }.sortedBy {
        when {
            !it.tuned -> 3
            it.title in national -> 0
            it.title in cultural -> 1
            else -> 2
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

val cultural = setOf("TV Cultura", "TV Brasil", "TVE Bahia", "TVE RS", "TV UFG", "TV UFOP", "Unisul TV", "TV Encontro das Águas")
val national = setOf("TV Globo", "SBT", "Record", "Band", "RedeTV!", "TV Gazeta", "CNN Brasil", "Canal do Boi")

fun inSection(service: Service, section: Int, stars: Set<String>) = when (section) {
    1 -> service.key in stars
    2 -> service.title=="Globo Minas" || service.station?.tuned == true && service.title !in national && service.title !in cultural
    3 -> service.title in cultural
    else -> true
}

// An empty search must not replace a usable local library. During a scan,
// integrate newly confirmed channels without removing untested ones.
fun Library.withSignals(signals: List<Station>, complete: Boolean): Library {
    if (signals.isEmpty()) return this
    val byTitle = signals.distinctBy { it.title }.associateBy { it.title }.toMutableMap()
    val kept = stations.filter { it.tuned }.mapNotNull { old ->
        byTitle.remove(old.title) ?: old.takeUnless { complete }
    }
    val available = (2000 - stations.count { !it.tuned }).coerceAtLeast(0)
    return replaceTuned((kept + byTitle.values).take(available))
}

const val REFRESH_MS = 6L * 60 * 60 * 1000
fun needsUpdate(now: Long, last: Long, saved: Boolean) =
    !saved || last <= 0L || now < last || now - last >= REFRESH_MS
