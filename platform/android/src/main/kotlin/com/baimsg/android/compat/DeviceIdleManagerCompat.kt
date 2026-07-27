package com.baimsg.android.compat

import android.os.Build
import android.os.IDeviceIdleController
import android.os.RemoteException
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import com.baimsg.android.ipc.ProxyBinder

/**
 * Create by Baimsg on 2024/12/23
 *
 */
public object DeviceIdleManagerCompat {
    @RequiresPermission(ManifestCompat.Permission.DEVICE_POWER)
    @JvmStatic
    public fun disableBatteryOptimization(packageName: String): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                getDeviceIdleController().addPowerSaveWhitelistApp(packageName)
                // 当包未安装时返回 true
                return true
            } catch (e: RemoteException) {
                throw e
            }
        }
        return false
    }

    @RequiresPermission(ManifestCompat.Permission.DEVICE_POWER)
    @JvmStatic
    public fun enableBatteryOptimization(packageName: String): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                getDeviceIdleController().removePowerSaveWhitelistApp(packageName)
                return true
            } catch (e: RemoteException) {
                throw e
            } catch (e: UnsupportedOperationException) {
                // System whitelisted app
                e.printStackTrace()
            }
        }
        return false
    }

    @JvmStatic
    public fun isBatteryOptimizedApp(packageName: String): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val controller: IDeviceIdleController = getDeviceIdleController()
                return !controller.isPowerSaveWhitelistExceptIdleApp(packageName) &&
                        !controller.isPowerSaveWhitelistApp(packageName)
            } catch (e: RemoteException) {
                throw e
            }
        }
        // Not supported
        return true
    }

    @RequiresApi(Build.VERSION_CODES.M)
    private fun getDeviceIdleController(): IDeviceIdleController {
        return IDeviceIdleController.Stub.asInterface(ProxyBinder.getService("deviceidle"))
    }
}
