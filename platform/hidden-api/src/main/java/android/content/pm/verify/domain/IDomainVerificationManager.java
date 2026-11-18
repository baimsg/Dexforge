package android.content.pm.verify.domain;

import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.os.IInterface;
import android.os.RemoteException;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import misc.utils.HiddenUtil;

/**
 * Android 12+ (API 31) 域名校验与 App Links 管理器服务 AIDL 接口。
 */
@RequiresApi(Build.VERSION_CODES.S)
public interface IDomainVerificationManager extends IInterface {

    @Nullable
    DomainVerificationUserState getDomainVerificationUserState(String packageName, int userId) throws RemoteException;

    void setDomainVerificationLinkHandlingAllowed(String packageName, boolean allowed, int userId) throws RemoteException;

    abstract class Stub extends Binder implements IDomainVerificationManager {
        public static IDomainVerificationManager asInterface(IBinder obj) {
            return HiddenUtil.throwUOE(obj);
        }

        @Override
        public IBinder asBinder() {
            return this;
        }
    }
}
