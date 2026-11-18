package com.baimsg.android.compat

import android.annotation.SuppressLint
import android.os.Build
import android.os.IDeviceIdleController
import android.os.RemoteException
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import com.baimsg.android.ipc.ProxyBinder
import com.baimsg.android.util.ExUtils

/**
 * Android 低电耗模式（Doze）与电池优化白名单核心兼容层。
 *
 */
@SuppressLint("ObsoleteSdkInt")
public object DeviceIdleManagerCompat {

    /**
     * 将目标应用加入电池优化白名单，即禁用对该应用的电池优化（允许后台不受限运行）。
     *
     * @param packageName 目标应用包名
     * @return 操作成功返回 true；不支持或异常返回 false
     */
    @RequiresPermission(ManifestCompat.permission.DEVICE_POWER)
    @JvmStatic
    public fun disableBatteryOptimization(packageName: String): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                getDeviceIdleController().addPowerSaveWhitelistApp(packageName)
                return true
            } catch (e: RemoteException) {
                ExUtils.rethrowFromSystemServer(e)
            }
        }
        return false
    }

    /**
     * 将目标应用从电池优化白名单中移除，即启用对该应用的电池优化（限制其后台运行与休眠策略）。
     *
     * @param packageName 目标应用包名
     * @return 操作成功返回 true；不支持或系统固化白名单等异常返回 false
     */
    @RequiresPermission(ManifestCompat.permission.DEVICE_POWER)
    @JvmStatic
    public fun enableBatteryOptimization(packageName: String): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                getDeviceIdleController().removePowerSaveWhitelistApp(packageName)
                return true
            } catch (e: RemoteException) {
                ExUtils.rethrowFromSystemServer(e)
            } catch (e: UnsupportedOperationException) {
                // 系统预装或系统固化白名单应用不可移除
                e.printStackTrace()
            }
        }
        return false
    }

    /**
     * 查询目标应用当前是否受到系统电池优化的控制（即未加入白名单）。
     *
     * @param packageName 目标应用包名
     * @return 若应用处于被优化受限状态返回 true；若已在豁免白名单中返回 false
     */
    @JvmStatic
    public fun isBatteryOptimizedApp(packageName: String): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val controller = getDeviceIdleController()
                return !controller.isPowerSaveWhitelistExceptIdleApp(packageName) &&
                        !controller.isPowerSaveWhitelistApp(packageName)
            } catch (e: RemoteException) {
                ExUtils.rethrowFromSystemServer(e)
            }
        }
        return true
    }

    @RequiresApi(Build.VERSION_CODES.M)
    @JvmStatic
    public fun getDeviceIdleController(): IDeviceIdleController {
        return IDeviceIdleController.Stub.asInterface(ProxyBinder.getService("deviceidle"))
    }
}
