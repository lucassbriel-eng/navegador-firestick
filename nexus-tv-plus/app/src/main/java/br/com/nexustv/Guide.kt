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
val Sea = Color(0xFFFF9DA8)
val Night = Color(0xFF210712)
val Fog = Color(0xFFE9CCD3)
val Rail = Color(0xFF5A182C)
private val White = Color.White

@Composable
fun Atmosphere() {
    Canvas(Modifier.fillMaxSize()) {
        val w=size.width
        val h=size.height
        drawRect(Brush.linearGradient(listOf(Color(0xFF6C182A), Color(0xFF4D1124), Night)))
        drawRect(Brush.radialGradient(listOf(Color(0x9BE53B48),Color.Transparent), Offset(w*.16f,h*.32f),w*.54f))
        drawRect(Brush.radialGradient(listOf(Color(0x654C274B),Color.Transparent),Offset(w,h*.12f),w*.5f))
        for (i in 0..7) {
            drawPath(Path().apply {
                moveTo(-.1f*w,h*(.75f+i*.03f))
                cubicTo(w*.35f,h*(1.27f-i*.035f),w*.63f,h*(.63f+i*.04f),w*1.08f,.9f*h)
            },Color(0x12FFADB2),style=Stroke(1.dp.toPx()))
        }
    }
}

@Composable
private fun Clock() {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(15000); now = System.currentTimeMillis() } }
    Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now)), color=White, fontSize=16.sp)
}

@Composable
fun PlayMark(sizeDp: Dp) {
    Canvas(Modifier.width(sizeDp*1.42f).height(sizeDp)) {
        val h=size.height
        drawRoundRect(Color(0xFFFF4259),cornerRadius=androidx.compose.ui.geometry.CornerRadius(h*.22f))
        drawPath(Path().apply {
            moveTo(.56f*h,.22f*h);lineTo(1.01f*h,.50f*h);lineTo(.56f*h,.78f*h); close()
        },White)
    }
}

@Composable
fun Masthead(wide: Boolean, pane: Int, focus: Int, height: Dp, select: (Int) -> Unit) {
    val margin=if(wide) 25.dp else 14.dp
    Column(Modifier.fillMaxWidth().height(height).padding(horizontal=margin)) {
        Row(Modifier.fillMaxWidth().weight(1f),verticalAlignment=Alignment.CenterVertically) {
            PlayMark(21.dp)
            Spacer(Modifier.width(9.dp))
            Text("TV Aberta",color=White,fontSize=19.sp,fontWeight=FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Box(Modifier.size(34.dp).clip(CircleShape).background(Color(0x20FFFFFF)).clickable { select(2) },
                contentAlignment=Alignment.Center) {
                Canvas(Modifier.size(18.dp)) {
                    val w=size.width
                    drawCircle(White,w*.34f,Offset(.39f*w,.39f*w),style=Stroke(1.8.dp.toPx()))
                    drawLine(White,Offset(.63f*w,.63f*w),Offset(.95f*w,.95f*w),1.8.dp.toPx(),StrokeCap.Round)
                }
            }
            Spacer(Modifier.width(15.dp)); Clock()
        }
        Row(Modifier.fillMaxWidth().weight(1f),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=if(wide) Arrangement.Start else Arrangement.SpaceBetween) {
            listOf("TV","FAVORITOS","BUSCAR","LISTAS").forEachIndexed { index,title ->
                val active=focus==index
                val ink=if(active) Night else if(index==pane) Sea else White
                Column(Modifier.clip(RoundedCornerShape(6.dp)).background(if(active) White else Color.Transparent)
                    .clickable { select(index) }.padding(if(wide) 12.dp else 4.dp,5.dp),
                    horizontalAlignment=Alignment.CenterHorizontally) {
                    Text(title,fontSize=if(wide) 17.sp else 13.sp, color=ink,fontWeight=FontWeight.SemiBold,
                        maxLines=1,lineHeight=20.sp)
                    Spacer(Modifier.height(3.dp))
                    Box(Modifier.height(3.dp).width(23.dp).background(if(index==pane) ink else Color.Transparent))
                }
                if(wide) Spacer(Modifier.width(25.dp))
            }
        }
    }
}

@Composable
fun Welcome(tune: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.linearGradient(
        listOf(Color(0xFF1D0915),Color(0xFF4D0F25),Color(0xFF9B1838)))).clickable(onClick=tune)) {
        Canvas(Modifier.fillMaxSize()) {
            val c=Offset(size.width*.78f,size.height*.49f)
            val r=minOf(size.width*.1f,size.height*.19f)
            drawCircle(Brush.radialGradient(listOf(Color(0xC5FE354F),Color.Transparent),c,r*3f),r*3f,c)
            for(i in 1..6) drawCircle(White.copy(alpha=.18f/i), r*(1f+i*.33f),c,style=Stroke(1.dp.toPx()))
            drawCircle(White,r,c)
            drawPath(Path().apply {
                moveTo(c.x-r*.23f,c.y-r*.41f); lineTo(c.x+r*.43f,c.y);lineTo(c.x-r*.23f,c.y+r*.41f);close()
            },Color(0xFFCC143E))
        }
        val big=maxWidth>445.dp && maxHeight>215.dp
        val tiny=maxHeight<135.dp
        Column(Modifier.align(Alignment.CenterStart).padding(start=if(big) 30.dp else 14.dp).fillMaxWidth(.62f),
            verticalArrangement=Arrangement.spacedBy(5.dp)) {
            if(!tiny) Text("SINTONIA RÁPIDA",color=Sea,fontWeight=FontWeight.Bold,fontSize=if(big) 13.sp else 10.sp,letterSpacing=1.sp)
            Text("Globo, SBT\ne Record",fontWeight=FontWeight.Bold,color=White,fontSize=if(big) 36.sp else 21.sp,lineHeight=if(big) 40.sp else 23.sp)
            if(!tiny) Text("Buscar sinais disponíveis",fontSize=if(big) 15.sp else 12.sp,color=Fog)
        }
    }
}

