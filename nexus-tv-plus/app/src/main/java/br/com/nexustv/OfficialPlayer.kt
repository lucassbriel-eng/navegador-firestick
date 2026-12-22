package br.com.nexustv

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.webkit.*
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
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

/** D-pad pointer for HTML players whose play controls do not accept keyboard focus. */
private class TvBrowser(context: Context) : WebView(context) {
    private var px = 0f
    private var py = 0f
    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var pointer = false
    private val hide = Runnable { pointer = false; invalidate() }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        px = w / 2f
        py = h / 2f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (pointer) {
            paint.color = 0xff0c1423.toInt()
            canvas.drawCircle(px + scrollX, py + scrollY, 8f * density, paint)
            paint.color = 0xff51ead5.toInt()
            canvas.drawCircle(px + scrollX, py + scrollY, 5f * density, paint)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val step = density * if (event.repeatCount > 5) 28f else 12f
        val down = event.action == KeyEvent.ACTION_DOWN
        when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> if (down) px -= step
            KeyEvent.KEYCODE_DPAD_RIGHT -> if (down) px += step
            KeyEvent.KEYCODE_DPAD_UP -> if (down) py -= step
            KeyEvent.KEYCODE_DPAD_DOWN -> if (down) py += step
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                if (down && event.repeatCount == 0) {
                    val time = SystemClock.uptimeMillis()
                    for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
                        val touch = MotionEvent.obtain(time, SystemClock.uptimeMillis(), action, px, py, 0)
                        dispatchTouchEvent(touch)
                        touch.recycle()
                    }
                }
                return true
            }
            else -> return super.dispatchKeyEvent(event)
        }
        if (down) {
            if (py < 0) scrollBy(0, -step.toInt())
            if (py > height) scrollBy(0, step.toInt())
            px = px.coerceIn(0f, width.toFloat())
            py = py.coerceIn(0f, height.toFloat())
            pointer = true
            removeCallbacks(hide)
            postDelayed(hide, 2200)
            invalidate()
        }
        return true
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(hide)
        super.onDetachedFromWindow()
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OfficialPlayer(channel: Channel, interactive: Boolean, close: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var loading by remember { mutableStateOf(true) }
    var failure by remember { mutableStateOf(false) }
    var fullscreen by remember { mutableStateOf<View?>(null) }
    var exitFull by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    val browser = remember(channel) {
        runCatching {
            TvBrowser(context).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    allowContentAccess = false
                    allowFileAccess = false
                    setGeolocationEnabled(false)
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    mediaPlaybackRequiresUserGesture = false
                    javaScriptCanOpenWindowsAutomatically = false
                    useWideViewPort = true
                    loadWithOverviewMode = true
                }
                setBackgroundColor(android.graphics.Color.BLACK)
                keepScreenOn = true
                isFocusableInTouchMode = true
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, req: WebResourceRequest): Boolean {
                        if (!req.isForMainFrame) return req.url.scheme != "https" && req.url.scheme != "about"
                        return !channel.accepts(req.url.toString())
                    }
                    @Deprecated("Compatibilidade com API 23")
                    override fun shouldOverrideUrlLoading(view: WebView, url: String) = !channel.accepts(url)
                    override fun onReceivedError(view: WebView, req: WebResourceRequest, error: WebResourceError) {
                        if (req.isForMainFrame) failure = true
                    }
                    override fun onReceivedHttpError(view: WebView, req: WebResourceRequest, response: WebResourceResponse) {
                        if (req.isForMainFrame && response.statusCode >= 400) failure = true
                    }
                    override fun onPageFinished(view: WebView, url: String) {
                        loading = false
                        if (interactive) view.requestFocus()
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                        if (fullscreen != null) { callback.onCustomViewHidden(); return }
                        fullscreen = view
                        exitFull = callback
                    }
                    override fun onHideCustomView() {
                        fullscreen = null
                        exitFull = null
                        requestFocus()
                    }
                }
            }
        }.getOrNull()
    }
    fun leaveFull() {
        val callback = exitFull
        fullscreen = null
        exitFull = null
        callback?.onCustomViewHidden()
        browser?.requestFocus()
    }
    BackHandler(fullscreen != null) { leaveFull() }
    LaunchedEffect(interactive) {
        if (interactive) browser?.requestFocus() else if (fullscreen != null) leaveFull()
    }
    DisposableEffect(browser, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> browser?.onPause()
                Lifecycle.Event.ON_RESUME -> browser?.onResume()
                Lifecycle.Event.ON_STOP -> close()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        browser?.loadUrl(channel.url)
        onDispose {
            lifecycle.removeObserver(observer)
            exitFull?.onCustomViewHidden()
            browser?.stopLoading()
            browser?.webChromeClient = null
            browser?.destroy()
        }
    }
    fun retry() {
        failure = false
        loading = true
        browser?.loadUrl(channel.url)
        browser?.requestFocus()
    }
    Box(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding()) {
        Column(Modifier.fillMaxSize()) {
            if (loading && !failure && browser != null) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (browser == null || failure) {
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
                    if (browser != null) TextButton(onClick = { retry() }) { Text("Recarregar") }
                    Text(if (browser == null) "WebView indisponível neste aparelho. Atualize o sistema ou use Minha lista."
                        else "A página da emissora não abriu. Verifique a internet ou escolha outro canal.")
                }
            } else {
                AndroidView(factory = { browser }, modifier = Modifier.fillMaxSize())
            }
        }
        fullscreen?.let { video ->
            AndroidView(factory = { ctx ->
                FrameLayout(ctx).apply {
                    setBackgroundColor(android.graphics.Color.BLACK)
                    addView(video, FrameLayout.LayoutParams(-1, -1))
                    video.requestFocus()
                }
            }, modifier = Modifier.fillMaxSize(), onReset = null, onRelease = { it.removeAllViews() })
        }
    }
}

internal fun openProvider(context:Context,channel:Channel){
    val intent=android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(channel.url))
    try {context.startActivity(intent)}
    catch(e:android.content.ActivityNotFoundException){
        android.widget.Toast.makeText(context,"Nenhum aplicativo disponível para este link.",android.widget.Toast.LENGTH_LONG).show()
    }
}
@Composable
fun ProviderCard(channel:Channel){
    Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(
        Color(0xff122d57),Color(0xff090e19)))),contentAlignment=Alignment.Center){
        Column(Modifier.padding(14.dp),horizontalAlignment=Alignment.CenterHorizontally,
            verticalArrangement=Arrangement.spacedBy(6.dp)){
            Text(channel.name,color=Color.White,style=MaterialTheme.typography.titleLarge)
            Text(channel.info,color=Fog,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
            Text("OK  •  Abrir no provedor",color=Sea)
        }
    }
}
