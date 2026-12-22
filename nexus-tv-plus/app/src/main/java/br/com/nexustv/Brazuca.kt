package br.com.nexustv

import java.net.URI
import java.net.URLDecoder
import kotlinx.coroutines.*

object Brazuca {
    private val markup=Regex("""\[(?:/?(?:B|I|COLOR|UPPERCASE|LIGHT)(?: [^]]*)?)\]""",RegexOption.IGNORE_CASE)
    fun clean(label:String)=label.replace(markup,"").trim()
    private val aliases=mapOf("BAND" to "Band","GLOBO RJ" to "Globo RJ","GLOBO SP" to "Globo SP",
        "GLOBO" to "TV Globo","RECORD" to "Record","REDE TV" to "RedeTV!","SBT" to "SBT",
        "TV CULTURA" to "TV Cultura","TV GAZETA" to "TV Gazeta","TV BRASIL" to "TV Brasil")
    fun canonical(title:String)=aliases[clean(title).uppercase().removeSuffix(" HD").removeSuffix(" SD").trim()]
    fun names(raw:String):Set<String> = raw.lineSequence().filter {
        it.startsWith("#EXTINF:") && it.contains("group-title=\"CANAIS ABERTOS\"",true)
    }.mapNotNull {
        aliases[clean(it.substringAfterLast(',')).uppercase().removeSuffix(" HD").removeSuffix(" SD").trim()]
    }.toSet()

    // Metadata only. Never connect to the stream URLs in the legacy index.
    suspend fun index():Set<String> = withContext(Dispatchers.IO){
        (1..4).map { n -> async {
            runCatching {
                val raw=downloadList("https://raw.githubusercontent.com/Williampdl10092002/brazucaplay/master/addons/play$n.m3u")
                names(raw).takeIf{list->"Record" in list && "SBT" in list && list.any{it.startsWith("Globo")}}.orEmpty()
            }.getOrDefault(emptySet())
        }}.awaitAll().flatten().toSet()
    }

    fun matches(title:String,index:Set<String>):Boolean =
        title in index || (title=="TV Globo" && index.any{it.startsWith("Globo")})

    // For user-supplied files, interpret only an explicit HTTPS media URL.
    fun direct(line:String):String {
        if(!line.startsWith("plugin://plugin.video.f4mTester/?",true))return line
        val value=line.substringAfter('?').split('&').firstOrNull{it.startsWith("url=")}?.drop(4)?:return ""
        return runCatching {
            val url=if(value.startsWith("https://"))value else URLDecoder.decode(value,"UTF-8")
            val u=URI(url)
            require(u.scheme=="https" && u.userInfo==null && !u.host.isNullOrBlank())
            require(u.path.lowercase().substringAfterLast('.') in setOf("m3u8","mp4","mpd","webm","mkv"))
            url
        }.getOrDefault("")
    }
}
