package android.miui;

import misc.utils.HiddenUtil;

/**
 * Create by Baimsg on 2024/5/11
 **/
// This is a MIUI specific API
public class AppOpsUtils {
    public static boolean isXOptMode() {
        return HiddenUtil.throwUOE();
    }
}
