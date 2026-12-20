package com.sentominh.qrremote;

import android.content.Context;
import android.util.Log;

/** Starts the direct phone remote HTTP server once per process. */
public final class RemoteServerManager {
    private static final String TAG = "ProjRemote";
    private static RemoteHttpServer server;

    private RemoteServerManager() {
    }

    public static synchronized void start(Context context) {
        if (server != null && server.isAlive()) return;
        try {
            server = new RemoteHttpServer(context.getApplicationContext(), NetInfo.PORT);
            server.start();
            KeyInjector.ensureDaemonAsync(context.getApplicationContext());
            Log.i(TAG, "remote server started on port " + NetInfo.PORT + " url=" + NetInfo.remoteUrl(context.getApplicationContext()));
        } catch (Exception e) {
            server = null;
            Log.e(TAG, "remote server failed to start", e);
        }
    }

    public static synchronized boolean isRunning() {
        return server != null && server.isAlive();
    }
}
