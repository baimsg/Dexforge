package android.permission;

import android.os.IInterface;

/**
 * Create by Baimsg on 2024/5/14
 **/
interface IOnPermissionsChangeListener extends IInterface {
    void onPermissionsChanged(int uid);
}
