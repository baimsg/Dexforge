package android.content.om;

import android.os.Build;
import android.os.IBinder;
import android.os.IInterface;
import android.os.RemoteException;
import androidx.annotation.RequiresApi;
import misc.utils.HiddenUtil;

/**
 * 运行时资源覆盖层（RRO / Overlay）管理服务 AIDL 接口。
 */
@RequiresApi(Build.VERSION_CODES.O)
public interface IOverlayManager extends IInterface {

    boolean setEnabled(String packageName, boolean enable, int userId) throws RemoteException;

    boolean setPriority(String packageName, String newParentPackageName, int userId) throws RemoteException;

    boolean setHighestPriority(String packageName, int userId) throws RemoteException;

    boolean setLowestPriority(String packageName, int userId) throws RemoteException;

    abstract class Stub {
        public static IOverlayManager asInterface(IBinder binder) {
            return HiddenUtil.throwUOE(binder);
        }
    }
}
