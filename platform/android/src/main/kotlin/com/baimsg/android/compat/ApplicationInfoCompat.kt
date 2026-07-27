@file:Suppress("unused")

package com.baimsg.android.compat

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.ApplicationInfoHidden
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.IntDef
import com.baimsg.common.ktx.file.exists
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid6
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid7
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid8
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid9
import dev.rikka.tools.refine.Refine

/**
 * Create by Baimsg on 2024/4/22
 *
 **/
public object ApplicationInfoCompat {

    /**
     * `#privateFlags` 的值：如果应用程序通过限制隐藏并且在大多数情况下被视为未安装，则为 true.
     */
    public const val PRIVATE_FLAG_HIDDEN: Int = 1

    /**
     * `#privateFlags` 的值：如果应用程序报告其重量级，因此无法参与正常的应用程序生命周期，则设置为 `true`.
     *
     *
     * Comes from the
     * android.R.styleable#AndroidManifestApplication_cantSaveState
     * attribute of the &lt;application&gt; tag.
     */
    public const val PRIVATE_FLAG_CANT_SAVE_STATE: Int = 1 shl 1

    /**
     * “#privateFlags”的值：如果允许应用程序拥有特权，则设置为“true”
     */
    public const val PRIVATE_FLAG_PRIVILEGED: Int = 1 shl 3

    /**
     * `#privateFlags` 的值：`true` 如果应用程序有任何带有某些数据 URI 的 IntentFiler，
     * 使用 HTTP 或 HTTPS 以及关联的 VIEW 操作.
     */
    public const val PRIVATE_FLAG_HAS_DOMAIN_URLS: Int = 1 shl 4

    /**
     * 设置后，此应用程序的默认数据存储目录将指向设备保护的位置.
     */
    public const val PRIVATE_FLAG_DEFAULT_TO_DEVICE_PROTECTED_STORAGE: Int = 1 shl 5

    /**
     * 设置后，假设给定应用程序下的所有组件都是直接启动感知的，除非另有说明.
     */
    public const val PRIVATE_FLAG_DIRECT_BOOT_AWARE: Int = 1 shl 6

    /**
     * 如果应用程序安装为即时应用程序，则“#privateFlags”的值：“true”.
     */
    public const val PRIVATE_FLAG_INSTANT: Int = 1 shl 7

    /**
     * 设置后，此应用程序中至少有一个组件可感知直接启动.
     */
    public const val PRIVATE_FLAG_PARTIALLY_DIRECT_BOOT_AWARE: Int = 1 shl 8


    /**
     * 设置后，发出信号表明系统用户需要该应用程序且不应卸载.
     */
    public const val PRIVATE_FLAG_REQUIRED_FOR_SYSTEM_USER: Int = 1 shl 9

    /**
     * 设置后，应用程序明确要求其活动默认可调整大小
     * `android.R.styleable#AndroidManifestActivity_resizeableActivity`
     */
    public const val PRIVATE_FLAG_ACTIVITIES_RESIZE_MODE_RESIZEABLE: Int = 1 shl 10

    /**
     * 设置后，应用程序明确要求其活动默认情况下不可调整大小.
     * `android.R.styleable#AndroidManifestActivity_resizeableActivity`
     */
    public const val PRIVATE_FLAG_ACTIVITIES_RESIZE_MODE_UNRESIZEABLE: Int = 1 shl 11

    /**
     * 默认情况下，应用程序不会明确请求其活动可调整大小或不可调整大小
     * 因此，我们默认根据应用程序的目标 SDK 版本调整其活动大小.
     * `android.R.styleable#AndroidManifestActivity_resizeableActivity`
     *
     *
     * 注意：这仅影响目标 SDK >= N 且引入了 resizeableActivity 属性的应用程序
     * 它不应该与“ActivityInfo#RESIZE_MODE_FORCE_RESIZEABLE”混淆，
     * 其中某些 Pre-N 应用程序被迫可调整大小.
     */
    public const val PRIVATE_FLAG_ACTIVITIES_RESIZE_MODE_RESIZEABLE_VIA_SDK_VERSION: Int = 1 shl 12

    /**
     * “#privateFlags”的值：“true”
     * 意味着操作系统应该继续为应用程序运行完整数据备份操作，即使它处于前台等效运行状态也是如此
     * 如果未指定，则默认为“false”.
     */
    public const val PRIVATE_FLAG_BACKUP_IN_FOREGROUND: Int = 1 shl 13

