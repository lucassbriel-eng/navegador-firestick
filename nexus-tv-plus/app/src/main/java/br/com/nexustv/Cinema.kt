package br.com.nexustv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

internal val sections=listOf("Início","Ao vivo","Jogos","Filmes","Séries","Animes","Doramas","Novelas","ShortDrama","Explorar","Ajustes")
private val blue=Color(0xff2866ef)
private val ink=Color(0xff080a10)
private val pale=Color(0xffc0c9dc)
private val episode=Regex("""\bs\d{1,3}\s*e\d+|\btemporada\b|\b\d{1,2}x\d{2}\b""")
private val match=Regex("""\b(vs|x|versus)\b""")
fun Station.kind():String {
    if(tuned)return "Ao vivo"
    val g=group.lowercase()
    val s="$g ${title.lowercase()}"
    return when {
        "shortdrama" in s || "short drama" in s -> "ShortDrama"
        "dorama" in s || "k-drama" in s -> "Doramas"
        "anime" in s -> "Animes"
        "novela" in s -> "Novelas"
        "jogo" in g || "esport" in g || "sport" in g || "futebol" in g || match.containsMatchIn(s) -> "Jogos"
        "série" in s || "serie" in s || episode.containsMatchIn(s) || "/series/" in url -> "Séries"
        "filme" in g || "movie" in g || "vod" in g || "/movie/" in url ||
            url.substringBefore('?').substringAfterLast('.').lowercase() in listOf("mp4","mkv","webm","m4v") -> "Filmes"
        else -> "Ao vivo"
    }
}
fun Station.period(now:Long)=when {
    start<=0 -> "Sem horário"
    now<start -> "Próximos jogos"
    end<=start -> "Início informado"
    now<end -> "Em andamento"
    else -> "Encerrados"
}
private fun Station.note(now:Long):String {
    if(kind()!="Jogos") return group.ifBlank{kind()}
    return period(now)+if(start>0)"  ·  "+SimpleDateFormat("dd/MM HH:mm",Locale.getDefault()).format(Date(start)) else ""
}

