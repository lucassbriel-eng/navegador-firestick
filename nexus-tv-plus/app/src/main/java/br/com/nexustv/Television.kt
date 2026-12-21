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
    var target by remember { mutableStateOf<String?>(null) }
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
    val missing = if (quickRow) TuningCatalog.networks.filter { net ->
        channels.none { TuningCatalog.network(it.title) == net }
    } else emptyList()
    val count = visible.size + start + missing.size
    fun searchNetwork(net: String? = null) { target = net; ask = true }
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
    fun preview(item: Service) {
        if (item.key == selected) { tune(item); return }
        tune(item)
        guide = true
        info = false
        cursor = visible.indexOf(item) + start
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
        else if (quickRow && pos == 0) searchNetwork()
        else if (pos >= visible.size + start) missing.getOrNull(pos - visible.size - start)?.let { searchNetwork(it) }
        else visible.getOrNull(pos - start)?.let { preview(it) }
    }
    var cancelSelected by remember { mutableStateOf(false) }
    fun confirmScan() {
        val quick=ask ?: return
        if (!state.busy && !state.locked) { ask=null;scan=quick }
    }
    fun remote(e: K): Boolean {
        val down = e.action == K.ACTION_DOWN
        val code = e.keyCode
        val activate = e.action == K.ACTION_UP && !e.isCanceled
        if (ask != null) {
            when(code) {
                K.KEYCODE_DPAD_LEFT, K.KEYCODE_DPAD_UP -> if(down) cancelSelected=false
                K.KEYCODE_DPAD_RIGHT, K.KEYCODE_DPAD_DOWN -> if(down) cancelSelected=true
                K.KEYCODE_DPAD_CENTER, K.KEYCODE_ENTER -> if(activate) {
                    if(cancelSelected) ask=null else confirmScan()
                }
                else -> return false
            }
            return true
        }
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
                K.KEYCODE_DPAD_CENTER, K.KEYCODE_ENTER -> if (activate) choose(cursor)
                K.KEYCODE_MENU -> if (down) find = true
                else -> return false
            }
        } else {
            when (code) {
                K.KEYCODE_DPAD_UP, K.KEYCODE_MEDIA_NEXT -> if (down) step(1)
                K.KEYCODE_DPAD_DOWN, K.KEYCODE_MEDIA_PREVIOUS -> if (down) step(-1)
                K.KEYCODE_DPAD_CENTER, K.KEYCODE_ENTER -> if (activate) showGuide()
                K.KEYCODE_MENU, K.KEYCODE_DPAD_LEFT ->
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
    val blocked = scan != null || settings || demoMode || find
    SideEffect { activity.routeKey = if (blocked) null else { event -> remote(event) } }
    DisposableEffect(activity) {
        onDispose { activity.routeKey = null }
    }
    LaunchedEffect(pending, channels, state.busy) {
        if (!state.busy && pending != null) {
            channels.firstOrNull { it.key == pending }?.let { preview(it) }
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
        TuneScreen(running, target, onDone = {
            pane = 0; query = ""; scan = null
            pending = it.first().url
            model.saveScanned(it, running, target)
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
                settings = false; target = null; ask = false
            }
            Action("Teste local de imagem e som") { demoMode = true }
            HorizontalDivider(color = Rail)
            ImportPanel(model, state)
        }
        return
    }
    if (ask != null) {
        val quick = ask == true
        BackHandler { ask = null }
        LaunchedEffect(Unit) { cancelSelected=false }
        Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center) {
            Atmosphere()
            Column(Modifier.widthIn(max=550.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(18.dp).background(Night.copy(alpha=.82f),RoundedCornerShape(14.dp)).padding(20.dp),
                verticalArrangement=Arrangement.spacedBy(13.dp)) {
                Text("TV Aberta",color=Sea,fontWeight=FontWeight.Bold)
                Text(target ?: if(quick) "Globo, SBT e Record" else "Buscar todos os canais",
                    fontSize=24.sp,color=Color.White,fontWeight=FontWeight.Bold)
                Text("O app consulta três listas do GitHub e testa vídeos pela sua conexão. Use apenas sinais que você pode acessar.",color=Fog)
                Text(if(target!=null) "A busca atualiza apenas essa rede se encontrar vídeo."
                    else if(quick) "Se encontrar vídeo, a busca substitui os sinais anteriores das três redes."
                    else "Se encontrar vídeo, a busca substitui a sintonia anterior. Suas importações manuais são mantidas.",color=Fog)
                Row(horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                    Action("Sintonizar",selected=!cancelSelected,enabled=!state.busy && !state.locked) { confirmScan() }
                    Action("Cancelar",selected=cancelSelected) { ask=null }
                }
            }
        }
        return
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
        val wide = maxWidth >= 580.dp && maxWidth > maxHeight
        val pad = if(wide) 24.dp else 13.dp
        val gap = if(wide) 20.dp else 10.dp
        val top = if(maxHeight < 400.dp) 80.dp else 101.dp
        val bottom = if(wide) 24.dp else 0.dp
        val side = if(wide) (maxWidth * .335f).coerceIn(214.dp,500.dp) else maxWidth-pad*2
        val left = if(wide) side+pad+gap else pad
        val previewWidth = maxWidth-left-pad
        val cap = if(wide || maxHeight >= 530.dp) 42.dp else 0.dp
        val previewHeight = if(wide) minOf(previewWidth*9/16, (maxHeight-top-bottom-cap).coerceAtLeast(60.dp))
            else minOf(previewWidth*9/16, maxHeight*.29f)
        val listTop = if(wide) top else top+previewHeight+cap+gap
        val expand = { if(channel==null) searchNetwork() else tune(channel) }
        val stage = if(guide) Modifier.offset(left,top).size(previewWidth,previewHeight) else Modifier.fillMaxSize()
        if(guide) {
            Atmosphere()
            Masthead(wide,pane,if(cursor < 0) topFocus else -1,top) { topFocus=it;tab(it) }
            Column(Modifier.offset(pad,listTop).width(side).height((maxHeight-listTop-bottom).coerceAtLeast(1.dp))) {
                Box(Modifier.fillMaxWidth().height(36.dp).background(Color(0x55330914)),contentAlignment=Alignment.Center) {
                    Text(if(query.isNotEmpty()) "Busca  ·  " + query else if(pane==1) "Favoritos" else "Lista de canais",
                        color=Color.White,fontWeight=FontWeight.Bold,fontSize=16.sp,maxLines=1)
                }
                if(state.message.isNotBlank() && (state.locked || state.message.contains("não"))) Text(state.message,color=Sea)
                LazyColumn(Modifier.fillMaxWidth().weight(1f).background(Color(0x5E2A0411)),state=listState,
                    verticalArrangement=Arrangement.spacedBy(1.dp)) {
                    if(quickRow) item { SearchTile(cursor==0,null) { cursor=0;searchNetwork() } }
                    itemsIndexed(visible,key={ _,item -> item.key }) { i,item ->
                        ChannelLine(item,channels.indexOf(item)+1,cursor==i+start,item.key==selected,item.key in starred,
                            {cursor=i+start;preview(item)},{star(item)})
                    }
                    itemsIndexed(missing) { i,net ->
                        val pos=visible.size+start+i
                        SearchTile(cursor==pos,net) { cursor=pos;searchNetwork(net) }
                    }
                    if(count==0) item {
                        Text(if(query.isEmpty()) "Marque uma estrela para ver o canal aqui." else "Nenhum canal encontrado.",
                            color=Fog,modifier=Modifier.padding(14.dp))
                    }
                }
                if(wide && this@BoxWithConstraints.maxHeight > 385.dp) {
                    Text("MENU  Buscar     OK  Prévia     →  Favoritar",color=Color.White,fontSize=12.sp,
                        maxLines=1,modifier=Modifier.padding(vertical=6.dp))
                }
            }
        }
        Box(stage.background(Color.Black)) {
            if (channel == null) {
                Welcome { searchNetwork() }
            } else if (channel.web != null) {
                key(channel.key, retry) { OfficialPlayer(channel.web, !guide) { selected = null; guide = true } }
            } else {
                LiveSurface(channel, playing, retry) { status = it }
            }
            if (channel != null && guide) Box(Modifier.fillMaxSize().clickable { tune(channel) })
        }
        if(guide) {
            if(cap > 0.dp) Box(Modifier.offset(left,top+previewHeight).size(previewWidth,cap)) {
                Caption(channel,status,expand)
            }
            Box(Modifier.offset(left,top).size(previewWidth,previewHeight+cap)
                .border(1.dp,Color(0xBCFFD9AE)))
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
