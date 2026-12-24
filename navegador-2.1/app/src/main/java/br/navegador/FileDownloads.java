package br.navegador;

import android.Manifest;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.webkit.DownloadListener;
import android.webkit.URLUtil;
import java.util.HashSet;
import java.util.Set;

final class FileDownloads implements DownloadListener {
    private static final int STORAGE = 214;
    private final MainActivity owner;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Set<Long> running = new HashSet<>();
    private DownloadManager.Request pending;
    AlertDialog dialog;
    private String filename;

    FileDownloads(MainActivity activity) { owner = activity; }

    static String safeName(String url, String disposition, String mime) {
        String file = URLUtil.guessFileName(url, disposition, mime)
                .replaceAll("[\\\\/:*?\"<>|\\p{Cc}\\p{Cf}]", "_")
                .replaceFirst("^[. ]+", "").replaceFirst("[. ]+$", "");
        if (file.isEmpty()) file = "arquivo";
        if (file.length() > 76) file = file.substring(0, 50) + "_" + file.substring(file.length() - 24);
        return file;
    }

    @Override public void onDownloadStart(String url, String ua, String cd, String mime, long length) {
        if (owner.isFinishing() || owner.isDestroyed() || pending != null ||
                (dialog != null && dialog.isShowing())) return;
        Uri u = Uri.parse(url);
        if (!MainActivity.isWeb(u)) {
            owner.toast("Este arquivo precisa de um link direto de download.");
            return;
        }
        if (owner.isAd(u) || MainActivity.RUIM.matcher(url).find()) {
            owner.toast("Link de anúncio bloqueado");
            return;
        }
        String cleanMime = mime == null ? null : mime.split(";", 2)[0].trim();
        String name = safeName(url, cd, cleanMime);
        String size = length > 0 ? "\n" + android.text.format.Formatter.formatFileSize(owner, length) : "";
        dialog = new AlertDialog.Builder(owner)
            .setTitle("Baixar arquivo?")
            .setMessage(name + size + "\n\nDe " + u.getHost() + "\nSalvar na pasta Downloads")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Baixar", (d, which) -> {
                try {
                    DownloadManager.Request req = new DownloadManager.Request(u)
                        .setTitle(name)
                        .setDescription(u.getHost())
                        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                    if (cleanMime != null && !cleanMime.isEmpty()) req.setMimeType(cleanMime);
                    if (ua != null && !ua.contains("\r") && !ua.contains("\n")) req.addRequestHeader("User-Agent", ua);
                    filename = name;
                    pending = req;
                    if (Build.VERSION.SDK_INT < 29 && owner.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                            != PackageManager.PERMISSION_GRANTED) {
                        owner.requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, STORAGE);
                    } else enqueue();
                } catch (RuntimeException e) {
                    pending = null;
                    owner.toast("Não foi possível preparar o download.");
                }
            }).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).requestFocus();
    }

    boolean permission(int code, int[] results) {
        if (code != STORAGE) return false;
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) enqueue();
        else { pending = null; owner.toast("É preciso permitir a gravação em Downloads."); }
        return true;
    }

    private void enqueue() {
        DownloadManager.Request req = pending;
        pending = null;
        if (req == null) return;
        try {
            DownloadManager dm = (DownloadManager) owner.getSystemService(Context.DOWNLOAD_SERVICE);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,
                System.currentTimeMillis() + "-" + filename);
            long id = dm.enqueue(req);
            if (id < 0) throw new IllegalStateException();
            running.add(id);
            owner.getSharedPreferences("downloads_owned",0).edit().putLong(String.valueOf(id),System.currentTimeMillis()).apply();
            owner.toast("Download iniciado");
            handler.removeCallbacks(check);
            handler.postDelayed(check, 1200);
        } catch (RuntimeException e) { owner.toast("Gerenciador de downloads indisponível."); }
    }

    private final Runnable check = new Runnable() {
        @Override public void run() {
            if (running.isEmpty() || owner.isDestroyed()) return;
            long[] ids = new long[running.size()];
            int i = 0;
            for (long id : running) ids[i++] = id;
            DownloadManager dm = (DownloadManager) owner.getSystemService(Context.DOWNLOAD_SERVICE);
            try (Cursor rows = dm.query(new DownloadManager.Query().setFilterById(ids))) {
                if (rows == null) return;
                running.clear();
                while (rows.moveToNext()) {
                    int status = rows.getInt(rows.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                    if (status == DownloadManager.STATUS_SUCCESSFUL) owner.toast("Arquivo salvo em Downloads");
                    else if (status == DownloadManager.STATUS_FAILED) {
                        int why = rows.getInt(rows.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));
                        owner.toast(why == DownloadManager.ERROR_INSUFFICIENT_SPACE ?
                            "Sem espaço para baixar o arquivo." : "Falha no download. Confira o link e a conexão.");
                    } else running.add(rows.getLong(rows.getColumnIndexOrThrow(DownloadManager.COLUMN_ID)));
                }
            } catch (RuntimeException ignored) { return; }
            if (!running.isEmpty()) handler.postDelayed(this, 3000);
        }
    };

    static void prune(final Context context) {
        new Thread(() -> {
            android.content.SharedPreferences ids=context.getSharedPreferences("downloads_owned",0);
            DownloadManager dm=(DownloadManager)context.getSystemService(Context.DOWNLOAD_SERVICE);
            for(String key:ids.getAll().keySet()) {
                try {
                    long id=Long.parseLong(key);
                    try(Cursor rows=dm.query(new DownloadManager.Query().setFilterById(id))){
                        if(rows==null) continue;
                        if(rows.moveToFirst()){
                            int status=rows.getInt(rows.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                            if(status==DownloadManager.STATUS_FAILED){
                                long last=rows.getLong(rows.getColumnIndexOrThrow(DownloadManager.COLUMN_LAST_MODIFIED_TIMESTAMP));
                                if(last<=0 || System.currentTimeMillis()-last<7L*86400000) continue;
                                dm.remove(id);
                            }else if(status!=DownloadManager.STATUS_SUCCESSFUL) continue;
                        }
                    }
                    ids.edit().remove(key).apply();
                }catch(RuntimeException ignored){}
            }
        },"DownloadsAntigos").start();
    }

    void close() {
        handler.removeCallbacksAndMessages(null);
        if (dialog != null) dialog.dismiss();
    }
}
