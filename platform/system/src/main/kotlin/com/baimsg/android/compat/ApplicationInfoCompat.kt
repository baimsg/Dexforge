package com.baimsg.android.compat

import android.annotation.SuppressLint
import android.content.pm.ApplicationInfo
import android.content.pm.ApplicationInfoHidden
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.IntDef
import dev.rikka.tools.refine.Refine
import java.io.File

/**
 * Android 应用程序信息 [ApplicationInfo] 的跨版本兼容适配层。
 *
 * 1:1 严格对标移植自 AppManager 的 [ApplicationInfoCompat]，保留全套私有标志位（`privateFlags`）、
 * 隐藏 API 策略定义以及安装态判定方法。
 *
 * ## 核心职责与跨版本机制
 * 1. **系统内部私有标志位（privateFlags）反解**：
 *    自 Android 6.0 (API 23) 起，Google 在 [ApplicationInfo] 中引入了隐藏字段 `privateFlags`，
 *    用于标记应用是否为特权应用（[PRIVATE_FLAG_PRIVILEGED]）、隐藏应用（[PRIVATE_FLAG_HIDDEN]）、
 *    平台签名应用（[PRIVATE_FLAG_SIGNED_WITH_PLATFORM_KEY]）、静态共享库（[PRIVATE_FLAG_STATIC_SHARED_LIBRARY]）
 *    以及各系统镜像分区（`/product`、`/vendor`、`/system_ext`、`/odm`、`/oem`）的预装归属；
 * 2. **SELinux 标签（seInfo）合成**：
 *    Android 8.0+ 将 SELinux 策略标签细分为基础策略 `seInfo` 与用户级策略 `seInfoUser`，本类自动进行版本合并；
 * 3. **主 CPU 架构与预加载类提取**：
 *    提供隐藏的 [getPrimaryCpuAbi] 与 Android 10+ 引入的 App Zygote 预加载类 [getZygotePreloadName] 读取；
 * 4. **精确安装态判定**：
 *    [isInstalled] 与 [isOnlyDataInstalled] 综合判定应用是否真实安装或仅处于卸载保留数据状态。
 */
@Suppress("DEPRECATION")
@SuppressLint("ObsoleteSdkInt")
public object ApplicationInfoCompat {

    /**
     * `#privateFlags` 的位掩码：指示此应用程序通过设备限制被系统隐藏（Hidden），在绝大多数场景下对外表现为未安装。
     */
    public const val PRIVATE_FLAG_HIDDEN: Int = 1

    /**
     * `#privateFlags` 的位掩码：指示应用程序声明自身为重量级进程，无法参与正常的应用生命周期管理（对应 `cantSaveState`）。
     */
    public const val PRIVATE_FLAG_CANT_SAVE_STATE: Int = 1 shl 1

    /**
     * `#privateFlags` 的位掩码：指示此应用程序被系统允许持有特权权限（位于 `/system/priv-app` 等特权分区）。
     */
    public const val PRIVATE_FLAG_PRIVILEGED: Int = 1 shl 3

    /**
     * `#privateFlags` 的位掩码：指示此应用程序声明了包含 HTTP/HTTPS 域名的 IntentFilter（App Links 支持）。
     */
    public const val PRIVATE_FLAG_HAS_DOMAIN_URLS: Int = 1 shl 4

    /**
     * `#privateFlags` 的位掩码：指示此应用程序的默认数据存储路径指向设备加密保护区域（Device Protected Storage）。
     */
    public const val PRIVATE_FLAG_DEFAULT_TO_DEVICE_PROTECTED_STORAGE: Int = 1 shl 5

    /**
     * `#privateFlags` 的位掩码：指示假定此应用程序下的所有组件均支持 Direct Boot（直接启动模式）。
     */
    public const val PRIVATE_FLAG_DIRECT_BOOT_AWARE: Int = 1 shl 6

    /**
     * `#privateFlags` 的位掩码：指示此应用程序作为免安装即时应用（Instant App）安装在系统中。
     */
    public const val PRIVATE_FLAG_INSTANT: Int = 1 shl 7

    /**
     * `#privateFlags` 的位掩码：指示此应用程序内部至少存在一个组件声明支持 Direct Boot。
     */
    public const val PRIVATE_FLAG_PARTIALLY_DIRECT_BOOT_AWARE: Int = 1 shl 8

    /**
     * `#privateFlags` 的位掩码：指示该应用程序是系统核心用户空间（System User 0）所必需的核心组件，禁止卸载。
     */
    public const val PRIVATE_FLAG_REQUIRED_FOR_SYSTEM_USER: Int = 1 shl 9

