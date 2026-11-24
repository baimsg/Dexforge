package com.baimsg.android.compat

import android.Manifest
import android.annotation.SuppressLint
import android.annotation.UserIdInt
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.IPackageInstaller
import android.content.pm.IPackageManager
import android.content.pm.IPackageManagerN
import android.content.pm.IPackageManagerV37
import android.content.pm.LauncherApps
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
import android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
import android.content.pm.PackageManager.DONT_KILL_APP
import android.content.pm.PackageManager.SYNCHRONOUS
import android.content.pm.ParceledListSlice
import android.content.pm.PermissionInfo
import android.content.pm.ProviderInfo
import android.content.pm.ResolveInfo
import android.content.pm.ServiceInfo
import android.content.pm.SuspendDialogInfo
import android.os.BadParcelableException
import android.os.Build
import android.os.DeadObjectException
import android.os.Parcel
import android.os.Parcelable
import android.os.RemoteException
import android.os.SystemClock
import android.os.UserHandle
import android.os.UserHandleHidden
import android.util.AndroidException
import android.util.Log
import androidx.annotation.IntDef
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import androidx.annotation.WorkerThread
import com.baimsg.android.ipc.ProxyBinder
import com.baimsg.android.self.SelfPermissions
import com.baimsg.android.users.Users
import com.baimsg.android.util.BroadcastUtils
import com.baimsg.android.util.ContextUtils
import com.baimsg.android.util.ExUtils
import misc.utils.VersionCodes
import com.baimsg.android.util.Utils
import dev.rikka.tools.refine.Refine

/**
 * Android 包管理器服务（[IPackageManager]）核心兼容层。
 *
 * 1:1 对标 AppManager 的 [PackageManagerCompat]。
 */
@Suppress("DEPRECATION")
public object PackageManagerCompat {
    public val TAG: String = PackageManagerCompat::class.java.simpleName

    public const val MATCH_STATIC_SHARED_AND_SDK_LIBRARIES: Int = 0x04000000

