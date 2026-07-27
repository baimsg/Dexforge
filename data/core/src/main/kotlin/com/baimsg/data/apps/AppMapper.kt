package com.baimsg.data.apps

import android.content.pm.PackageInfo
import android.os.UserHandleHidden
import com.baimsg.android.compat.ApplicationInfoCompat
import com.baimsg.android.pm.getFeatures
import com.baimsg.android.pm.getIssuerAndAlg
import com.baimsg.android.pm.getVersionCode
import com.baimsg.android.model.Features
import com.baimsg.android.pm.getIssuerAndAlg
import com.baimsg.android.util.ContextUtils
import com.baimsg.android.util.FreezeUtils
import com.baimsg.model.AppInfo
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * PackageInfo 转 App
 */
public fun PackageInfo.asApp(fetchFeature: Boolean = true): AppInfo {
    val uid = applicationInfo?.uid ?: 0
    val issuerAndAlgoPair: Pair<String, String> = getIssuerAndAlg()
    return AppInfo(
        packageName = packageName,
        packageLabel = ApplicationInfoCompat.loadLabelSafe(
            applicationInfo, ContextUtils.getContext().packageManager
        ).toString(),
        uid = uid,
        userId = UserHandleHidden.getUserId(uid),
        sharedUserId = sharedUserId ?: "",
        flags = applicationInfo?.flags ?: 0,
        hookEnabled = false,
        isEnabled = !FreezeUtils.isFrozen(applicationInfo),
        isInstalled = ApplicationInfoCompat.isInstalled(applicationInfo),
        installedTime = Instant.fromEpochMilliseconds(firstInstallTime),
        lastUpdatedTime = Instant.fromEpochMilliseconds(lastUpdateTime),
        versionName = versionName ?: "",
        versionCode = getVersionCode(),
        hasActivities = !activities.isNullOrEmpty(),
        targetSdkVersion = applicationInfo?.targetSdkVersion ?: -1,
        certName = issuerAndAlgoPair.first,
        certAlgo = issuerAndAlgoPair.second,
        featureFlags = if (fetchFeature) getFeatures() else Features.NONE,
        lastActionTime = Clock.System.now()
    )
}
