package android.app.usage;

import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.os.IInterface;
import android.os.RemoteException;
import androidx.annotation.RequiresApi;
import misc.utils.HiddenUtil;

/**
 * 应用使用统计与待机休眠服务（`usagestats`）AIDL 接口。
 */
public interface IUsageStatsManager extends IInterface {

    UsageEvents queryEvents(long beginTime, long endTime, String callingPackage) throws RemoteException;

    @RequiresApi(Build.VERSION_CODES.P)
    UsageEvents queryEventsForUser(long beginTime, long endTime, int userId, String callingPackage) throws RemoteException;

    @RequiresApi(Build.VERSION_CODES.M)
    void setAppInactive(String packageName, boolean inactive, int userId) throws RemoteException;

    @RequiresApi(Build.VERSION_CODES.M)
    @Deprecated
    boolean isAppInactive(String packageName, int userId) throws RemoteException;

    @RequiresApi(Build.VERSION_CODES.R)
    boolean isAppInactive(String packageName, int userId, String callingPackage) throws RemoteException;

    abstract class Stub extends Binder implements IUsageStatsManager {
        public static IUsageStatsManager asInterface(IBinder obj) {
            return HiddenUtil.throwUOE(obj);
        }

        @Override
        public IBinder asBinder() {
            return this;
        }
    }
}
