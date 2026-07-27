package com.baimsg.database.model

import android.content.pm.ApplicationInfo
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.baimsg.model.AppInfo
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Create by Baimsg on 2023/11/20
 *
 **/
@Entity(tableName = "apps")
public data class AppInfoEntity(
    @PrimaryKey @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(
        name = "package_label"
    ) val packageLabel: String = "",
    val uid: Int = 0,
    @ColumnInfo(name = "user_id") val userId: Int = 0,
    val flags: Int = 0,
    @ColumnInfo(name = "shared_user_id") val sharedUserId: String = "",
    @ColumnInfo(name = "version_name") val versionName: String = "",
    @ColumnInfo(name = "version_code") val versionCode: Long = 0,
    @ColumnInfo(name = "target_sdk_version") val targetSdkVersion: Int = 0,
    @ColumnInfo(name = "cert_name") val certName: String = "",
    @ColumnInfo(name = "cert_algo") val certAlgo: String = "",
    @ColumnInfo(name = "is_installed") val isInstalled: Boolean = false,
    @ColumnInfo(name = "has_activities") val hasActivities: Boolean = false,
    @ColumnInfo(name = "installed_time") val installedTime: Instant = Clock.System.now(),
    @ColumnInfo(name = "last_updated_time") val lastUpdatedTime: Instant = Clock.System.now(),
    @ColumnInfo(name = "last_action_time") val lastActionTime: Instant = Clock.System.now(),
) : BaseEntity {
    override fun getIdentifier(): String = packageName

    public fun isSystemApp(): Boolean = flags and ApplicationInfo.FLAG_SYSTEM != 0

    public fun isDebuggable(): Boolean = flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

}

public fun AppInfo.asEntity(): AppInfoEntity = AppInfoEntity(
    packageName = packageName,
    packageLabel = packageLabel,
    uid = uid,
    userId = userId,
    flags = flags,
    sharedUserId = sharedUserId,
    versionName = versionName,
    versionCode = versionCode,
    targetSdkVersion = targetSdkVersion,
    certName = certName,
    certAlgo = certAlgo,
    hasActivities = hasActivities,
    installedTime = installedTime,
    lastUpdatedTime = lastUpdatedTime,
    lastActionTime = lastActionTime,
)

public fun AppInfoEntity.asAppInfo(hookEnabled: Boolean = false): AppInfo = AppInfo(
    packageName = packageName,
    packageLabel = packageLabel,
    uid = uid,
    userId = userId,
    flags = flags,
    sharedUserId = sharedUserId,
    versionName = versionName,
    versionCode = versionCode,
    targetSdkVersion = targetSdkVersion,
    certName = certName,
    certAlgo = certAlgo,
    hookEnabled = hookEnabled,
    isInstalled = isInstalled,
    hasActivities = hasActivities,
    installedTime = installedTime,
    lastUpdatedTime = lastUpdatedTime,
    lastActionTime = lastActionTime,
)

public fun AppInfo.isSystemApp(): Boolean = flags and ApplicationInfo.FLAG_SYSTEM != 0

public fun AppInfo.isDebuggable(): Boolean = flags and ApplicationInfo.FLAG_DEBUGGABLE != 0