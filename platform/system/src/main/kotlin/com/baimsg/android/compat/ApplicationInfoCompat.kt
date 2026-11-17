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
 * Android 应用程序信息 [ApplicationInfo] 的跨版本兼容适配层。
 *
 * ## 职责与机制
 * 1. **系统隐藏标志解析**：封装 Android 6.0+ 引入的私有标志位 `privateFlags`（包括特权分区、ODM/OEM/Vendor、隐藏应用、直接启动、嵌入式 Dex 等）；
 * 2. **SELinux 与底层元数据提取**：跨版本适配获取 SELinux 标签上下文（`seInfo` / `seInfoUser`）、CPU 主架构 ABI 以及 Zygote 预加载配置；
 * 3. **隐藏 API 策略探测**：读取 Android 9.0+ 针对非 SDK 接口的执行策略（`hiddenApiEnforcementPolicy`）；
 * 4. **应用运行状态精准裁决**：提供统一的系统应用、特权应用、停止状态、真实安装状态、挂起冻结状态判定；
 * 5. **防御性标签读取**：通过 [loadLabelSafe] 规避低版本系统或非特权模式下读取已卸载/残缺包名引发的 NullPointerException。
 */
public object ApplicationInfoCompat {

    /**
     * `#privateFlags` 的位掩码：如果应用程序通过限制策略隐藏并在大多数情况下被系统视为未安装，则此标志置位。
     *
     * 常见于通过设备策略管理器（DPM）隐藏或多用户模式下停用的包。
     */
    public const val PRIVATE_FLAG_HIDDEN: Int = 1

    /**
     * `#privateFlags` 的位掩码：如果应用程序声明为重量级进程，无法参与正常的应用生命周期管理，则此标志置位。
     *
     * 对应 AndroidManifest.xml 中 `<application>` 标签的 `android:cantSaveState="true"` 属性。
     */
    public const val PRIVATE_FLAG_CANT_SAVE_STATE: Int = 1 shl 1

    /**
     * `#privateFlags` 的位掩码：如果应用程序拥有系统特权（例如预装在 `/system/priv-app` 分区），则此标志置位。
     *
     * 特权应用可被授予带有 `signatureOrSystem` 或 `privileged` 保护级别的特权权限。
     */
    public const val PRIVATE_FLAG_PRIVILEGED: Int = 1 shl 3

    /**
     * `#privateFlags` 的位掩码：如果应用程序配置了任何带有 HTTP 或 HTTPS 域名且关联 `android.intent.action.VIEW` 的 IntentFilter，则此标志置位。
     *
     * 常用于 Android App Links 域名验证与默认打开关联。
     */
    public const val PRIVATE_FLAG_HAS_DOMAIN_URLS: Int = 1 shl 4

    /**
     * `#privateFlags` 的位掩码：设置后，此应用程序的默认数据存储目录将重定向到设备加密保护存储区（Device Protected Storage）。
     *
     * 允许应用在用户首次解锁屏幕（FBE 直接启动）之前访问其私有数据。
     */
    public const val PRIVATE_FLAG_DEFAULT_TO_DEVICE_PROTECTED_STORAGE: Int = 1 shl 5

    /**
     * `#privateFlags` 的位掩码：设置后，假定该应用程序下的所有组件均支持直接启动（Direct Boot），除非单个组件显式另行指定。
     */
    public const val PRIVATE_FLAG_DIRECT_BOOT_AWARE: Int = 1 shl 6

    /**
     * `#privateFlags` 的位掩码：如果应用程序作为免安装应用（Instant App / Ephemeral App）安装，则此标志置位。
     */
    public const val PRIVATE_FLAG_INSTANT: Int = 1 shl 7

    /**
     * `#privateFlags` 的位掩码：设置后，表示该应用程序中至少有一个组件声明了 `android:directBootAware="true"`。
     */
    public const val PRIVATE_FLAG_PARTIALLY_DIRECT_BOOT_AWARE: Int = 1 shl 8

