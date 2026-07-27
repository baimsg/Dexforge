package com.baimsg.android.util

import android.content.Context
import android.content.Intent
import com.baimsg.android.receiver.PackageChangeReceiver

/**
 * Create by Baimsg on 2024/12/24
 *
 */
public object BroadcastUtils {
    public fun sendPackageAdded(context: Context, packageNames: Array<String>) {
        val intent: Intent = Intent(PackageChangeReceiver.ACTION_PACKAGE_ADDED)
        intent.setPackage(context.packageName)
        intent.putExtra(Intent.EXTRA_CHANGED_PACKAGE_LIST, packageNames)
        context.sendBroadcast(intent)
    }

    public fun sendPackageAltered(context: Context, packageNames: Array<String>) {
        val intent: Intent = Intent(PackageChangeReceiver.ACTION_PACKAGE_ALTERED)
        intent.setPackage(context.packageName)
        intent.putExtra(Intent.EXTRA_CHANGED_PACKAGE_LIST, packageNames)
        context.sendBroadcast(intent)
    }

    public fun sendPackageRemoved(context: Context, packageNames: Array<String>) {
        val intent: Intent = Intent(PackageChangeReceiver.ACTION_PACKAGE_REMOVED)
        intent.setPackage(context.packageName)
        intent.putExtra(Intent.EXTRA_CHANGED_PACKAGE_LIST, packageNames)
        context.sendBroadcast(intent)
    }

    public fun sendDbPackageAdded(context: Context, packageNames: Array<String>) {
        val intent: Intent = Intent(PackageChangeReceiver.ACTION_DB_PACKAGE_ADDED)
        intent.setPackage(context.packageName)
        intent.putExtra(Intent.EXTRA_CHANGED_PACKAGE_LIST, packageNames)
        context.sendBroadcast(intent)
    }

    public fun sendDbPackageAltered(context: Context, packageNames: Array<String>) {
        val intent: Intent = Intent(PackageChangeReceiver.ACTION_DB_PACKAGE_ALTERED)
        intent.setPackage(context.packageName)
        intent.putExtra(Intent.EXTRA_CHANGED_PACKAGE_LIST, packageNames)
        context.sendBroadcast(intent)
    }

    public fun sendDbPackageRemoved(context: Context, packageNames: Array<String>) {
        val intent: Intent = Intent(PackageChangeReceiver.ACTION_DB_PACKAGE_REMOVED)
        intent.setPackage(context.packageName)
        intent.putExtra(Intent.EXTRA_CHANGED_PACKAGE_LIST, packageNames)
        context.sendBroadcast(intent)
    }
}
