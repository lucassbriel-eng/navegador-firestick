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

val Sea = Color(0xFF69F0C3)
val Night = Color(0xFF090D17)
val Fog = Color(0xFFA4B2CA)
val Rail = Color(0xFF192234)
private val White = Color(0xFFF4F8FF)

@Composable
private fun Clock() {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1000L * 15); now = System.currentTimeMillis() } }
    Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now)), color = White,
        fontSize = 16.sp, fontWeight = FontWeight.Medium)
}

@Composable
fun Masthead(wide: Boolean, pane: Int, focus: Int, height: Dp, select: (Int) -> Unit) {
    val margin = if (wide) 24.dp else 16.dp
    @Composable fun Brand() {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(26.dp)) {
                val h = size.height
                val path = Path().apply {
                    moveTo(h*.12f,h*.81f); lineTo(h*.12f,h*.19f)
                    lineTo(h*.82f,h*.81f); lineTo(h*.82f,h*.19f)
                }
                drawPath(path, Sea, style = Stroke(h*.19f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            Spacer(Modifier.width(8.dp))
            Text("NEXUS", color = White, fontWeight = FontWeight.Black, fontSize = 20.sp, letterSpacing = 1.sp)
            Text(" TV+", color = Sea, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
    }
    @Composable fun Tabs() {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (wide) 8.dp else 0.dp)) {
            listOf("Canais", "Favoritos", "Buscar", "Listas").forEachIndexed { index, title ->
                val active = focus == index
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clip(RoundedCornerShape(10.dp))
                        .background(if (active) Sea else Color.Transparent)
                        .clickable { select(index) }.padding(if (wide) 11.dp else 7.dp, 7.dp)) {
                    Text(title, color = if (active) Night else if (index == pane) White else Fog,
                        fontWeight = FontWeight.Bold, fontSize = if (wide) 15.sp else 14.sp)
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.width(20.dp).height(2.dp).background(if (!active && pane == index) Sea else Color.Transparent))
                }
            }
        }
    }
    Column(Modifier.fillMaxWidth().height(height).padding(horizontal = margin), verticalArrangement = Arrangement.Center) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Brand()
            if (wide) Tabs()
            Clock()
        }
        if (!wide) { Spacer(Modifier.height(7.dp)); Tabs() }
    }
}

@Composable
fun Welcome(tune: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().clickable(onClick = tune).background(
        Brush.linearGradient(listOf(Color(0xFF101D3B), Color(0xFF132F64), Color(0xFF0C5160))))) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(Brush.radialGradient(listOf(Color(0x803256E7), Color.Transparent),
                center = Offset(w*.64f, h*.85f), radius = .67f*w))
            for (i in 0..55) {
                val t = i / 55f
                val path = Path().apply {
                    moveTo(-w*.05f,h*(.98f+t*.25f))
                    cubicTo(w*.47f,h*(.94f-t*.66f),w*.56f,h*(1.4f-t*.53f),w*1.07f,h*(.55f-t*.82f))
                }
                drawPath(path, Brush.horizontalGradient(listOf(Color(0x22246FFF), Color(0xAA648DFF),
                    Color(0xBB4CFFDD))), style = Stroke(width = .8.dp.toPx()))
            }
            drawRect(Brush.horizontalGradient(listOf(Color(0xBE071225), Color.Transparent)))
            val center = Offset(w*.78f, h*.43f)
            val r = minOf(w*.115f,h*.23f)
            for (i in 1..3) drawCircle(White.copy(alpha = .22f / i), r*(1f + i*.25f), center, style = Stroke(1.dp.toPx()))
            drawCircle(Sea,r,center)
            drawPath(Path().apply {
                moveTo(center.x-r*.23f,center.y-r*.40f);lineTo(center.x+r*.42f,center.y)
                lineTo(center.x-r*.23f,center.y+r*.40f);close()
            },Night)
        }
        val big = maxWidth > 440.dp && maxHeight > 220.dp
        Column(Modifier.align(Alignment.CenterStart).padding(start = if (big) 32.dp else 18.dp)
            .fillMaxWidth(.62f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("SINTONIA RÁPIDA", color = Sea, fontSize = if (big) 12.sp else 10.sp, letterSpacing = 2.sp,
                fontWeight = FontWeight.Bold)
            Text("Globo, SBT\ne Record", color = White, fontWeight = FontWeight.ExtraBold,
                fontSize = if (big) 36.sp else 23.sp, lineHeight = if (big) 39.sp else 26.sp)
            if (this@BoxWithConstraints.maxHeight >= 165.dp) Text("Buscar sinais disponíveis", color = White, fontSize = 14.sp)
        }
    }
}

@Composable
fun SearchTile(active: Boolean, click: () -> Unit) {
    val ink = if (active) Night else White
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(if (active) Sea else Rail)
        .clickable(onClick = click).padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Canvas(Modifier.size(21.dp)) {
            val w = size.width
            drawCircle(ink, w*.32f, Offset(w*.38f,w*.38f),style=Stroke(2.dp.toPx()))
            drawLine(ink, Offset(w*.63f,w*.63f),Offset(w*.94f,w*.94f),2.dp.toPx(), StrokeCap.Round)
        }
        Text("Sintonizar canais", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = ink, modifier = Modifier.weight(1f))
        Text("›", color = ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun ChannelLine(item: Service, number: Int, active: Boolean, selected: Boolean, saved: Boolean,
                pick: () -> Unit, star: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(Modifier.fillMaxWidth().clip(shape).background(if (active) Color(0xFF1C3540) else if (selected) Rail else Night)
        .border(1.5.dp, if (active) Sea else Color.Transparent, shape)
        .clickable(onClick = pick).padding(start = 12.dp, end = 4.dp).heightIn(min = 61.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(number.toString().padStart(2, '0'), color = if (active || selected) Sea else Fog,
            fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(if (number > 999) 44.dp else 34.dp))
        if (selected) {
            Row(Modifier.width(23.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(9,17,12).forEach { Box(Modifier.size(3.dp,it.dp).background(Sea, CircleShape)) }
            }
        }
        Column(Modifier.weight(1f)) {
            Text(item.title, color = White, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.Bold)
            Text(if (item.web != null && !item.web.embedded) "Site oficial  ·  " + item.subtitle else item.subtitle,
                color = Fog, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Box(Modifier.size(44.dp).clickable(onClick = star, onClickLabel = if (saved) "Remover dos favoritos" else "Favoritar"),
            contentAlignment = Alignment.Center) {
            Text(if (saved) "★" else "☆", fontSize = 22.sp, color = if (saved) Sea else Fog)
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