    /**
     * `#privateFlags` 的位掩码：发出信号表明主系统用户（User 0）核心依赖该应用，系统不应允许针对系统用户卸载该应用。
     */
    public const val PRIVATE_FLAG_REQUIRED_FOR_SYSTEM_USER: Int = 1 shl 9

    /**
     * `#privateFlags` 的位掩码：应用程序在清单中明确请求其 Activity 默认支持多窗口任意调整大小。
     *
     * 对应 `android.R.styleable#AndroidManifestActivity_resizeableActivity="true"`。
     */
    public const val PRIVATE_FLAG_ACTIVITIES_RESIZE_MODE_RESIZEABLE: Int = 1 shl 10

    /**
     * `#privateFlags` 的位掩码：应用程序在清单中明确请求其 Activity 默认不支持多窗口调整大小。
     *
     * 对应 `android.R.styleable#AndroidManifestActivity_resizeableActivity="false"`。
     */
    public const val PRIVATE_FLAG_ACTIVITIES_RESIZE_MODE_UNRESIZEABLE: Int = 1 shl 11

    /**
     * `#privateFlags` 的位掩码：应用程序未明确指定是否支持窗口调整大小，系统默认依据其 `targetSdkVersion` 决定策略。
     *
     * 注意：仅影响目标 SDK >= 24 (Android N) 的应用。
     */
    public const val PRIVATE_FLAG_ACTIVITIES_RESIZE_MODE_RESIZEABLE_VIA_SDK_VERSION: Int = 1 shl 12

    /**
     * `#privateFlags` 的位掩码：指示操作系统即便该应用程序当前处于前台等效运行状态，仍允许继续执行全量数据备份操作。
     */
    public const val PRIVATE_FLAG_BACKUP_IN_FOREGROUND: Int = 1 shl 13

    /**
     * `#privateFlags` 的位掩码：表示该应用程序是一个静态共享库（Static Shared Library，Android 8.0+ 引入）。
     */
    public const val PRIVATE_FLAG_STATIC_SHARED_LIBRARY: Int = 1 shl 14

    /**
     * `#privateFlags` 的位掩码：设置后，系统仅在真正需要加载对应组件时才加载其 Split APK 代码与资源。
     *
     * 应用可通过 [Context.createContextForSplit] 按需加载分包。
     */
    public const val PRIVATE_FLAG_ISOLATED_SPLIT_LOADING: Int = 1 shl 15

    /**
     * `#privateFlags` 的位掩码：设置后，指示该应用程序作为虚拟预加载应用（Virtual Preload）安装。
     */
    public const val PRIVATE_FLAG_VIRTUAL_PRELOAD: Int = 1 shl 16

    /**
     * `#privateFlags` 的位掩码：指示此应用程序预安装在系统镜像的 OEM 分区（`/oem`）中。
     */
    public const val PRIVATE_FLAG_OEM: Int = 1 shl 17

    /**
     * `#privateFlags` 的位掩码：指示此应用程序预安装在系统镜像的供应商分区（`/vendor`）中。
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
     *
     * 通常仅允许平台核心应用与 CTS 测试工具声明此属性。
     */
    public const val PRIVATE_FLAG_USES_NON_SDK_API: Int = 1 shl 22

    /**
     * `#privateFlags` 的位掩码：指示 Shell 用户或开发者工具是否被允许对此应用进行性能 Profiling 分析（即便运行在 User 固件上）。
     */
    public const val PRIVATE_FLAG_PROFILEABLE_BY_SHELL: Int = 1 shl 23

    /**
     * `#privateFlags` 的位掩码：指示此应用是否包含脆弱用户数据（Fragile User Data），卸载时提示用户确认保留。
     */
    public const val PRIVATE_FLAG_HAS_FRAGILE_USER_DATA: Int = 1 shl 24

    /**
     * `#privateFlags` 的位掩码：指示此应用程序是否直接执行嵌入在 APK 内未解压的 DEX 文件，而不是提取或本地 AOT/JIT 编译。
     *
     * 增强防篡改保护，通常用于对安全等级要求极高的核心应用。
     */
    public const val PRIVATE_FLAG_USE_EMBEDDED_DEX: Int = 1 shl 25

