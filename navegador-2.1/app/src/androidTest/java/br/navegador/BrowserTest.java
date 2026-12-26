package br.navegador;

import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.SystemClock;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class BrowserTest {
    @Test public void youtubeLoginDestination() {
        assertTrue(MainActivity.youtubePage("https://www.youtube.com/"));
        assertTrue(MainActivity.youtubePage("https://m.youtube.com/"));
        assertFalse(MainActivity.youtubePage("https://youtube.com.example.org/"));
        assertTrue(MainActivity.accountPage(Uri.parse("https://accounts.google.com/ServiceLogin")));
        assertTrue(MainActivity.accountPage(Uri.parse("https://accounts.youtube.com/")));
        assertFalse(MainActivity.accountPage(Uri.parse("http://accounts.google.com/")));
        assertFalse(MainActivity.accountPage(Uri.parse("https://accounts.google.com@site.invalid/")));
        assertFalse(MainActivity.accountPage(Uri.parse("https://accounts.google.com.site.invalid/")));
    }

    @Test public void validatesHostsAndFiles() {
        assertTrue(MainActivity.googlePage("https://news.google.com/"));
        assertTrue(MainActivity.googlePage("https://www.google.com.br/search"));
        assertFalse(MainActivity.googlePage("https://www.google.com.invalid/"));
        assertFalse(MainActivity.googlePage("https://google.com@site.invalid/"));
        assertFalse(MainActivity.isWeb(Uri.parse("javascript:void(0)")));
        assertFalse(MainActivity.isWeb(Uri.parse("file:///test")));
        assertTrue(MainActivity.fileLink(Uri.parse("https://files.invalid/app.apk?id=12")));
        assertFalse(MainActivity.fileLink(Uri.parse("https://files.invalid/article?next=file.apk")));
        assertEquals("teste.pdf", FileDownloads.safeName("https://site.invalid/teste.pdf", null, "application/pdf"));
        assertFalse(FileDownloads.safeName("https://site.invalid/test", "attachment; filename=\"../../test.txt\"", "text/plain").contains("/"));
    }

    @Test public void googleImageCardWithNewWindowUsesCurrentTab() throws Exception {
        try(ActivityScenario<MainActivity> act = ActivityScenario.launch(MainActivity.class)) {
            CountDownLatch page = new CountDownLatch(1), article = new CountDownLatch(1);
            String expected = "https://noticias.invalid/artigo";
            act.onActivity(a -> {
                String html="<meta name=viewport content='width=device-width,initial-scale=1'><a target='_blank' href='"
                    +expected+"' style='position:fixed;inset:0;left:0;top:0;width:100%;height:100%'>"
                    +"<img style='width:100%;height:100%' src='data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///ywAAAAAAQABAAACAUwAOw=='></a>";
                a.web.setWebViewClient(new WebViewClient() {
                    @Override public void onPageFinished(WebView v,String url) {
                        if (MainActivity.googlePage(url)) page.countDown();
                    }
                    @Override public void onPageStarted(WebView v, String url, Bitmap icon) {
                        if(expected.equals(url)) article.countDown();
                    }
                    @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest req) {
                        if (MainActivity.googlePage(req.getUrl().toString()))
                            return new WebResourceResponse("text/html","utf-8",new ByteArrayInputStream(html.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
                        if (expected.equals(req.getUrl().toString())) article.countDown();
                        return new WebResourceResponse("text/plain","utf-8",new ByteArrayInputStream(new byte[0]));
                    }
                });
                a.web.loadUrl("https://www.google.com/");
            });
            assertTrue("Google test page",page.await(15,TimeUnit.SECONDS));
            SystemClock.sleep(800);
            act.onActivity(a -> {
                assertTrue(MainActivity.googlePage(a.web.getUrl()));
                a.x=a.web.getWidth()/2f; a.y=a.web.getHeight()/2f; a.click();
            });
            assertTrue("Article in main WebView",article.await(10,TimeUnit.SECONDS));
            act.onActivity(a -> assertNull(a.popup));
        }
    }

    @Test public void confirmDownloadAndReadBytes() throws Exception {
        try(ActivityScenario<MainActivity> act = ActivityScenario.launch(MainActivity.class);
            ServerSocket server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            server.setSoTimeout(30000);
            String url="http://127.0.0.1:"+server.getLocalPort()+"/test.txt";
            String body="TV-test-file";
            FutureTask<Boolean> request=new FutureTask<>(()->{
                try(Socket peer=server.accept()) {
                    peer.setSoTimeout(5000);
                    BufferedReader in=new BufferedReader(new InputStreamReader(peer.getInputStream()));
                    String line; while((line=in.readLine())!=null && !line.isEmpty()) {}
                    OutputStream out=peer.getOutputStream();
                    out.write(("HTTP/1.1 200 OK\r\nContent-Type: text/plain\r\nContent-Length: "+body.length()+"\r\nConnection: close\r\n\r\n"+body).getBytes("UTF-8"));
                    out.flush();
                    return true;
                }
            });
            new Thread(request).start();
            AtomicReference<DownloadManager> ref=new AtomicReference<>();
            act.onActivity(a -> {
                ref.set((DownloadManager)a.getSystemService(Context.DOWNLOAD_SERVICE));
                a.downloads.onDownloadStart(url,"BrowserTest",null,"text/plain",body.length());
                assertTrue(a.downloads.dialog.isShowing());
                a.downloads.dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            });
            DownloadManager dm=ref.get();
            long end=SystemClock.elapsedRealtime()+30000;
            while(SystemClock.elapsedRealtime()<end) {
                SystemClock.sleep(500);
                try(Cursor c=dm.query(new DownloadManager.Query())) {
                    while(c.moveToNext()) {
                        if(!url.equals(c.getString(c.getColumnIndexOrThrow(DownloadManager.COLUMN_URI)))) continue;
                        int state=c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                        if(state==DownloadManager.STATUS_FAILED) fail("Download error "+c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON)));
                        if(state!=DownloadManager.STATUS_SUCCESSFUL) continue;
                        long id=c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_ID));
                        try(android.os.ParcelFileDescriptor fd=dm.openDownloadedFile(id);
                            BufferedReader reader=new BufferedReader(new InputStreamReader(new FileInputStream(fd.getFileDescriptor())))) {
                            assertEquals(body,reader.readLine());
                            assertTrue(request.get(2,TimeUnit.SECONDS));
                        } finally { dm.remove(id); }
                        return;
                    }
                }
            }
            fail("Download timeout");
        }
    }

    @Test public void privacyAndHistory(){
        try(ActivityScenario<MainActivity> act=ActivityScenario.launch(MainActivity.class)){
            act.onActivity(a->{
                assertFalse(android.webkit.CookieManager.getInstance().acceptThirdPartyCookies(a.web));
                assertFalse(a.web.getSettings().getAllowFileAccess());
                assertFalse(a.web.getSettings().getAllowContentAccess());
                assertFalse(a.controls.valid("javascript:void(0)"));
                assertFalse(a.controls.saveable("https://accounts.google.com/login"));
                a.controls.remember("https://example.org/article?x=2");
                assertFalse(a.controls.prefs.contains("recent"));
                a.controls.prefs.edit().putBoolean("history",true).apply();
                a.controls.remember("https://example.org/article?x=2#test");
                assertEquals("https://example.org/article",a.controls.prefs.getString("recent",""));
                a.controls.prefs.edit().clear().apply();
            });
        }
    }
}
