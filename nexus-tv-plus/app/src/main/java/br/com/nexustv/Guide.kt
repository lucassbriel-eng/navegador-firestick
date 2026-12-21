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

val Sea = Color(0xFFFFDC99)
val Night = Color(0xFF6C000B)
val Fog = Color(0xFFFFE7DE)
val Rail = Color(0xFF9B0310)
val Paper = Color(0xFFFFFAF0)
private val White = Color.White
val PanelRed = Color(0xAA780008)
val tabs = listOf("TV","FAVORITOS","REGIONAIS","CULTURA","BUSCAR","AJUSTES","INÍCIO")

@Composable
fun Atmosphere() {
    Canvas(Modifier.fillMaxSize()) {
        val w=size.width
        val h=size.height
        drawRect(Brush.linearGradient(listOf(Color(0xFF760008),Color(0xFFBE0712),Color(0xFF82000B)),
            start=Offset(w*.82f,0f),end=Offset(w*.42f,h*1.15f)))
        drawRect(Brush.radialGradient(listOf(Color(0x70FD2923),Color.Transparent),Offset(.18f*w,h*.46f),w*.63f))
        drawRect(Brush.verticalGradient(listOf(Color(0x550F0002),Color.Transparent),endY=h*.22f))
    }
}

@Composable
private fun Clock() {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while(true) { delay(15000); now=System.currentTimeMillis() } }
    Text(SimpleDateFormat("HH:mm",Locale.getDefault()).format(Date(now)),color=White,fontSize=18.sp,
        fontWeight=FontWeight.SemiBold,maxLines=1)
}

@Composable
private fun TVIcon() {
    Canvas(Modifier.size(30.dp,25.dp)) {
        val w=size.width;val h=size.height
        drawRoundRect(White,size=androidx.compose.ui.geometry.Size(w,h*.82f),
            cornerRadius=androidx.compose.ui.geometry.CornerRadius(w*.16f))
        drawPath(Path().apply {
            moveTo(.4f*w,.2f*h);lineTo(.7f*w,.41f*h);lineTo(.4f*w,.62f*h);close()
        },Rail)
        drawLine(White,Offset(w*.28f,h*.96f),Offset(w*.72f,h*.96f),2.dp.toPx(),StrokeCap.Round)
    }
}

