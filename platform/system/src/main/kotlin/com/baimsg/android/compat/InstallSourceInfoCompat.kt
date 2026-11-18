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
 * 应用程序安装来源信息（[InstallSourceInfo]）的跨版本兼容封装。
 *
 * 1:1 对标 AppManager 的 [InstallSourceInfoCompat]。
 *
 * ## 背景与架构说明
 * - **Android 11 (API 30, R) 之前**：系统仅提供 `PackageManager#getInstallerPackageName(String)`，返回唯一的负责安装包名。
 * - **Android 11 引入 [InstallSourceInfo]**：将安装溯源拆分为多维追踪：
 *   1. **发起安装包（Initiating Package）**：真正触发安装/升级会话的原始应用（此标识不可篡改）；
 *   2. **发起包签名（Initiating Package Signing Info）**：发起安装应用的签名凭证；
 *   3. **来源包（Originating Package）**：下载 APK 的应用（如浏览器或下载管理器）；
 *   4. **登记安装包（Installing Package）**：当前记录的安装器，可被 [PackageManager.setInstallerPackageName] 变更。
 *   5. **展示标签（Labels）**：发起包、来源包和安装包的可视化展示名称。
 */
public class InstallSourceInfoCompat : Parcelable {

    /**
     * 实际请求并发起应用安装的软件包名称（Initiating Package），不可篡改。
     */
    public val initiatingPackageName: String?

    /**
     * 用于签署发起包（Initiating Package）的签名证书与历史证书链信息（[SigningInfo]）。
     */
    @RequiresApi(Build.VERSION_CODES.P)
    public var initiatingPackageSigningInfo: SigningInfo? = null
        private set

    /**
     * 下载或提供该安装包的原始来源应用包名（Originating Package）。
     */
    public val originatingPackageName: String?

    /**
     * 当前记录的负责该应用安装/维护的安装器包名（Installing Package）。
     */
    public val installingPackageName: String?

    /**
     * 发起安装包的应用标签展示名称。
     */
    public var initiatingPackageLabel: CharSequence? = null

    /**
     * 来源包的应用标签展示名称。
     */
    public var originatingPackageLabel: CharSequence? = null

    /**
     * 安装包的应用标签展示名称。
     */
    public var installingPackageLabel: CharSequence? = null

    /**
     * 基于 Android 11+ 原生 [InstallSourceInfo] 实例构造兼容对象。
     *
     * @param installSourceInfo 系统原生安装来源信息实例，允许为 null
     */
    @RequiresApi(Build.VERSION_CODES.R)
    public constructor(installSourceInfo: InstallSourceInfo?) {
        if (installSourceInfo != null) {
            initiatingPackageName = installSourceInfo.initiatingPackageName
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                initiatingPackageSigningInfo = installSourceInfo.initiatingPackageSigningInfo
            }
            originatingPackageName = installSourceInfo.originatingPackageName
            installingPackageName = installSourceInfo.installingPackageName
        } else {
            initiatingPackageName = null
            originatingPackageName = null
            installingPackageName = null
        }
    }

    /**
     * 基于单一安装器包名构造兼容对象（适用于低于 Android 11 的系统版本回退）。
     *
     * @param installingPackageName 记录的安装器包名
     */
    public constructor(installingPackageName: String?) {
        initiatingPackageName = null
        originatingPackageName = null
        this.installingPackageName = installingPackageName
    }

    /**
     * 描述当前 Parcelable 实例所包含的特殊对象类型标志（如文件描述符）。
     */
    override fun describeContents(): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && initiatingPackageSigningInfo != null) {
            return initiatingPackageSigningInfo!!.describeContents()
        }
        return 0
    }

    /**
     * 将安装来源兼容信息序列化写入目标 [dest] Parcel 容器。
     */
    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(initiatingPackageName)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            dest.writeParcelable(initiatingPackageSigningInfo, flags)
        }
        dest.writeString(originatingPackageName)
        dest.writeString(installingPackageName)
    }

    /**
     * 从序列化 Parcel 容器反序列化构造兼容对象。
     */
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

    /**
     * Parcelable 实例反序列化创建器。
     */
    public companion object CREATOR : Parcelable.Creator<InstallSourceInfoCompat> {
        override fun createFromParcel(parcel: Parcel): InstallSourceInfoCompat {
            return InstallSourceInfoCompat(parcel)
        }

        override fun newArray(size: Int): Array<InstallSourceInfoCompat?> {
            return arrayOfNulls(size)
        }
    }
}
