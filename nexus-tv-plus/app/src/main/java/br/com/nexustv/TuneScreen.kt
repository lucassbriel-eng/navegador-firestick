package br.com.nexustv

import android.view.TextureView
import androidx.lifecycle.repeatOnLifecycle
import androidx.media3.common.C
import kotlinx.coroutines.flow.first
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.DefaultLoadControl
import kotlinx.coroutines.*
import java.net.URL
import javax.net.ssl.HttpsURLConnection

internal fun downloadList(url: String): String {
    val connection = URL(url).openConnection() as HttpsURLConnection
    return try {
        connection.useCaches = false
        connection.connectTimeout = 6000
        connection.readTimeout = 6500
        connection.instanceFollowRedirects = false
        check(connection.responseCode == 200)
        connection.inputStream.use { Playlist.read(it) }
    } finally {
        connection.disconnect()
    }
}

private data class Sources(val groups: List<List<Station>>, val complete: Boolean)
private suspend fun fetchCandidates(): Sources = withContext(Dispatchers.IO) {
    val sources = listOf(TuningCatalog.source, TuningCatalog.alternate, TuningCatalog.regional)
    val valid = sources.map { address ->
        async { runCatching { downloadList(address) }.getOrDefault("") }
    }.awaitAll().filter { TuningCatalog.eligible(it) }
    val items = TuningCatalog.candidates(valid.joinToString("\n"))
    Sources(items, valid.size == sources.size)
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

// Small, silent render target. Opening the guide never interrupts a scan.
@Composable
fun AutomaticChannels(model: LibraryModel, enabled: Boolean, refresh: Int, extra:List<Station>,
                      current: String?, onStatus: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val surface = remember { TextureView(context) }
    val prefs = remember { context.getSharedPreferences("live", 0) }
    val visibleUrl by rememberUpdatedState(current)
    val report by rememberUpdatedState(onStatus)
    var scanning by remember { mutableStateOf(false) }
    var manual by remember { mutableIntStateOf(0) }
    if (scanning) {
        AndroidView(factory = { surface }, modifier = Modifier.size(4.dp).alpha(0.01f))
    }
    LaunchedEffect(enabled, refresh, lifecycle) {
        if (!enabled && manual == refresh) { report(""); return@LaunchedEffect }
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                val state = model.state.first { !it.busy }
                if (state.locked) { report("Não foi possível abrir a lista"); return@repeatOnLifecycle }
                val saved = state.library.stations.filter { it.tuned }
                val now = System.currentTimeMillis()
                val last = prefs.getLong("lastComplete", 0L)
                if (manual == refresh && !needsUpdate(now, last, saved.isNotEmpty())) {
                    report("")
                    delay((REFRESH_MS - (now - last)).coerceIn(1000L, REFRESH_MS))
                    continue
                }
                manual = refresh
                report(if (saved.isEmpty()) "Buscando canais" else "Atualizando canais")
                val found = mutableListOf<Station>()
                var success = false
                try {
                    val original = fetchCandidates()
                    val sources=original.copy(groups=original.groups+extra.groupBy { it.title }.values.toList())
                    check(sources.groups.isNotEmpty())
                    scanning = true
                    withTimeout(6000) { while (!surface.isAvailable) delay(80) }
                    val buffer = DefaultLoadControl.Builder()
                        .setBufferDurationsMs(1800, 4500, 400, 900)
                        .setPrioritizeTimeOverSizeThresholds(true).build()
                    val player = ExoPlayer.Builder(context).setLoadControl(buffer).build()
                    try {
                        player.volume = 0f
                        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                            .setMaxVideoSize(854, 480).build()
                        player.setVideoTextureView(surface)
                        val rounds = TuningCatalog.rounds(sources.groups, false)
                        val attempts = (TuningCatalog.rounds(sources.groups, true).take(2) + rounds)
                            .flatten().distinctBy { it.url }
                        for (station in attempts) {
                            ensureActive()
                            if (found.any { it.title == station.title || it.url == station.url }) continue
                            val matched = runCatching { checkVideo(player, station) }
                            ensureActive()
                            if (matched.getOrDefault(false)) {
                                found.add(station)
                                model.recordSignals(found.toList(), false)
                                report("Atualizando canais")
                            }
                            delay(100)
                        }
                    } finally {
                        player.clearVideoTextureView(surface)
                        player.release()
                    }
                    val watching = saved.firstOrNull { it.url == visibleUrl }
                    val clean = sources.complete && (saved.isEmpty() || found.size * 2 >= saved.size) &&
                        (watching == null || found.any { it.title == watching.title })
                    if (found.isNotEmpty() && model.recordSignals(found, clean)) {
                        success = true
                        prefs.edit().putLong("lastComplete", System.currentTimeMillis()).apply()
                    }
                } catch (e: CancellationException) {
                    ensureActive()
                } catch (_: Exception) {
                    // Retry quietly with the previous library intact.
                } finally {
                    scanning = false
                }
                report(if (success) "" else if (saved.isEmpty()) "Tentando novamente" else "Lista salva")
                if (!enabled) return@repeatOnLifecycle
                delay(if (success) REFRESH_MS else if (saved.isEmpty()) 60000L else 15L * 60000)
            }
        }
    }
}
