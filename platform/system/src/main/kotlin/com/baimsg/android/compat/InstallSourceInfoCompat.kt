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
 * ## 背景与架构说明
 * - **Android 11 (API 30, R) 之前**：系统仅提供 `PackageManager#getInstallerPackageName(String)`，返回唯一的负责安装包名。
 * - **Android 11 引入 [InstallSourceInfo]**：将安装溯源拆分为三维甚至四维追踪：
 *   1. **发起安装包（Initiating Package）**：真正触发安装/升级会话的原始应用（此标识不可篡改）；
 *   2. **发起包签名（Initiating Package Signing Info）**：发起安装应用的签名凭证；
 *   3. **来源包（Originating Package）**：下载 APK 的应用（如浏览器或下载管理器）；
 *   4. **登记安装包（Installing Package）**：当前记录的安装器，可被 [PackageManager.setInstallerPackageName] 变更。
 *
 * 本类统一封装了上述特性，并在 Android 11 以下版本优雅降级回退至单个安装器包名表示。
 */
public class InstallSourceInfoCompat : Parcelable {

    /**
     * 实际请求并发起应用安装的软件包名称（Initiating Package）。
     *
     * 无论后续是否调用 [PackageManager.setInstallerPackageName] 更改记录的安装器，
     * 发起包名称始终保持不变，用于真实审计安装来源。
     *
     * 若应用非通过标准包安装程序安装（例如系统预装、ADB 安装），或者发起包自身已被完全卸载，则返回 null。
     */
    public var initiatingPackageName: String?
        private set

    /**
     * 用于签署发起包（Initiating Package）的签名证书与历史证书链信息（[SigningInfo]）。
     *
     * 该字段自 Android 9.0 (API 28, P) 起由系统提供支持。
     */
    @RequiresApi(Build.VERSION_CODES.P)
    public var initiatingPackageSigningInfo: SigningInfo? = null
        private set

    /**
     * 下载或提供该安装包的原始来源应用包名（Originating Package）。
     *
     * 例如：通过浏览器下载 APK 并调用系统安装器安装时，该字段记录浏览器的包名。
     * 该字段由发起包自行申报，系统框架层不做签名级校验；且仅在具备特权权限时对外披露。
     */
    public var originatingPackageName: String?
        private set

    /**
     * 当前记录的负责该应用安装/维护的安装器包名（Installing Package）。
     *
     * 即传统 API `getInstallerPackageName()` 获取的值。可通过特权方法动态修改。
     * 系统应用、ADB 侧载或安装器已卸载时返回 null。
     */
    public val installingPackageName: String?

    /**
     * 基于 Android 11+ 原生 [InstallSourceInfo] 实例构造兼容对象。
     *
     * @param installSourceInfo 系统原生安装来源信息实例
     */
    @RequiresApi(Build.VERSION_CODES.R)
    public constructor(installSourceInfo: InstallSourceInfo) {
        initiatingPackageName = installSourceInfo.initiatingPackageName
        initiatingPackageSigningInfo = installSourceInfo.initiatingPackageSigningInfo
        originatingPackageName = installSourceInfo.originatingPackageName
        installingPackageName = installSourceInfo.installingPackageName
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
     *
     * @return 整数位掩码
     */
    override fun describeContents(): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && initiatingPackageSigningInfo != null) {
            return initiatingPackageSigningInfo!!.describeContents()
        }
        return 0
    }

    /**
     * 将安装来源兼容信息序列化写入目标 [dest] Parcel 容器。
     *
     * @param dest 目标 Parcel 容器
     * @param flags 写入行为标志位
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
     *
     * @param source 序列化数据源 Parcel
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