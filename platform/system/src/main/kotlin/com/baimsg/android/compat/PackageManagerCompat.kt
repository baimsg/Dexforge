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
 * Create by Baimsg on 2023/12/8
 *
 **/
@Suppress("DEPRECATION")
public object PackageManagerCompat {

    @JvmStatic
    public val MATCH_STATIC_SHARED_AND_SDK_LIBRARIES: Int = 0x04000000

    /**
     * [PackageInfo] 标志：返回与此包关联的签名证书.
     * 每个条目都是一个签名证书，该证书表明包已证明自己有权使用，通常是包已轮换的过去的签名证书.
     */
    @JvmStatic
    public var GET_SIGNING_CERTIFICATES: Int = 0

    /**
     * [PackageInfo] 标志：返回与此包关联的签名证书.
     * 每个条目都是一个签名证书，该证书表明包已证明自己有权使用，通常是包已轮换的过去的签名证书.
     */
    @JvmStatic
    public var GET_SIGNING_CERTIFICATES_APK: Int = 0

    /**
     * [PackageInfo] 标志：在返回的信息中包含已禁用的组件.
     */
    @JvmStatic
    public var MATCH_DISABLED_COMPONENTS: Int = 0

    /**
     * 标记参数用于检索有关具有数据目录的所有应用程序（甚至未安装的应用程序）的一些信息.
     * 如果使用标记 DELETE_KEEP_DATA 删除了应用程序，并且将来有可能被替换或重新安装，则可能导致此状态.
     * 注意：此标记可能会导致返回有关当前安装的应用程序的较少信息.
     * 注意：使用此标记需要 android permission QUERY_ALL_PACKAGES 权限才能查看未安装的软件包.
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

    @IntDef(
        PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
        PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
        PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED
    )
    @Retention(AnnotationRetention.SOURCE)
    public annotation class EnabledState

    @IntDef(
        flag = true, value = [PackageManager.DONT_KILL_APP, PackageManager.SYNCHRONOUS]
    )
    @Retention(AnnotationRetention.SOURCE)
    public annotation class EnabledFlags

    @JvmStatic
    public val NEEDED_FLAGS: Int = MATCH_UNINSTALLED_PACKAGES or MATCH_STATIC_SHARED_AND_SDK_LIBRARIES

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

    @JvmStatic
    public val ICON_FLAG: Int by lazy { MATCH_DISABLED_COMPONENTS }

    /**
     * 获取已经安装的包信息列表
     * @param flags 标签
     * @param userId 用户id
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
     * 通过标准 Android SDK 兜底获取已安装的包列表（分级降低 flags 防止事务过大或权限被拒）。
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
     * 获取已安装的包信息列表
     * @param pm packageManager
     * @param flags 标签
     * @param userHandle 用户id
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
     * 获取已安装的应用程序信息列表
     * @param flags 标签
     * @param userId 用户id
     */
    @WorkerThread
    @JvmStatic
    public fun getInstalledApplications(flags: Int, @UserIdInt userId: Int): List<ApplicationInfo> {
        return getInstalledApplications(getPackageManager(), flags, userId)
    }

    /**
     * 获取已安装的应用程序信息列表
     * @param pm PackageManager
     * @param flags 标签
     * @param userId 用户id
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
     * 获取包信息
     * @param packageName 包名
     * @param flags 标签
     * @param userId 用户id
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
     * 获取包信息
     * @param pm PackageManager
     * @param packageName 包名
     * @param flags 标签
     * @param userId 用户id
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
     * 获取应用程序信息
     * @param packageName 包名
     * @param flags 标签
     * @param userId 用户id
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
     * 获取安装程序包名称
     * @param packageName 包名
     * @param userId 用户id
     */
    @JvmStatic
    public fun getInstallerPackageName(packageName: String, @UserIdInt userId: Int): String? = runCatching {
        getInstallSourceInfo(packageName, userId).let {
            it.installingPackageName ?: it.initiatingPackageName
        }
    }.getOrNull()

