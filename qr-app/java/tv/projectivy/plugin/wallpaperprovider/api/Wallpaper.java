package tv.projectivy.plugin.wallpaperprovider.api;

import android.os.Parcel;
import android.os.Parcelable;

/**
 * Parcelable mirror of Projectivy Launcher's wallpaper plugin API v1
 * (tv.projectivy.plugin.wallpaperprovider.api.Wallpaper). Field order matches Parcelize.
 */
public final class Wallpaper implements Parcelable {
    public static final int TYPE_IMAGE = 0;
    public static final int DISPLAY_CROP = 1;

    public final String uri;
    public final int type;
    public final int displayMode;
    public final String title;
    public final String source;
    public final String author;
    public final String actionUri;

    public Wallpaper(String uri, int type, int displayMode, String title, String source,
                     String author, String actionUri) {
        this.uri = uri;
        this.type = type;
        this.displayMode = displayMode;
        this.title = title;
        this.source = source;
        this.author = author;
        this.actionUri = actionUri;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel out, int flags) {
        out.writeString(uri);
        out.writeInt(type);
        out.writeInt(displayMode);
        out.writeString(title);
        out.writeString(source);
        out.writeString(author);
        out.writeString(actionUri);
    }

    // Top-level class on purpose: the old d8 used by qr-app/build.ps1 crashes on some nested classes.
    public static final Parcelable.Creator<Wallpaper> CREATOR = new WallpaperCreator();

    public Wallpaper[] newArray(int size) {
        return new Wallpaper[size];
    }
}
