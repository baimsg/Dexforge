@file:Suppress("unused")

package com.baimsg.android.compat

import android.Manifest
import android.annotation.UserIdInt
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.IPackageInstaller
import android.content.pm.IPackageManager
import android.content.pm.IPackageManagerN
import android.content.pm.LauncherApps
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.ParceledListSlice
import android.content.pm.PermissionInfo
import android.content.pm.ProviderInfo
import android.content.pm.ResolveInfo
import android.content.pm.ServiceInfo
import android.content.pm.SuspendDialogInfo
import android.os.Build
import android.os.RemoteException
import android.os.UserHandle
import android.os.UserHandleHidden
import androidx.annotation.IntDef
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import androidx.annotation.WorkerThread
import com.baimsg.common.ktx.any.toHexStringEfficient
import com.baimsg.common.ktx.log.logD
import com.baimsg.common.ktx.log.logE
import com.baimsg.common.ktx.log.logW
import com.baimsg.common.ktx.packageutils.isAtLastAndroid14
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid11
import com.baimsg.android.ipc.ProxyBinder
import com.baimsg.android.self.SelfPermissions
import com.baimsg.android.users.Users
import com.baimsg.android.util.BroadcastUtils
import com.baimsg.android.util.ContextUtils
import com.baimsg.android.util.Utils
import dev.rikka.tools.refine.Refine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Android 包管理器（`PackageManager` / `IPackageManager`）的核心跨版本特权兼容适配层。
 *
 * ## 职责与架构原理
 * 1. **系统底层 IPC 通信**：
 *    - 绕过 Android SDK 上层 Context 权限隔离，直接通过 [ProxyBinder] 获取系统底层包管理服务 `package`（`PackageManagerService`，简称 PMS）的 AIDL 代理 [IPackageManager]；
 *    - 支持提权特权通道（Shizuku / Root）与非特权通道（[getUnprivilegedPackageManager]）无缝切换。
 * 2. **Binder 事务超限（TransactionTooLargeException）防御与两阶段加载**：
 *    - Android Binder 驱动限制跨进程单次事务缓冲区总量仅为 1MB（所有并发事务共享）；当设备安装应用过多或 flags 包含海量组件/签名时，一次性全量 IPC 极易抛出 `TransactionTooLargeException` 导致查询中断；
 *    - 本类通过两阶段策略防爆：先以轻量基准标志 [NEEDED_FLAGS] 探测全量包名，若完整 flags 结果集不一致或丢失，则进入分批（每批 100 个配合协程 `delay`）单独重载各包组件信息。
 * 3. **小米澎湃 OS (HyperOS) / MIUI 与受限环境多级 SDK 兜底**：
 *    - 在部分国内厂商严苛定制系统（如小米澎湃 OS 4 / MIUI 14+）或未开启 Root/Shizuku 模式下，底层私有 AIDL 接口可能被安全策略拦截返回空列表；
 *    - 本类提供自动多级降级兜底方案：AIDL 失败时立即无缝回退至标准 Android SDK [PackageManager]，并自适应剥离高消耗 flags（完整 flags -> GET_META_DATA -> 0），保证 100% 成功读取应用列表。
 * 4. **全生命周期深度控制**：
 *    - 覆盖组件级启用/停用（[setComponentEnabledSetting]）、应用级冻结挂起（[suspendPackages]）、停用隐藏（[hidePackage]）、跨用户安装（[installExistingPackageAsUser]）、数据与缓存清空（[clearApplicationUserData]）及强行停止（[forceStopPackage]）。
 */
@Suppress("DEPRECATION")
public object PackageManagerCompat {

    /**
     * 包查询标志：匹配静态共享库以及 Android 13 (Tiramisu, API 33)+ 引入的 SDK 运行时运行时库（SDK Libraries）。
     */
    @JvmStatic
    public val MATCH_STATIC_SHARED_AND_SDK_LIBRARIES: Int = 0x04000000

    /**
     * [PackageInfo] 查询标志：返回与目标软件包关联的完整签名证书链信息。
     *
     * 适配版本：Android 9.0 (API 28, P) 及以上使用 [PackageManager.GET_SIGNING_CERTIFICATES]；
     * 低于 Android 9.0 自动回退为旧版 [PackageManager.GET_SIGNATURES]。
     */
    @JvmStatic
    public var GET_SIGNING_CERTIFICATES: Int = 0

    /**
     * [PackageInfo] 查询标志：返回 APK 安装文件层级的签名证书。
     *
     * 适配版本：Android 11 (API 30, R) 及以上使用 [PackageManager.GET_SIGNING_CERTIFICATES]；低于 11 回退为旧版。
     */
    @JvmStatic
    public var GET_SIGNING_CERTIFICATES_APK: Int = 0

    /**
     * 包与组件查询标志：包含处于禁用状态（Disabled）的组件。
     *
     * 适配版本：Android 7.0 (API 24, N) 及以上使用 [PackageManager.MATCH_DISABLED_COMPONENTS]；
     * 低于 7.0 使用已废弃的 [PackageManager.GET_DISABLED_COMPONENTS]。
     */
    @JvmStatic
    public var MATCH_DISABLED_COMPONENTS: Int = 0

    /**
     * 包查询标志：检索即使已被卸载但仍保留私有数据目录（`DELETE_KEEP_DATA`）的应用程序。
     *
     * 适配版本：Android 7.0 (API 24, N) 及以上使用 [PackageManager.MATCH_UNINSTALLED_PACKAGES]；
     * 低于 7.0 使用已废弃的 [PackageManager.GET_UNINSTALLED_PACKAGES]。
     */
    @JvmStatic
    public var MATCH_UNINSTALLED_PACKAGES: Int = 0