    /**
     * `#privateFlags` 的位掩码：指示该应用显式声明其 Activity 组件在多窗口模式下默认支持自由调整大小。
     */
    public const val PRIVATE_FLAG_ACTIVITIES_RESIZE_MODE_RESIZEABLE: Int = 1 shl 10

    /**
     * `#privateFlags` 的位掩码：指示该应用显式声明其 Activity 组件在多窗口模式下默认禁止调整大小。
     */
    public const val PRIVATE_FLAG_ACTIVITIES_RESIZE_MODE_UNRESIZEABLE: Int = 1 shl 11

    /**
     * `#privateFlags` 的位掩码：指示系统根据应用的 targetSdkVersion 默认推导是否允许 Activity 调整大小。
     */
    public const val PRIVATE_FLAG_ACTIVITIES_RESIZE_MODE_RESIZEABLE_VIA_SDK_VERSION: Int = 1 shl 12

    /**
     * `#privateFlags` 的位掩码：指示操作系统即便在该应用处于等同前台的运行状态时，依然被允许执行完整数据备份。
     */
    public const val PRIVATE_FLAG_BACKUP_IN_FOREGROUND: Int = 1 shl 13

    /**
     * `#privateFlags` 的位掩码：指示此包包含一个 Android 静态共享库（Static Shared Library）。
     */
    public const val PRIVATE_FLAG_STATIC_SHARED_LIBRARY: Int = 1 shl 14

    /**
     * `#privateFlags` 的位掩码：指示该应用的 Split 分卷支持按需隔离加载。
     */
    public const val PRIVATE_FLAG_ISOLATED_SPLIT_LOADING: Int = 1 shl 15

    /**
     * `#privateFlags` 的位掩码：指示该应用是作为虚拟预装应用安装的。
     */
    public const val PRIVATE_FLAG_VIRTUAL_PRELOAD: Int = 1 shl 16

    /**
     * `#privateFlags` 的位掩码：指示此应用程序预安装在系统镜像的 OEM 分区（`/oem`）中。
     */
    public const val PRIVATE_FLAG_OEM: Int = 1 shl 17

    /**
     * `#privateFlags` 的位掩码：指示此应用程序预安装在系统镜像的 Vendor 分区（`/vendor`）中。
     */
    public const val PRIVATE_FLAG_VENDOR: Int = 1 shl 18

    /**
     * `#privateFlags` 的位掩码：指示此应用程序预安装在系统镜像的产品分区（`/product`）中。
     */
    public const val PRIVATE_FLAG_PRODUCT: Int = 1 shl 19

    /**
     * `#privateFlags` 的位掩码：指示此应用程序使用了 Android 核心平台的系统签名密钥（Platform Key）进行签名。
     */
    public const val PRIVATE_FLAG_SIGNED_WITH_PLATFORM_KEY: Int = 1 shl 20

    /**
     * `#privateFlags` 的位掩码：指示此应用程序预安装在系统镜像的 system_ext 分区（`/system_ext`）中。
     */
    public const val PRIVATE_FLAG_SYSTEM_EXT: Int = 1 shl 21

    /**
     * `#privateFlags` 的位掩码：指示此包是否被允许豁免访问非 SDK 私有接口。
     */
    public const val PRIVATE_FLAG_USES_NON_SDK_API: Int = 1 shl 22

    /**
     * `#privateFlags` 的位掩码：指示 Shell 用户或开发者工具是否被允许对此应用进行性能 Profiling 分析。
     */
    public const val PRIVATE_FLAG_PROFILEABLE_BY_SHELL: Int = 1 shl 23

    /**
     * `#privateFlags` 的位掩码：指示此应用卸载时是否包含脆弱/易碎用户数据。
     */
    public const val PRIVATE_FLAG_HAS_FRAGILE_USER_DATA: Int = 1 shl 24

    /**
     * `#privateFlags` 的位掩码：指示此应用程序是否优先直接使用 APK 内部嵌入存储的 DEX 文件运行。
     */
    public const val PRIVATE_FLAG_USE_EMBEDDED_DEX: Int = 1 shl 25

    /**
     * `#privateFlags` 的位掩码：指示在数据恢复失败时是否允许清空该应用的数据。
     */
    public const val PRIVATE_FLAG_ALLOW_CLEAR_USER_DATA_ON_FAILED_RESTORE: Int = 1 shl 26

    /**
     * `#privateFlags` 的位掩码：指示此应用是否允许其音频播放输出被其他应用截获录制。
     */
    public const val PRIVATE_FLAG_ALLOW_AUDIO_PLAYBACK_CAPTURE: Int = 1 shl 27

    /**
     * `#privateFlags` 的位掩码：指示此包是否实质上是一个运行时资源覆盖层（Runtime Resource Overlay, RRO）。
     */
    public const val PRIVATE_FLAG_IS_RESOURCE_OVERLAY: Int = 1 shl 28

