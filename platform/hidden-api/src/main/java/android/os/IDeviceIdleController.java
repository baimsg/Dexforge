package android.os;

import androidx.annotation.RequiresApi;

import misc.utils.HiddenUtil;

/**
 * 电池优化（Doze 模式 / 省电白名单）系统服务 AIDL 接口。
 */
@RequiresApi(Build.VERSION_CODES.M)
public interface IDeviceIdleController extends IInterface {
    void addPowerSaveWhitelistApp(String name) throws RemoteException;

    void removePowerSaveWhitelistApp(String name) throws RemoteException;

    boolean isPowerSaveWhitelistExceptIdleApp(String name) throws RemoteException;

    boolean isPowerSaveWhitelistApp(String name) throws RemoteException;

    abstract class Stub {
        public static IDeviceIdleController asInterface(IBinder obj) {
            return HiddenUtil.throwUOE(obj);
        }
    }
}
