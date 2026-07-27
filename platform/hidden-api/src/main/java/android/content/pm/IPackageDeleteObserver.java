package android.content.pm;

import android.os.IInterface;

/**
 * Create by Baimsg on 2024/5/13
 **/
interface IPackageDeleteObserver extends IInterface {
    void packageDeleted(String packageName, int returnCode);
}