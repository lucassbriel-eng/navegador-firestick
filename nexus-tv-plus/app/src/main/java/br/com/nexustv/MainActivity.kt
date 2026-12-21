package br.com.nexustv

import android.content.ActivityNotFoundException
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private val Ink = Color(0xFF080E19)
private val Panel = Color(0xFF18263D)
private val Mint = Color(0xFF51EAD5)
private val Soft = Color(0xFFB6C7DD)
private val demo = Station("Teste local", "asset:///teste.mp4")
private enum class Page(val label: String) {
    HOME("TV aberta"), LIST("Minha lista"), SAVED("Favoritos"), IMPORT("Importar")
}

class MainActivity : ComponentActivity() {
    private val model by viewModels<LibraryModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Mint, background = Ink, surface = Panel)) {
                Surface(Modifier.fillMaxSize(), color = Ink) { Nexus(model) }
            }
        }
    }
}

@Composable
private fun Action(label: String, modifier: Modifier = Modifier, selected: Boolean = false,
                   enabled: Boolean = true, onClick: () -> Unit) {
    var focus by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Button(
        onClick = onClick, enabled = enabled, shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected || focus) Mint else Panel,
            contentColor = if (selected || focus) Ink else Color.White
        ),
        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 10.dp),
        modifier = modifier.onFocusChanged { focus = it.isFocused }
            .border(2.dp, if (focus) Color.White else Color.Transparent, shape)
    ) {
        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Nexus(model: LibraryModel) {
    val state by model.state.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    var playing by remember { mutableStateOf<Station?>(null) }
    var official by remember { mutableStateOf<Channel?>(null) }
    var askScan by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    val scroll = rememberLazyListState()
    val homeFocus = remember { FocusRequester() }
    val library = state.library
    val visible = remember(library, page, search) {
        library.stations.filter {
            (page != Page.SAVED || it.url in library.favorites) &&
                (page == Page.HOME || it.title.contains(search, true) || it.group.contains(search, true))
        }
    }
    val selectedChannel = official
    if (selectedChannel != null) {
        OfficialPlayer(selectedChannel) { official = null }
        return
    }
    if (scanning) {
        TuneScreen(onDone = {
            scanning = false
            model.saveScanned(it)
        }, cancel = { scanning = false })
        return
    }
    if (askScan) AlertDialog(
        onDismissRequest = { askScan = false },
        title = { Text("Buscar canais no GitHub?") },
        text = { Text("O aparelho consulta a lista brasileira iptv-org e testa sinais de TV aberta pela internet. Os provedores recebem sua conexão. A busca usa dados e pode levar alguns minutos. Use apenas fontes que você pode acessar. O resultado substitui a sintonia anterior e preserva suas importações manuais.") },
        confirmButton = { TextButton(onClick = { askScan = false; scanning = true }) { Text("Iniciar busca") } },
        dismissButton = { TextButton(onClick = { askScan = false }) { Text("Cancelar") } }
    )
    val now = playing
    if (now != null) {
        Video(now) { playing = null }
        return
    }
    BackHandler(page != Page.HOME) { page = Page.HOME }
    LaunchedEffect(page) {
        scroll.scrollToItem(0)
        homeFocus.requestFocus()
    }
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        val wide = maxWidth >= 640.dp
        Column(Modifier.fillMaxSize().padding(horizontal = if (wide) 32.dp else 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                if (wide) Text("NEXUS TV+", color = Mint, fontSize = 21.sp, fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(end = 16.dp))
                Page.entries.forEach { target ->
                    val current = target == page
                    Action(target.label, if (current) Modifier.focusRequester(homeFocus) else Modifier, current) {
                        search = ""
                        page = target
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(Modifier.weight(1f), state = scroll, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                if (state.message.isNotBlank()) item { Text(state.message, color = Soft) }
                if (state.locked) item { Action("Tentar abrir novamente") { model.reload() } }
                if (page == Page.HOME) {
                    item {
                        Text(if (wide) "Canais ao vivo" else "NEXUS TV+  /  TV aberta",
                            fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    }
                    items(openTv.chunked(if (wide) 3 else 1)) { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            row.forEach { channel ->
                                LiveCard(channel, Modifier.weight(1f)) { official = channel }
                            }
                        }
                    }
                    item {
                        Text("Players oficiais pela internet. Use as setas para mover o cursor e OK para clicar.", color = Soft)
                    }
                    item {
                        Action("Buscar canais no GitHub", enabled = !state.busy && !state.locked) { askScan = true }
                    }
                    val tuned = library.stations.filter { it.tuned }
                    if (tuned.isNotEmpty()) item {
                        Text("Sintonia local", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    }
                    items(tuned) { item ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Action(item.title, Modifier.weight(1f)) { playing = item }
                            val star = item.url in library.favorites
                            Action(if (star) "★" else "☆", selected = star, enabled = !state.busy) { model.toggle(item) }
                        }
                    }
                    item { Action("Teste de imagem e som") { playing = demo } }
                } else if (page == Page.IMPORT) {
                    item { ImportPanel(model, state) }
                } else {
                    item {
                        Text(if (page == Page.SAVED) "Favoritos" else "Minha lista", fontSize = 22.sp,
                            fontWeight = FontWeight.Bold)
                    }
                    if (page != Page.HOME && library.stations.isNotEmpty()) item {
                        OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(),
                            singleLine = true, label = { Text("Buscar por nome ou grupo") })
                    }
                    if (visible.isEmpty() && !state.busy && !state.locked) item {
                        when {
                            library.stations.isEmpty() -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Adicione uma lista M3U ou um endereço HTTPS para assistir.", color = Soft)
                                Action("Importar lista") { page = Page.IMPORT }
                            }
                            search.isNotBlank() -> Text("Nenhum resultado para a busca.", color = Soft)
                            else -> Text("Use a estrela ao lado de um item para adicioná-lo aqui.", color = Soft)
                        }
                    }
                    items(visible) { station ->
                        val saved = station.url in library.favorites
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val name = listOf(station.group, station.title).filter(String::isNotBlank).joinToString("  /  ")
                            Action(name, Modifier.weight(1f)) { playing = station }
                            Action(if (saved) "★" else "☆", selected = saved, enabled = !state.busy) {
                                model.toggle(station)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportPanel(model: LibraryModel, state: LibraryState) {
    var raw by remember { mutableStateOf("") }
    var pickerError by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) model.importList(uri = it)
    }
    val allowed = !state.busy && !state.locked
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Importar neste dispositivo", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text("Use apenas conteúdo que você pode acessar. A lista fica neste aparelho. A reprodução se conecta ao provedor.", color = Soft)
        Text("Arquivo M3U em UTF-8 de até 1 MiB ou texto com endereços HTTPS de mídia. Até 2.000 itens. Entradas incompatíveis serão ignoradas.")
        Action("Escolher arquivo M3U", enabled = allowed) {
            try { picker.launch(arrayOf("*/*")) }
            catch (_: ActivityNotFoundException) { pickerError = true }
        }
        if (pickerError) Text("Sem seletor de arquivos neste aparelho. Cole o conteúdo abaixo.")
        OutlinedTextField(raw, { if (it.length <= Playlist.MAX_BYTES) raw = it },
            Modifier.fillMaxWidth(), label = { Text("Endereço HTTPS ou texto M3U") },
            visualTransformation = PasswordVisualTransformation(), maxLines = 4,
            keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Password))
        Action("Adicionar à lista", selected = true, enabled = allowed && raw.isNotBlank()) {
            model.importList(raw)
            raw = ""
        }
        if (state.locked || state.library.stations.isNotEmpty()) {
            Action("Apagar lista e favoritos", enabled = !state.busy) { confirm = true }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Apagar dados locais?") },
        text = { Text("Todos os itens e favoritos serão removidos. Essa ação não pode ser desfeita.") },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancelar") } },
        confirmButton = { TextButton(onClick = { confirm = false; model.clear() }) { Text("Apagar") } }
    )
}

@Composable
private fun LiveCard(channel: Channel, modifier: Modifier, pick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    val tint = when (channel.name) {
        "Rede Minas" -> Color(0xFF612944)
        "Band Minas" -> Color(0xFF0D503D)
        else -> Color(0xFF143E79)
    }
    Surface(onClick = pick, shape = shape, color = Color.Transparent,
        modifier = modifier.onFocusChanged { focused = it.hasFocus }
            .border(3.dp, if (focused) Mint else Color.Transparent, shape)) {
        Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(tint, Panel)))
            .padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("▶  " + channel.name, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 21.sp)
            Text(channel.info, color = Color(0xFFE0E9F6), fontSize = 14.sp)
        }
    }
}