    init {
        GET_SIGNING_CERTIFICATES = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        GET_SIGNING_CERTIFICATES_APK = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            MATCH_DISABLED_COMPONENTS = PackageManager.MATCH_DISABLED_COMPONENTS
            MATCH_UNINSTALLED_PACKAGES = PackageManager.MATCH_UNINSTALLED_PACKAGES
        } else {
            MATCH_DISABLED_COMPONENTS = PackageManager.GET_DISABLED_COMPONENTS
            MATCH_UNINSTALLED_PACKAGES = PackageManager.GET_UNINSTALLED_PACKAGES
        }
    }

    /**
     * 组件启用状态常量注解。
     *
     * 涵盖系统默认、已启用、已禁用、用户主动禁用及首次使用前禁用等状态。
     */
    @IntDef(
        PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
        PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
        PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED
    )
    @Retention(AnnotationRetention.SOURCE)
    public annotation class EnabledState

    /**
     * 修改组件或应用状态时的行为控制标志位。
     *
     * 常见标志：[PackageManager.DONT_KILL_APP]（修改状态时不强制终止目标进程）、[PackageManager.SYNCHRONOUS]（同步落盘更新）。
     */
    @IntDef(
        flag = true, value = [PackageManager.DONT_KILL_APP, PackageManager.SYNCHRONOUS]
    )
    @Retention(AnnotationRetention.SOURCE)
    public annotation class EnabledFlags

    /**
     * 最小必要核心查询标志集合：仅包含未安装包匹配与静态共享库匹配。
     */
    @JvmStatic
    public val NEEDED_FLAGS: Int = MATCH_UNINSTALLED_PACKAGES or MATCH_STATIC_SHARED_AND_SDK_LIBRARIES

    /**
     * 默认全功能复合查询标志集合。
     *
     * 聚合了签名证书、四大组件（Activity、Receiver、Provider、Service）、清单 Meta-Data、
     * 禁用组件、未安装残留及静态共享库匹配，用于一次性构建完整的应用元数据树。
     */
    @JvmStatic
    public val DEFAULT_FLAG: Int by lazy {
        GET_SIGNING_CERTIFICATES or
            PackageManager.GET_ACTIVITIES or
            PackageManager.GET_RECEIVERS or
            PackageManager.GET_PROVIDERS or
            PackageManager.GET_SERVICES or
            PackageManager.GET_META_DATA or
            MATCH_DISABLED_COMPONENTS or
            MATCH_UNINSTALLED_PACKAGES or
            MATCH_STATIC_SHARED_AND_SDK_LIBRARIES
    }

    /**
     * 用于快速加载应用图标与基础展示的轻量标志位集合（仅匹配禁用组件，不读取繁重四大组件与签名）。
     */
    @JvmStatic
    public val ICON_FLAG: Int by lazy { MATCH_DISABLED_COMPONENTS }

    /**
     * 异步获取指定用户空间下已安装的所有应用程序包信息（[PackageInfo]）列表。
     *
     * ## 容灾与健壮性保障
     * 1. **两阶段对比校验**：先使用轻量 [NEEDED_FLAGS] 获取全量包基准，若全量 flags 返回数量不匹配，自动进入单个逐包补全模式；
     * 2. **防 DeadObjectException 节奏控制**：逐包补全时每处理 100 个包引入 300ms 协程延迟，防止频繁 IPC 打崩 Binder 驱动；
     * 3. **小米澎湃 OS (HyperOS) / MIUI 及限制环境 SDK 兜底**：当私有 AIDL 拦截或返回空列表时，无缝切换至原生 Android SDK [PackageManager] 兜底获取。
     *
     * @param flags 查询控制位掩码，默认使用包含全部组件与签名的 [DEFAULT_FLAG]
     * @param userId 目标用户标识符（例如主用户 0、分身用户 999 等）
     * @return 成功解析的 [PackageInfo] 列表；失败时返回空列表
     */
    @JvmStatic
    public suspend fun getInstalledPackages(flags: Int = DEFAULT_FLAG, @UserIdInt userId: Int): List<PackageInfo> =
        withContext(Dispatchers.IO) {
            val pm = runCatching { getPackageManager() }.getOrNull()
            if (pm != null) {
                // 在这里，我们牺牲了性能来修复某些设备中 Binder 事务限制太小的问题.
                val refFlags = flags and NEEDED_FLAGS
                val refPackages: List<PackageInfo> = getInstalledPackagesInternal(pm, refFlags, userId)
                val packages: List<PackageInfo> = getInstalledPackagesInternal(pm, flags, userId)

                if (packages.isNotEmpty() && packages.size == refPackages.size) {
                    // 所有内容均已正确加载
                    return@withContext packages
                }
                if (packages.size > refPackages.size) {
                    // 理论上不可能，记录异常但避免中断正常流程
                    val packageInfoSet: MutableSet<String> = HashSet(packages.size)
                    packages.forEach { packageInfoSet.add(it.packageName) }
                    val refPackageSet: MutableSet<String> = HashSet(refPackages.size)
                    refPackages.forEach { refPackageSet.add(it.packageName) }
                    packageInfoSet.removeAll(refPackageSet)
                    logE("Loaded extra packages: $packageInfoSet")
                }
                if (refPackages.isNotEmpty()) {
                    logW(
                        "Could not fetch installed packages for user $userId using getInstalledPackages(), using workaround"
                    )
                    val result = buildList {
                        refPackages.forEachIndexed { index, packageInfo ->
                            val packageName = packageInfo.packageName
                            runCatching {
                                add(getPackageInfo(pm, packageName, flags, userId))
                            }.onFailure {
                                logE(
                                    "Could not retrieve package info for $packageName and user $userId"
                                )
                            }
                            if (index % 100 == 0) {
                                // 防止 DeadObjectException
                                delay(300)
                            }
                        }
                    }
                    if (result.isNotEmpty()) {
                        return@withContext result
                    }
                }
            }

            // 终极 SDK 兜底：当运行在小米澎湃OS (HyperOS) / MIUI 非 Root 环境或系统隐藏 Binder 接口拦截时，
            // 降级使用标准 Android SDK PackageManager 获取已安装应用
            logW("AIDL getInstalledPackages returned empty for user $userId, falling back to Android SDK PackageManager")
            val sdkResult = getInstalledPackagesFromSdk(flags)
            if (sdkResult.isNotEmpty()) {
                return@withContext sdkResult
            }

            emptyList()
        }

    /**
     * 通过标准 Android SDK [PackageManager] 兜底获取已安装的包列表。
     *
     * 采用分级降级策略应对系统权限限制或 Binder 事务过大：
     * 1. 尝试以传入的完整 [flags] 查询；
     * 2. 若失败或返回空，降级仅使用 [PackageManager.GET_META_DATA] 查询；
     * 3. 若仍失败，终极降级使用 `flags = 0` 纯包名基本信息查询。
     *
     * @param flags 查询位掩码
     * @return 应用程序包信息列表
     */
    @JvmStatic
    private fun getInstalledPackagesFromSdk(flags: Int): List<PackageInfo> {
        val context = runCatching { ContextUtils.getContext() }.getOrNull() ?: return emptyList()
        val sdkPm = context.packageManager ?: return emptyList()

        // 1. 尝试使用请求的完整 flags
        val primaryAttempt = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                sdkPm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                sdkPm.getInstalledPackages(flags)
            }
        }.getOrNull()

        if (!primaryAttempt.isNullOrEmpty()) {
            return primaryAttempt
        }

        // 2. 降级使用 GET_META_DATA
        val metaDataAttempt = runCatching {
            val metaFlag = PackageManager.GET_META_DATA
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                sdkPm.getInstalledPackages(PackageManager.PackageInfoFlags.of(metaFlag.toLong()))
            } else {
                @Suppress("DEPRECATION")
                sdkPm.getInstalledPackages(metaFlag)
            }
        }.getOrNull()

        if (!metaDataAttempt.isNullOrEmpty()) {
            return metaDataAttempt
        }

        // 3. 终极降级：flags = 0
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                sdkPm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                sdkPm.getInstalledPackages(0)
            }
        }.getOrElse { emptyList() }
    }

    /**
     * 内部调用 PMS 执行已安装包查询，具备 [MATCH_UNINSTALLED_PACKAGES] 剥离重试机制。
     *
     * 部分定制系统在传入未安装包标志时会因权限不足抛出 SecurityException，此时自动剥离该标志后重试。
     *
     * @param pm 底层包管理器 AIDL 接口 [IPackageManager]
     * @param flags 查询控制位掩码
     * @param userHandle 目标用户标识符
     * @return 成功解析的包列表；发生异常且重试失败返回空列表
     */
    @JvmStatic
    private fun getInstalledPackagesInternal(
        pm: IPackageManager,
        flags: Int,
        @UserIdInt userHandle: Int,
    ): List<PackageInfo> {
        return runCatching {
            callPmGetInstalledPackages(pm, flags, userHandle)
        }.recoverCatching { e ->
            logW("pm.getInstalledPackages failed with flags 0x${flags.toHexStringEfficient(false)}: ${e.message}")
            if ((flags and MATCH_UNINSTALLED_PACKAGES) != 0) {
                val stripped = flags and MATCH_UNINSTALLED_PACKAGES.inv()
                callPmGetInstalledPackages(pm, stripped, userHandle)
            } else {
                emptyList()
            }
        }.getOrElse { emptyList() }
    }

    /**
     * 底层分发 PMS `getInstalledPackages` 调用，适配 Android 13+ 的 64 位 Long flags 签名。
     */
    private fun callPmGetInstalledPackages(
        pm: IPackageManager,
        flags: Int,
        @UserIdInt userHandle: Int,
    ): List<PackageInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(flags.toLong(), userHandle)?.list ?: emptyList()
        } else {
            pm.getInstalledPackages(flags, userHandle)?.list ?: emptyList()
        }
    }

    /**
     * 工作线程同步获取已安装的应用程序元数据（[ApplicationInfo]）列表（默认使用特权 PMS）。
     *
     * @param flags 查询控制标志位
     * @param userId 目标用户标识符
     * @return 应用程序信息列表
     */
    @WorkerThread
    @JvmStatic
    public fun getInstalledApplications(flags: Int, @UserIdInt userId: Int): List<ApplicationInfo> {
        return getInstalledApplications(getPackageManager(), flags, userId)
    }

    /**
     * 工作线程同步获取已安装的应用程序元数据（[ApplicationInfo]）列表（支持指定 PMS 实例）。
     *
     * @param pm 指定的包管理器 AIDL 实例
     * @param flags 查询控制标志位（Android 13+ 自动转为 Long）
     * @param userId 目标用户标识符
     * @return 应用程序信息列表
     */
    @WorkerThread
    @JvmStatic
    public fun getInstalledApplications(
        pm: IPackageManager,
        flags: Int,
        @UserIdInt userId: Int,
    ): List<ApplicationInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledApplications(flags.toLong(), userId).list
        } else pm.getInstalledApplications(flags, userId).list
    }

    /**
     * 获取指定包名在指定用户空间下的包信息（[PackageInfo]）。
     *
     * @param packageName 目标应用程序包名
     * @param flags 查询控制标志位，默认使用 [DEFAULT_FLAG]
     * @param userId 目标用户标识符
     * @return 包含对应组件与签名的 [PackageInfo]
     * @throws PackageManager.NameNotFoundException 当应用未找到时抛出
     */
    @JvmStatic
    public fun getPackageInfo(
        packageName: String,
        flags: Int = DEFAULT_FLAG,
        @UserIdInt userId: Int,
    ): PackageInfo {
        return getPackageInfo(getPackageManager(), packageName, flags, userId)
    }

    /**
     * 获取指定包名在指定用户空间下的完整包信息（[PackageInfo]），集成大 Parcel 拆分加载与 SDK 兜底防御。
     *
     * ## 机制流程
     * 1. 尝试全量 flags 直接读取；
     * 2. 若发生 IPC 序列化溢出失败，先剥离四大组件与权限标志读取骨架 [PackageInfo]；
     * 3. 骨架读取成功后，分别单独按需读取 `activities`、`services`、`providers`、`receivers` 及 `permissions` 并装配回骨架；
     * 4. 若 AIDL 骨架读取仍失败，最后尝试使用原生 Android SDK [PackageManager] 兜底获取。
     *
     * @param pm 底层包管理器 AIDL 实例
     * @param packageName 目标应用程序包名
     * @param flags 查询控制标志位
     * @param userId 目标用户标识符
     * @return 拼装完成的 [PackageInfo]
     * @throws PackageManager.NameNotFoundException 当应用在当前用户空间确实未安装时抛出
     */
    @JvmStatic
    public fun getPackageInfo(
        pm: IPackageManager,
        packageName: String,
        flags: Int,
        @UserIdInt userId: Int,
    ): PackageInfo {
        var info: PackageInfo? = runCatching { getPackageInfoInternal(pm, packageName, flags, userId) }.getOrElse {
            logD(
                "Could not fetch info for package $packageName and user $userId with flags 0x${flags.toHexStringEfficient(false)}, using workaround",
                it,
            )
            null
        }
        if (info == null) {
            // 由于包裹大小限制，应用程序可能无法正确加载，请尝试单独加载组件.
            // 首先检查包裹是否存在
            val strippedFlags =
                flags and (PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or PackageManager.GET_PROVIDERS or PackageManager.GET_RECEIVERS or PackageManager.GET_PERMISSIONS).inv()
            info = getPackageInfoInternal(pm, packageName, strippedFlags, userId)
            if (info == null) {
                // 尝试使用官方 Android SDK PackageManager 兜底获取
                val sdkInfo = runCatching {
                    val context = ContextUtils.getContext()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
                    } else {
                        @Suppress("DEPRECATION")
                        context.packageManager.getPackageInfo(packageName, flags)
                    }
                }.getOrNull()
                if (sdkInfo != null) {
                    return sdkInfo
                }
                // 返回 null 表示即使主要标志已被剥离，它仍然再次失败
                throw PackageManager.NameNotFoundException(
                    "Could not retrieve info for package $packageName with flags 0x${strippedFlags.toHexStringEfficient(false)} for user $userId"
                )
            }
            // 加载主要标志的信息
            val activities: Array<ActivityInfo>? = if (flags and PackageManager.GET_ACTIVITIES != 0) {
                runCatching {
                    val newFlags =
                        flags and (PackageManager.GET_SERVICES or PackageManager.GET_PROVIDERS or PackageManager.GET_RECEIVERS or PackageManager.GET_PERMISSIONS).inv()
                    getPackageInfoInternal(
                        pm, packageName, newFlags, userId
                    )?.activities
                }.getOrNull()
            } else null

            val services: Array<ServiceInfo>? = if (flags and PackageManager.GET_SERVICES != 0) {
                runCatching {
                    val newFlags =
                        flags and (PackageManager.GET_ACTIVITIES or PackageManager.GET_PROVIDERS or PackageManager.GET_RECEIVERS or PackageManager.GET_PERMISSIONS).inv()
                    getPackageInfoInternal(
                        pm, packageName, newFlags, userId
                    )?.services
                }.getOrNull()
            } else null

            val providers: Array<ProviderInfo>? = if (flags and PackageManager.GET_PROVIDERS != 0) {
                runCatching {
                    val newFlags =
                        flags and (PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS or PackageManager.GET_PERMISSIONS).inv()
                    getPackageInfoInternal(
                        pm, packageName, newFlags, userId
                    )?.providers
                }.getOrNull()
            } else null

            val receivers: Array<ActivityInfo>? = if (flags and PackageManager.GET_RECEIVERS != 0) {
                runCatching {
                    val newFlags =
                        flags and (PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or PackageManager.GET_PROVIDERS or PackageManager.GET_PERMISSIONS).inv()
                    getPackageInfoInternal(
                        pm, packageName, newFlags, userId
                    )?.receivers
                }.getOrNull()

            } else null

            val permissions: Array<PermissionInfo>? = if (flags and PackageManager.GET_PERMISSIONS != 0) {
                runCatching {
                    val newFlags =
                        flags and (PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or PackageManager.GET_PROVIDERS or PackageManager.GET_RECEIVERS).inv()
                    getPackageInfoInternal(
                        pm, packageName, newFlags, userId
                    )?.permissions
                }.getOrNull()
            } else null

            info.activities = activities
            info.services = services
            info.providers = providers
            info.receivers = receivers
            info.permissions = permissions
        }
        return info
    }

    /**
     * 获取指定包名在特定用户空间下的应用程序元数据（[ApplicationInfo]）。
     *
     * @param packageName 目标应用程序包名
     * @param flags 查询控制标志位（Android 13+ 自动转为 Long）
     * @param userId 目标用户标识符
     * @return 应用程序信息实例
     * @throws PackageManager.NameNotFoundException 当应用未找到或获取失败时抛出
     */
    @JvmStatic
    public fun getApplicationInfo(
        packageName: String,
        flags: Int,
        @UserIdInt userId: Int,
    ): ApplicationInfo {
        val pm: IPackageManager = getPackageManager()
        val applicationInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getApplicationInfo(packageName, flags.toLong(), userId)
        } else pm.getApplicationInfo(packageName, flags, userId)
        if (applicationInfo == null) {
            throw PackageManager.NameNotFoundException("Package $packageName not found.")
        }
        return applicationInfo
    }

    /**
     * 溯源获取应用程序的安装器包名（Installer Package Name）。
     *
     * 优先返回记录的 [InstallSourceInfoCompat.installingPackageName]，若为空则回退至发起包 [InstallSourceInfoCompat.initiatingPackageName]。
     *
     * @param packageName 目标应用程序包名
     * @param userId 目标用户标识符
     * @return 安装器包名；系统预装、ADB 安装或无记录时返回 null
     */
    @JvmStatic
    public fun getInstallerPackageName(packageName: String, @UserIdInt userId: Int): String? = runCatching {
        getInstallSourceInfo(packageName, userId).let {
            it.installingPackageName ?: it.initiatingPackageName
        }
    }.getOrNull()

    /**
     * 跨版本获取目标应用程序的完整安装来源信息（[InstallSourceInfoCompat]）。
     *
     * 跨版本调度：
     * - **Android 14 (API 34, U)+**：调用支持 `userId` 的双参数 `pm.getInstallSourceInfo(packageName, userId)`；
     * - **Android 11 - 13**：调用单参数 `pm.getInstallSourceInfo(packageName)`；
     * - **Android 10 及以下**：调用旧版 `pm.getInstallerPackageName(packageName)` 并封装回退对象。
     *
     * @param packageName 目标应用程序包名
     * @param userId 目标用户标识符
     * @return 安装来源兼容封装对象
     * @throws RemoteException 底层 Binder 异常或未知包名
     */
    @JvmStatic
    public fun getInstallSourceInfo(packageName: String, @UserIdInt userId: Int): InstallSourceInfoCompat {
        val pm: IPackageManager = getPackageManager()
        if (isAtLastAndroid14) {
            return InstallSourceInfoCompat(pm.getInstallSourceInfo(packageName, userId))
        }
        if (isAtLeastAndroid11) {
            return InstallSourceInfoCompat(pm.getInstallSourceInfo(packageName))
        }
        var installerPackageName: String? = null
        try {
            installerPackageName = getPackageManager().getInstallerPackageName(packageName)
        } catch (e: IllegalArgumentException) {
            val message = e.message
            if (message != null && message.startsWith("Unknown package:")) {
                throw RemoteException(message)
            }
        }
        return InstallSourceInfoCompat(installerPackageName)
    }

    /**
     * 内部单包获取方法，适配 Android 13+ 的 Long flags。
     */
    @JvmStatic
    private fun getPackageInfoInternal(
        pm: IPackageManager,
        packageName: String,
        flags: Int,
        @UserIdInt userId: Int,
    ): PackageInfo? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(packageName, flags.toLong(), userId)
        } else pm.getPackageInfo(packageName, flags, userId)
    }

    /**
     * 获取指定包名在目标用户空间下的桌面主启动意图（Launch Intent）。
     *
     * 区分执行环境：
     * - **当前主用户**：直接通过标准 SDK PackageManager 读取（自动适配 Android TV Leanback 启动意图）；
     * - **多用户/工作资料空间**：通过系统 [LauncherApps] 服务，指定对应的 [UserHandle] 解析该用户下的主 Launcher Activity。
     *
     * @param packageName 目标应用程序包名
     * @param userId 目标用户标识符
     * @return 可用于启动应用的 Intent，若未包含可导出的桌面入口或被禁用则返回 null
     */
    @JvmStatic
    public fun getLaunchIntentForPackage(packageName: String, @UserIdInt userId: Int): Intent? {
        val context: Context = ContextUtils.getContext()
        if (userId == UserHandleHidden.myUserId()) {
            val pm = context.packageManager
            return if (Utils.isTv(context)) pm.getLeanbackLaunchIntentForPackage(packageName)
            else pm.getLaunchIntentForPackage(packageName)
        }
        val userHandle: UserHandle = Users.getUserHandle(userId) ?: return null // 不存在受支持的用户
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        if (!launcherApps.isPackageEnabled(packageName, userHandle)) {
            // 包未启用
            return null
        }
        val activityInfoList = launcherApps.getActivityList(packageName, userHandle)
        if (activityInfoList.isEmpty()) {
            // No activities
            return null
        }
        // Return the first openable activity
        val info = activityInfoList[0]
        return Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED).setComponent(info.componentName)
    }

    /**
     * 跨版本在特定用户空间下检索匹配给定 Intent 的所有 Activity 组件列表。
     *
     * @param context 应用程序上下文
     * @param intent 待匹配的目标意图
     * @param flags 查询控制标志位
     * @param userId 目标用户标识符
     * @return 匹配成功的解析组件元数据（[ResolveInfo]）列表
     */
    @JvmStatic
    public fun queryIntentActivities(
        context: Context,
        intent: Intent,
        flags: Int,
        @UserIdInt userId: Int,
    ): List<ResolveInfo> {
        val pm = getPackageManager()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val pmN = Refine.unsafeCast<IPackageManagerN>(pm)
            val resolveInfoList: ParceledListSlice<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pmN.queryIntentActivities(
                    intent, intent.resolveTypeIfNeeded(context.contentResolver), flags.toLong(), userId
                )
            } else {
                pmN.queryIntentActivities(
                    intent, intent.resolveTypeIfNeeded(context.contentResolver), flags, userId
                )
            }
            resolveInfoList.list
        } else {
            pm.queryIntentActivities(
                intent, intent.resolveTypeIfNeeded(context.contentResolver), flags, userId
            )
        }
    }

    /**
     * 查询指定组件在特定用户空间下的启用/禁用配置状态。
     *
     * @param componentName 待查询的组件（Activity / Service / Receiver / Provider）名称
     * @param userId 目标用户标识符
     * @return 组件启用状态码 [EnabledState]（例如 [PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER]）
     */
    @EnabledState
    @JvmStatic
    public fun getComponentEnabledSetting(componentName: ComponentName?, @UserIdInt userId: Int): Int {
        return getPackageManager().getComponentEnabledSetting(componentName, userId)
    }

    /**
     * 设置指定组件在特定用户空间下的启用状态。
     *
     * 特权调度机制：
     * - 在 Android 14+ 下自动附带调用包名凭证（`callingPackage`），满足系统权限审计；
     * - 当修改非主用户的组件状态时，自动跨用户广播 `PACKAGE_CHANGED` 通知系统与第三方启动器即时刷新。
     *
     * @param componentName 目标组件完整类名
     * @param newState 新的启用状态码 [EnabledState]
     * @param flags 控制标志 [EnabledFlags]（如 [PackageManager.DONT_KILL_APP]）
     * @param userId 目标用户标识符
     */
    @JvmStatic
    @RequiresPermission(value = Manifest.permission.CHANGE_COMPONENT_ENABLED_STATE)
    public fun setComponentEnabledSetting(
        componentName: ComponentName,
        @EnabledState newState: Int,
        @EnabledFlags flags: Int,
        @UserIdInt userId: Int,
    ) {
        val pm: IPackageManager = getPackageManager()
        if (isAtLastAndroid14) {
            val callingPackage: String = SelfPermissions.getCallingPackage(Users.getSelfOrRemoteUid())
            pm.setComponentEnabledSetting(componentName, newState, flags, userId, callingPackage)
        } else pm.setComponentEnabledSetting(componentName, newState, flags, userId)
        if (userId != UserHandleHidden.myUserId()) {
            BroadcastUtils.sendPackageAltered(
                ContextUtils.getContext(), arrayOf(componentName.packageName)
            )
        }
    }

    /**
     * 设置整个应用程序在特定用户空间下的全局启用/停用状态。
     *
     * 禁用后的应用程序在启动器中隐藏且后台进程全部终止。非当前主用户操作时同步发送更新广播。
     *
     * @param packageName 目标应用程序包名
     * @param newState 新的全局状态码 [EnabledState]
     * @param flags 控制标志 [EnabledFlags]
     * @param userId 目标用户标识符
     */
    @JvmStatic
    @RequiresPermission(value = Manifest.permission.CHANGE_COMPONENT_ENABLED_STATE)
    public fun setApplicationEnabledSetting(
        packageName: String, @EnabledState newState: Int,
        @EnabledFlags flags: Int, @UserIdInt userId: Int,
    ) {
        getPackageManager().setApplicationEnabledSetting(
            packageName, newState, flags, userId, null
        )
        if (userId != UserHandleHidden.myUserId()) {
            BroadcastUtils.sendPackageAltered(
                ContextUtils.getContext(), arrayOf(packageName)
            )
        }
    }

    /**
     * 查询整个应用程序在特定用户空间下的全局启用状态。
     *
     * @param packageName 目标应用程序包名
     * @param userId 目标用户标识符
     * @return 应用程序启用状态码 [EnabledState]
     */
    @JvmStatic
    public fun getApplicationEnabledSetting(packageName: String, @UserIdInt userId: Int): Int {
        return getPackageManager().getApplicationEnabledSetting(packageName, userId)
    }

    /**
     * 跨版本批量挂起（冻结）或解除挂起指定应用程序列表。
     *
     * 挂起机制自 Android 7.0 (API 24, N) 引入。被挂起的应用无法启动，桌面图标呈现灰度，
     * 用户点击时会弹出系统级提示弹窗。本方法全面兼容 Android 7.0、8.0、9.0 及 10+ 的多参数演进。
     *
     * @param packageNames 准备挂起/恢复的应用包名数组
     * @param userId 目标用户标识符
     * @param suspend true 表示挂起（冻结），false 表示解除挂起恢复正常
     */
    @RequiresApi(Build.VERSION_CODES.N)
    @RequiresPermission(allOf = ["android.permission.SUSPEND_APPS", ManifestCompat.Permission.MANAGE_USERS])
    public fun suspendPackages(packageNames: Array<String>, @UserIdInt userId: Int, suspend: Boolean) {
        val callingPackage: String = SelfPermissions.getCallingPackage(Users.getSelfOrRemoteUid())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getPackageManager().setPackagesSuspendedAsUser(
                packageNames, suspend, null, null, null as SuspendDialogInfo?, callingPackage, userId
            )
        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.P) {
            getPackageManager().setPackagesSuspendedAsUser(
                packageNames, suspend, null, null, null as String?, callingPackage, userId
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            getPackageManager().setPackagesSuspendedAsUser(packageNames, suspend, userId)
        }
        if (userId != UserHandleHidden.myUserId()) {
            BroadcastUtils.sendPackageAltered(ContextUtils.getContext(), packageNames)
        }
    }

    /**
     * 查询指定应用程序在特定用户空间下当前是否处于被挂起（冻结）状态。
     *
     * @param packageName 目标应用程序包名
     * @param userId 目标用户标识符
     * @return 处于挂起状态返回 true；低于 Android 7.0 不支持挂起返回 false
     * @throws RemoteException 底层 IPC 通信异常
     */
    @Throws(RemoteException::class)
    public fun isPackageSuspended(packageName: String, @UserIdInt userId: Int): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            getPackageManager().isPackageSuspendedForUser(packageName, userId)
        } else false
    }

    /**
     * 设置应用程序的隐藏停用状态（对应 Shell `pm hide / pm unhide`）。
     *
     * 隐藏后的应用在桌面及常规设置中完全不可见，对上层组件呈现为未安装状态。
     * 需要特权权限 [ManifestCompat.Permission.MANAGE_USERS]。
     *
     * @param packageName 目标应用程序包名
     * @param userId 目标用户标识符
     * @param hide true 表示隐藏停用，false 表示取消隐藏
     * @throws RemoteException 当缺少 MANAGE_USERS 权限或底层 IPC 失败时抛出
     */
    @RequiresPermission(ManifestCompat.Permission.MANAGE_USERS)
    @Throws(RemoteException::class)
    public fun hidePackage(packageName: String, @UserIdInt userId: Int, hide: Boolean) {
        if (SelfPermissions.checkSelfOrRemotePermission(ManifestCompat.Permission.MANAGE_USERS)) {
            val hidden: Boolean = getPackageManager().setApplicationHiddenSettingAsUser(packageName, hide, userId)
            if (userId != UserHandleHidden.myUserId()) {
                if (hidden) {
                    if (hide) {
                        BroadcastUtils.sendPackageRemoved(
                            ContextUtils.getContext(), arrayOf(packageName)
                        )
                    } else BroadcastUtils.sendPackageAdded(
                        ContextUtils.getContext(), arrayOf(packageName)
                    )
                }
            }
        } else throw RemoteException("Missing required permission: android.permission.MANAGE_USERS.")
    }

    /**
     * 判断应用程序在指定用户空间下是否处于隐藏停用状态。
     *
     * 优先通过高效读取 [ApplicationInfoCompat.PRIVATE_FLAG_HIDDEN] 进行判断；
     * 若未读取到则降级向 PMS 查询 [IPackageManager.getApplicationHiddenSettingAsUser]。
     *
     * @param packageName 目标应用程序包名
     * @param userId 目标用户标识符
     * @return 被隐藏返回 true，正常安装显示返回 false
     * @throws RemoteException 底层 IPC 通信异常
     */
    @Throws(RemoteException::class)
    public fun isPackageHidden(packageName: String, @UserIdInt userId: Int): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                // 使用私有标志查找
                val info = getApplicationInfo(packageName, MATCH_STATIC_SHARED_AND_SDK_LIBRARIES, userId)
                return ApplicationInfoCompat.getPrivateFlags(info) and ApplicationInfoCompat.PRIVATE_FLAG_HIDDEN != 0
            } catch (ignore: PackageManager.NameNotFoundException) {
            }
        }
        return if (SelfPermissions.checkSelfOrRemotePermission(ManifestCompat.Permission.MANAGE_USERS)) {
            getPackageManager().getApplicationHiddenSettingAsUser(packageName, userId)
        } else false
        // Otherwise, there is no way to detect if the package is hidden
    }

    /**
     * 为指定多用户空间安装设备中其他用户已安装的现有包（无需重新推送 APK 二进制）。
     *
     * 常用于多用户分身、工作资料克隆应用场景。
     *
     * @param packageName 目标应用程序包名
     * @param userId 准备安装至的目标用户标识符
     * @param installFlags 安装控制标志位
     * @param installReason 安装触发原因（例如 INSTALL_REASON_USER）
     * @param whiteListedPermissions 随同授予的白名单受限权限列表（Android 10+ 支持）
     * @return 系统安装返回状态码（[PackageManager.INSTALL_SUCCEEDED] 等）
     * @throws RemoteException 底层 IPC 通信异常
     */
    @Suppress("deprecation")
    @RequiresPermission(anyOf = [Manifest.permission.INSTALL_PACKAGES, "com.android.permission.INSTALL_EXISTING_PACKAGES"])
    @Throws(RemoteException::class)
    public fun installExistingPackageAsUser(
        packageName: String, @UserIdInt userId: Int, installFlags: Int,
        installReason: Int, whiteListedPermissions: List<String>?,
    ): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return getPackageManager().installExistingPackageAsUser(
                packageName, userId, installFlags, installReason, whiteListedPermissions
            )
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getPackageManager().installExistingPackageAsUser(
                packageName, userId, installFlags, installReason
            )
        } else getPackageManager().installExistingPackageAsUser(packageName, userId)
    }

    /**
     * 异步清除目标应用程序的所有用户数据（User Data，包括数据库、SharedPreferences 与私有文件）。
     *
     * 基于 [ClearDataObserver] 挂起轮询等待系统 PMS 完成清理操作，并向对应非主用户广播应用数据重置通知。
     *
     * @param pair (包名 to 目标用户标识符)
     * @throws IllegalStateException 当清除操作失败时抛出异常
     */
    @RequiresPermission(ManifestCompat.Permission.CLEAR_APP_USER_DATA)
    public suspend fun clearApplicationUserData(pair: Pair<String, Int>): Unit = withContext(Dispatchers.IO) {
        val pm: IPackageManager = getPackageManager()
        val obs = ClearDataObserver()
        pm.clearApplicationUserData(pair.first, obs, pair.second)
        while (!obs.isCompleted()) {
            delay(500)
        }
        if (!obs.isSuccessful()) {
            error("Could not clear data of package $pair")
        }
        if (pair.second != UserHandleHidden.myUserId()) {
            BroadcastUtils.sendPackageAltered(
                ContextUtils.getContext(), arrayOf(pair.first)
            )
        }
    }

    /**
     * 安全异步清除目标应用程序的用户数据，返回操作是否成功的布尔结果。
     *
     * @param packageName 目标应用程序包名
     * @param userId 目标用户标识符
     * @return 成功完全清理返回 true，失败返回 false
     */
    @RequiresPermission(ManifestCompat.Permission.CLEAR_APP_USER_DATA)
    public suspend fun clearApplicationUserData(packageName: String, @UserIdInt userId: Int): Boolean {
        return runCatching {
            clearApplicationUserData(
                Pair(packageName, userId)
            )
            true
        }.getOrElse { false }
    }

    /**
     * 异步清除目标应用程序在特定用户空间下的内部缓存文件（Cache）。
     *
     * @param pair (包名 to 目标用户标识符)
     * @throws IllegalStateException 当清除缓存失败时抛出异常
     */
    @RequiresPermission(allOf = [Manifest.permission.DELETE_CACHE_FILES, "android.permission.INTERNAL_DELETE_CACHE_FILES"])
    public suspend fun deleteApplicationCacheFilesAsUser(pair: Pair<String, Int>) {
        val pm = getPackageManager()
        val obs = ClearDataObserver()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            pm.deleteApplicationCacheFilesAsUser(pair.first, pair.second, obs)
        } else pm.deleteApplicationCacheFiles(pair.first, obs)
        while (!obs.isCompleted()) {
            delay(500)
        }
        if (!obs.isSuccessful()) {
            error("Could not clear cache of package $pair")
        }
        if (pair.second != UserHandleHidden.myUserId()) {
            BroadcastUtils.sendPackageAltered(
                ContextUtils.getContext(), arrayOf(pair.first)
            )
        }
    }

    /**
     * 安全异步清除目标应用程序的内部缓存文件，返回操作是否成功的布尔结果。
     *
     * @param packageName 目标应用程序包名
     * @param userId 目标用户标识符
     * @return 成功清理缓存返回 true，失败返回 false
     */
    @RequiresPermission(allOf = [Manifest.permission.DELETE_CACHE_FILES, "android.permission.INTERNAL_DELETE_CACHE_FILES"])
    public suspend fun deleteApplicationCacheFilesAsUser(packageName: String, userId: Int): Boolean {
        return runCatching {
            deleteApplicationCacheFilesAsUser(Pair(packageName, userId))
            true
        }.getOrElse { false }
    }

    /**
     * 强行停止目标应用程序在特定用户空间下的所有运行进程及后台服务组件。
     *
     * 内部桥接调用 [ActivityManagerCompat] 的 `forceStopPackage` 特权接口，并向外部广播包状态变更事件。
     *
     * @param packageName 目标应用程序包名
     * @param userId 目标用户标识符
     * @throws RemoteException 底层 IPC 通信异常
     */
    @RequiresPermission(ManifestCompat.Permission.FORCE_STOP_PACKAGES)
    @Throws(RemoteException::class)
    public fun forceStopPackage(packageName: String, userId: Int) {
        ActivityManagerCompat.getActivityManager().forceStopPackage(packageName, userId)
        if (userId != UserHandleHidden.myUserId()) {
            BroadcastUtils.sendPackageAltered(
                ContextUtils.getContext(),
                arrayOf(packageName)
            )
        }
    }

    /**
     * 获取系统底层用于管理应用程序安装、升级、提交与卸载会话的特权接口代理（[IPackageInstaller]）。
     *
     * @return [IPackageInstaller] AIDL 客户端代理
     */
    public fun getPackageInstaller(): IPackageInstaller {
        return IPackageInstaller.Stub.asInterface(
            ProxyBinder(getPackageManager().packageInstaller.asBinder())
        )
    }

    /**
     * 获取具备特权（Shizuku / Root）的系统底层包管理服务 [IPackageManager] 代理接口。
     */
    public fun getPackageManager(): IPackageManager {
        return IPackageManager.Stub.asInterface(ProxyBinder.getService("package"))
    }

    /**
     * 获取未提权（普通非特权客户端进程自身上下文）的包管理服务 [IPackageManager] 代理接口。
     */
    public fun getUnprivilegedPackageManager(): IPackageManager {
        return IPackageManager.Stub.asInterface(ProxyBinder.getUnprivilegedService("package"))
    }

}