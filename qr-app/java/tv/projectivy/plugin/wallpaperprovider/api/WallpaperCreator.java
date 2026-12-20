package tv.projectivy.plugin.wallpaperprovider.api;

import android.os.Parcel;
import android.os.Parcelable;

/** Raw Creator implementation to keep old d8 (build-tools android-14) from crashing on generic bridges. */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class WallpaperCreator implements Parcelable.Creator {
    public Object createFromParcel(Parcel in) {
        return new Wallpaper(in.readString(), in.readInt(), in.readInt(),
                in.readString(), in.readString(), in.readString(), in.readString());
    }

    public Object[] newArray(int size) {
        return new Wallpaper[size];
    }
}
