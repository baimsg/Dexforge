package android.os;

import misc.utils.HiddenUtil;

/**
 * Create by Baimsg on 2024/5/7
 **/
@SuppressWarnings("unused")
public class ServiceManager {
    public static IBinder getService(String name) {
        return HiddenUtil.throwUOE(name);
    }

    public static void addService(String name, IBinder service) {
        HiddenUtil.throwUOE(name, service);
    }
}