    /**
     * “#privateFlags”的值：“true”表示该应用程序包含静态共享库
     * 如果未指定，则默认为“false”.
     */
    public const val PRIVATE_FLAG_STATIC_SHARED_LIBRARY: Int = 1 shl 14

    /**
     * `#privateFlags` 的值：设置后，应用程序将仅在需要加载组件时加载其拆分
     * 可以使用[Context.createContextForSplit] API 按需加载分割.
     */
    public const val PRIVATE_FLAG_ISOLATED_SPLIT_LOADING: Int = 1 shl 15

    /**
     * “#privateFlags”的值：设置后，应用程序将作为虚拟预加载安装.
     */
    public const val PRIVATE_FLAG_VIRTUAL_PRELOAD: Int = 1 shl 16

    /**
     * `#privateFlags` 的值：此应用程序是否预安装在系统映像的 OEM 分区上.
     */
    public const val PRIVATE_FLAG_OEM: Int = 1 shl 17

    /**
     * `#privateFlags` 的值：此应用程序是否预安装在系统映像的供应商分区上.
     */
    public const val PRIVATE_FLAG_VENDOR: Int = 1 shl 18

    /**
     * `#privateFlags` 的值：此应用程序是否预安装在系统映像的产品分区上.
     */
    public const val PRIVATE_FLAG_PRODUCT: Int = 1 shl 19

    /**
     * `#privateFlags` 的值：此应用程序是否使用平台密钥签名.
     */
    public const val PRIVATE_FLAG_SIGNED_WITH_PLATFORM_KEY: Int = 1 shl 20

    /**
     * `#privateFlags` 的值：此应用程序是否预安装在系统映像的 system_ext 分区上.
     */
    public const val PRIVATE_FLAG_SYSTEM_EXT: Int = 1 shl 21

    /**
     * 指示此包是否需要访问非 SDK API
     * 仅允许系统应用程序和测试使用此属性.
     */
    public const val PRIVATE_FLAG_USES_NON_SDK_API: Int = 1 shl 22

    /**
     * 指示 shell 用户是否可以分析此应用程序，
     * 即使在以用户模式运行的设备上运行时也是如此.
     */
    public const val PRIVATE_FLAG_PROFILEABLE_BY_SHELL: Int = 1 shl 23

    /**
     * 指示该包是否需要访问非SDK API
     * 仅允许系统应用程序和测试使用此属性
     */
    public const val PRIVATE_FLAG_HAS_FRAGILE_USER_DATA: Int = 1 shl 24

    /**
     * 指示此应用程序是否要使用 APK 中嵌入的 dex，而不是提取或本地编译的变体
     * 这使得 dex 代码受到 APK 签名的保护
     * 此类应用程序将始终以 JIT 模式运行（与首次安装时相同），并且系统永远不会为它们生成提前编译的代码
     * 根据应用程序的工作负载，可能会有一些运行时性能变化，特别是冷启动时间.
     */
    public const val PRIVATE_FLAG_USE_EMBEDDED_DEX: Int = 1 shl 25

    /**
     * `#privateFlags` 的值：指示恢复失败时是否会清除该应用程序的数据.
     *
     *
     * Comes from the
     * android.R.styleable#AndroidManifestApplication_allowClearUserDataOnFailedRestore attribute
     * of the &lt;application&gt; tag.
     */
    public const val PRIVATE_FLAG_ALLOW_CLEAR_USER_DATA_ON_FAILED_RESTORE: Int = 1 shl 26

    /**
     * `#privateFlags` 的值：如果应用程序允许其他应用程序捕获其音频播放，则为 true.
     */
    public const val PRIVATE_FLAG_ALLOW_AUDIO_PLAYBACK_CAPTURE: Int = 1 shl 27

    /**
     * 指示此包实际上是否是运行时资源覆盖.
     */
    public const val PRIVATE_FLAG_IS_RESOURCE_OVERLAY: Int = 1 shl 28

    /**
     * “#privateFlags”的值：如果“true”，则此应用程序请求完整的外部存储访问权限
     * 由于政策或其他原因，该请求可能不会得到满足.
     */
    public const val PRIVATE_FLAG_REQUEST_LEGACY_EXTERNAL_STORAGE: Int = 1 shl 29

    /**
     * `#privateFlags` 的值：此应用程序是否预安装在系统映像的 ODM 分区上.
     */
    public const val PRIVATE_FLAG_ODM: Int = 1 shl 30

