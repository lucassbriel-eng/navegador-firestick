"""Prepare offline UI tests in a disposable checkout. Never used for releases."""
from pathlib import Path
import os
assert os.environ.get("GITHUB_ACTIONS")=="true"
root=Path("app/src/main/java/br/com/nexustv")
p=root/"TuneScreen.kt"
s=p.read_text()
i=s.index('private suspend fun fetchCandidates()')
j=s.index('private suspend fun checkVideo(')
s=s[:i]+'''private suspend fun fetchCandidates(): Sources {
    val names=listOf("TV Globo","SBT","Record","Band","TV Cultura","TV Brasil","RedeTV!","Globo SP","TV Gazeta")
    return Sources(names.mapIndexed { n,title -> listOf(
        Station(title,"asset:///teste.mp4?canal=$n","Teste",true)
    ) },true)
}

'''+s[j:]
s=s.replace('&& player.isCurrentMediaItemLive','&& station.url.startsWith("asset:///")')
p.write_text(s)
p=root/"LiveSurface.kt"
s=p.read_text().replace('player.addListener(listener)','player.repeatMode=Player.REPEAT_MODE_ONE\n        player.addListener(listener)')
p.write_text(s)
p=root/"MainActivity.kt"
p.write_text(p.read_text().replace('window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)',''))
p=root/"Television.kt"
p.write_text(p.read_text().replace('if(auto)delay(8500)','if(auto)delay(120000)'))
p=root/"Brazuca.kt"
s=p.read_text()
p.write_text(s[:s.index('    suspend fun index')]+'''    suspend fun index()=setOf("SBT","Record","Globo RJ")
'''+s[s.index('    fun matches'):])
p=root/"Vikings.kt"
p.write_text(p.read_text().replace("suspend fun inspect()","suspend fun inspect()=Report(\"2.1.4\",emptyList())\n    suspend fun offlineUnused()"))
