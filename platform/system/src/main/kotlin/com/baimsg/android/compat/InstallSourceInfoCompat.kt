package com.baimsg.android.compat

import android.content.pm.InstallSourceInfo
import android.content.pm.PackageManager
import android.content.pm.SigningInfo
import android.os.Build
import android.os.Parcel
import android.os.Parcelable
import androidx.annotation.RequiresApi
import androidx.core.os.ParcelCompat

/**
 * Create by Baimsg on 2024/12/23
 *
 */

public class InstallSourceInfoCompat : Parcelable {

    /**
     * 请求安装的软件包的名称，如果不可用则返回 null.
     *
     * 这通常与安装软件包名称相同.
     * 如果安装软件包名称发生更改（例如通过调用 [PackageManager.setInstallerPackageName]）
     * 则启动软件包名称保持不变.它继续标识执行安装或更新的实际软件包.
     *
     *
     * 如果应用不是由软件包（例如系统应用或通过 adb 安装的应用）安装的，或者启动软件包本身已被卸载，则可能返回 null.
     */
    public var initiatingPackageName: String?
        private set

    /**
     * 有关用于签署启动包的签名证书的信息（如果有）.
     */
    @RequiresApi(Build.VERSION_CODES.P)
    public var initiatingPackageSigningInfo: SigningInfo? = null
        private set

    /**
     * 发起包请求安装的包的名称，如果不可用则为 null.
     * 例如，如果下载的 APK 是通过包安装程序安装的，则可能是执行下载的应用程序.
     * 此值由发起包提供，未经框架验证.
     *
     * 请注意，除非调用应用程序拥有 INSTALL_PACKAGES 权限，
     * 否则 [PackageManager.getInstallSourceInfo] 返回的 `InstallSourceInfo` 将不提供此信息.
     */
    public var originatingPackageName: String?
        private set

    /**
     * 负责安装的软件包的名称（记录的安装程序），如果不可用则返回 null.
     * 请注意，这可能与启动软件包的名称不同，
     * 可以通过 [PackageManager.setInstallerPackageName] 进行修改.
     *
     *
     * 如果应用不是由软件包安装的（例如系统应用或通过 adb 安装的应用），或者安装软件包本身已被卸载，则可能返回 null.
     */
    public val installingPackageName: String?

    @RequiresApi(Build.VERSION_CODES.R)
    public constructor(installSourceInfo: InstallSourceInfo) {
        initiatingPackageName = installSourceInfo.initiatingPackageName
        initiatingPackageSigningInfo = installSourceInfo.initiatingPackageSigningInfo
        originatingPackageName = installSourceInfo.originatingPackageName
        installingPackageName = installSourceInfo.installingPackageName
    }

    public constructor(installingPackageName: String?) {
        initiatingPackageName = null
        originatingPackageName = null
        this.installingPackageName = installingPackageName
    }

    override fun describeContents(): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && initiatingPackageSigningInfo != null) {
            return initiatingPackageSigningInfo!!.describeContents()
        }
        return 0
    }

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(initiatingPackageName)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            dest.writeParcelable(initiatingPackageSigningInfo, flags)
        }
        dest.writeString(originatingPackageName)
        dest.writeString(installingPackageName)
    }

    private constructor(source: Parcel) {
        initiatingPackageName = source.readString()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            initiatingPackageSigningInfo = ParcelCompat.readParcelable(
                source,
                SigningInfo::class.java.classLoader,
                SigningInfo::class.java
            )
        }
        originatingPackageName = source.readString()
        installingPackageName = source.readString()
    }

    public companion object CREATOR : Parcelable.Creator<InstallSourceInfoCompat> {
        override fun createFromParcel(parcel: Parcel): InstallSourceInfoCompat {
            return InstallSourceInfoCompat(parcel)
        }

        override fun newArray(size: Int): Array<InstallSourceInfoCompat?> {
            return arrayOfNulls(size)
        }
    }
}