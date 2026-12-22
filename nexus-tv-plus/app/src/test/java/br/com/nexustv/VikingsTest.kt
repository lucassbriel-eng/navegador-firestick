package br.com.nexustv
import java.io.*
import java.util.zip.*
import org.junit.Assert.*
import org.junit.Test
class VikingsTest {
    private fun pack(name:String,data:String):InputStream{
        val bytes=ByteArrayOutputStream()
        ZipOutputStream(bytes).use{it.putNextEntry(ZipEntry(name));it.write(data.toByteArray());it.closeEntry()}
        return bytes.toByteArray().inputStream()
    }
    @Test fun metadata(){
        assertEquals("2.1.4",Vikings.version("""<addon id="plugin.video.BrazucaPlay.Matrix" name="X" version="2.1.4">"""))
    }
    @Test fun zip(){
        val data="#EXTM3U\n#EXTINF:-1,SBT HD\nhttps://media.invalid/a.m3u8\n#EXTINF:-1,Band Minas\nhttps://media.invalid/b.m3u8"
        assertTrue(Vikings.lists(pack("default.py",data)).isEmpty())
        assertEquals("SBT",Vikings.lists(pack("root/list.m3u",data)).single().title)
    }
}
