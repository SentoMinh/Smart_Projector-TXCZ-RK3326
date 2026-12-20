package com.sentominh.qrremote;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

/**
 * Projectivy Launcher wallpaper provider plugin (tv.projectivy.plugin.WALLPAPER_PROVIDER).
 * Once "Projector Remote" is selected as the Launcher wallpaper provider in Projectivy,
 * every upload from the phone remote becomes the home screen background.
 */
public class WallpaperPluginService extends Service {
    private WallpaperBinder binder;

    @Override
    public void onCreate() {
        super.onCreate();
        binder = new WallpaperBinder(this);
    }

    @Override
    public IBinder onBind(Intent intent) {
        if (binder == null) binder = new WallpaperBinder(this);
        return binder;
    }
}
