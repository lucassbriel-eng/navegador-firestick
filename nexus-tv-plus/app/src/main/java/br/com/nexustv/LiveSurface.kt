package br.com.nexustv

import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.*
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay

@Composable
fun LiveSurface(service: Service, play: Boolean, retry: Int, status: (String) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val texture = remember { TextureView(context) }
    val player = remember { ExoPlayer.Builder(context).build() }
    val report by rememberUpdatedState(status)
    val shouldPlay by rememberUpdatedState(play)
    var ratio by remember { mutableFloatStateOf(16f / 9f) }
    var problem by remember { mutableStateOf(false) }
    var waiting by remember { mutableStateOf(true) }
    DisposableEffect(player, lifecycle) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                waiting = false
                problem = true
                report("Sinal indisponível")
            }
            override fun onRenderedFirstFrame() {
                waiting = false
                problem = false
                report("Reproduzindo")
            }
            override fun onVideoSizeChanged(size: VideoSize) {
                if (size.height > 0 && size.width > 0)
                    ratio = size.width.toFloat() * size.pixelWidthHeightRatio / size.height
            }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) report("Encerrado")
                if (state == Player.STATE_BUFFERING) waiting = true
                if (state == Player.STATE_READY) waiting = false
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) player.pause()
            if (event == Lifecycle.Event.ON_RESUME && shouldPlay) player.play()
        }
        player.addListener(listener)
        player.setVideoTextureView(texture)
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            player.removeListener(listener)
            player.clearVideoTextureView(texture)
            player.release()
        }
    }
    LaunchedEffect(service.key, retry) {
        problem = false
        waiting = true
        report("Sintonizando")
        player.stop()
        delay(125)
        player.setMediaItem(MediaItem.fromUri(service.key))
        player.prepare()
        player.playWhenReady = shouldPlay
        delay(16000)
        if (waiting && player.playbackState != Player.STATE_READY) {
            player.stop()
            problem = true
            waiting = false
            report("Sinal indisponível")
        }
    }
    LaunchedEffect(play) { player.playWhenReady = play }
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        AndroidView(factory = { texture }, modifier = Modifier.aspectRatio(ratio),
            update = { it.keepScreenOn = play && !problem })
        if (waiting || problem) {
            Column(Modifier.fillMaxSize().background(Color(0xFF250B16)).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                if (problem) {
                    Text("Sinal indisponível", color = Color.White)
                    Text("Troque de canal ou selecione o mesmo canal para tentar de novo.", color = Fog)
                } else CircularProgressIndicator(color = Sea, modifier = Modifier.size(32.dp))
            }
        }
    }
}