    /**
     * `#privateFlags` 的位掩码：指示该应用是否请求了传统 External Storage 的完整外部存储访问权限。
     */
    public const val PRIVATE_FLAG_REQUEST_LEGACY_EXTERNAL_STORAGE: Int = 1 shl 29

    /**
     * `#privateFlags` 的位掩码：指示此应用程序预安装在系统镜像的 ODM 分区（`/odm`）中。
     */
    public const val PRIVATE_FLAG_ODM: Int = 1 shl 30

    /**
     * `#privateFlags` 的位掩码：指示此应用程序是否允许指针标签特性（ARM64 Native Heap Pointer Tagging）。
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
     * 代表默认策略。实际生效的隐藏 API 执行策略由系统根据应用属性决定。
     */
    public const val HIDDEN_API_ENFORCEMENT_DEFAULT: Int = -1

    /**
     * 不进行隐藏 API 访问限制。应用可任意调用受限制的私有 API。
     */
    public const val HIDDEN_API_ENFORCEMENT_DISABLED: Int = 0

    /**
     * 不阻断隐藏 API 调用，但启用探测监控逻辑并在 logcat 中打印警告日志。
     */
    public const val HIDDEN_API_ENFORCEMENT_JUST_WARN: Int = 1

    /**
     * 全面启用隐藏 API 拦截策略。强制限制对深灰名单和黑名单 API 的调用。
     */
    public const val HIDDEN_API_ENFORCEMENT_ENABLED: Int = 2

    /**
     * 仅强制拦截黑名单 API，灰名单 API 暂不阻断。
     */
    public const val HIDDEN_API_ENFORCEMENT_BLACK: Int = 3

