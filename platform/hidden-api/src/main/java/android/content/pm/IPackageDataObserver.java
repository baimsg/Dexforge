package android.content.pm;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.RemoteException;

/**
 * Create by Baimsg on 2024/5/7
 **/
public interface IPackageDataObserver extends IInterface {
    void onRemoveCompleted(String packageName, boolean succeeded) throws RemoteException;

    abstract class Stub extends Binder implements IPackageDataObserver {
        public static IPackageDataObserver asInterface(IBinder binder) {
            throw new UnsupportedOperationException();
        }

        @Override
        public IBinder asBinder() {
            return this;
        }
    }
}