    /**
     * `#privateFlags` 的位掩码：指示当云端/本地备份还原失败时，是否强制清除该应用程序的本地残留数据。
     */
    public const val PRIVATE_FLAG_ALLOW_CLEAR_USER_DATA_ON_FAILED_RESTORE: Int = 1 shl 26

    /**
     * `#privateFlags` 的位掩码：如果应用程序允许其他系统辅助应用捕获其音频回放流，则此标志置位。
     */
    public const val PRIVATE_FLAG_ALLOW_AUDIO_PLAYBACK_CAPTURE: Int = 1 shl 27

    /**
     * `#privateFlags` 的位掩码：指示此包是否实质上是一个 RRO 运行时资源覆盖（Runtime Resource Overlay）包。
     */
    public const val PRIVATE_FLAG_IS_RESOURCE_OVERLAY: Int = 1 shl 28

    /**
     * `#privateFlags` 的位掩码：指示应用是否请求了传统外部存储访问模式（`requestLegacyExternalStorage`，豁免 Android 10+ 分区存储约束）。
     */
    public const val PRIVATE_FLAG_REQUEST_LEGACY_EXTERNAL_STORAGE: Int = 1 shl 29

    /**
     * `#privateFlags` 的位掩码：指示此应用程序预安装在系统镜像的 ODM 分区（`/odm`）中。
     */
    public const val PRIVATE_FLAG_ODM: Int = 1 shl 30

    /**
     * `#privateFlags` 的位掩码：指示该应用程序是否允许底层进行原生堆指针标记（Native Heap Pointer Tagging，用于 Arm MTE / 内存安全探测）。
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
     * 代表默认策略。实际生效的隐藏 API 执行策略由系统根据应用的其他属性（如 targetSdkVersion）决定。
     */
    public const val HIDDEN_API_ENFORCEMENT_DEFAULT: Int = -1

    /**
     * 不进行隐藏 API 访问限制。应用可任意调用受限制的私有 API（通常仅限系统签名应用或特定白名单）。
     */
    public const val HIDDEN_API_ENFORCEMENT_DISABLED: Int = 0

    /**
     * 不阻断隐藏 API 调用，但启用探测监控逻辑并在 logcat 中打印警告日志。
     */
    public const val HIDDEN_API_ENFORCEMENT_JUST_WARN: Int = 1

    /**
     * 全面启用隐藏 API 拦截策略。强制限制对深灰名单（dark greylist）和黑名单（blacklist）API 的反射/JNI 调用。
     */
    public const val HIDDEN_API_ENFORCEMENT_ENABLED: Int = 2

    /**
     * 仅强制拦截黑名单（blacklist）API，灰名单 API 暂不阻断。
     */
    public const val HIDDEN_API_ENFORCEMENT_BLACK: Int = 3

    /**
     * 获取应用程序的隐藏私有标志位（`privateFlags`）。
     *
     * 该字段自 Android 6.0 (Marshmallow, API 23) 引入，用于记录系统/特权/分区/直接启动等内部元数据。
     * 低于 Android 6.0 时返回 0。
     *
     * @param info 目标应用程序信息 [ApplicationInfo]
     * @return 应用程序的私有标志位掩码 [ApplicationInfoPrivateFlags]
     */
    @ApplicationInfoPrivateFlags
    @JvmStatic
    public fun getPrivateFlags(info: ApplicationInfo): Int {
        return if (isAtLeastAndroid6) {
            Refine.unsafeCast<ApplicationInfoHidden>(info).privateFlags
        } else 0
    }

