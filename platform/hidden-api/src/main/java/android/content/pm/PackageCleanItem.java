package android.content.pm;

import android.os.Parcel;
import android.os.Parcelable;

import androidx.annotation.NonNull;

import misc.utils.HiddenUtil;

/**
 * Create by Baimsg on 2024/5/13
 **/
public class PackageCleanItem implements Parcelable {
    public final int userId;
    public final String packageName;
    public final boolean andCode;

    public PackageCleanItem(int userId, String packageName, boolean andCode) {
        HiddenUtil.throwUOE(userId, packageName, andCode);
        throw new UnsupportedOperationException();
    }

    @Override
    public void writeToParcel(@NonNull Parcel dest, int flags) {
        HiddenUtil.throwUOE(dest, flags);
    }

    @Override
    public int describeContents() {
        return HiddenUtil.throwUOE();
    }

    public static final Creator<PackageCleanItem> CREATOR = HiddenUtil.creator();
}
