package com.baimsg.android.compat

import android.content.pm.IPackageDataObserver

/**
 * Create by Baimsg on 2024/12/23
 *
 */
public class ClearDataObserver : IPackageDataObserver.Stub() {
    private var mCompleted = false
    private var mSuccessful = false

    override fun onRemoveCompleted(packageName: String, succeeded: Boolean) {
        synchronized(this) {
            mCompleted = true
            mSuccessful = succeeded
        }
    }

    public fun isCompleted(): Boolean {
        return mCompleted
    }

    public fun isSuccessful(): Boolean {
        return mSuccessful
    }
}
