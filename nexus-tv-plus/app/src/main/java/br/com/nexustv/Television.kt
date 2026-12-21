package br.com.nexustv

import android.view.KeyEvent as K
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay

@Composable
fun Television(model: LibraryModel, activity: MainActivity) {
    val state by model.state.collectAsStateWithLifecycle()
    val lib = state.library
    val channels = remember(lib.stations) { lineup(lib) }
    var selected by remember { mutableStateOf<String?>(null) }
    var guide by rememberSaveable { mutableStateOf(true) }
    var pane by rememberSaveable { mutableIntStateOf(0) }
    var cursor by remember { mutableIntStateOf(0) }
    var scan by remember { mutableStateOf<Boolean?>(null) }
    var ask by remember { mutableStateOf<Boolean?>(null) }
    var settings by remember { mutableStateOf(false) }
    var demoMode by remember { mutableStateOf(false) }
    var pointer by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(true) }
    var retry by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("") }
    var counter by remember { mutableIntStateOf(0) }
    var info by remember { mutableStateOf(false) }
    var digits by remember { mutableStateOf("") }
    var query by remember { mutableStateOf("") }
    var find by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<String?>(null) }
    val prefs = remember { activity.getSharedPreferences("live", 0) }
    var webStars by remember { mutableStateOf(prefs.getStringSet("stars", emptySet())?.toSet().orEmpty()) }
    val listState = rememberLazyListState()
    val channel = channels.firstOrNull { it.key == selected }
    LaunchedEffect(channel, guide) { if (channel == null && !guide) guide = true }
    val currentIndex = channels.indexOf(channel)
    val starred = lib.favorites + webStars
    val visible = remember(channels, pane, starred, query) {
        channels.filter {
            (pane != 1 || it.key in starred) &&
                (it.title.contains(query, true) || it.subtitle.contains(query, true))
        }
    }
    val quickRow = pane == 0 && query.isBlank()
    val start = if (quickRow) 1 else 0
    val count = visible.size + start
    fun reveal() { info = true; counter++ }
    fun tune(item: Service) {
        if (selected == item.key && status in listOf("Sinal indisponível", "Encerrado")) retry++
        if (item.key != selected) status = ""
        pointer = false
        selected = item.key
        playing = true
        guide = false
        digits = ""
        reveal()
    }
    fun showGuide() {
        pointer = false
        guide = true
        info = false
        digits = ""
        cursor = channel?.let { visible.indexOf(it) + start }?.coerceAtLeast(-1) ?: 0
    }
    fun step(delta: Int) {
        val pool = if (pane == 1 && visible.isNotEmpty()) visible else zapPool(channels, channel)
        val idx = pool.indexOf(channel)
        tune(pool[nextIndex(if (idx < 0) 0 else idx, delta, pool.size)])
    }
    fun star(item: Service) {
        if (item.station != null) model.toggle(item.station) else {
            webStars = if (item.key in webStars) webStars - item.key else webStars + item.key
            prefs.edit().putStringSet("stars", webStars).apply()
        }
    }
    fun tab(i: Int) {
        when (i) {
            2 -> find = true
            3 -> settings = true
            else -> { pane = i; query = ""; cursor = -1 }
        }
    }
    var topFocus by remember { mutableIntStateOf(0) }
    fun choose(pos: Int) {
        if (pos < 0) tab(topFocus)
        else if (quickRow && pos == 0) ask = true
        else visible.getOrNull(pos - start)?.let { tune(it) }
    }
    fun key(e: K): Boolean {
        val down = e.action == K.ACTION_DOWN
        val code = e.keyCode
        if (code == K.KEYCODE_CHANNEL_UP || code == K.KEYCODE_CHANNEL_DOWN) {
            if (down) step(if (code == K.KEYCODE_CHANNEL_UP) 1 else -1)
            return true
        }
        if (code in K.KEYCODE_0..K.KEYCODE_9) {
            if (down && e.repeatCount == 0) digits = (digits + (code - K.KEYCODE_0)).takeLast(4)
            return true
        }
        if (!guide && channel?.web != null && (code == K.KEYCODE_MENU || code == K.KEYCODE_MEDIA_PLAY_PAUSE)) {
            if (down && e.repeatCount == 0) { pointer = !pointer; reveal() }
            return true
        }
        if (pointer && !guide && channel?.web != null) return false
        if (guide) {
            when (code) {
                K.KEYCODE_DPAD_UP -> if (down) {
                    cursor = (cursor - 1).coerceAtLeast(-1)
                    if (cursor == -1) topFocus = pane
                }
                K.KEYCODE_DPAD_DOWN -> if (down) cursor = (cursor + 1).coerceAtMost(count - 1)
                K.KEYCODE_DPAD_LEFT, K.KEYCODE_DPAD_RIGHT -> if (down) {
                    if (cursor < 0) topFocus = nextIndex(topFocus, if (code == K.KEYCODE_DPAD_LEFT) -1 else 1, 4)
                    else if (code == K.KEYCODE_DPAD_RIGHT && cursor >= start && e.repeatCount == 0) {
                        visible.getOrNull(cursor - start)?.let { star(it) }
                    } else { cursor = -1; topFocus = pane }
                }
                K.KEYCODE_DPAD_CENTER, K.KEYCODE_ENTER -> if (down && e.repeatCount == 0) choose(cursor)
                K.KEYCODE_MENU -> if (down) settings = true
                else -> return false
            }
        } else {
            when (code) {
                K.KEYCODE_DPAD_UP, K.KEYCODE_MEDIA_NEXT -> if (down) step(1)
                K.KEYCODE_DPAD_DOWN, K.KEYCODE_MEDIA_PREVIOUS -> if (down) step(-1)
                K.KEYCODE_DPAD_CENTER, K.KEYCODE_ENTER, K.KEYCODE_MENU, K.KEYCODE_DPAD_LEFT ->
                    if (down && e.repeatCount == 0) showGuide()
                K.KEYCODE_DPAD_RIGHT, K.KEYCODE_INFO -> if (down) reveal()
                K.KEYCODE_MEDIA_PLAY_PAUSE, K.KEYCODE_MEDIA_PLAY, K.KEYCODE_MEDIA_PAUSE -> {
                    if (channel?.web != null) return false
                    if (down && e.repeatCount == 0) {
                        playing = when (code) {
                            K.KEYCODE_MEDIA_PLAY -> true
                            K.KEYCODE_MEDIA_PAUSE -> false
                            else -> !playing
                        }
                        reveal()
                    }
                }
                else -> return false
            }
        }
        return true
    }
    val keyHandler by rememberUpdatedState<(K) -> Boolean> { key(it) }
    val blocked = scan != null || settings || demoMode || find || ask != null
    DisposableEffect(blocked, activity) {
        if (!blocked) activity.routeKey = { keyHandler(it) }
        onDispose { activity.routeKey = null }
    }
    LaunchedEffect(pending, channels, state.busy) {
        if (!state.busy && pending != null) {
            channels.firstOrNull { it.key == pending }?.let { tune(it) }
            pending = null
        }
    }
    LaunchedEffect(digits) {
        if (digits.isNotEmpty()) {
            delay(1100)
            channels.getOrNull((digits.toIntOrNull() ?: 0) - 1)?.let { tune(it) }
            digits = ""
        }
    }
    LaunchedEffect(counter) { if (info) { delay(3200); info = false } }
    LaunchedEffect(guide, cursor, count, query) {
        if (cursor >= count) cursor = count - 1
        if (guide && cursor >= 0 && cursor < count) {
            val seen = listState.layoutInfo.visibleItemsInfo
            if (seen.none { it.index == cursor && it.offset >= 0 && it.offset + it.size <= listState.layoutInfo.viewportEndOffset })
                listState.scrollToItem(cursor)
        }
    }
    if (demoMode) { Video(demo) { demoMode = false }; return }
    val running = scan
    if (running != null) {
        TuneScreen(running, onDone = {
            pane = 0; query = ""; scan = null
            pending = it.first().url
            model.saveScanned(it, running)
        }, cancel = { scan = null })
        return
    }
    if (settings) {
        BackHandler { settings = false }
        Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Action("‹  Voltar à TV") { settings = false }
            Text("Sintonia e listas", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            if (state.message.isNotBlank()) Text(state.message, color = Sea)
            if (state.locked) Action("Tentar abrir novamente") { model.reload() }
            Action("Sintonizar toda a TV aberta", enabled = !state.busy && !state.locked) {
                settings = false; ask = false
            }
            Action("Teste local de imagem e som") { demoMode = true }
            HorizontalDivider(color = Rail)
            ImportPanel(model, state)
        }
        return
    }
    if (ask != null) {
        val quick = ask == true
        AlertDialog(
            onDismissRequest = { ask = null },
            title = { Text(if (quick) "Globo, SBT e Record" else "Buscar todos os canais") },
            text = { Text("O app consulta duas listas do GitHub e testa vídeos pela sua conexão. Use apenas sinais que você pode acessar. " +
                if (quick) "A busca substitui os sinais dessas três redes pelo primeiro vídeo disponível de cada uma. A disponibilidade varia por região."
                else "Cada novo resultado substitui o lote anterior de sintonia. Suas importações manuais são mantidas.") },
            confirmButton = { Button(enabled = !state.busy && !state.locked, onClick = { ask = null; scan = quick }) { Text("Sintonizar") } },
            dismissButton = { TextButton(onClick = { ask = null }) { Text("Cancelar") } }
        )
    }
    if (find) AlertDialog(onDismissRequest = { find = false },
        title = { Text("Buscar na grade") },
        text = { OutlinedTextField(query, { query = it }, singleLine = true, label = { Text("Nome ou grupo") }) },
        confirmButton = { Button(onClick = { find = false; cursor = 0; pane = 0 }) { Text("Mostrar") } },
        dismissButton = { TextButton(onClick = { query = ""; find = false; cursor = 0 }) { Text("Limpar") } })
    BackHandler(!guide || channel != null || pane != 0 || query.isNotBlank()) {
        when {
            pointer -> { pointer = false; reveal() }
            !guide -> showGuide()
            pane != 0 || query.isNotBlank() -> { tab(0); cursor = 0 }
            else -> { selected = null; cursor = 0 }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Night).safeDrawingPadding()) {
        val wide = maxWidth >= 620.dp && maxWidth > maxHeight
        val side = if (wide) (maxWidth * .39f).coerceAtMost(470.dp) else maxWidth
        val pad = if (wide) 24.dp else 16.dp
        val top = if (wide) 76.dp else 100.dp
        val previewWidth = if (wide) maxWidth - side - pad * 2 else maxWidth - pad * 2
        val previewHeight = minOf(previewWidth * 9 / 16, (maxHeight - top - 92.dp).coerceAtLeast(72.dp),
            if (wide) maxHeight else maxHeight * .31f)
        val stage = if (guide) Modifier.offset(if (wide) side + pad else pad, top)
            .size(previewWidth, previewHeight).clip(RoundedCornerShape(18.dp)) else Modifier.fillMaxSize()
        if (guide) {
            Column(Modifier.fillMaxSize()) {
                Masthead(wide, pane, if (cursor < 0) topFocus else -1, top) { topFocus = it; tab(it) }
                if (!wide) Spacer(Modifier.height(previewHeight + 12.dp))
                Column(Modifier.width(side).weight(1f).padding(start = pad, end = if (wide) 0.dp else pad)) {
                    if (state.message.isNotBlank() && (state.locked || state.message.contains("não"))) Text(state.message, color = Sea)
                    if (query.isNotBlank()) Text("Busca  ·  " + query, color = Fog)
                    LazyColumn(Modifier.weight(1f), state = listState, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (quickRow) item { SearchTile(cursor == 0) { cursor = 0; ask = true } }
                        itemsIndexed(visible, key = { _, item -> item.key }) { i, item ->
                            ChannelLine(item, channels.indexOf(item) + 1, cursor == i + start,
                                item.key == selected, item.key in starred, { cursor = i + start; tune(item) }, { star(item) })
                        }
                        if (count == 0) item {
                            Text(if (query.isEmpty()) "Marque a estrela de um canal para vê-lo aqui." else "Nenhum canal encontrado.",
                                color = Fog, modifier = Modifier.padding(vertical = 16.dp))
                        }
                    }
                    if (this@BoxWithConstraints.maxHeight > 380.dp) Text(if (wide) "↑ ↓  Navegar      OK  Assistir      →  Favoritar"
                        else "Toque no canal para assistir", color = Fog, fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 12.dp))
                }
            }
        }
        Box(stage.background(Color.Black)) {
            if (channel == null) {
                Welcome { ask = true }
            } else if (channel.web != null) {
                key(channel.key, retry) { OfficialPlayer(channel.web, !guide) { selected = null; guide = true } }
            } else {
                LiveSurface(channel, playing, retry) { status = it }
            }
            if (channel != null && guide) Box(Modifier.fillMaxSize().clickable { tune(channel) })
        }
        if (guide && wide) {
            Column(Modifier.offset(side + pad, top + previewHeight + 12.dp).width(previewWidth)) {
                Text(channel?.title ?: "Sua TV, no controle", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text(if (channel == null) "Sintonize pela internet ou escolha uma emissora na lista."
                    else "OK  Tela cheia    ·    ↑ ↓  Trocar canal    ·    Voltar  Guia", color = Fog, fontSize = 13.sp)
            }
        }
        if (!guide && channel != null) {
            if (pointer) Text("Cursor  ·  Voltar para sair", color = Sea, modifier = Modifier.align(Alignment.TopEnd)
                .padding(10.dp).background(Night,RoundedCornerShape(8.dp)).padding(8.dp))
            if (channel.web == null) {
                val move by rememberUpdatedState<(Int) -> Unit> { step(it) }
                Box(Modifier.fillMaxSize().pointerInput(Unit) {
                    var dy = 0f
                    detectVerticalDragGestures(onDragStart = { dy = 0f },
                        onDragEnd = { if (kotlin.math.abs(dy) > 50.dp.toPx()) move(if (dy < 0) 1 else -1) }
                    ) { change, amount -> change.consume(); dy += amount }
                }.clickable { if (info) showGuide() else reveal() })
            }
            if (info || !playing || status == "Sinal indisponível") {
                Box(Modifier.align(Alignment.BottomCenter)) {
                    InfoStrip(channel, currentIndex + 1, if (channel.web != null) "Menu ou ▶❚❚  ·  Cursor" else if (!playing) "Pausado" else status, wide,
                        { showGuide() }, { step(-1) }, { step(1) })
                }
            } else if (channel.web != null) {
                Text("Guia", color = Color.White, modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                    .background(Color(0x99091119), RoundedCornerShape(20.dp)).clickable { showGuide() }.padding(12.dp, 6.dp))
            }
        }
        if (digits.isNotEmpty()) Text(digits, fontSize = 32.sp, color = Sea, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.TopEnd).background(Night).padding(16.dp))
    }
}