    @JvmField
    public val GET_SIGNING_CERTIFICATES: Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        PackageManager.GET_SIGNING_CERTIFICATES
    } else {
        @Suppress("DEPRECATION")
        PackageManager.GET_SIGNATURES
    }

    @JvmField
    public val GET_SIGNING_CERTIFICATES_APK: Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        PackageManager.GET_SIGNING_CERTIFICATES
    } else {
        @Suppress("DEPRECATION")
        PackageManager.GET_SIGNATURES
    }

    @JvmField
    public val MATCH_DISABLED_COMPONENTS: Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        PackageManager.MATCH_DISABLED_COMPONENTS
    } else {
        @Suppress("DEPRECATION")
        PackageManager.GET_DISABLED_COMPONENTS
    }

    @JvmField
    public val MATCH_UNINSTALLED_PACKAGES: Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        PackageManager.MATCH_UNINSTALLED_PACKAGES
    } else {
        @Suppress("DEPRECATION")
        PackageManager.GET_UNINSTALLED_PACKAGES
    }

    @JvmField
    public val DEFAULT_FLAG: Int =
        GET_SIGNING_CERTIFICATES or
                PackageManager.GET_ACTIVITIES or
                PackageManager.GET_RECEIVERS or
                PackageManager.GET_PROVIDERS or
                PackageManager.GET_SERVICES or
                PackageManager.GET_META_DATA or
                MATCH_DISABLED_COMPONENTS or
                MATCH_UNINSTALLED_PACKAGES or
                MATCH_STATIC_SHARED_AND_SDK_LIBRARIES

    public const val ICON_FLAG: Int = PackageManager.MATCH_DISABLED_COMPONENTS or PackageManager.MATCH_UNINSTALLED_PACKAGES

    @IntDef(
        value = [
            COMPONENT_ENABLED_STATE_DEFAULT,
            COMPONENT_ENABLED_STATE_ENABLED,
            COMPONENT_ENABLED_STATE_DISABLED,
            COMPONENT_ENABLED_STATE_DISABLED_USER,
            COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED,
        ]
    )
    @Retention(AnnotationRetention.SOURCE)
    public annotation class EnabledState

    @IntDef(
        flag = true,
        value = [
            DONT_KILL_APP,
            SYNCHRONOUS
        ]
    )
    @Retention(AnnotationRetention.SOURCE)
    public annotation class EnabledFlags

    private val NEEDED_FLAGS: Int = MATCH_UNINSTALLED_PACKAGES or MATCH_STATIC_SHARED_AND_SDK_LIBRARIES

    /**
     * 针对多用户环境下包与用户关系的包装类。
     */
    public class UserPackagePair(
        public val packageName: String,
        @UserIdInt public val userId: Int
    ) : Parcelable {
        override fun describeContents(): Int = 0

        override fun writeToParcel(dest: Parcel, flags: Int) {
            dest.writeString(packageName)
            dest.writeInt(userId)
        }

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is UserPackagePair) return false
            return packageName == other.packageName && userId == other.userId
        }

        override fun hashCode(): Int {
            return 31 * packageName.hashCode() + userId
        }

        override fun toString(): String = "($packageName, $userId)"

        public companion object CREATOR : Parcelable.Creator<UserPackagePair> {
            override fun createFromParcel(parcel: Parcel): UserPackagePair {
                return UserPackagePair(parcel.readString().orEmpty(), parcel.readInt())
            }

            override fun newArray(size: Int): Array<UserPackagePair?> = arrayOfNulls(size)
        }
    }

    @WorkerThread
    @JvmOverloads
    @JvmStatic
    public fun getInstalledPackages(flags: Int = DEFAULT_FLAG, @UserIdInt userId: Int): List<PackageInfo> {
        val pm = getPackageManager()
        val refPackages = getInstalledPackagesInternal(pm, flags and NEEDED_FLAGS, userId)
        var packageInfoList = getInstalledPackagesInternal(pm, flags, userId)
        if (packageInfoList.size == refPackages.size) {
            return packageInfoList
        }
        if (packageInfoList.size > refPackages.size) {
            val pkgsFromPkgInfo = HashSet<String>(packageInfoList.size)
            val pkgsFromAppInfo = HashSet<String>(refPackages.size)
            for (info in packageInfoList) pkgsFromPkgInfo.add(info.packageName)
            for (info in refPackages) pkgsFromAppInfo.add(info.packageName)
            pkgsFromPkgInfo.removeAll(pkgsFromAppInfo)
            Log.i(TAG, "Loaded extra packages: $pkgsFromPkgInfo")
            throw IllegalStateException(
                "Retrieved ${packageInfoList.size} packages out of ${refPackages.size} applications which is impossible"
            )
        }
        Log.w(
            TAG,
            "Could not fetch installed packages for user $userId using getInstalledPackages(), using workaround"
        )
        packageInfoList = ArrayList(refPackages.size)
        for (i in refPackages.indices) {
            if (Thread.currentThread().isInterrupted) {
                break
            }
            val packageName = refPackages[i].packageName
            try {
                packageInfoList.add(getPackageInfo(pm, packageName, flags, userId))
            } catch (ex: Exception) {
                Log.e(TAG, "Could not retrieve package info for $packageName and user $userId")
                continue
            }
            if (i % 100 == 0) {
                SystemClock.sleep(300)
            }
        }
        return packageInfoList
    }

    @JvmStatic
    private fun getInstalledPackagesInternal(
        pm: IPackageManager,
        flags: Int,
        @UserIdInt userId: Int
    ): List<PackageInfo> {
        try {
            if (Build.VERSION.SDK_INT >= VersionCodes.CINNAMON_BUN) {
                return Refine.unsafeCast<IPackageManagerV37>(pm)
                    .getInstalledPackages(flags.toLong(), userId)
                    ?.list ?: emptyList()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                return pm.getInstalledPackages(flags.toLong(), userId)?.list ?: emptyList()
            }
            return pm.getInstalledPackages(flags, userId)?.list ?: emptyList()
        } catch (e: RemoteException) {
            return ExUtils.rethrowFromSystemServer(e)
        } catch (e: BadParcelableException) {
            Log.w(TAG, "Could not retrieve all packages for user $userId", e)
            return emptyList()
        }
    }

    @WorkerThread
    @Throws(RemoteException::class)
    @JvmStatic
    public fun getInstalledApplications(flags: Int, @UserIdInt userId: Int): List<ApplicationInfo> {
        return getInstalledApplications(getPackageManager(), flags, userId)
    }

    @SuppressLint("NewApi")
    @WorkerThread
    @Throws(RemoteException::class)
    @JvmStatic
    public fun getInstalledApplications(
        pm: IPackageManager,
        flags: Int,
        @UserIdInt userId: Int
    ): List<ApplicationInfo> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return pm.getInstalledApplications(flags.toLong(), userId)?.list ?: emptyList()
        }
        return pm.getInstalledApplications(flags, userId)?.list ?: emptyList()
    }

    @Throws(RemoteException::class, PackageManager.NameNotFoundException::class)
    @JvmOverloads
    @JvmStatic
    public fun getPackageInfo(packageName: String, flags: Int = DEFAULT_FLAG, @UserIdInt userId: Int): PackageInfo {
        return getPackageInfo(getPackageManager(), packageName, flags, userId)
    }

    @Throws(RemoteException::class, PackageManager.NameNotFoundException::class)
    @JvmStatic
    private fun getPackageInfo(
        pm: IPackageManager,
        packageName: String,
        flags: Int,
        @UserIdInt userId: Int
    ): PackageInfo {
        var info: PackageInfo? = null
        try {
            info = getPackageInfoInternal(pm, packageName, flags, userId)
        } catch (e: DeadObjectException) {
            Log.w(
                TAG,
                "Could not fetch info for package $packageName and user $userId with flags 0x${Integer.toHexString(flags)}, using workaround",
                e
            )
        }
        if (info == null) {
            val strippedFlags = flags and (PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or
                    PackageManager.GET_PROVIDERS or PackageManager.GET_RECEIVERS or PackageManager.GET_PERMISSIONS).inv()
            info = getPackageInfoInternal(pm, packageName, strippedFlags, userId)
            if (info == null) {
                throw PackageManager.NameNotFoundException(
                    "Could not retrieve info for package $packageName with flags 0x${Integer.toHexString(strippedFlags)} for user $userId"
                )
            }
            var activities: Array<ActivityInfo>? = null
            if ((flags and PackageManager.GET_ACTIVITIES) != 0) {
                val newFlags = flags and (PackageManager.GET_SERVICES or PackageManager.GET_PROVIDERS or
                        PackageManager.GET_RECEIVERS or PackageManager.GET_PERMISSIONS).inv()
                val info1 = getPackageInfoInternal(pm, packageName, newFlags, userId)
                if (info1 != null) activities = info1.activities
            }
            var services: Array<ServiceInfo>? = null
            if ((flags and PackageManager.GET_SERVICES) != 0) {
                val newFlags = flags and (PackageManager.GET_ACTIVITIES or PackageManager.GET_PROVIDERS or
                        PackageManager.GET_RECEIVERS or PackageManager.GET_PERMISSIONS).inv()
                val info1 = getPackageInfoInternal(pm, packageName, newFlags, userId)
                if (info1 != null) services = info1.services
            }
            var providers: Array<ProviderInfo>? = null
            if ((flags and PackageManager.GET_PROVIDERS) != 0) {
                val newFlags = flags and (PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or
                        PackageManager.GET_RECEIVERS or PackageManager.GET_PERMISSIONS).inv()
                val info1 = getPackageInfoInternal(pm, packageName, newFlags, userId)
                if (info1 != null) providers = info1.providers
            }
            var receivers: Array<ActivityInfo>? = null
            if ((flags and PackageManager.GET_RECEIVERS) != 0) {
                val newFlags = flags and (PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or
                        PackageManager.GET_PROVIDERS or PackageManager.GET_PERMISSIONS).inv()
                val info1 = getPackageInfoInternal(pm, packageName, newFlags, userId)
                if (info1 != null) receivers = info1.receivers
            }
            var permissions: Array<PermissionInfo>? = null
            if ((flags and PackageManager.GET_PERMISSIONS) != 0) {
                val newFlags = flags and (PackageManager.GET_ACTIVITIES or PackageManager.GET_SERVICES or
                        PackageManager.GET_PROVIDERS or PackageManager.GET_RECEIVERS).inv()
                val info1 = getPackageInfoInternal(pm, packageName, newFlags, userId)
                if (info1 != null) permissions = info1.permissions
            }
            info.activities = activities
            info.services = services
            info.providers = providers
            info.receivers = receivers
            info.permissions = permissions
        }
        return info
    }

    @Throws(RemoteException::class, PackageManager.NameNotFoundException::class)
    @JvmStatic
    public fun getApplicationInfo(packageName: String, flags: Int, @UserIdInt userId: Int): ApplicationInfo {
        val pm = getPackageManager()
        val applicationInfo: ApplicationInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getApplicationInfo(packageName, flags.toLong(), userId)
        } else {
            pm.getApplicationInfo(packageName, flags, userId)
        }
        if (applicationInfo == null) {
            throw PackageManager.NameNotFoundException("Package $packageName not found.")
        }
        return applicationInfo
    }

    @JvmStatic
    public fun getInstallerPackageName(packageName: String, @UserIdInt userId: Int): String? {
        try {
            val installSource = getInstallSourceInfo(packageName, userId)
            return installSource.installingPackageName ?: installSource.initiatingPackageName
        } catch (e: RemoteException) {
            return null
        } catch (e: SecurityException) {
            return null
        }
    }

    @Throws(RemoteException::class)
    @JvmStatic
    public fun getInstallSourceInfo(packageName: String, @UserIdInt userId: Int): InstallSourceInfoCompat {
        val pm = getPackageManager()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return InstallSourceInfoCompat(pm.getInstallSourceInfo(packageName, userId))
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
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

    @JvmStatic
    public fun getLaunchIntentForPackage(packageName: String, @UserIdInt userId: Int): Intent? {
        val context = ContextUtils.getContext()
        if (userId == UserHandleHidden.myUserId()) {
            val pm = context.packageManager
            return if (Utils.isTv(context)) {
                pm.getLeanbackLaunchIntentForPackage(packageName)
            } else {
                pm.getLaunchIntentForPackage(packageName)
            }
        }
        val userHandle: UserHandle = Users.getUserHandle(userId) ?: return null
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps ?: return null
        try {
            if (!launcherApps.isPackageEnabled(packageName, userHandle)) {
                return null
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Could not retrieve enable state of $packageName for user $userHandle", e)
            return null
        }
        val activityInfoList = launcherApps.getActivityList(packageName, userHandle)
        if (activityInfoList.isEmpty()) {
            return null
        }
        val info = activityInfoList[0]
        return Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            .setComponent(info.componentName)
    }

    @SuppressLint("NewApi")
    @Throws(RemoteException::class)
    @JvmStatic
    public fun queryIntentActivities(
        context: Context,
        intent: Intent,
        flags: Int,
        @UserIdInt userId: Int
    ): List<ResolveInfo> {
        val pm = getPackageManager()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val pmN: IPackageManagerN = Refine.unsafeCast(pm)
            val resolveInfoList: ParceledListSlice<ResolveInfo> =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pmN.queryIntentActivities(
                        intent,
                        intent.resolveTypeIfNeeded(context.contentResolver),
                        flags.toLong(),
                        userId
                    )
                } else {
                    pmN.queryIntentActivities(
                        intent,
                        intent.resolveTypeIfNeeded(context.contentResolver),
                        flags,
                        userId
                    )
                }
            resolveInfoList.list
        } else {
            pm.queryIntentActivities(
                intent,
                intent.resolveTypeIfNeeded(context.contentResolver),
                flags,
                userId
            )
        }
    }

    @EnabledState
    @Throws(SecurityException::class, IllegalArgumentException::class)
    @JvmStatic
    public fun getComponentEnabledSetting(componentName: ComponentName, @UserIdInt userId: Int): Int {
        try {
            return getPackageManager().getComponentEnabledSetting(componentName, userId)
        } catch (e: RemoteException) {
            return ExUtils.rethrowFromSystemServer(e)
        }
    }

    @RequiresPermission(value = Manifest.permission.CHANGE_COMPONENT_ENABLED_STATE)
    @Throws(RemoteException::class)
    @JvmStatic
    public fun setComponentEnabledSetting(
        componentName: ComponentName,
        @EnabledState newState: Int,
        @EnabledFlags flags: Int,
        @UserIdInt userId: Int
    ) {
        val pm = getPackageManager()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val callingPackage = SelfPermissions.getCallingPackage(Users.getSelfOrRemoteUid())
            pm.setComponentEnabledSetting(componentName, newState, flags, userId, callingPackage)
        } else {
            pm.setComponentEnabledSetting(componentName, newState, flags, userId)
        }
        if (userId != UserHandleHidden.myUserId()) {
            BroadcastUtils.sendPackageAltered(ContextUtils.getContext(), arrayOf(componentName.packageName))
        }
    }

    @RequiresPermission(value = Manifest.permission.CHANGE_COMPONENT_ENABLED_STATE)
    @Throws(SecurityException::class, IllegalArgumentException::class)
    @JvmStatic
    public fun setApplicationEnabledSetting(
        packageName: String,
        @EnabledState newState: Int,
        @EnabledFlags flags: Int,
        @UserIdInt userId: Int
    ) {
        try {
            getPackageManager().setApplicationEnabledSetting(packageName, newState, flags, userId, null)
            if (userId != UserHandleHidden.myUserId()) {
                BroadcastUtils.sendPackageAltered(ContextUtils.getContext(), arrayOf(packageName))
            }
        } catch (e: RemoteException) {
            ExUtils.rethrowFromSystemServer(e)
        }
    }

    @Throws(SecurityException::class, IllegalArgumentException::class)
    @JvmStatic
    public fun getApplicationEnabledSetting(packageName: String, @UserIdInt userId: Int): Int {
        try {
            return getPackageManager().getApplicationEnabledSetting(packageName, userId)
        } catch (e: RemoteException) {
            return ExUtils.rethrowFromSystemServer(e)
        }
    }

    @RequiresApi(Build.VERSION_CODES.N)
    @RequiresPermission(allOf = ["android.permission.SUSPEND_APPS", ManifestCompat.permission.MANAGE_USERS])
    @Throws(RemoteException::class)
    @JvmStatic
    public fun suspendPackages(packageNames: Array<String>, @UserIdInt userId: Int, suspend: Boolean) {
        val callingPackage = SelfPermissions.getCallingPackage(Users.getSelfOrRemoteUid())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            try {
                getPackageManager().setPackagesSuspendedAsUser(
                    packageNames,
                    suspend,
                    null,
                    null,
                    null,
                    0,
                    callingPackage,
                    0,
                    userId
                )
            } catch (e: NoSuchMethodError) {
                getPackageManager().setPackagesSuspendedAsUser(
                    packageNames,
                    suspend,
                    null,
                    null,
                    null as SuspendDialogInfo?,
                    callingPackage,
                    userId
                )
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getPackageManager().setPackagesSuspendedAsUser(
                packageNames,
                suspend,
                null,
                null,
                null as SuspendDialogInfo?,
                callingPackage,
                userId
            )
        } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.P) {
            getPackageManager().setPackagesSuspendedAsUser(
                packageNames,
                suspend,
                null,
                null,
                null as String?,
                callingPackage,
                userId
            )
        } else {
            getPackageManager().setPackagesSuspendedAsUser(packageNames, suspend, userId)
        }
        if (userId != UserHandleHidden.myUserId()) {
            BroadcastUtils.sendPackageAltered(ContextUtils.getContext(), packageNames)
        }
    }

    @Throws(RemoteException::class)
    @JvmStatic
    public fun isPackageSuspended(packageName: String, @UserIdInt userId: Int): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            return getPackageManager().isPackageSuspendedForUser(packageName, userId)
        }
        return false
    }

    @RequiresPermission(ManifestCompat.permission.MANAGE_USERS)
    @Throws(RemoteException::class)
    @JvmStatic
    public fun hidePackage(packageName: String, @UserIdInt userId: Int, hide: Boolean) {
        if (SelfPermissions.checkSelfOrRemotePermission(ManifestCompat.permission.MANAGE_USERS)) {
            val hidden = getPackageManager().setApplicationHiddenSettingAsUser(packageName, hide, userId)
            if (userId != UserHandleHidden.myUserId()) {
                if (hidden) {
                    if (hide) {
                        BroadcastUtils.sendPackageRemoved(ContextUtils.getContext(), arrayOf(packageName))
                    } else {
                        BroadcastUtils.sendPackageAdded(ContextUtils.getContext(), arrayOf(packageName))
                    }
                }
            }
        } else {
            throw RemoteException("Missing required permission: android.permission.MANAGE_USERS.")
        }
    }

    @Throws(RemoteException::class)
    @JvmStatic
    public fun isPackageHidden(packageName: String, @UserIdInt userId: Int): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val info = getApplicationInfo(
                    packageName,
                    MATCH_STATIC_SHARED_AND_SDK_LIBRARIES,
                    userId
                )
                return ApplicationInfoCompat.isHidden(info)
            } catch (ignore: PackageManager.NameNotFoundException) {
            }
        }
        if (SelfPermissions.checkSelfOrRemotePermission(ManifestCompat.permission.MANAGE_USERS)) {
            return getPackageManager().getApplicationHiddenSettingAsUser(packageName, userId)
        }
        return false
    }

    @RequiresPermission(
        anyOf = [
            Manifest.permission.INSTALL_PACKAGES,
            "com.android.permission.INSTALL_EXISTING_PACKAGES"
        ]
    )
    @Throws(RemoteException::class)
    @JvmStatic
    public fun installExistingPackageAsUser(
        packageName: String,
        @UserIdInt userId: Int,
        installFlags: Int,
        installReason: Int,
        whiteListedPermissions: List<String>?
    ): Int {
        val returnCode: Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getPackageManager().installExistingPackageAsUser(
                packageName,
                userId,
                installFlags,
                installReason,
                whiteListedPermissions
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getPackageManager().installExistingPackageAsUser(packageName, userId, installFlags, installReason)
        } else {
            getPackageManager().installExistingPackageAsUser(packageName, userId)
        }
        if (userId != UserHandleHidden.myUserId()) {
            BroadcastUtils.sendPackageAdded(ContextUtils.getContext(), arrayOf(packageName))
        }
        return returnCode
    }

    @RequiresPermission(ManifestCompat.permission.CLEAR_APP_USER_DATA)
    @Throws(AndroidException::class)
    @JvmStatic
    public fun clearApplicationUserData(pair: UserPackagePair) {
        val pm = getPackageManager()
        val obs = ClearDataObserver()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            try {
                pm.clearApplicationUserData(pair.packageName, obs, pair.userId, false)
            } catch (e: NoSuchMethodError) {
                pm.clearApplicationUserData(pair.packageName, obs, pair.userId)
            }
        } else {
            pm.clearApplicationUserData(pair.packageName, obs, pair.userId)
        }
        obs.waitForFinish()
        if (!obs.isSuccessful()) {
            throw AndroidException("Could not clear data of package $pair")
        }
        BroadcastUtils.sendPackageAltered(ContextUtils.getContext(), arrayOf(pair.packageName))
    }

    @RequiresPermission(ManifestCompat.permission.CLEAR_APP_USER_DATA)
    @JvmStatic
    public fun clearApplicationUserData(packageName: String, @UserIdInt userId: Int): Boolean {
        return try {
            clearApplicationUserData(UserPackagePair(packageName, userId))
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    @RequiresPermission(
        allOf = [
            Manifest.permission.DELETE_CACHE_FILES,
            "android.permission.INTERNAL_DELETE_CACHE_FILES"
        ]
    )
    @Throws(AndroidException::class)
    @JvmStatic
    public fun deleteApplicationCacheFilesAsUser(pair: UserPackagePair) {
        val pm = getPackageManager()
        val obs = ClearDataObserver()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            pm.deleteApplicationCacheFilesAsUser(pair.packageName, pair.userId, obs)
        } else {
            pm.deleteApplicationCacheFiles(pair.packageName, obs)
        }
        obs.waitForFinish()
        if (!obs.isSuccessful()) {
            throw AndroidException("Could not clear cache of package $pair")
        }
        BroadcastUtils.sendPackageAltered(ContextUtils.getContext(), arrayOf(pair.packageName))
    }

    @RequiresPermission(
        allOf = [
            Manifest.permission.DELETE_CACHE_FILES,
            "android.permission.INTERNAL_DELETE_CACHE_FILES"
        ]
    )
    @JvmStatic
    public fun deleteApplicationCacheFilesAsUser(packageName: String, userId: Int): Boolean {
        return try {
            deleteApplicationCacheFilesAsUser(UserPackagePair(packageName, userId))
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    @RequiresPermission(ManifestCompat.permission.FORCE_STOP_PACKAGES)
    @Throws(SecurityException::class)
    @JvmStatic
    public fun forceStopPackage(packageName: String, userId: Int) {
        try {
            ActivityManagerCompat.getActivityManager().forceStopPackage(packageName, userId)
            BroadcastUtils.sendPackageAltered(ContextUtils.getContext(), arrayOf(packageName))
        } catch (e: RemoteException) {
            ExUtils.rethrowFromSystemServer(e)
        }
    }

    @Throws(RemoteException::class)
    @JvmStatic
    public fun getPackageInstaller(): IPackageInstaller {
        return IPackageInstaller.Stub.asInterface(ProxyBinder(getPackageManager().packageInstaller.asBinder()))
    }

    @RequiresPermission(Manifest.permission.CLEAR_APP_CACHE)
    @Throws(RemoteException::class)
    @JvmStatic
    public fun freeStorageAndNotify(
        volumeUuid: String?,
        freeStorageSize: Long,
        @StorageManagerCompat.AllocateFlags storageFlags: Int
    ) {
        val pm: IPackageManager
        val obs = ClearDataObserver()
        if (SelfPermissions.checkSelfPermission(Manifest.permission.CLEAR_APP_CACHE)) {
            pm = getUnprivilegedPackageManager()
        } else if (SelfPermissions.checkSelfOrRemotePermission(Manifest.permission.CLEAR_APP_CACHE)) {
            pm = getPackageManager()
        } else {
            val hasPermission: Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                SelfPermissions.checkSelfOrRemotePermission(ManifestCompat.permission.INTERNAL_DELETE_CACHE_FILES)
            } else {
                SelfPermissions.checkSelfOrRemotePermission(Manifest.permission.DELETE_CACHE_FILES)
            }
            if (!hasPermission) {
                return
            }
            if (!SelfPermissions.checkSelfOrRemotePermission(ManifestCompat.permission.INTERACT_ACROSS_USERS_FULL)) {
                val userId = UserHandleHidden.myUserId()
                for (info in getInstalledApplications(MATCH_STATIC_SHARED_AND_SDK_LIBRARIES, userId)) {
                    deleteApplicationCacheFilesAsUser(info.packageName, userId)
                }
                return
            }
            for (userId in Users.getUsersIds()) {
                for (info in getInstalledApplications(MATCH_STATIC_SHARED_AND_SDK_LIBRARIES, userId)) {
                    deleteApplicationCacheFilesAsUser(info.packageName, userId)
                }
            }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            pm.freeStorageAndNotify(volumeUuid, freeStorageSize, storageFlags, obs)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pm.freeStorageAndNotify(volumeUuid, freeStorageSize, obs)
        } else {
            pm.freeStorageAndNotify(freeStorageSize, obs)
        }
        obs.waitForFinish()
    }

    @SuppressLint("NewApi")
    @Throws(RemoteException::class)
    @JvmStatic
    private fun getPackageInfoInternal(
        pm: IPackageManager,
        packageName: String,
        flags: Int,
        @UserIdInt userId: Int
    ): PackageInfo? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return pm.getPackageInfo(packageName, flags.toLong(), userId)
        }
        return pm.getPackageInfo(packageName, flags, userId)
    }

    @JvmStatic
    public fun getPackageManager(): IPackageManager {
        return IPackageManager.Stub.asInterface(ProxyBinder.getService("package"))
    }

    @JvmStatic
    public fun getUnprivilegedPackageManager(): IPackageManager {
        return IPackageManager.Stub.asInterface(ProxyBinder.getUnprivilegedService("package"))
    }
}
