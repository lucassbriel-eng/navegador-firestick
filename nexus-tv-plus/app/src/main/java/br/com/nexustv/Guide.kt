package br.com.nexustv

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

val Sea = Color(0xff92c3ff)
val Night = Color(0xff080a10)
val Fog = Color(0xffc0c9dc)
val Rail = Color(0xff1c202b)
private val White = Color.White
val tabs = listOf("Todos","Favoritos","Regionais","Cultura","Buscar","Brazuca")

@Composable
fun Filters(wide:Boolean, pane:Int, focus:Int, select:(Int)->Unit){
    Row(Modifier.fillMaxWidth().padding(horizontal=if(wide)32.dp else 8.dp).height(54.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(if(wide)10.dp else 2.dp)){
        tabs.forEachIndexed { i,label ->
            val active=focus==i
            Text(label,color=if(active)Night else if(i==pane)White else Fog,
                fontWeight=FontWeight.SemiBold,fontSize=if(wide)14.sp else 11.sp,
                modifier=Modifier.clip(RoundedCornerShape(16.dp)).background(when{
                    active->White
                    i==pane->Color(0xff254b86)
                    else->Color.Transparent
                }).clickable{select(i)}.padding(if(wide)14.dp else 3.dp,6.dp), maxLines=1)
        }
    }
}

@Composable
private fun Badge(title:String) {
    Box(Modifier.size(45.dp,32.dp),contentAlignment=Alignment.Center) {
        when {
            TuningCatalog.network(title)=="Globo" -> Canvas(Modifier.size(29.dp)) {
                val d=size.width
                drawCircle(Brush.verticalGradient(listOf(White,Color(0xFFA4B3C0))))
                drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF5938B4),Color(0xFF047BD3),Color(0xFF0DA473),
                    Color(0xFFFFC342),Color(0xFFDC1855))),Offset(.06f*d,.23f*d),
                    androidx.compose.ui.geometry.Size(d*.88f,d*.54f),androidx.compose.ui.geometry.CornerRadius(d*.13f))
                drawCircle(Brush.radialGradient(listOf(White,Color(0xFFB5C0CE))),d*.207f)
            }
            TuningCatalog.network(title)=="SBT" -> Box(Modifier.size(30.dp).clip(CircleShape)
                .background(Brush.sweepGradient(listOf(Color(0xFFDE173A),Color(0xFFBE27B9),Color(0xFF2645CE),
                    Color(0xFF189CCB),Color(0xFF0CA459),Color(0xFFF5A21A),Color(0xFFDE173A)))),
                contentAlignment=Alignment.Center) {
                Text("sbt",color=White,fontSize=15.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=(-1).sp)
            }
            TuningCatalog.network(title)=="Record" -> Canvas(Modifier.size(29.dp)) {
                drawCircle(Brush.linearGradient(listOf(White,Color(0xFF61839D),White)))
                drawCircle(Brush.radialGradient(listOf(Color(0xFFA7F7FA),Color(0xFF176690))),size.width*.3f)
                for(i in 0..2) drawArc(White,120f*i,85f,false,style=Stroke(2.dp.toPx()))
            }
            title.startsWith("Band") -> Canvas(Modifier.size(37.dp,23.dp)){
                val w=size.width;val h=size.height
                drawOval(Brush.verticalGradient(listOf(Color(0xFFB4EA4E),Color(0xFF0B7843))))
                drawCircle(White,h*.45f,Offset(w*.5f,h*.5f))
                drawCircle(Color(0xFF17683C),h*.32f)
            }
            else -> {
                val tag=when(title) {
                    "TV Cultura"->"Cultura";"TV Brasil"->"Brasil";"RedeTV!"->"RedeTV!"
                    else->title.removePrefix("TV ").take(4).uppercase()
                }
                Box(Modifier.clip(RoundedCornerShape(5.dp)).background(if(title in cultural) Color(0xFF037256)
                    else Color(0xFF244979)).padding(horizontal=3.dp,vertical=2.dp),contentAlignment=Alignment.Center) {
                    Text(tag,fontWeight=FontWeight.Bold,color=White,fontSize=if(tag.length>4) 10.sp else 11.sp,
                        lineHeight=14.sp,maxLines=1)
                }
            }
        }
    }
}

