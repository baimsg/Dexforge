package misc.utils;

import android.os.Parcelable;

import org.jetbrains.annotations.Contract;

/**
 * Create by Baimsg on 2024/5/7
 **/
// This isn't part of Hidden API
public class HiddenUtil {
    @Contract("_ -> _")
    @SuppressWarnings({"unused", "Contract"})
    public static <T> T throwUOE(Object... sink) {
        throw new UnsupportedOperationException();
    }

    public static <T> Parcelable.Creator<T> creator() {
        return throwUOE();
    }
}
