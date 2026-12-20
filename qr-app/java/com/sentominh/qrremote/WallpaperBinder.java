package com.sentominh.qrremote;

import android.content.Context;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import tv.projectivy.plugin.wallpaperprovider.api.Event;
import tv.projectivy.plugin.wallpaperprovider.api.IWallpaperProviderService;
import tv.projectivy.plugin.wallpaperprovider.api.Wallpaper;

/** Binder for WallpaperPluginService. Top-level class so old d8 handles it cleanly. */
public final class WallpaperBinder extends IWallpaperProviderService.Stub {
    private final Context app;

    public WallpaperBinder(Context context) {
        this.app = context.getApplicationContext();
    }

    @Override
    public List<Wallpaper> getWallpapers(Event event) {
        String uri = WallpaperStore.uri(app);
        if (uri == null) return Collections.emptyList();
        List<Wallpaper> list = new ArrayList<>(1);
        list.add(new Wallpaper(uri, Wallpaper.TYPE_IMAGE, Wallpaper.DISPLAY_CROP,
                "Projector Remote", null, "Uploaded from the phone remote", null));
        return list;
    }

    @Override
    public String getPreferences() {
        return "";
    }

    @Override
    public void setPreferences(String params) {
    }
}
