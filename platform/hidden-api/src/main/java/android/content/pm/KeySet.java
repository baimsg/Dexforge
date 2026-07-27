package android.content.pm;

import android.os.IBinder;
import android.os.Parcel;
import android.os.Parcelable;

import misc.utils.HiddenUtil;

/**
 * Create by Baimsg on 2024/5/13
 * <p>
 * Represents a {@code KeySet} that has been declared in the AndroidManifest.xml
 * file for the application.  A {@code KeySet} can be used explicitly to
 * represent a trust relationship with other applications on the device.
 */
public class KeySet implements Parcelable {
    public KeySet(IBinder token) {
        HiddenUtil.throwUOE(token);
    }

    public IBinder getToken() {
        return HiddenUtil.throwUOE();
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        HiddenUtil.throwUOE(dest, flags);
    }

    @Override
    public int describeContents() {
        return HiddenUtil.throwUOE();
    }

    public static final Creator<KeySet> CREATOR = HiddenUtil.creator();
}
