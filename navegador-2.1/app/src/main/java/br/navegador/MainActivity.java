package br.navegador;

import android.app.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    static final String HOME = "file:///android_asset/home.html";
    static final Pattern BET = Pattern.compile("\\.bet$|\\.bet\\.br$|tigrinho|fortunetiger|cassino|casino|bet365|betano|(^|\\.)blaze\\.");
    // Verificações "não sou um robô" legítimas: nunca bloquear
    static final Pattern CAPTCHA = Pattern.compile("(^|\\.)(challenges\\.cloudflare\\.com|recaptcha\\.net|hcaptcha\\.com|gstatic\\.com|arkoselabs\\.com)$");
    static final Pattern RUIM = Pattern.compile("/pagead/|/api/stats/ads|/get_midroll_|pop-?under[^/]*\\.js");
    final Set<String> ads = ConcurrentHashMap.newKeySet(), livres = ConcurrentHashMap.newKeySet();
    final AtomicInteger total = new AtomicInteger();
    FrameLayout root; WebView web; View cursor, full; ProgressBar bar;
    WebChromeClient.CustomViewCallback fullCb;
    String blocked, protecao = "";
    boolean trusted,privateMode,clearAfterLoad;
    Controls controls;
    String profile;
    void cleanupProfiles(){
        try{
            if(!androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.MULTI_PROFILE))return;
            androidx.webkit.ProfileStore ps=androidx.webkit.ProfileStore.getInstance();
            for(String name:ps.getAllProfileNames())if(name.startsWith("voz-private-"))
                try{ps.deleteProfile(name);}catch(RuntimeException ignored){}
        }catch(RuntimeException|LinkageError ignored){}
    }
    FileDownloads downloads;
    WebView popup;
    float x = 300, y = 200, dp;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        privateMode=this instanceof PrivateActivity;
        controls=new Controls(this);
        if(privateMode)getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dp = getResources().getDisplayMetrics().density;
        new Thread(() -> {
            for (String f : new String[]{"bloqueados.txt", "lista.txt"})
                try (BufferedReader r = new BufferedReader(new InputStreamReader(getAssets().open(f)))) {
                    for (String l; (l = r.readLine()) != null; ) ads.add(l.trim());
                } catch (IOException e) { runOnUiThread(() -> toast("Lista de bloqueio não carregou")); }
            runOnUiThread(controls::loaded);
        }).start();
        try (InputStream in = getAssets().open("protecao.js")) {
            protecao = new Scanner(in, "UTF-8").useDelimiter("\\A").next();
        } catch (IOException e) { toast("Proteção não carregou"); }

        root = new FrameLayout(this);
        cleanupProfiles();
        web = new WebView(this);
        if(privateMode){
            try{
                if(!androidx.webkit.WebViewFeature.isFeatureSupported(androidx.webkit.WebViewFeature.MULTI_PROFILE))throw new IllegalStateException();
                profile="voz-private-"+UUID.randomUUID();
                androidx.webkit.WebViewCompat.setProfile(web,profile);
            }catch(RuntimeException|LinkageError ex){toast("Este WebView não oferece perfis privados. Sessão cancelada.");finish();return;}
        }
        bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setProgressTintList(ColorStateList.valueOf(0xFF4FC3F7));
        cursor = new View(this);
        GradientDrawable q = new GradientDrawable();
        q.setShape(GradientDrawable.OVAL);
        q.setColor(0xDDFFFFFF);
        q.setStroke((int) (3 * dp), 0xFF1565C0);
        cursor.setBackground(q);
        root.addView(web);
        root.addView(bar, new FrameLayout.LayoutParams(-1, (int) (5 * dp)));
        root.addView(cursor, new FrameLayout.LayoutParams((int) (18 * dp), (int) (18 * dp)));
        setContentView(root);

        WebSettings s = web.getSettings();
        s.setAllowContentAccess(false);
        s.setAllowFileAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setJavaScriptEnabled(true);
        if(privateMode)s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        s.setTextZoom(controls.prefs.getInt("zoom",100));
        s.setDomStorageEnabled(true);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setSupportMultipleWindows(true);
        // Parecer um Chrome comum reduz os pedidos de confirmação de robô
        s.setUserAgentString(s.getUserAgentString().replace("; wv", "").replaceFirst("Version/\\S+ ", ""));
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web,!privateMode&&controls.prefs.getBoolean("third",false));
        downloads = new FileDownloads(this);
        FileDownloads.prune(getApplicationContext());
        if(!privateMode)web.setDownloadListener(downloads);else web.setDownloadListener((u,ua,d,m,l)->toast("Downloads desativados no modo privado"));

        web.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (!isAd(u) && !RUIM.matcher(u.toString()).find()) return null;
                total.incrementAndGet();
                return new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if ("app".equals(u.getScheme())) {
                    if ("golpe".equals(u.getHost())) {
                        toast("Falsa confirmação de robô bloqueada");
                        if (v.canGoBack()) v.goBack(); else v.loadUrl(HOME);
                    } else if (home()) ask();
                    return true;
                }
                if (!isWeb(u)) return true;
                if(!controls.ready&&r.isForMainFrame()){controls.waiting=u.toString();return true;}
                if (r.isForMainFrame() && youtubePage(v.getUrl()) && accountPage(u)) return false;
                if (isAd(u)) { total.incrementAndGet(); toast("Anúncio bloqueado"); return true; }
                if (!r.isForMainFrame()) return false;
                if (r.hasGesture() && fileLink(u) && !RUIM.matcher(u.toString()).find()) {
                    trusted = true;
                    return false;
                }
                String from = site(Uri.parse(String.valueOf(v.getUrl())).getHost());
                if (home() || (googlePage(v.getUrl()) && r.hasGesture())) { trusted = true; return false; }
                // "trusted" só vale para redirecionamento do servidor, não para script da página
                if (from.equals(site(u.getHost())) || (trusted && r.isRedirect() && googlePage(v.getUrl()))
                        || CAPTCHA.matcher(String.valueOf(u.getHost())).find()) return false;
                if(r.hasGesture()&&!r.isRedirect()&&"https".equalsIgnoreCase(u.getScheme())){
                    new AlertDialog.Builder(MainActivity.this).setTitle("Abrir link externo?")
                        .setMessage(u.getHost()).setNegativeButton("Cancelar",null)
                        .setPositiveButton("Abrir",(dialog,index)->go(u.toString())).show();
                    return true;
                }
                blocked = u.toString();
                toast("Redirecionamento bloqueado: " + u.getHost() + " (☰ para abrir)");
                return true;
            }
            @Override public void onPageStarted(WebView v, String url, Bitmap f) {
                blocked = null;
                cursor.setVisibility(url.startsWith("file:") ? View.GONE : View.VISIBLE);
                move(0, 0, 0);
                if (!home()&&!accountPage(Uri.parse(url))) js(protecao);
            }
            @Override public void onPageCommitVisible(WebView v, String url) { if (!home()&&!accountPage(Uri.parse(url))) js(protecao); }
            @Override public void onPageFinished(WebView v, String url) {
                trusted = false;
                if (!home()&&!accountPage(Uri.parse(url))) js(protecao);
                if(clearAfterLoad){v.clearHistory();clearAfterLoad=false;}
                if (home()) {js("st(" + total.get() + ")");controls.home();}
                else controls.remember(url);
            }
            @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
                root.removeView(v); v.destroy(); web = null; recreate();
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView v, int p) {
                bar.setProgress(p);
                bar.setVisibility(p < 100 ? View.VISIBLE : View.GONE);
            }
            @Override public boolean onCreateWindow(WebView v, boolean d, boolean g, Message m) {
                if (g && (googlePage(v.getUrl()) || youtubePage(v.getUrl()))) return articleWindow(v, m);
                WebView.HitTestResult h = v.getHitTestResult();
                String url = h.getType() == WebView.HitTestResult.SRC_ANCHOR_TYPE ? h.getExtra() : null;
                if (g && url != null && url.startsWith("http") && !isAd(Uri.parse(url))) {
                    if (fileLink(Uri.parse(url)) && !RUIM.matcher(url).find()) go(url);
                    else if (site(Uri.parse(url).getHost()).equals(site(Uri.parse(String.valueOf(v.getUrl())).getHost()))) go(url);
                    else { blocked = url; toast("Nova janela retida (☰ para abrir)"); }
                } else toast("Pop-up bloqueado");
                return false;
            }
            // Alertas em série são usados para prender o usuário em páginas falsas
            @Override public boolean onJsAlert(WebView v, String u, String m, JsResult r) { r.cancel(); return true; }
            @Override public boolean onJsConfirm(WebView v, String u, String m, JsResult r) { r.cancel(); return true; }
            @Override public boolean onJsBeforeUnload(WebView v, String u, String m, JsResult r) { r.confirm(); return true; }
            @Override public void onShowCustomView(View v, CustomViewCallback cb) {
                full = v; fullCb = cb;
                root.addView(v);
                cursor.bringToFront();
            }
            @Override public void onHideCustomView() { root.removeView(full); full = null; }
        });
        if(!voiceSearch(getIntent()))web.loadUrl(HOME);
    }

    static boolean isWeb(Uri u) {
        return u != null && ("https".equalsIgnoreCase(u.getScheme()) || "http".equalsIgnoreCase(u.getScheme()))
            && u.getHost() != null && !u.getHost().isEmpty() && u.getUserInfo() == null
            && !u.toString().contains("\\");
    }

    static boolean fileLink(Uri u) {
        String path = u.getPath();
        return isWeb(u) && path != null && path.toLowerCase(Locale.ROOT)
            .matches(".*\\.(apk|zip|pdf|txt|7z|rar|m3u8?|mp[34]|mkv|webm|png|jpe?g|webp|docx?|xlsx?)$");
    }

    static boolean youtubePage(String url) {
        if (url == null) return false;
        Uri u = Uri.parse(url);
        return isWeb(u) && "https".equals(u.getScheme()) &&
            Arrays.asList("youtube.com","www.youtube.com","m.youtube.com","music.youtube.com",
                "accounts.youtube.com").contains(u.getEncodedAuthority());
    }

    static boolean accountPage(Uri u) {
        return isWeb(u) && "https".equals(u.getScheme()) &&
            ("accounts.google.com".equals(u.getEncodedAuthority()) ||
             "accounts.youtube.com".equals(u.getEncodedAuthority()));
    }

    static boolean googlePage(String url) {
        if (url == null) return false;
        Uri u = Uri.parse(url);
        if (!isWeb(u) || !"https".equalsIgnoreCase(u.getScheme())) return false;
        String h = u.getHost().toLowerCase(Locale.ROOT);
        return h.matches("(?:(?:www|news|m)\\.)?google\\.com(?:\\.br)?");
    }

    // Resolve the actual target of an image, card or window.open. No scripts
    // run in this temporary WebView. Navigation stays in the original tab.
    boolean articleWindow(WebView parent, Message result) {
        if (popup != null || !(result.obj instanceof WebView.WebViewTransport)) return false;
        String original = parent.getUrl();
        WebView child = new WebView(this);
        popup = child;
        child.getSettings().setAllowFileAccess(false);
        child.getSettings().setAllowContentAccess(false);
        child.getSettings().setJavaScriptEnabled(false);
        child.setWebViewClient(new WebViewClient() {
            void follow(Uri uri) {
                if (popup != child || "about:blank".equals(uri.toString())) return;
                popup = null;
                root.post(() -> {
                    child.stopLoading();
                    child.destroy();
                    if (isFinishing() || isDestroyed() || web != parent || !original.equals(parent.getUrl())) return;
                    if (youtubePage(original) && !accountPage(uri) && !youtubePage(uri.toString())) return;
                    if (!isWeb(uri) || (!accountPage(uri) && isAd(uri)) || RUIM.matcher(uri.toString()).find()) {
                        total.incrementAndGet();
                        toast("Pop-up bloqueado");
                        return;
                    }
                    go(uri.toString());
                });
            }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                if (req.isForMainFrame()) follow(req.getUrl());
                return true;
            }
            @Override public void onPageStarted(WebView v, String url, Bitmap icon) {
                if (url != null) follow(Uri.parse(url));
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) {
                return new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
            }
        });
        ((WebView.WebViewTransport) result.obj).setWebView(child);
        result.sendToTarget();
        root.postDelayed(() -> {
            if (popup == child) {
                popup = null;
                child.destroy();
                if (!isDestroyed()) toast("O cartão não informou um endereço.");
            }
        }, 6000);
        return true;
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        if (downloads == null || !downloads.permission(request, results))
            super.onRequestPermissionsResult(request, permissions, results);
    }

    @Override protected void onDestroy() {
        if (downloads != null) downloads.close();
        if (popup != null) { popup.destroy(); popup = null; }
        releaseVoice();
        if(web!=null){web.removeCallbacks(audit);if(web.getParent()==root)root.removeView(web);web.destroy();web=null;}
        if(profile!=null)try{androidx.webkit.ProfileStore.getInstance().deleteProfile(profile);}catch(RuntimeException|LinkageError ignored){}
        super.onDestroy();
    }

    boolean isAd(Uri u) {
        String host = u.getHost();
        if (host == null) return false;
        host = host.toLowerCase(Locale.ROOT);
        if (BET.matcher(host).find()) return true;
        if (CAPTCHA.matcher(host).find() || livres.contains(host)) return false;
        for (String h = host; h.contains("."); h = h.substring(h.indexOf('.') + 1))
            if (ads.contains(h)) return true;
        return false;
    }

    static String site(String h) {
        if (h == null) return "";
        return h.toLowerCase(Locale.ROOT).replaceFirst("^www[.]","").replaceFirst("[.]$","");
    }

    boolean home() { return HOME.equals(web.getUrl()); }
    void go(String url) {
        if(web==null)return;
        if(!HOME.equals(url)){
            if(!controls.ready){controls.waiting=url;return;}
            if(!controls.valid(url)){toast("Endereço inválido ou bloqueado");return;}
        }
        trusted=true;web.loadUrl(url);
    }
    private android.media.session.MediaSession voz;
    private final Handler voiceHandler=new Handler(Looper.getMainLooper());
    private final String media="(()=>{const m=Array.from(document.querySelectorAll('video,audio'));return m.find(x=>!x.paused&&!x.ended)||m.find(x=>x.currentTime>0)||m[0]})()";
    private void command(String op){
        if(web!=null)js("(()=>{const v="+media+";if(v){"+op+"}})()");
    }
    private void enableVoice(){
        if(voz!=null)return;
        voz=new android.media.session.MediaSession(this,"NavegadorVoz");
        voz.setCallback(new android.media.session.MediaSession.Callback(){
            public void onPlay(){command("v.play()");}
            public void onPause(){command("v.pause()");}
            public void onStop(){command("v.pause();if(Number.isFinite(v.duration))v.currentTime=0");}
            public void onSeekTo(long pos){command("if(Number.isFinite(v.duration))v.currentTime=Math.min(v.duration,"+Math.max(0,pos)+"/1000)");}
            public void onRewind(){command("if(Number.isFinite(v.duration))v.currentTime=Math.max(0,v.currentTime-10)");}
            public void onFastForward(){command("if(Number.isFinite(v.duration))v.currentTime=Math.min(v.duration,v.currentTime+10)");}
        },voiceHandler);
        probe.run();
    }
    private void releaseVoice(){
        voiceHandler.removeCallbacks(probe);
        if(voz!=null){voz.release();voz=null;}
    }
    private final Runnable probe=new Runnable(){
        public void run(){
            final android.media.session.MediaSession owner=voz;
            if(owner==null||web==null)return;
            web.evaluateJavascript("(()=>{const v="+media+";return v&&!v.ended?[(v.paused?2:3),Math.round((v.currentTime||0)*1000),Number.isFinite(v.duration)?Math.round(v.duration*1000):-1,v.playbackRate]:null})()",raw->{
                if(voz!=owner)return;
                try{
                    if(raw==null||raw.equals("null")){owner.setActive(false);return;}
                    org.json.JSONArray a=new org.json.JSONArray(raw);
                    int st=a.getInt(0);long duration=a.getLong(2);
                    if(st==2&&!owner.isActive())return;
                    owner.setPlaybackState(new android.media.session.PlaybackState.Builder().setActions(519L|(duration>0?328L:0L)).setState(st,a.getLong(1),st==3?(float)a.getDouble(3):0f).build());
                    if(!owner.isActive())owner.setActive(true);
                }catch(Exception e){owner.setActive(false);}
            });
            voiceHandler.postDelayed(this,owner.isActive()?1000:2500);
        }
    };
    private boolean voiceSearch(android.content.Intent i){
        if(i==null||!android.content.Intent.ACTION_SEARCH.equals(i.getAction()))return false;
        String q=i.getStringExtra("query");
        if(q==null||q.trim().isEmpty()||q.length()>400)return false;
        go("https://www.google.com/search?q="+Uri.encode(q.trim()));return true;
    }
    @Override protected void onNewIntent(android.content.Intent i){super.onNewIntent(i);voiceSearch(i);}
    void js(String code) { web.evaluateJavascript(code, null); }
    void toast(String t) { Toast.makeText(this, t, Toast.LENGTH_SHORT).show(); }

    // Links manuais também respeitam os filtros.
    void abrir(String url) {
        go(url);
    }

    void ask() {
        EditText e = new EditText(this);
        e.setSingleLine();
        e.setImeOptions(EditorInfo.IME_ACTION_GO);
        AlertDialog d = new AlertDialog.Builder(this).setTitle("Pesquisar ou digitar endereço").setView(e).create();
        e.setOnEditorActionListener((v, id, ev) -> {
            String t = e.getText().toString().trim();
            if (t.isEmpty()) return true;
            d.dismiss();
            if (t.startsWith("https://")||t.startsWith("http://")) abrir(t);
            else if (t.contains(".") && !t.contains(" ")) abrir("https://" + t);
            else go("https://www.google.com/search?q=" + Uri.encode(t));
            return true;
        });
        d.show();
        e.requestFocus();
    }

    void move(int dx, int dy, int repeat) {
        if (root.getWidth() == 0) return;
        float step = (10 + Math.min(repeat, 15) * 2) * dp * controls.prefs.getInt("speed",100)/100f;
        float maxX = root.getWidth() - 18 * dp, maxY = root.getHeight() - 18 * dp;
        float nx = x + dx * step, ny = y + dy * step;
        if (ny < 0 || ny > maxY) web.scrollBy(0, (int) (dy * Math.min(step * 4, ny < 0 ? web.getScrollY() : step * 4)));
        x = Math.max(0, Math.min(nx, maxX));
        y = Math.max(0, Math.min(ny, maxY));
        cursor.setX(x);
        cursor.setY(y);
        cursor.animate().cancel();
        cursor.setAlpha(1);
        cursor.animate().alpha(0).setStartDelay(5000);
    }

    void click() {
        move(0, 0, 0);
        View target = full != null ? full : web;
        long t = SystemClock.uptimeMillis();
        touch(target, t, MotionEvent.ACTION_DOWN);
        target.postDelayed(() -> touch(target, t, MotionEvent.ACTION_UP), 90);
    }

    void touch(View v, long down, int action) {
        MotionEvent m = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x + 9 * dp, y + 9 * dp, 0);
        m.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        v.dispatchTouchEvent(m);
        m.recycle();
    }

    void shortMenu(){
        if(blocked==null){controls.menu();return;}
        String dest=blocked;blocked=null;
        new AlertDialog.Builder(this).setTitle("Redirecionamento retido").setMessage(Uri.parse(dest).getHost())
            .setNeutralButton("Menu",(d,i)->controls.menu()).setNegativeButton("Cancelar",null)
            .setPositiveButton("Abrir",(d,i)->go(dest)).show();
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (Espaco.menu(this,e,web)) return true;
        int k = e.getKeyCode();
        int dx = k == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : k == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : 0;
        int dy = k == KeyEvent.KEYCODE_DPAD_UP ? -1 : k == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : 0;
        boolean ok = k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER;
        boolean menu = k == KeyEvent.KEYCODE_MENU, play = k == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;
        if (dx == 0 && dy == 0 && !ok && !menu && !play) return super.dispatchKeyEvent(e);
        if (e.getAction() != KeyEvent.ACTION_DOWN) return true;
        if (menu) { if (blocked != null) abrir(blocked); else go(HOME); }
        else if (play) command("v.paused?v.play():v.pause()");
        else if (home()) js(ok ? "ok()" : "mv(" + (dx + dy * 4) + ")");
        else if (ok) { if (e.getRepeatCount() == 0) click(); }
        else move(dx, dy, e.getRepeatCount());
        return true;
    }

    private final Runnable audit = new Runnable(){
        public void run(){
            if(web==null || isDestroyed()) return;
            Espaco.check(MainActivity.this,false,web);
            web.postDelayed(this,600000);
        }
    };
    @Override protected void onStop(){
        super.onStop();
        if(web!=null&&!privateMode)Espaco.check(this,false,web);
    }
    @Override protected void onPause() {
        if(web!=null) web.removeCallbacks(audit);
        releaseVoice();super.onPause();
        if (web != null) { web.onPause(); CookieManager.getInstance().flush(); }
    }

    @Override protected void onResume() {
        super.onResume();
        if (web != null&&!isFinishing()){web.onResume();enableVoice();if(!privateMode)web.post(audit);}
    }

    @Override public void onBackPressed() {
        if (full != null) { root.removeView(full); full = null; fullCb.onCustomViewHidden(); }
        else if (web!=null&&web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }
}

