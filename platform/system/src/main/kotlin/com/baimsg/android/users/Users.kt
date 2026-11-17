package com.baimsg.android.users

import android.annotation.UserIdInt
import android.content.Context
import android.os.IUserManager
import android.os.Process
import android.os.UserHandle
import android.os.UserHandleHidden
import com.baimsg.android.compat.ManifestCompat
import com.baimsg.android.ipc.LocalServices
import com.baimsg.android.ipc.ProxyBinder
import com.baimsg.android.self.SelfPermissions
import com.baimsg.common.ktx.log.logD
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid10
import java.util.Collections

/**
 * Android 多用户查询与特权 UID 获取工具类（Users Manager）。
 */
public object Users {

    private val sUserInfoList: MutableList<UserInfo> = Collections.synchronizedList(mutableListOf())

    @Volatile
    private var sUnprivilegedMode = false

    /**
     * 获取所有用户列表。
     */
    public fun getAllUsers(): List<UserInfo> {
        synchronized(sUserInfoList) {
            if (sUserInfoList.isEmpty() || sUnprivilegedMode) {
                val userManager = IUserManager.Stub.asInterface(ProxyBinder.getService(Context.USER_SERVICE))
                if (SelfPermissions.checkSelfOrRemotePermission(ManifestCompat.Permission.MANAGE_USERS) ||
                    SelfPermissions.checkSelfOrRemotePermission(ManifestCompat.Permission.CREATE_USERS)
                ) {
                    if (sUnprivilegedMode) {
                        sUnprivilegedMode = false
                        sUserInfoList.clear()
                    }
                    var userInfoList: List<android.content.pm.UserInfo> = emptyList()
                    runCatching {
                        userInfoList = userManager.getUsers(true)
                    }.onFailure {
                        if (isAtLeastAndroid10) {
                            userInfoList = userManager.getUsers(true, true, true)
                        }
                    }
                    sUserInfoList.addAll(userInfoList.map { it.asUserInfo() })
                }
                if (sUserInfoList.isEmpty()) {
                    sUnprivilegedMode = true
                    logD("Could not fetch list of users using privileged mode, falling back to no-root check")
                    sUserInfoList.addAll(
                        userManager.getProfiles(
                            UserHandleHidden.getUserId(getSelfOrRemoteUid()), false
                        ).map { it.asUserInfo() }
                    )
                }
            }
            return sUserInfoList.toList()
        }
    }

    public fun getUserHandle(@UserIdInt userId: Int): UserHandle? {
        synchronized(sUserInfoList) {
            for ((userHandle, id) in sUserInfoList) {
                if (id == userId) {
                    return userHandle
                }
            }
            return null
        }
    }

    /**
     * 获取当前环境的有效 UID：
     * 若已连接特权 [LocalServices]，则返回 Root UID (0)；否则返回应用自身沙箱的 UID。
     */
    public fun getSelfOrRemoteUid(): Int {
        val rootService = LocalServices.getService()
        if (rootService != null) {
            runCatching {
                return rootService.uid
            }
        }
        return runCatching { Process.myUid() }.getOrDefault(0)
    }
}
