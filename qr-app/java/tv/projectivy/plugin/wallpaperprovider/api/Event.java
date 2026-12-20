package tv.projectivy.plugin.wallpaperprovider.api;

import android.os.Parcel;
import android.os.Parcelable;

/**
 * Event sent by Projectivy Launcher with every getWallpapers() request. The remote's
 * provider always returns the same single uploaded picture, so only a stub is needed:
 * consume the parcel and remember the event type.
 */
public final class Event implements Parcelable {
    public final int eventType;

    public Event(int eventType) {
        this.eventType = eventType;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel out, int flags) {
        out.writeInt(eventType);
    }

    public static final Parcelable.Creator<Event> CREATOR = new EventCreator();

    public Event[] newArray(int size) {
        return new Event[size];
    }
}