@Composable
fun Header(wide:Boolean, top:Dp, sync:String, pane:Int, focus:Int, select:(Int)->Unit, expand:()->Unit) {
    val pad=if(wide) 30.dp else 14.dp
    Column(Modifier.fillMaxWidth().height(top)) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            Canvas(Modifier.fillMaxHeight().width(if(wide) 260.dp else 185.dp)) {
                val w=size.width;val h=size.height
                drawPath(Path().apply{
                    moveTo(0f,0f);lineTo(w,0f);lineTo(w*.84f,h);lineTo(0f,h);close()
                },Brush.linearGradient(listOf(Color(0x16FFFFFF),Color(0x38FFFFFF),Color(0x03FFFFFF))))
            }
            Row(Modifier.fillMaxSize().padding(horizontal=pad),verticalAlignment=Alignment.CenterVertically) {
                TVIcon()
                Spacer(Modifier.width(9.dp))
                Text("TV Aberta",color=White,fontWeight=FontWeight.Bold,fontSize=if(wide) 21.sp else 17.sp)
                Spacer(Modifier.weight(1f))
                if(wide && sync.isNotEmpty()) {
                    Text(sync,color=Fog,fontSize=13.sp,maxLines=1,modifier=Modifier.widthIn(max=180.dp))
                    Spacer(Modifier.width(14.dp))
                }
                listOf("Buscar","Favoritos","Tela cheia").forEachIndexed { i,label ->
                    if(wide || i==0) {
                        Box(Modifier.size(39.dp).clip(CircleShape).clickable(onClickLabel=label) {
                            when(i){0->select(4);1->select(1);else->expand()}
                        },contentAlignment=Alignment.Center) {
                            Canvas(Modifier.size(32.dp)) {
                                val d=size.width
                                val stroke=1.7.dp.toPx()
                                drawCircle(Color(0x1CFFFFFF))
                                fun pos(x:Float,y:Float)=Offset(x*d,y*d)
                                when(i) {
                                    0 -> {
                                        drawCircle(White,d*.2f,pos(.45f,.45f),style=Stroke(stroke))
                                        drawLine(White,pos(.59f,.59f),pos(.76f,.76f),stroke,StrokeCap.Round)
                                    }
                                    1 -> drawPath(Path().apply{
                                        moveTo(.5f*d,.76f*d)
                                        cubicTo(-.09f*d,.34f*d,.39f*d,.13f*d,.5f*d,.38f*d)
                                        cubicTo(.61f*d,.13f*d,1.09f*d,.34f*d,.5f*d,.76f*d)
                                    },White,style=Stroke(stroke))
                                    else -> for(x in listOf(.27f,.73f)) for(y in listOf(.29f,.71f)){
                                        drawLine(White,pos(x,y),pos(x+(.5f-x)*.75f,y),stroke)
                                        drawLine(White,pos(x,y),pos(x,y+(.5f-y)*.75f),stroke)
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Clock()
            }
        }
        Row(Modifier.fillMaxWidth().weight(1.12f).padding(horizontal=pad),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.SpaceBetween) {
            val labels=if(wide) tabs else listOf("TV","Favoritos","Região","Cultura","Busca","Ajustes","Início")
            labels.forEachIndexed { i,title ->
                val active=focus==i
                val chosen=i==pane
                val shape=RoundedCornerShape(22.dp)
                Box(Modifier.weight(if(i==0) .78f else if(i==1||i==2) 1.23f else 1f)
                    .padding(horizontal=if(wide) 4.dp else 0.dp).height(if(wide) 36.dp else 35.dp)
                    .clip(shape).background(if(active) Paper else Color.Transparent)
                    .border(if(chosen && !active) 1.6.dp else 0.dp,if(chosen && !active) White else Color.Transparent,shape)
                    .clickable { select(i) },contentAlignment=Alignment.Center){
                    Text(title,color=if(active) Night else White,fontWeight=if(active||chosen) FontWeight.Bold else FontWeight.Medium,
                        fontSize=if(!wide) 12.sp else if(top<95.dp) 14.sp else 17.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
            }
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
                    Text(tag,fontWeight=FontWeight.Bold,color=White,fontSize=if(tag.length>4) 10.sp else 12.sp,
                        lineHeight=14.sp,maxLines=1)
                }
            }
        }
    }
}

@Composable
fun ChannelLine(item:Service, number:Int, active:Boolean, selected:Boolean, saved:Boolean,
                height:Dp, pick:()->Unit, star:()->Unit) {
    val ink=if(active) Night else White
    Row(Modifier.fillMaxWidth().height(height).background(when {
        active->Paper
        selected->Color(0xFFB62A31)
        else->Color(0x8C690009)
    }).clickable(onClick=pick).padding(start=6.dp),verticalAlignment=Alignment.CenterVertically) {
        Badge(item.title)
        Text(number.toString(),color=ink,fontSize=16.sp,fontWeight=FontWeight.SemiBold,
            textAlign=androidx.compose.ui.text.style.TextAlign.Center,modifier=Modifier.width(if(number>99) 43.dp else 32.dp))
        Text(item.title,color=ink,fontSize=17.sp,fontWeight=if(active || selected) FontWeight.Bold else FontWeight.Medium,
            maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
        Box(Modifier.width(40.dp).fillMaxHeight().clickable(onClickLabel=if(saved) "Remover dos favoritos" else "Favoritar",onClick=star),
            contentAlignment=Alignment.Center){
            Text(if(saved) "★" else "☆",color=if(active) Night else if(saved) Sea else White.copy(alpha=.64f),fontSize=19.sp)
        }
    }
}

@Composable
fun Waiting(status:String) {
    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF38050A),Color(0xFF17060B)))),
        contentAlignment=Alignment.Center) {
        Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)){
            androidx.compose.material3.CircularProgressIndicator(color=Sea,modifier=Modifier.size(30.dp),strokeWidth=3.dp)
            Text(status.ifBlank { "Abrindo a TV" },color=White,fontWeight=FontWeight.SemiBold,fontSize=17.sp)
        }
    }
}

@Composable
fun Caption(item:Service?, status:String, wide:Boolean, expand:()->Unit) {
    Row(Modifier.fillMaxSize().background(Color(0xD4770006)).clickable(onClick=expand).padding(horizontal=12.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
        Text(item?.title ?: "TV Aberta",color=White,fontSize=if(wide) 19.sp else 16.sp,fontWeight=FontWeight.Bold,
            maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
        if(item!=null) {
            if(wide){
                val live=status=="Reproduzindo" && item.station?.tuned==true
                if(live) Box(Modifier.size(7.dp).background(White,CircleShape))
                Text(when {
                    item.web!=null -> "Player oficial"
                    live -> "AO VIVO"
                    else -> status
                },color=Fog,fontSize=14.sp,maxLines=1)
                Spacer(Modifier.width(8.dp))
            }
            Text(if(wide) "OK  Tela cheia" else "Tela cheia",color=White,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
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
