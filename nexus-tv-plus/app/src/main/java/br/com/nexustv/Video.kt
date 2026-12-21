package br.com.nexustv

import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
fun Video(station: Station, onClose: () -> Unit) {
    BackHandler { onClose() }
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var retry by remember { mutableIntStateOf(0) }
    var failure by remember { mutableStateOf(false) }
    var buffering by remember { mutableStateOf(true) }
    val player = remember(station, retry) { ExoPlayer.Builder(context).build() }
    DisposableEffect(player, lifecycle) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                buffering = playbackState == Player.STATE_BUFFERING
            }
            override fun onPlayerError(error: PlaybackException) {
                failure = true
                buffering = false
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) player.pause()
        }
        lifecycle.addObserver(observer)
        player.addListener(listener)
        player.setMediaItem(MediaItem.fromUri(station.url))
        player.prepare()
        player.playWhenReady = true
        onDispose {
            lifecycle.removeObserver(observer)
            player.removeListener(listener)
            player.release()
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding(), contentAlignment = Alignment.Center) {
        if (!failure) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(-1, -1)
                        keepScreenOn = true
                        isFocusable = true
                        requestFocus()
                    }
                },
                update = { it.player = player }
            )
            if (buffering) CircularProgressIndicator()
        } else {
            val retryFocus = remember { FocusRequester() }
            LaunchedEffect(Unit) { retryFocus.requestFocus() }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Text("Não foi possível reproduzir. Confira a conexão, o formato e a permissão de acesso.")
                Button(modifier = Modifier.focusRequester(retryFocus), onClick = {
                    failure = false
                    buffering = true
                    retry++
                }) { Text("Tentar novamente") }
            }
        }
        Button(modifier = Modifier.align(Alignment.TopStart).padding(12.dp), onClick = onClose) {
            Text("Voltar")
        }
    }
}
