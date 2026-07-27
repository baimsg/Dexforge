package android.content.pm;

import android.os.Parcelable;

import java.util.List;

import misc.utils.HiddenUtil;

/**
 * Create by Baimsg on 2024/5/7
 **/
public class ParceledListSlice<T extends Parcelable> {
    public List<T> getList() {
        return HiddenUtil.throwUOE();
    }
}