    /**
     * 获取应用程序的隐藏私有标志位（`privateFlags`）。
     *
     * 该字段自 Android 6.0 (API 23) 引入，低于 Android 6.0 时返回 0。
     *
     * @param info 目标应用程序信息 [ApplicationInfo]
     * @return 应用程序的私有标志位掩码
     */
    @ApplicationInfoPrivateFlags
    @JvmStatic
    public fun getPrivateFlags(info: ApplicationInfo): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return Refine.unsafeCast<ApplicationInfoHidden>(info).privateFlags
        }
        return 0
    }

    /**
     * 获取应用程序的 SELinux 策略安全上下文标签（`seInfo`）。
     *
     * - **Android 8.0+ (API 26+)**：返回基础策略 `seInfo` 拼装用户级策略 `seInfoUser`；
     * - **Android 7.x 及以下**：返回隐藏字段 `seinfo`。
     *
     * @param info 目标应用程序信息 [ApplicationInfo]
     * @return 拼接完整的 SELinux 策略标识串
     */
    @JvmStatic
    public fun getSeInfo(info: ApplicationInfo): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val hidden: ApplicationInfoHidden = Refine.unsafeCast(info)
            (hidden.seInfo ?: "") + (hidden.seInfoUser ?: "")
        } else {
            Refine.unsafeCast<ApplicationInfoHidden>(info).seinfo ?: ""
        }
    }

    /**
     * 获取应用程序的首选主 CPU 架构 ABI（例如 `arm64-v8a`、`armeabi-v7a`、`x86_64`）。
     *
     * @param info 目标应用程序信息 [ApplicationInfo]
     * @return 主 ABI 字符串，纯 Java/Kotlin 应用或未指定原生架构时可能为 null
     */
    @JvmStatic
    public fun getPrimaryCpuAbi(info: ApplicationInfo): String? {
        return Refine.unsafeCast<ApplicationInfoHidden>(info).primaryCpuAbi
    }

    /**
     * 获取 Android 10+ (API 29) 引入的 App Zygote 预加载类全限定名称。
     *
     * @param info 目标应用程序信息 [ApplicationInfo]
     * @return 预加载类名称，未配置或系统低于 Android 10 时返回 null
     */
    @JvmStatic
    public fun getZygotePreloadName(info: ApplicationInfo): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return Refine.unsafeCast<ApplicationInfoHidden>(info).zygotePreloadName
        }
        return null
    }

    /**
     * 获取系统针对该应用设定的隐藏 API 访问拦截策略。
     *
     * 该机制自 Android 9.0 (API 28) 引入，低于 9.0 时返回 [HIDDEN_API_ENFORCEMENT_DISABLED]。
     *
     * @param info 目标应用程序信息 [ApplicationInfo]
     * @return 隐藏 API 策略值（如 [HIDDEN_API_ENFORCEMENT_ENABLED]、[HIDDEN_API_ENFORCEMENT_BLACK] 等）
     */
    @JvmStatic
    public fun getHiddenApiEnforcementPolicy(info: ApplicationInfo): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return Refine.unsafeCast<ApplicationInfoHidden>(info).hiddenApiEnforcementPolicy
        }
        return HIDDEN_API_ENFORCEMENT_DISABLED
    }

    /**
     * 判断是否为系统预装应用。
     *
     * 检查 `flags` 是否包含 [ApplicationInfo.FLAG_SYSTEM]。
     */
    @JvmStatic
    public fun isSystemApp(info: ApplicationInfo): Boolean {
        return (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
    }

    /**
     * 判断应用是否处于停止状态（Stopped State）。
     *
     * 检查 `flags` 是否包含 [ApplicationInfo.FLAG_STOPPED]。
     */
    @JvmStatic
    public fun isStopped(info: ApplicationInfo): Boolean {
        return (info.flags and ApplicationInfo.FLAG_STOPPED) != 0
    }

    /**
     * 判断应用程序是否真实安装在当前用户空间且物理 APK 文件存在。
     *
     * 判定规则：
     * 1. `flags` 包含 [ApplicationInfo.FLAG_INSTALLED]；
     * 2. 主进程名称 `processName` 非空；
     * 3. 公共资源路径 `publicSourceDir` 物理文件真实存在于存储介质中。
     */
    @JvmStatic
    public fun isInstalled(info: ApplicationInfo?): Boolean {
        if (info == null) return false
        return (info.flags and ApplicationInfo.FLAG_INSTALLED) != 0
                && info.processName != null
                && info.publicSourceDir != null
                && File(info.publicSourceDir).exists()
    }

    /**
     * 判断应用程序是否仅保留了数据而未实际安装 APK（卸载保留数据状态）。
     *
     * 判定规则：
     * 1. `flags` 未包含 [ApplicationInfo.FLAG_INSTALLED]；
     * 2. 且主进程名称为空或公共资源路径物理文件不存在。
     */
    @JvmStatic
    public fun isOnlyDataInstalled(info: ApplicationInfo?): Boolean {
        if (info == null) return false
        return (info.flags and ApplicationInfo.FLAG_INSTALLED) == 0
                && !(info.processName != null && info.publicSourceDir != null && File(info.publicSourceDir).exists())
    }

    /**
     * 判断应用程序是否声明为测试专用包（`android:testOnly="true"`）。
     */
    @JvmStatic
    public fun isTestOnly(info: ApplicationInfo): Boolean {
        return (info.flags and ApplicationInfo.FLAG_TEST_ONLY) != 0
    }

    /**
     * 判断应用是否已被系统或设备管理员冻结挂起（Suspended，Android 7.0+）。
     */
    @JvmStatic
    public fun isSuspended(info: ApplicationInfo): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            return (info.flags and ApplicationInfo.FLAG_SUSPENDED) != 0
        }
        return false
    }

    /**
     * 判断应用是否处于隐藏状态（Hidden）。
     */
    @JvmStatic
    public fun isHidden(info: ApplicationInfo): Boolean {
        return (getPrivateFlags(info) and PRIVATE_FLAG_HIDDEN) != 0
    }

    /**
     * 判断应用是否为静态共享库（Static Shared Library，Android 8.0+）。
     */
    @JvmStatic
    public fun isStaticSharedLibrary(info: ApplicationInfo): Boolean {
        return (getPrivateFlags(info) and PRIVATE_FLAG_STATIC_SHARED_LIBRARY) != 0
    }

    /**
     * 判断应用是否为特权应用（Privileged App，位于 `/system/priv-app` 等）。
     */
    @JvmStatic
    public fun isPrivileged(info: ApplicationInfo): Boolean {
        return (getPrivateFlags(info) and PRIVATE_FLAG_PRIVILEGED) != 0
    }

    /**
     * 判断应用是否声明了关联域名的 IntentFilter（App Links 支持）。
     */
    @JvmStatic
    public fun hasDomainUrls(info: ApplicationInfo): Boolean {
        return (getPrivateFlags(info) and PRIVATE_FLAG_HAS_DOMAIN_URLS) != 0
    }

    /**
     * 安全获取应用的可视化名称标签，在非特权或应用已卸载导致 NPE 时回退至包名。
     *
     * @param info 目标应用程序信息
     * @param pm 系统包管理器
     * @return 应用程序展示名称，出错或 APK 文件不存在时返回包名 [ApplicationInfo.packageName]
     */
    @JvmStatic
    public fun loadLabelSafe(info: ApplicationInfo?, pm: PackageManager): CharSequence {
        if (info == null) return ""
        if (info.publicSourceDir != null && File(info.publicSourceDir).exists()) {
            return info.loadLabel(pm)
        }
        return info.packageName ?: ""
    }
}