@Composable private fun ChipTV(label:String,on:Boolean=false,m:Modifier=Modifier,showFocus:Boolean=true,click:()->Unit){
    var focus by remember { mutableStateOf(false) }
    val shape=RoundedCornerShape(22.dp)
    Text(label,fontSize=15.sp,fontWeight=FontWeight.SemiBold,color=if(focus && showFocus)ink else Color.White,
        modifier=m.onFocusChanged{focus=it.isFocused}.clip(shape).background(if(focus && showFocus)Color.White else if(on)blue else Color(0xff1c202b))
            .clickable(onClick=click).padding(horizontal=16.dp,vertical=12.dp),maxLines=1)
}
@Composable private fun Art(s:Station?,m:Modifier){
    val colors=listOf(0xff21498b,0xff684275,0xff156358,0xff983c29,0xff674527)
    Box(m.background(Brush.linearGradient(listOf(Color(colors[((s?.title?.hashCode()?:0) and Int.MAX_VALUE)%colors.size]),ink)))){
        Canvas(Modifier.fillMaxSize()){
            for(i in 1..8)drawCircle(Color.White.copy(alpha=.04f),size.width*(.09f+i*.043f),
                androidx.compose.ui.geometry.Offset(size.width*.81f,size.height*.35f),style=androidx.compose.ui.graphics.drawscope.Stroke(size.width*.018f))
        }
        if(!s?.cover.isNullOrEmpty())AsyncImage(s?.cover,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,ink.copy(alpha=.97f)))))
    }
}
@Composable fun Cinema(lib:Library,interact:()->Unit,live:()->Unit,settings:()->Unit,
    page:String, navigate:(String)->Unit, full:Boolean, menuFocus:Int, guideContent:@Composable ()->Unit){
    var q by rememberSaveable { mutableStateOf("") }
    var play by remember { mutableStateOf<Station?>(null) }
    var details by remember { mutableStateOf<Station?>(null) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit){while(true){delay(30000);now=System.currentTimeMillis()}}
    val all=remember(lib.stations){(lib.stations+shorts).distinctBy{it.url}.filterNot{TuningCatalog.excluded(it.title)||TuningCatalog.excluded(it.url)}}
    val groups=remember(all,page,q,now){
        when(page){
            "Início" -> all.filter{it !in shorts}.filter{it.kind()!="Ao vivo"}.groupBy{it.kind()}
            "Explorar" -> all.filter{it.title.contains(q,true)||it.group.contains(q,true)}.groupBy{it.kind()}
            "Jogos" -> all.filter{it.kind()==page}.sortedBy{it.start}.groupBy{it.period(now)}.toList()
                .sortedBy{listOf("Em andamento","Próximos jogos","Início informado","Sem horário","Encerrados").indexOf(it.first)}.toMap()
            else -> all.filter{it.kind()==page}.groupBy{it.group.ifBlank{page}}
        }
    }
    val context=androidx.compose.ui.platform.LocalContext.current
    val hero=groups.values.firstOrNull()?.firstOrNull()
    val requests=remember { sections.map { FocusRequester() } }
    val scroll=rememberLazyListState()
    if(play!=null){Video(requireNotNull(play)){play=null};return}
    val focusManager=androidx.compose.ui.platform.LocalFocusManager.current
    LaunchedEffect(page,menuFocus,full){
        if(full)return@LaunchedEffect
        withFrameNanos { }
        if(page=="Ao vivo" && menuFocus<0) focusManager.clearFocus(force=true)
        else requests[if(menuFocus>=0)menuFocus else if(page=="Início")1 else sections.indexOf(page)].requestFocus()
    }
    LaunchedEffect(page,q){scroll.scrollToItem(0)}
    BackHandler(page!="Início" && page!="Ao vivo"){navigate("Início");q=""}
    details?.let { s->
        AlertDialog(onDismissRequest={details=null},title={Text(s.title)},text={Text(listOf(s.note(now),s.synopsis).filter{it.isNotBlank()}.joinToString("\n\n"))},
            confirmButton={Button(onClick={details=null;play=s}){Text("Assistir")}},
            dismissButton={TextButton(onClick={details=null}){Text("Voltar")}})
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(ink).safeDrawingPadding()){
        val wide=maxWidth>maxHeight
        val pad=if(wide)32.dp else 16.dp
        Column{
            if(!full){
            Row(Modifier.fillMaxWidth().padding(horizontal=pad,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
                Text("TV",color=Color.White,fontWeight=FontWeight.Black,fontSize=24.sp)
                Text("Aberta",color=Color(0xff539aff),fontWeight=FontWeight.Black,fontSize=24.sp)
                Spacer(Modifier.weight(1f))
                Text(page,color=pale,fontSize=15.sp)
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal=pad),horizontalArrangement=Arrangement.spacedBy(7.dp)){
                sections.forEachIndexed { idx,name ->
                    ChipTV(name,page==name,Modifier.focusRequester(requests[idx]),page!="Ao vivo" || menuFocus==idx){
                        interact()
                        when(name){"Ao vivo"->live();"Ajustes"->settings();else->{navigate(name);q=""}}
                    }
                }
            }
            }
            if(page=="Ao vivo") guideContent() else LazyColumn(Modifier.fillMaxSize(),state=scroll,contentPadding=PaddingValues(top=14.dp,bottom=36.dp),verticalArrangement=Arrangement.spacedBy(18.dp)){
                if(page=="Animes")item{
                    Column(Modifier.fillMaxWidth().padding(horizontal=pad).clip(RoundedCornerShape(18.dp))
                        .background(Brush.linearGradient(listOf(Color(0xff182f65),Color(0xff251736)))).padding(20.dp),
                        verticalArrangement=Arrangement.spacedBy(12.dp)){
                        Text("YOUTUBE   /   ANIMES",color=Sea,fontWeight=FontWeight.Bold,fontSize=13.sp)
                        Text("Escolha uma playlist",color=Color.White,fontWeight=FontWeight.Black,fontSize=24.sp)
                        Text("Os episódios abrem no YouTube. Voltar retorna ao catálogo.",color=pale)
                        animeLists.forEach { ch->ChipTV(ch.name,true){interact();openProvider(context,ch)} }
                    }
                }
                if(page=="Explorar")item{OutlinedTextField(q,{q=it},Modifier.fillMaxWidth().padding(horizontal=pad),singleLine=true,label={Text("Buscar por título, time ou grupo")})}
                else if(page!="Animes" || hero!=null)item{
                    Box(Modifier.fillMaxWidth().height(if(wide)224.dp else 298.dp)){
                        Art(hero,Modifier.fillMaxSize())
                        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(ink.copy(alpha=.86f),Color.Transparent))))
                        Column(Modifier.align(Alignment.BottomStart).padding(horizontal=pad,vertical=16.dp),verticalArrangement=Arrangement.spacedBy(9.dp)){
                            Text(hero?.kind()?.uppercase()?:if(page=="Início")"•  AO VIVO" else "MINHA LISTA",color=Color(0xff91c5ff),fontSize=13.sp,letterSpacing=2.sp,fontWeight=FontWeight.Bold)
                            Text(hero?.title?:if(page=="Início")"TV aberta" else page,color=Color.White,fontWeight=FontWeight.Black,fontSize=32.sp,lineHeight=36.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                            Text(hero?.let{it.synopsis.ifBlank{it.note(now)}}?:when(page){
                                "Início"->"Abra o guia e escolha um canal com as setas do controle."
                                "Jogos"->"Sua lista ainda não trouxe partidas ou canais esportivos."
                                else->"Esta categoria ainda não tem títulos. Sincronize uma lista em Ajustes."
                            },Modifier.widthIn(max=560.dp),color=pale,maxLines=2,overflow=TextOverflow.Ellipsis)
                            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                if(hero!=null){
                                    ChipTV("▶  Assistir",true){interact();play=hero}
                                    ChipTV("Detalhes"){interact();details=hero}
                                }else{
                                    ChipTV("▶  Ao vivo",true){live()}
                                    ChipTV("Minhas listas"){settings()}
                                }
                            }
                        }
                    }
                }
                if(groups.isEmpty() && page=="Explorar")item{Text("Nenhum resultado na lista.",Modifier.padding(horizontal=pad),color=pale)}
                if(page=="Início" || (page=="Explorar" && q.isBlank()))item{
                    Text("Explorar",Modifier.padding(horizontal=pad),color=Color.White,fontWeight=FontWeight.Bold,fontSize=21.sp)
                    LazyRow(contentPadding=PaddingValues(horizontal=pad,vertical=10.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)){
                        items(sections.subList(2,9)){name->
                            var f by remember{mutableStateOf(false)}
                            Box(Modifier.size(150.dp,86.dp).clip(RoundedCornerShape(14.dp)).onFocusChanged{f=it.isFocused}.clickable{interact();navigate(name)}
                                .border(if(f)3.dp else 0.dp,if(f)Color.White else Color.Transparent,RoundedCornerShape(14.dp))){
                                Art(Station(name,""),Modifier.fillMaxSize())
                                Text(name,Modifier.align(Alignment.CenterStart).padding(14.dp),fontWeight=FontWeight.Bold,color=Color.White,fontSize=18.sp)
                            }
                        }
                    }
                }
                groups.forEach { (title,rows)->item(key=title){
                    Column{
                        Text(title,Modifier.padding(horizontal=pad),fontSize=21.sp,fontWeight=FontWeight.Bold,color=Color.White)
                        LazyRow(contentPadding=PaddingValues(horizontal=pad,vertical=10.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)){
                            items(rows,key={it.url}){s->
                                var f by remember{mutableStateOf(false)}
                                val shape=RoundedCornerShape(12.dp)
                                Box(Modifier.size(if(page=="Jogos")244.dp else 154.dp,if(page=="Jogos")146.dp else 224.dp).clip(shape)
                                    .onFocusChanged{f=it.isFocused}.clickable{interact();details=s}.border(3.dp,if(f)Color.White else Color.Transparent,shape)){
                                    Art(s,Modifier.fillMaxSize())
                                    Column(Modifier.align(Alignment.BottomStart).padding(12.dp)){
                                        Text(s.title,fontWeight=FontWeight.Bold,color=Color.White,maxLines=3,overflow=TextOverflow.Ellipsis)
                                        Text(s.note(now),color=pale,fontSize=12.sp,maxLines=2)
                                    }
                                }
                            }
                        }
                    }
                }}
            }
        }
    }
}
