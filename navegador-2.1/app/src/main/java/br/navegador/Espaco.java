package br.navegador;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.view.KeyEvent;
import java.io.File;

public final class Espaco {
    private static final long MB=1000000L;
    private static final int META=110;
    private static long last=-600000L;
    private static boolean replay;
    private static long held=-1;
    public static boolean menu(final Activity a, KeyEvent e , final android.webkit.WebView web) {
        if(replay || e.getKeyCode()!=KeyEvent.KEYCODE_MENU) return false;
        if(e.getAction()==KeyEvent.ACTION_DOWN){
            if(e.getRepeatCount()==0) held=e.getEventTime();
            if(e.getRepeatCount()==1 && held>=0){
                held=-2;
                if(((MainActivity)a).privateMode)((MainActivity)a).controls.menu();else dialog(a,web);
            }
            return true;
        }
        if(held<0 || e.isCanceled()) return true;
        held=-1;
        ((MainActivity)a).shortMenu();
        return true;
    }
    static void dialog(final Activity a,final android.webkit.WebView web){
                new AlertDialog.Builder(a).setTitle("Armazenamento")
                    .setMessage("Meta deste app de "+META+" MB. Limpar o cache agora? Seus dados pessoais serão mantidos.")
                    .setNegativeButton("Cancelar",null)
                    .setPositiveButton("Limpar",new android.content.DialogInterface.OnClickListener(){
                        public void onClick(android.content.DialogInterface d,int which){ check(a,true ,web); }
                    }).show();
    }
    private static long bytes(File f){
        if(!f.isDirectory()) return f.length();
        long n=0;
        File[] files=f.listFiles();
        if(files!=null) for(File child:files) if(!android.system.OsConstants.S_ISLNK(mode(child))) n+=bytes(child);
        return n;
    }
    private static int mode(File f){
        try{return android.system.Os.lstat(f.getPath()).st_mode;}catch(Exception ex){return android.system.OsConstants.S_IFLNK;}
    }
    public static synchronized void check(final Activity a, final boolean manual , final android.webkit.WebView web){
        long now=android.os.SystemClock.elapsedRealtime();
        if(!manual && now-last<300000) return;
        last=now;
        new Thread(new Runnable(){public void run(){
            try {
                Context c=a.getApplicationContext();
                File dir=c.getCacheDir();
                long cache=bytes(dir);
                long total=-1;
                if(android.os.Build.VERSION.SDK_INT>=26)try{
                    android.app.usage.StorageStats st=c.getSystemService(android.app.usage.StorageStatsManager.class)
                      .queryStatsForUid(android.os.storage.StorageManager.UUID_DEFAULT,android.os.Process.myUid());
                    total=st.getAppBytes()+st.getDataBytes();
                    cache=Math.max(cache,st.getCacheBytes());
                }catch(Exception ignored){}
                long free=dir.getUsableSpace();
                boolean low=free>0 && free<1000*MB;
                boolean clean=manual || cache>50*MB || (low && cache>MB) || (total>META*MB && cache>MB);
                android.util.Log.i("EspacoTV","meta="+META+" total="+total+" cache="+cache+" limpar="+clean);
                if(!clean) return;
                a.runOnUiThread(new Runnable(){public void run(){if(!a.isDestroyed() && web!=null) web.clearCache(true);}});
            } catch(Exception error){android.util.Log.w("EspacoTV","Falha na limpeza",error);}
        }},"EspacoTV").start();
    }
}