    /**
     * 获取安装源信息
     * @param packageName 包名
     * @param userId 用户id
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
     * 获取包信息
     * @param pm PackageManager
     * @param packageName 包名
     * @param flags 标签
     * @param userId 用户id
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
     * 获取包的启动意图
     * @param packageName 包名
     * @param userId 用户id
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
     * 查询意图活动
     * @param context 上下文
     * @param intent 意图
     * @param flags 标签
     * @param userId 用户id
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
     * 获取组件启用设置
     * @param componentName 组件名称
     */
    @EnabledState
    @JvmStatic
    public fun getComponentEnabledSetting(componentName: ComponentName?, @UserIdInt userId: Int): Int {
        return getPackageManager().getComponentEnabledSetting(componentName, userId)
    }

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
     * 获取应用程序启用设置
     * @param packageName 包名
     * @param userId 用户id
     */
    @JvmStatic
    public fun getApplicationEnabledSetting(packageName: String, @UserIdInt userId: Int): Int {
        return getPackageManager().getApplicationEnabledSetting(packageName, userId)

    }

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
     * 包是否已挂起
     * @param packageName 包名
     * @param userId 用户id
     */
    @Throws(RemoteException::class)
    public fun isPackageSuspended(packageName: String, @UserIdInt userId: Int): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            getPackageManager().isPackageSuspendedForUser(packageName, userId)
        } else false
    }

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
     * 以用户身份安装现有包
     * @param packageName 包名
     * @param userId 用户id
     * @param installFlags 安装标签
     * @param installReason 安装原因
     * @param whiteListedPermissions 白名单权限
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

    @RequiresPermission(ManifestCompat.Permission.CLEAR_APP_USER_DATA)
    public suspend fun clearApplicationUserData(packageName: String, @UserIdInt userId: Int): Boolean {
        return runCatching {
            clearApplicationUserData(
                Pair(packageName, userId)
            )
            true
        }.getOrElse { false }
    }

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

    @RequiresPermission(allOf = [Manifest.permission.DELETE_CACHE_FILES, "android.permission.INTERNAL_DELETE_CACHE_FILES"])
    public suspend fun deleteApplicationCacheFilesAsUser(packageName: String, userId: Int): Boolean {
        return runCatching {
            deleteApplicationCacheFilesAsUser(Pair(packageName, userId))
            true
        }.getOrElse { false }
    }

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
     * 获取管理应用程序安装和卸载的接口
     */
    public fun getPackageInstaller(): IPackageInstaller {
        return IPackageInstaller.Stub.asInterface(
            ProxyBinder(getPackageManager().packageInstaller.asBinder())
        )
    }
//
//    @RequiresPermission(Manifest.permission.CLEAR_APP_CACHE)
//    @Throws(RemoteException::class)
//    fun freeStorageAndNotify(
//        volumeUuid: String?,
//        freeStorageSize: Long,
//        @StorageManagerCompat.AllocateFlags storageFlags: Int,
//    ) {
//        val pm: IPackageManager
//        val obs = ClearDataObserver()
//        if (SelfPermissions.checkSelfPermission(Manifest.permission.CLEAR_APP_CACHE)) {
//            // Clear cache using unprivileged method: Special case for Android Lollipop
//            pm = getUnprivilegedPackageManager()
//        } else if (SelfPermissions.checkSelfOrRemotePermission(Manifest.permission.CLEAR_APP_CACHE)) { // Use privileged mode
//            pm = getPackageManager()
//        } else { // Clear one by one
//            // Special case: IPackageManager#freeStorageAndNotify cannot be used before Android Oreo because Shell does
//            // not have the permission android.permission.CLEAR_APP_CACHE
//            val hasPermission: Boolean
//            hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
//                SelfPermissions.checkSelfOrRemotePermission(ManifestCompat.permission.INTERNAL_DELETE_CACHE_FILES)
//            } else SelfPermissions.checkSelfOrRemotePermission(Manifest.permission.DELETE_CACHE_FILES)
//            if (!hasPermission) {
//                // Does not have enough permission
//                return
//            }
//            if (!SelfPermissions.checkSelfOrRemotePermission(ManifestCompat.permission.INTERACT_ACROSS_USERS_FULL)) {
//                val userId = UserHandleHidden.myUserId()
//                for (info in getInstalledApplications(
//                    MATCH_STATIC_SHARED_AND_SDK_LIBRARIES,
//                    userId
//                )) {
//                    deleteApplicationCacheFilesAsUser(
//                        info.packageName,
//                        userId
//                    )
//                }
//                return
//            }
//            for (userId in Users.getUsersIds()) {
//                for (info in getInstalledApplications(
//                    MATCH_STATIC_SHARED_AND_SDK_LIBRARIES,
//                    userId
//                )) {
//                    deleteApplicationCacheFilesAsUser(
//                        info.packageName,
//                        userId
//                    )
//                }
//            }
//            return
//        }
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//            pm.freeStorageAndNotify(volumeUuid, freeStorageSize, storageFlags, obs)
//        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
//            pm.freeStorageAndNotify(volumeUuid, freeStorageSize, obs)
//        } else {
//            pm.freeStorageAndNotify(freeStorageSize, obs)
//        }
//        synchronized(obs) {
//            while (!obs.isCompleted()) {
//                try {
//                    obs.wait(1000)
//                } catch (ignore: InterruptedException) {
//                }
//            }
//        }
//    }

    public fun getPackageManager(): IPackageManager {
        return IPackageManager.Stub.asInterface(ProxyBinder.getService("package"))
    }

    public fun getUnprivilegedPackageManager(): IPackageManager {
        return IPackageManager.Stub.asInterface(ProxyBinder.getUnprivilegedService("package"))
    }

}