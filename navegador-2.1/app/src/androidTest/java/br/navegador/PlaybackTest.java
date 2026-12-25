package br.navegador;

import android.app.Instrumentation;
import android.content.Intent;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.concurrent.*;

public class PlaybackTest {
    final Instrumentation inst = InstrumentationRegistry.getInstrumentation();
    MainActivity a;
    String js(String code) throws Exception {
        ArrayBlockingQueue<String> result = new ArrayBlockingQueue<>(1);
        inst.runOnMainSync(() -> a.web.evaluateJavascript(code, result::offer));
        return result.poll(5, TimeUnit.SECONDS);
    }
    double time() throws Exception {
        return Double.parseDouble(js("document.querySelector('video').currentTime"));
    }
    @Test public void background() throws Exception {
        a = (MainActivity) inst.startActivitySync(new Intent(inst.getTargetContext(), MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        Thread.sleep(1800);
        // Silent PCM fixture. No requests to YouTube or external resources.
        String html = "<meta http-equiv='Content-Security-Policy' content=\"default-src 'none'; script-src 'unsafe-inline'; media-src blob:\">"
            + "<video id='v'></video><script>const b=new Uint8Array(44+320000);b.fill(128,44);"
            + "b.set([82,73,70,70,36,226,4,0,87,65,86,69,102,109,116,32,16,0,0,0,1,0,1,0,64,31,0,0,64,31,0,0,1,0,8,0,100,97,116,97,0,226,4,0]);"
            + "v.src=URL.createObjectURL(new Blob([b],{type:'audio/wav'}));v.play()</script>";
        inst.runOnMainSync(() -> {
            a.web.getSettings().setMediaPlaybackRequiresUserGesture(false);
            a.web.loadDataWithBaseURL("https://m.youtube.com/watch?v=local",html,"text/html","UTF-8",null);
        });
        Thread.sleep(4000);
        double first=time();
        assertTrue("initial "+first,first>0);
        inst.runOnMainSync(() -> a.moveTaskToBack(true));
        Thread.sleep(3500);
        double second=time();
        assertTrue("home "+first+" -> "+second,second>first+1);
        try {
            inst.getUiAutomation().executeShellCommand("input keyevent 223").close();
            Thread.sleep(4000);
            double third=time();
            assertTrue("sleep "+second+" -> "+third,third>second+1);
            js("document.querySelector('video').pause()");
            Thread.sleep(1800);
            double paused=time();
            Thread.sleep(1500);
            assertEquals(paused,time(),0.2);
        } finally {
            inst.getUiAutomation().executeShellCommand("input keyevent 224").close();
            inst.runOnMainSync(() -> a.finish());
        }
    }
}
