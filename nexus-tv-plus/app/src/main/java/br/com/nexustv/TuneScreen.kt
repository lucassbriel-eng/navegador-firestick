package br.com.nexustv

import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.*
import java.net.URL
import javax.net.ssl.HttpsURLConnection

private fun fetchCandidates(): List<List<Station>> {
    val connection = URL(TuningCatalog.source).openConnection() as HttpsURLConnection
    return try {
        connection.connectTimeout = 10000
        connection.readTimeout = 10000
        connection.instanceFollowRedirects = false
        check(connection.responseCode == 200)
        TuningCatalog.candidates(connection.inputStream.use { Playlist.read(it) }).also { check(it.isNotEmpty()) }
    } finally {
        connection.disconnect()
    }
}

private suspend fun checkVideo(player: ExoPlayer, station: Station): Boolean {
    var rendered = false
    val listener = object : Player.Listener {
        override fun onRenderedFirstFrame() { rendered = true }
    }
    player.addListener(listener)
    return try {
        player.setMediaItem(MediaItem.fromUri(station.url))
        player.prepare()
        player.play()
        withTimeoutOrNull(10500L) {
            var start: Long? = null
            while (player.playerError == null && player.playbackState != Player.STATE_ENDED) {
                if (rendered && player.isPlaying && player.videoSize.width > 0 && player.isCurrentMediaItemLive) {
                    val from = start ?: player.currentPosition.also { start = it }
                    if (player.currentPosition - from >= 1500) return@withTimeoutOrNull true
                }
                delay(150)
            }
            false
        } ?: false
    } finally {
        player.removeListener(listener)
        player.stop()
        player.clearMediaItems()
    }
}

@Composable
fun TuneScreen(onDone: (List<Station>) -> Unit, cancel: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val preview = remember { TextureView(context) }
    val focus = remember { FocusRequester() }
    var title by remember { mutableStateOf("Consultando lista brasileira…") }
    var progress by remember { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf(listOf<Station>()) }
    BackHandler { cancel() }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) cancel() }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        focus.requestFocus()
        try {
            val groups = withContext(Dispatchers.IO) { fetchCandidates() }
            val player = ExoPlayer.Builder(context).build()
            try {
                player.volume = 0f
                player.setVideoTextureView(preview)
                for ((index, candidates) in groups.withIndex()) {
                    ensureActive()
                    title = "Testando " + candidates.first().title
                    progress = (index + 1).toString() + " de " + groups.size
                    for (item in candidates) {
                        if (checkVideo(player, item)) {
                            found = found + item
                            break
                        }
                    }
                }
            } finally {
                player.clearVideoTextureView(preview)
                player.release()
            }
            ensureActive()
            if (found.isNotEmpty()) onDone(found) else {
                title = "Nenhum sinal confirmado. A busca anterior foi preservada."
                failed = true
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            title = "Busca interrompida. Confira a internet e tente novamente."
            failed = true
        }
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        if (!failed) {
            Text(progress + "   •   Com vídeo: " + found.size)
            AndroidView(factory = { preview }, modifier = Modifier.weight(1f, fill = false)
                .widthIn(max = 420.dp).aspectRatio(16f / 9f))
            LinearProgressIndicator()
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(modifier = Modifier.focusRequester(focus), onClick = cancel) {
                Text(if (failed) "Voltar" else "Cancelar")
            }
            if (!failed && found.isNotEmpty()) {
                OutlinedButton(onClick = { onDone(found) }) { Text("Salvar encontrados e sair") }
            }
        }
    }
}