    /**
     * 获取应用程序在 SELinux 机制下的上下文标签信息（`seInfo` / `seInfoUser`）。
     *
     * 底层在 Android 8.0 (API 26) 及以上版本将 `seInfo` 与用户标识 `seInfoUser` 拼接；
     * 低于 Android 8.0 时直接返回 `seinfo` 字段。
     *
     * @param info 目标应用程序信息 [ApplicationInfo]
     * @return 拼接后的 SELinux 标签字符串，可能为 null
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
     * 对应清单属性 `android:zygotePreloadName`。系统在孵化该应用的子进程时，会预先在 App Zygote 进程内预加载该类。
     *
     * @param info 目标应用程序信息 [ApplicationInfo]
     * @return 预加载类名称，未配置或系统低于 Android 10 时返回 null
     */
    @JvmStatic
    public fun getZygotePreloadName(info: ApplicationInfo): String? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Refine.unsafeCast<ApplicationInfoHidden>(info).zygotePreloadName
        } else null
    }

    /**
     * 获取系统针对该应用设定的隐藏 API 访问拦截策略。
     *
     * 该机制自 Android 9.0 (Pie, API 28) 引入，低于 9.0 时返回 [HIDDEN_API_ENFORCEMENT_DISABLED]。
     *
     * @param info 目标应用程序信息 [ApplicationInfo]
     * @return 隐藏 API 策略值（如 [HIDDEN_API_ENFORCEMENT_ENABLED]、[HIDDEN_API_ENFORCEMENT_BLACK] 等）
     */
    @JvmStatic
    public fun getHiddenApiEnforcementPolicy(info: ApplicationInfo): Int {
        return if (isAtLeastAndroid9) {
            Refine.unsafeCast<ApplicationInfoHidden>(info).hiddenApiEnforcementPolicy
        } else HIDDEN_API_ENFORCEMENT_DISABLED
    }

    /**
     * 判断是否为系统预装应用。
     *
     * 检查 `flags` 是否包含 [ApplicationInfo.FLAG_SYSTEM]。
     *
     * @param info 目标应用程序信息 [ApplicationInfo]
     * @return 如果安装在系统分区或由固件提供，则返回 true
     */
    @JvmStatic
    public fun isSystemApp(info: ApplicationInfo): Boolean {
        return info.flags and ApplicationInfo.FLAG_SYSTEM != 0
    }

    /**
     * 判断应用是否处于停止状态（Stopped State）。
     *
     * 刚安装未启动或被用户“强制停止”的应用处于此状态，此状态下应用无法接收显式广播外的隐式广播。
     * 检查 `flags` 是否包含 [ApplicationInfo.FLAG_STOPPED]。
     *
     * @param info 目标应用程序信息 [ApplicationInfo]
     * @return 处于停止状态返回 true，否则返回 false
     */
    @JvmStatic
    public fun isStopped(info: ApplicationInfo): Boolean {
        return info.flags and ApplicationInfo.FLAG_STOPPED != 0
    }

    /**
     * 判断应用程序是否真实安装在当前用户空间且物理 APK 文件存在。
     *
     * 综合判定规则：
     * 1. `info` 非空；
     * 2. `flags` 包含 [ApplicationInfo.FLAG_INSTALLED]；
     * 3. 主进程名称 `processName` 非空；
     * 4. 公共资源路径 `publicSourceDir` 物理文件真实存在于存储介质中。
     *
     * @param info 目标应用程序信息 [ApplicationInfo]，可为 null
     * @return 真实有效安装返回 true，卸载残留或不存在返回 false
     */
    @JvmStatic
    public fun isInstalled(info: ApplicationInfo?): Boolean {
        info ?: return false
        return info.flags and ApplicationInfo.FLAG_INSTALLED != 0 && info.processName != null && info.publicSourceDir.exists()
    }

    /**
     * 判断应用程序是否声明为测试专用包（`android:testOnly="true"`）。
     *
     * 测试包无法通过常规途径安装，必须附加 `-t` 标志安装。
     *
     * @param info 目标应用程序信息 [ApplicationInfo]
     * @return 是测试包返回 true
     */
    @JvmStatic
    public fun isTestOnly(info: ApplicationInfo): Boolean {
        return info.flags and ApplicationInfo.FLAG_TEST_ONLY != 0
    }

    /**
     * 判断应用是否已被系统或设备管理员冻结挂起（Suspended）。
     *
     * 挂起机制自 Android 7.0 (API 24) 引入（[ApplicationInfo.FLAG_SUSPENDED]）。被挂起的应用无法启动 Activity，桌面图标变灰。
     *
     * @param info 目标应用程序信息 [ApplicationInfo]
     * @return 处于挂起状态返回 true；Android 7.0 以下不支持返回 false
     */
    @JvmStatic
    public fun isSuspended(info: ApplicationInfo): Boolean {
        return if (isAtLeastAndroid7) {
            info.flags and ApplicationInfo.FLAG_SUSPENDED != 0
        } else false
        // Not supported
    }

    /**
     * 判断应用是否处于隐藏状态（Hidden）。
     *
     * 检查私有标志位 [PRIVATE_FLAG_HIDDEN]。隐藏状态下的包在大多数系统查询中对外伪装为未安装。
     *
     * @param info 目标应用程序信息 [ApplicationInfo]
     * @return 被隐藏返回 true
     */
    @JvmStatic
    public fun isHidden(info: ApplicationInfo): Boolean {
        return getPrivateFlags(info) and PRIVATE_FLAG_HIDDEN != 0
    }

    /**
     * 判断应用是否为静态共享库（Static Shared Library）。
     *
     * 检查私有标志位 [PRIVATE_FLAG_STATIC_SHARED_LIBRARY]（Android 8.0+ 支持）。
     *
     * @param info 目标应用程序信息 [ApplicationInfo]
     * @return 属于静态共享库返回 true
     */
    @JvmStatic
    public fun isStaticSharedLibrary(info: ApplicationInfo): Boolean {
        // Android 8+
        return getPrivateFlags(info) and PRIVATE_FLAG_STATIC_SHARED_LIBRARY != 0
    }

    /**
     * 判断应用程序是否拥有系统特权（Privileged）。
     *
     * 特权应用预装在 `/system/priv-app`、`/vendor/priv-app`、`/product/priv-app` 等特权分区，
     * 拥有比普通系统应用更高的权限（可获取私有 signatureOrSystem 权限）。
     *
     * @param info 目标应用程序信息 [ApplicationInfo]
     * @return 具有系统特权返回 true
     */
    @JvmStatic
    public fun isPrivileged(info: ApplicationInfo): Boolean {
        return getPrivateFlags(info) and PRIVATE_FLAG_PRIVILEGED != 0
    }

    /**
     * 判断应用是否注册了包含 HTTP/HTTPS 域名的 App Links 意图过滤器。
     *
     * 检查私有标志位 [PRIVATE_FLAG_HAS_DOMAIN_URLS]。
     *
     * @param info 目标应用程序信息 [ApplicationInfo]
     * @return 包含域名 URL Intent Filter 返回 true
     */
    @JvmStatic
    public fun hasDomainUrls(info: ApplicationInfo): Boolean {
        return getPrivateFlags(info) and PRIVATE_FLAG_HAS_DOMAIN_URLS != 0
    }

    /**
     * 安全读取应用程序标签名称（Title Label），防御潜在的空指针异常（NPE）。
     *
     * 在非特权模式、跨用户查询或应用已被外部卸载但残留内存元数据时，直接调用 [ApplicationInfo.loadLabel]
     * 会因找不到物理 APK 资源而抛出异常。本方法在物理文件不可达时安全降级返回包名 [ApplicationInfo.packageName]。
     *
     * @param info 目标应用程序信息，可为 null
     * @param pm 包管理器实例 [PackageManager]
     * @return 成功解析的应用标签；发生异常或文件不存在时降级返回包名，info 为 null 时返回空字符串
     */
    @JvmStatic
    public fun loadLabelSafe(info: ApplicationInfo?, pm: PackageManager): CharSequence {
        info ?: return ""
        return if (info.publicSourceDir.exists()) {
            info.loadLabel(pm)
        } else info.packageName
    }
}
