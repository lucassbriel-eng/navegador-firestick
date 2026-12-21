package br.com.nexustv

import java.net.URI

object TuningCatalog {
    const val source = "https://raw.githubusercontent.com/iptv-org/iptv/577790691b369b4393dd25ca5e2422f5005d6a0d/streams/br.m3u"
    const val alternate = "https://raw.githubusercontent.com/SamuelSantos-R/cattv-playlist/9a46d0fbb047adcbb1726fd6d2323388551464c6/playlist/br.m3u"
    private val broadcast = linkedMapOf(
        "RedeGlobo" to "TV Globo", "SBTNacional" to "SBT", "Record" to "Record",
        "TVGloboSaoPaulo" to "Globo SP", "SBTInterior" to "SBT Interior",
        "RecordTVSaoPaulo" to "Record SP", "SBTCuiaba" to "SBT Cuiabá",
        "SBTNovaMutum" to "SBT Nova Mutum", "SBTRondonopolis" to "SBT Rondonópolis",
        "RecordTVInteriorSP" to "Record Interior", "TVGloboBrasilia" to "Globo Brasília",
        "RedeMinas" to "Rede Minas", "TVCultura" to "TV Cultura", "TVBrasil" to "TV Brasil",
        "Band" to "Band", "RedeTV" to "RedeTV!",
        "TVGazeta" to "TV Gazeta",
        "TVUFOP" to "TV UFOP", "TVSuldeMinas" to "TV Sul de Minas",
        "TVACritica" to "TV A Crítica", "TVAldeia" to "TV Aldeia", "RedeMeioNorte" to "Meio Norte",
        "TVEncontrodasAguas" to "TV Encontro das Águas", "TVERS" to "TVE RS",
        "TVGuara" to "TV Guará", "TVLitoralRN" to "TV Litoral RN", "TVVilaReal" to "TV Vila Real",
        "TVSulBahia" to "TV Sul Bahia", "TVFronteira" to "TV Fronteira", "TVBrasilOeste" to "TV Brasil Oeste",
        "TVClube" to "TV Clube", "UnisulTV" to "Unisul TV", "TVPantanalMS" to "TV Pantanal MS"
    )
    private val idTag = Regex("""tvg-id="([A-Za-z0-9]+)\.br(?:@[^"]*)?""" + "\"")
    fun network(title: String) = when {
        title.contains("Globo", true) -> "Globo"
        title.startsWith("SBT") -> "SBT"
        title.startsWith("Record") -> "Record"
        else -> null
    }

    // Test one alternative per network each round so one slow provider
    // cannot occupy the entire first pass.
    fun rounds(groups: List<List<Station>>, quick: Boolean): List<List<Station>> {
        val eligible = groups.filter { it.isNotEmpty() && (!quick || network(it.first().title) != null) }
        val targets = eligible.groupBy { network(it.first().title) ?: it.first().title }
        val ordered = targets.values.map { byRegion ->
            (0 until 5).flatMap { i -> byRegion.mapNotNull { it.getOrNull(i) } }.distinctBy { it.url }
        }
        return (0 until (ordered.maxOfOrNull { it.size } ?: 0)).map { i ->
            ordered.mapNotNull { it.getOrNull(i) }
        }
    }

    fun candidates(raw: String): List<List<Station>> {
        val groups = mutableMapOf<String, MutableList<Station>>()
        var channel: String? = null
        for (row in raw.lineSequence()) {
            val line = row.trim()
            if (line.startsWith("#EXTINF:")) {
                channel = idTag.find(line)?.groupValues?.get(1)?.let { broadcast[it] }
                continue
            }
            if (line.isEmpty() || line.startsWith('#')) continue
            val name = channel ?: continue
            channel = null
            if (line.length > 2048) continue
            val uri = runCatching { URI(line) }.getOrNull() ?: continue
            val host = uri.host ?: continue
            if (uri.scheme != "https" || uri.userInfo != null || uri.port !in listOf(-1, 443, 8443) ||
                !host.matches(Regex("[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")) ||
                !uri.path.orEmpty().endsWith(".m3u8", true)) continue
            groups.getOrPut(name) { mutableListOf() }.add(Station(name, line, "Sintonia local", true))
        }
        return broadcast.values.mapNotNull { name -> groups[name]?.distinctBy { it.url }?.take(5) }
    }
}
