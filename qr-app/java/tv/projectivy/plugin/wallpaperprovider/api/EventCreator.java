package tv.projectivy.plugin.wallpaperprovider.api;

import android.os.Parcel;
import android.os.Parcelable;

/** Raw Creator implementation to keep old d8 (build-tools android-14) from crashing on generic bridges. */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class EventCreator implements Parcelable.Creator {
    public Object createFromParcel(Parcel in) {
        int remaining = in.dataSize() - in.dataPosition();
        int type = remaining >= 4 ? in.readInt() : 0;
        in.setDataPosition(in.dataSize());
        return new Event(type);
    }

    public Object[] newArray(int size) {
        return new Event[size];
    }
}
