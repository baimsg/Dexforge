@file:Suppress("unused")

package com.baimsg.android.users

import android.annotation.UserIdInt
import android.content.Context
import android.os.IUserManager
import android.os.Process
import android.os.UserHandle
import android.os.UserHandleHidden
import com.baimsg.common.ktx.log.logD
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid10
import com.baimsg.android.compat.ManifestCompat
import com.baimsg.android.ipc.ProxyBinder
import com.baimsg.android.self.SelfPermissions


/**
 * Create by Baimsg on 2023/12/8
 *
 **/
public object Users {

    private val sUserInfoList: MutableList<UserInfo> = mutableListOf()

    private var sUnprivilegedMode = false

    /**
     * 获取所有用户
     */
    public fun getAllUsers(): List<UserInfo> {
        if (sUserInfoList.isEmpty() || sUnprivilegedMode) {
            val userManager = IUserManager.Stub.asInterface(ProxyBinder.getService(Context.USER_SERVICE))
            if (SelfPermissions.checkSelfOrRemotePermission(ManifestCompat.Permission.MANAGE_USERS) || SelfPermissions.checkSelfOrRemotePermission(
                    ManifestCompat.Permission.CREATE_USERS
                )
            ) {
                if (sUnprivilegedMode) {
                    // 之前在非特权模式下获取了用户信息我们需要再次获取它们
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
                // 在免root模式下尝试其他方法
                logD(
                    "Could not fetch list of users using privileged mode, falling back to no-root check"
                )
                sUserInfoList.addAll(
                    userManager.getProfiles(
                        UserHandleHidden.getUserId(getSelfOrRemoteUid()), false
                    ).map { it.asUserInfo() })
            }
        }

        return sUserInfoList
    }

    public fun getUserHandle(@UserIdInt userId: Int): UserHandle? {
        for ((userHandle, id) in sUserInfoList) {
            if (id == userId) {
                return userHandle
            }
        }
        return null
    }

    public fun getSelfOrRemoteUid(): Int {
        return Process.myUid()
//        return try {
//            LocalServices.getAmService().getUid()
//        } catch (e: RemoteException) {
//            Process.myUid()
//        }
    }
}
