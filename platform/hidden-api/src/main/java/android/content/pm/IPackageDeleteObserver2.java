package android.content.pm;

import android.content.Intent;

/**
 * Create by Baimsg on 2024/5/13
 **/
interface IPackageDeleteObserver2 {
    void onUserActionRequired(Intent intent);

    void onPackageDeleted(String packageName, int returnCode, String msg);
}