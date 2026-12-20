package com.sentominh.qrremote;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Stores the picture uploaded from the phone remote and publishes it to Projectivy
 * through the wallpaper provider plugin. The picture is kept in the app's private
 * storage and exposed read-only through WallpaperContentProvider.
 */
public final class WallpaperStore {
    public static final int MAX_UPLOAD_BYTES = 15 * 1024 * 1024;
    public static final String AUTHORITY = "com.sentominh.qrremote.wallpaper";
    public static final String PLUGIN_UUID = "8f2c5a1e-6b4d-4c3a-9e7f-2d1b8a6c4e90";
    public static final String PROJECTIVY_PKG = "com.spocky.projengmenu";

    private static final String PREFS = "wallpaper";
    private static final String KEY_VERSION = "version";
    private static final String KEY_WIDTH = "width";
    private static final String KEY_HEIGHT = "height";
    private static final String KEY_SIZE = "size";
    private static final String ACTION_UPDATED = "tv.projectivy.plugin.action.WALLPAPER_PROVIDER_UPDATED";
    private static final String EXTRA_PROVIDER_ID = "tv.projectivy.plugin.extra.PROVIDER_ID";
    private static final String EXTRA_UPDATE_REASON = "tv.projectivy.plugin.extra.UPDATE_REASON";
    private static final int UPDATE_REASON_DATA_CHANGED = 2;

    private WallpaperStore() {
    }

    private static SharedPreferences prefs(Context ctx) {
        return ctx.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static File dir(Context ctx) {
        File d = new File(ctx.getFilesDir(), "wallpaper");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static File imageFile(Context ctx) {
        return new File(dir(ctx), "home_wallpaper.jpg");
    }

    public static boolean has(Context ctx) {
        return prefs(ctx).getLong(KEY_VERSION, 0L) > 0L && imageFile(ctx).length() > 0L;
    }

    public static long version(Context ctx) {
        return prefs(ctx).getLong(KEY_VERSION, 0L);
    }

    /** Content URI handed to Projectivy; ?v=version busts image-loader caches on every upload. */
    public static String uri(Context ctx) {
        if (!has(ctx)) return null;
        return "content://" + AUTHORITY + "/home?v=" + version(ctx);
    }

    public static String statusJson(Context ctx) {
        boolean has = has(ctx);
        StringBuilder sb = new StringBuilder();
        sb.append("{\"ok\":true,\"has\":").append(has);
        if (has) {
            SharedPreferences p = prefs(ctx);
            sb.append(",\"uri\":\"").append(RemoteHttpServer.jsonEsc(uri(ctx)))
                    .append("\",\"version\":").append(p.getLong(KEY_VERSION, 0L))
                    .append(",\"width\":").append(p.getInt(KEY_WIDTH, 0))
                    .append(",\"height\":").append(p.getInt(KEY_HEIGHT, 0))
                    .append(",\"size\":").append(p.getLong(KEY_SIZE, 0L));
        }
        sb.append('}');
        return sb.toString();
    }

    public static synchronized String save(Context ctx, byte[] data) {
        if (data == null || data.length == 0) return fail("empty image");
        if (data.length > MAX_UPLOAD_BYTES) return fail("image too large (max 15 MB)");
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return fail("not a valid image");
            int maxDim = 2048;
            int sample = 1;
            while (Math.max(bounds.outWidth / sample, bounds.outHeight / sample) > maxDim) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap bmp = BitmapFactory.decodeByteArray(data, 0, data.length, opts);
            if (bmp == null) return fail("could not decode image");
            int width = bmp.getWidth();
            int height = bmp.getHeight();
            File out = imageFile(ctx);
            File tmp = new File(dir(ctx), "home_wallpaper.tmp");
            boolean compressed;
            try (FileOutputStream fos = new FileOutputStream(tmp)) {
                compressed = bmp.compress(Bitmap.CompressFormat.JPEG, 88, fos);
                fos.flush();
            }
            bmp.recycle();
            if (!compressed) {
                tmp.delete();
                return fail("could not encode image");
            }
            if (out.exists()) out.delete();
            if (!tmp.renameTo(out)) {
                tmp.delete();
                return fail("could not save image");
            }
            long version = System.currentTimeMillis();
            prefs(ctx).edit()
                    .putLong(KEY_VERSION, version)
                    .putInt(KEY_WIDTH, width)
                    .putInt(KEY_HEIGHT, height)
                    .putLong(KEY_SIZE, out.length())
                    .commit();
            notifyProjectivy(ctx);
            return "{\"ok\":true,\"out\":\"saved\",\"version\":" + version
                    + ",\"width\":" + width + ",\"height\":" + height
                    + ",\"size\":" + out.length() + "}";
        } catch (Throwable t) {
            return fail("could not save image");
        }
    }

    private static String fail(String message) {
        return "{\"ok\":false,\"out\":\"" + RemoteHttpServer.jsonEsc(message) + "\"}";
    }

    /** Tells Projectivy that the wallpapers of this provider changed so it refreshes at once. */
    private static void notifyProjectivy(Context ctx) {
        try {
            Intent i = new Intent(ACTION_UPDATED);
            i.setPackage(PROJECTIVY_PKG);
            i.putExtra(EXTRA_PROVIDER_ID, PLUGIN_UUID);
            i.putExtra(EXTRA_UPDATE_REASON, UPDATE_REASON_DATA_CHANGED);
            ctx.sendBroadcast(i);
        } catch (Throwable ignored) {
        }
    }
}