    /**
     * “#privateFlags”的值：如果“true”，则此应用程序允许堆标记
     * `com.android.server.am.ProcessList#NATIVE_HEAP_POINTER_TAGGING`
     */
    public const val PRIVATE_FLAG_ALLOW_NATIVE_HEAP_POINTER_TAGGING: Int = 1 shl 31

    @IntDef(
        flag = true,
        value = [
            PRIVATE_FLAG_ACTIVITIES_RESIZE_MODE_RESIZEABLE,
            PRIVATE_FLAG_ACTIVITIES_RESIZE_MODE_RESIZEABLE_VIA_SDK_VERSION,
            PRIVATE_FLAG_ACTIVITIES_RESIZE_MODE_UNRESIZEABLE,
            PRIVATE_FLAG_BACKUP_IN_FOREGROUND,
            PRIVATE_FLAG_CANT_SAVE_STATE,
            PRIVATE_FLAG_DEFAULT_TO_DEVICE_PROTECTED_STORAGE,
            PRIVATE_FLAG_DIRECT_BOOT_AWARE,
            PRIVATE_FLAG_HAS_DOMAIN_URLS,
            PRIVATE_FLAG_HIDDEN,
            PRIVATE_FLAG_INSTANT,
            PRIVATE_FLAG_IS_RESOURCE_OVERLAY,
            PRIVATE_FLAG_ISOLATED_SPLIT_LOADING,
            PRIVATE_FLAG_OEM,
            PRIVATE_FLAG_PARTIALLY_DIRECT_BOOT_AWARE,
            PRIVATE_FLAG_USE_EMBEDDED_DEX,
            PRIVATE_FLAG_PRIVILEGED,
            PRIVATE_FLAG_PRODUCT,
            PRIVATE_FLAG_SYSTEM_EXT,
            PRIVATE_FLAG_PROFILEABLE_BY_SHELL,
            PRIVATE_FLAG_REQUIRED_FOR_SYSTEM_USER,
            PRIVATE_FLAG_SIGNED_WITH_PLATFORM_KEY,
            PRIVATE_FLAG_STATIC_SHARED_LIBRARY,
            PRIVATE_FLAG_VENDOR,
            PRIVATE_FLAG_VIRTUAL_PRELOAD,
            PRIVATE_FLAG_HAS_FRAGILE_USER_DATA,
            PRIVATE_FLAG_ALLOW_CLEAR_USER_DATA_ON_FAILED_RESTORE,
            PRIVATE_FLAG_ALLOW_AUDIO_PLAYBACK_CAPTURE,
            PRIVATE_FLAG_REQUEST_LEGACY_EXTERNAL_STORAGE,
            PRIVATE_FLAG_ODM,
            PRIVATE_FLAG_ALLOW_NATIVE_HEAP_POINTER_TAGGING
        ]
    )
    @Retention(AnnotationRetention.SOURCE)
    public annotation class ApplicationInfoPrivateFlags


    /**
     * 代表默认策略 实际使用的策略将取决于应用程序的其他属性，例如 目标SDK版本.
     */
    public const val HIDDEN_API_ENFORCEMENT_DEFAULT: Int = -1

    /**
     * 没有 API 强制执行； 应用程序可以访问整个内部私有API 仅供系统应用程序使用.
     */
    public const val HIDDEN_API_ENFORCEMENT_DISABLED: Int = 0

    /**
     * 不强制执行 API，但启用检测逻辑和警告
     * 观察到的行为与 [.HIDDEN_API_ENFORCMENT_DISABLED] 相同，但访问 API 时您可能会在日志中看到警告.
     */
    public const val HIDDEN_API_ENFORCEMENT_JUST_WARN: Int = 1

    /**
     * 深灰名单执行 强制实施深灰名单和黑名单
     */
    public const val HIDDEN_API_ENFORCEMENT_ENABLED: Int = 2

    /**
     * 仅执行黑名单.
     */
    public const val HIDDEN_API_ENFORCEMENT_BLACK: Int = 3

    /**
     * 获取私有标签
     * @param info 应用程序信息
     */
    @ApplicationInfoPrivateFlags
    @JvmStatic
    public fun getPrivateFlags(info: ApplicationInfo): Int {
        return if (isAtLeastAndroid6) {
            Refine.unsafeCast<ApplicationInfoHidden>(info).privateFlags
        } else 0
    }

