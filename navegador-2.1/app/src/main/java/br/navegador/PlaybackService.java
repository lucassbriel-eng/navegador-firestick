package br.navegador;

import android.app.*;
import android.content.Intent;
import android.media.session.MediaSession;
import android.os.*;

public final class PlaybackService extends Service {
    private static final String CHANNEL = "youtube_audio";
    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        MediaSession.Token token = i == null ? null : i.getParcelableExtra("session");
        if (token == null) {
            stopSelf(id);
            return START_NOT_STICKY;
        }
        Notification.Builder n;
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(CHANNEL, "Reprodução do YouTube", NotificationManager.IMPORTANCE_LOW));
            n = new Notification.Builder(this, CHANNEL);
        } else n = new Notification.Builder(this);
        Intent open = getPackageManager().getLaunchIntentForPackage(getPackageName());
        n.setContentTitle("Navegador Voz").setContentText("YouTube")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true).setOnlyAlertOnce(true)
            .setContentIntent(PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE))
            .setStyle(new Notification.MediaStyle().setMediaSession(token));
        startForeground(42, n.build());
        return START_NOT_STICKY;
    }
}
