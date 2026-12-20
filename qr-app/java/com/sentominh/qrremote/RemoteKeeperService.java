package com.sentominh.qrremote;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

/** Foreground service that keeps the direct phone remote server alive. */
public class RemoteKeeperService extends Service {
    private static final String TAG = "ProjRemote";
    private static final String CHANNEL = "remote_keeper";
    private static final int NOTIFY_ID = 2;

    private NetMonitor netMonitor;
    private String shownUrl = "";

    @Override
    public void onCreate() {
        super.onCreate();
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Projector Remote Server",
                    NotificationManager.IMPORTANCE_MIN);
            ch.setDescription("Keeps the phone remote web server running on the projector");
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(ch);
        }
        shownUrl = NetInfo.remoteUrl(this);
        startForeground(NOTIFY_ID, buildNotification(shownUrl));
        RemoteServerManager.start(getApplicationContext());
        netMonitor = new NetMonitor(this, this::refreshNotification);
        netMonitor.start();
        Log.i(TAG, "keeper service started url=" + shownUrl);
    }

    private Notification buildNotification(String url) {
        String text = url.isEmpty() ? "Waiting for Wi-Fi / network" : url;
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        nb.setSmallIcon(android.R.drawable.stat_sys_upload_done)
                .setContentTitle("Projector remote ready")
                .setContentText(text)
                .setOngoing(true);
        return nb.build();
    }

    /** Keep the persistent notification in sync when Wi-Fi / IP changes. */
    private void refreshNotification() {
        String url = NetInfo.remoteUrl(this);
        if (url.equals(shownUrl)) return;
        shownUrl = url;
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(NOTIFY_ID, buildNotification(url));
        Log.i(TAG, url.isEmpty() ? "network lost, waiting for Wi-Fi" : "network changed, url=" + url);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        RemoteServerManager.start(getApplicationContext());
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        if (netMonitor != null) {
            netMonitor.stop();
            netMonitor = null;
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