    /**
     * 获取 seInfo
     * @param info 应用程序信息
     */
    @Suppress("deprecation")
    @JvmStatic
    public fun getSeInfo(info: ApplicationInfo): String? {
        return if (isAtLeastAndroid8) {
            Refine.unsafeCast<ApplicationInfoHidden>(info).seInfo + Refine.unsafeCast<ApplicationInfoHidden>(
                info
            ).seInfoUser
        } else Refine.unsafeCast<ApplicationInfoHidden>(info).seinfo
    }

    /**
     * 获取 cpu 位数
     * @param info 应用程序信息
     */
    @JvmStatic
    public fun getPrimaryCpuAbi(info: ApplicationInfo): String? {
        return Refine.unsafeCast<ApplicationInfoHidden>(info).primaryCpuAbi
    }

    /**
     * 获取 zygote 预加载名称
     * @param info 应用程序信息
     */
    @JvmStatic
    public fun getZygotePreloadName(info: ApplicationInfo): String? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Refine.unsafeCast<ApplicationInfoHidden>(info).zygotePreloadName
        } else null
    }

    /**
     * 获取隐藏 API 执行策略
     * @param info 应用程序信息
     */
    @JvmStatic
    public fun getHiddenApiEnforcementPolicy(info: ApplicationInfo): Int {
        return if (isAtLeastAndroid9) {
            Refine.unsafeCast<ApplicationInfoHidden>(info).hiddenApiEnforcementPolicy
        } else HIDDEN_API_ENFORCEMENT_DISABLED
    }

    /**
     * 系统应用
     * @param info 应用程序信息
     */
    @JvmStatic
    public fun isSystemApp(info: ApplicationInfo): Boolean {
        return info.flags and ApplicationInfo.FLAG_SYSTEM != 0
    }

    /**
     * 已停止
     * @param info 应用程序信息
     */
    @JvmStatic
    public fun isStopped(info: ApplicationInfo): Boolean {
        return info.flags and ApplicationInfo.FLAG_STOPPED != 0
    }

    /**
     * 已安装
     * @param info 应用程序信息
     */
    @JvmStatic
    public fun isInstalled(info: ApplicationInfo?): Boolean {
        info ?: return false
        return info.flags and ApplicationInfo.FLAG_INSTALLED != 0 && info.processName != null && info.publicSourceDir.exists()
    }

    /**
     * 仅测试
     * @param info 应用程序信息
     */
    @JvmStatic
    public fun isTestOnly(info: ApplicationInfo): Boolean {
        return info.flags and ApplicationInfo.FLAG_TEST_ONLY != 0
    }

    /**
     * 已暂停
     * @param info 应用程序信息
     */
    @JvmStatic
    public fun isSuspended(info: ApplicationInfo): Boolean {
        return if (isAtLeastAndroid7) {
            info.flags and ApplicationInfo.FLAG_SUSPENDED != 0
        } else false
        // Not supported
    }

    /**
     * 已隐藏
     * @param info 应用程序信息
     */
    @JvmStatic
    public fun isHidden(info: ApplicationInfo): Boolean {
        return getPrivateFlags(info) and PRIVATE_FLAG_HIDDEN != 0
    }

    /**
     * 是静态共享库
     * @param info 应用程序信息
     */
    @JvmStatic
    public fun isStaticSharedLibrary(info: ApplicationInfo): Boolean {
        // Android 8+
        return getPrivateFlags(info) and PRIVATE_FLAG_STATIC_SHARED_LIBRARY != 0
    }

    @JvmStatic
    public fun isPrivileged(info: ApplicationInfo): Boolean {
        return getPrivateFlags(info) and PRIVATE_FLAG_PRIVILEGED != 0
    }

    @JvmStatic
    public fun hasDomainUrls(info: ApplicationInfo): Boolean {
        return getPrivateFlags(info) and PRIVATE_FLAG_HAS_DOMAIN_URLS != 0
    }

    /**
     * [ApplicationInfo.loadLabel] 可以在非特权模式下为已卸载的应用程序抛出 NPE.
     *
     * @return 发生错误时的应用标签或包名称.
     */
    @JvmStatic
    public fun loadLabelSafe(info: ApplicationInfo?, pm: PackageManager): CharSequence {
        info ?: return ""
        return if (info.publicSourceDir.exists()) {
            info.loadLabel(pm)
        } else info.packageName
    }
}
