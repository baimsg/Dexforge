package android.content.pm;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;

/**
 * Create by Baimsg on 2024/5/13
 **/
public interface IPackageStatsObserver extends IInterface {
    void onGetStatsCompleted(PackageStats pStats, boolean succeeded);

    abstract class Stub extends Binder implements IPackageStatsObserver {
        public static IPackageDataObserver asInterface(IBinder binder) {
            throw new UnsupportedOperationException();
        }

        @Override
        public IBinder asBinder() {
            return this;
        }
    }
}
