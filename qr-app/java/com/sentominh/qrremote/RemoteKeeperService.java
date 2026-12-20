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
        Notification.Builder nb = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        nb.setSmallIcon(android.R.drawable.stat_sys_upload_done)
                .setContentTitle("Projector remote ready")
                .setContentText(NetInfo.remoteUrl())
                .setOngoing(true);
        startForeground(2, nb.build());
        RemoteServerManager.start(getApplicationContext());
        Log.i(TAG, "keeper service started url=" + NetInfo.remoteUrl());
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        RemoteServerManager.start(getApplicationContext());
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