@Composable
fun ChannelLine(item:Service, number:Int, active:Boolean, selected:Boolean, saved:Boolean,
                height:Dp, pick:()->Unit, star:()->Unit) {
    val ink=White
    Row(Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(10.dp)).background(when {
        active->Color(0xff2866ef)
        selected->Color(0xFF1E3356)
        else->Color(0xFF141924)
    }).clickable(onClick=pick).padding(start=6.dp),verticalAlignment=Alignment.CenterVertically) {
        Badge(item.title)
        Text(number.toString(),color=ink,fontSize=16.sp,fontWeight=FontWeight.SemiBold,
            textAlign=androidx.compose.ui.text.style.TextAlign.Center,modifier=Modifier.width(if(number>99) 43.dp else 32.dp))
        Text(item.title,color=ink,fontSize=17.sp,fontWeight=if(active || selected) FontWeight.Bold else FontWeight.Medium,
            maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
        Box(Modifier.width(40.dp).fillMaxHeight().clickable(onClickLabel=if(saved) "Remover dos favoritos" else "Favoritar",onClick=star),
            contentAlignment=Alignment.Center){
            Text(if(saved) "★" else "☆",color=if(saved) Sea else White.copy(alpha=.64f),fontSize=19.sp)
        }
    }
}

@Composable
fun Waiting(status:String) {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF12213A),Color(0xFF090D16)))),
        contentAlignment=Alignment.Center) {
        Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
            androidx.compose.material3.CircularProgressIndicator(color=Sea,modifier=Modifier.size(30.dp),strokeWidth=3.dp)
            Text(status.ifBlank { "Abrindo a TV" },color=White,fontWeight=FontWeight.SemiBold,fontSize=17.sp)
        }
    }
}

@Composable
fun Caption(item:Service?, status:String, wide:Boolean, expand:()->Unit) {
    Row(Modifier.fillMaxSize().background(Color(0xFF161C28)).clickable(onClick=expand).padding(horizontal=12.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
        Text(item?.title ?: "TV Aberta",color=White,fontSize=if(wide) 19.sp else 16.sp,fontWeight=FontWeight.Bold,
            maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
        if(item!=null) {
            if(wide){
                val live=status=="Reproduzindo" && item.station?.tuned==true
                if(live) Box(Modifier.size(7.dp).background(White,CircleShape))
                Text(when {
                    item.web?.embedded==false -> "Página oficial"
                    item.web!=null -> "Player oficial"
                    live -> "AO VIVO"
                    else -> status
                },color=Fog,fontSize=14.sp,maxLines=1)
                Spacer(Modifier.width(8.dp))
            }
            Text(if(item.web?.embedded==false)"Abrir" else if(wide) "OK  Tela cheia" else "Tela cheia",color=White,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
            Canvas(Modifier.size(17.dp)) {
                val w=size.width
                for(x in listOf(0f,w)) for(y in listOf(0f,w)) {
                    drawLine(White,Offset(x,y),Offset(x+(w-2*x)*.35f,y),2.dp.toPx())
                    drawLine(White,Offset(x,y),Offset(x,y+(w-2*y)*.35f),2.dp.toPx())
                }
            }
        }
    }
}

@Composable
fun InfoStrip(item: Service, number: Int, status: String, wide: Boolean, guide: () -> Unit,
              previous: () -> Unit, next: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xEF050A14))))
        .padding(start = 20.dp, end = 20.dp, top = 42.dp, bottom = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(number.toString().padStart(2,'0'), fontSize = 32.sp, fontWeight = FontWeight.Black, color = Sea)
            Column(Modifier.weight(1f)) {
                Text(item.title, color = White, fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(status.ifBlank { item.subtitle }, color = Fog, fontSize = 13.sp, maxLines = 1)
            }
            if (wide) Clock()
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("‹  Anterior" to previous, "Guia" to guide, "Próximo  ›" to next).forEach { (label, action) ->
                Text(label, color = Sea, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = action).padding(8.dp,10.dp))
            }
        }
    }
}

@Composable
private fun Clock(){
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit){while(true){delay(15000);now=System.currentTimeMillis()}}
    Text(SimpleDateFormat("HH:mm",Locale.getDefault()).format(Date(now)),color=White,fontSize=18.sp,fontWeight=FontWeight.SemiBold)
}