@Composable
fun ChannelMark(title:String) {
    val pair=when(TuningCatalog.network(title)) {
        "Globo" -> "G" to Color(0xFFB93950)
        "SBT" -> "sbt" to Color(0xFF3A4CAA)
        "Record" -> "R" to Color(0xFF157977)
        else -> when {
            title.startsWith("Band") -> "B" to Color(0xFF188443)
            title=="TV Cultura" -> "C" to Color(0xFF23865B)
            else -> title.removePrefix("TV ").take(2).uppercase() to Color(0xFF584483)
        }
    }
    Box(Modifier.size(29.dp).clip(CircleShape).background(Brush.linearGradient(listOf(pair.second,Color(0xFF241629))))
        .border(1.dp,White.copy(alpha=.35f),CircleShape),contentAlignment=Alignment.Center) {
        Text(pair.first,color=White,fontWeight=FontWeight.ExtraBold,fontSize=if(pair.first.length==1) 17.sp else 12.sp,maxLines=1)
    }
}

@Composable
fun SearchTile(active: Boolean, title: String?, click: () -> Unit) {
    val ink = if (active) Night else White
    Row(Modifier.fillMaxWidth().background(if(active) White else Color(0x30210917))
        .clickable(onClick=click).heightIn(min=46.dp).padding(horizontal=11.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        if(title==null) PlayMark(20.dp) else ChannelMark(title)
        Text(if(title==null) "Sintonizar canais" else "Buscar " + title, fontSize=15.sp,fontWeight=FontWeight.SemiBold,
            color=ink,modifier=Modifier.weight(1f),maxLines=1,overflow=TextOverflow.Ellipsis)
        Text("›",color=ink,fontSize=20.sp)
    }
}

@Composable
fun ChannelLine(item: Service, number: Int, active: Boolean, selected: Boolean, saved: Boolean,
                pick: () -> Unit, star: () -> Unit) {
    val ink=if(active) Night else White
    Row(Modifier.fillMaxWidth().background(if(active) White else if(selected) Color(0x99C62E4B) else Color(0x30210917))
        .clickable(onClick=pick).heightIn(min=46.dp).padding(start=10.dp),
        verticalAlignment=Alignment.CenterVertically) {
        ChannelMark(item.title)
        Spacer(Modifier.width(8.dp))
        Text(number.toString().padStart(3,'0'),color=ink.copy(alpha=.85f),fontSize=13.sp,
            modifier=Modifier.width(if(number>999) 42.dp else 34.dp))
        Text(item.title,color=ink,fontSize=16.sp,maxLines=1,overflow=TextOverflow.Ellipsis,
            fontWeight=FontWeight.Medium,modifier=Modifier.weight(1f))
        Box(Modifier.size(40.dp).clickable(onClick=star,onClickLabel=if(saved) "Remover dos favoritos" else "Favoritar"),
            contentAlignment=Alignment.Center) {
            Text(if(saved) "★" else "☆",fontSize=19.sp,color=if(saved && !active) Sea else ink)
        }
    }
}

@Composable
fun Caption(item:Service?, status:String, expand:()->Unit) {
    Row(Modifier.fillMaxSize().background(Color(0xBB350716)).clickable(onClick=expand).padding(horizontal=13.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        Text(item?.title ?: "TV Aberta",color=White,fontWeight=FontWeight.Bold,maxLines=1,
            modifier=Modifier.weight(1f,fill=false),overflow=TextOverflow.Ellipsis,fontSize=16.sp)
        Text(if(item==null) "Sintonizar" else if(item.web!=null) "Player oficial" else status.ifBlank { item.subtitle },
            color=Fog,fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis, modifier=Modifier.weight(1f))
        if(item!=null) Canvas(Modifier.size(16.dp)) {
            val w=size.width
            for(x in listOf(0f,w)) for(y in listOf(0f,w)) {
                drawLine(White,Offset(x,y),Offset(x+(w-2*x)*.35f,y),2.dp.toPx())
                drawLine(White,Offset(x,y),Offset(x,y+(w-2*y)*.35f),2.dp.toPx())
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
