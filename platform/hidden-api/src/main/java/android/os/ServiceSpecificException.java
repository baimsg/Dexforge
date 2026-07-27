package android.os;

import androidx.annotation.RequiresApi;

import misc.utils.HiddenUtil;

/**
 * Create by Baimsg on 2024/12/23
 */
@RequiresApi(Build.VERSION_CODES.N)
public class ServiceSpecificException extends RuntimeException {
    public final int errorCode = HiddenUtil.throwUOE();
}
