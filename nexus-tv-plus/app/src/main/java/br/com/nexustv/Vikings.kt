package br.com.nexustv

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.URL
import java.util.zip.ZipInputStream
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.*

object Vikings {
    private const val base="https://raw.githubusercontent.com/vikingskoditeam/vikingskoditeam.github.io/master/matrix/plugin.video.BrazucaPlay.Matrix/"
    data class Report(val version:String,val items:List<Station>){
        val status get()=when {
            version.isBlank()->"Vikings indisponível • sintonia local"
            items.isEmpty()->"Vikings $version sem lista • sintonia local"
            else->"Vikings $version • verificando sinais"
        }
    }
    fun version(xml:String):String {
        val tag=xml.substringAfter("<addon ","").substringBefore('>')
        require(tag.contains("id=\"plugin.video.BrazucaPlay.Matrix\""))
        return requireNotNull(Regex("version=\"([0-9]{1,4}(?:\\.[0-9]{1,4}){1,3})\"").find(tag)).groupValues[1]
    }
    // Read data only in memory. Never install, extract to disk, or interpret Python.
    fun lists(input:InputStream):List<Station>{
        val items=linkedMapOf<String,Station>()
        ZipInputStream(input).use { z ->
            val buf=ByteArray(8192)
            var total=0
            var files=0
            while(true){
                val entry=z.nextEntry?:break
                require(++files<=256)
                val name=entry.name.lowercase()
                val data=if(name.endsWith(".m3u")||name.endsWith(".m3u8"))ByteArrayOutputStream() else null
                while(true){
                    val n=z.read(buf)
                    if(n<0)break
                    total+=n
                    require(total<=8*1024*1024)
                    if(data!=null){
                        require(data.size()+n<=Playlist.MAX_BYTES)
                        data.write(buf,0,n)
                    }
                }
                if(data!=null){
                    val raw=data.toString("UTF-8")
                    if(raw.contains("#EXT-X-",true))continue
                    for(s in Playlist.parse(raw)){
                        val title=Brazuca.canonical(s.title)?:continue
                        if(!s.url.substringBefore('?').endsWith(".m3u8",true)||TuningCatalog.excluded(s.url))continue
                        items[s.url]=Station(title,s.url,"Vikings",true)
                        require(items.size<=250)
                    }
                }
            }
        }
        return items.values.toList()
    }
    suspend fun inspect():Report=withContext(Dispatchers.IO){
        try{
            val v=version(downloadList(base+"addon.xml"))
            val c=URL(base+"plugin.video.BrazucaPlay.Matrix-$v.zip").openConnection() as HttpsURLConnection
            try{
                c.instanceFollowRedirects=false
                c.connectTimeout=6000
                c.readTimeout=8000
                check(c.responseCode==200)
                val data=c.inputStream.use{ it.readBytesBounded() }
                require(data.size>4 && data[0]==80.toByte() && data[1]==75.toByte())
                val found=lists(ByteArrayInputStream(data))
                Report(v,found.takeIf{ rows->rows.mapNotNull{TuningCatalog.network(it.title)}.containsAll(TuningCatalog.networks) }.orEmpty())
            }finally{c.disconnect()}
        }catch(e:CancellationException){throw e}
        catch(e:Exception){Report("",emptyList())}
    }
    private fun InputStream.readBytesBounded():ByteArray{
        val out=ByteArrayOutputStream()
        val buf=ByteArray(8192)
        while(true){
            val n=read(buf)
            if(n<0)break
            require(out.size()+n<=3*1024*1024)
            out.write(buf,0,n)
        }
        return out.toByteArray()
    }
}
