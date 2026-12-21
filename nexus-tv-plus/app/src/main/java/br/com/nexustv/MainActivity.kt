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

private val Ink = Color(0xFF49010A)
private val Panel = Color(0xFF810711)
private val Mint = Color(0xFFFFE4B9)
private val Soft = Color(0xFFEBCDD4)
val demo = Station("Teste local", "asset:///teste.mp4")
class MainActivity : ComponentActivity() {
    var routeKey: ((android.view.KeyEvent) -> Boolean)? = null
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        val handler = routeKey
        if (handler != null && handler(event)) return true
        return super.dispatchKeyEvent(event)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            // Avoid spending the first directional key leaving touch mode.
            if (window.decorView.isInTouchMode) window.decorView.requestFocusFromTouch()
            val bars = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
            bars.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
    }

    private val model by viewModels<LibraryModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Mint, background = Ink, surface = Panel)) {
                Surface(Modifier.fillMaxSize(), color = Ink) { Television(model, this@MainActivity) }
            }
        }
    }
}

@Composable
fun Action(label: String, modifier: Modifier = Modifier, selected: Boolean = false,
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
fun ImportPanel(model: LibraryModel, state: LibraryState) {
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
        Action("Sincronizar endereço M3U", enabled = allowed && raw.trim().startsWith("https://")) {
            model.subscribe(raw.trim())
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

