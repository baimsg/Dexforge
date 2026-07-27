package android.content.pm;

import android.os.IInterface;

/**
 * Create by Baimsg on 2024/5/13
 **/
interface IOnPermissionsChangeListener extends IInterface {
    void onPermissionsChanged(int uid);
}