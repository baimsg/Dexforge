package com.baimsg.domain.interactors

import android.content.pm.PackageInfo
import com.baimsg.android.compat.PackageManagerCompat
import com.baimsg.android.ipc.LocalServices
import com.baimsg.android.root.RootAccess
import com.baimsg.android.users.Users
import com.baimsg.android.util.ContextUtils
import com.baimsg.common.coroutines.AppCoroutineDispatchers
import com.baimsg.common.ktx.bool.isTrue
import com.baimsg.common.ktx.log.logE
import com.baimsg.data.apps.AppDataRepository
import com.baimsg.data.apps.PackInfoCache
import com.baimsg.data.apps.asApp
import com.baimsg.data.user.UserDataSource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/**
 * Create by Baimsg on 2025/2/26
 *
 */
@Inject
@SingleIn(AppScope::class)
public class InitializedApps(
    private val appDataRepository: AppDataRepository,
    private val preferencesDataStore: UserDataSource,
    dispatchers: AppCoroutineDispatchers,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val _flow = MutableStateFlow<Init>(Init.Uninitialized)
    public val flow: StateFlow<Init> = _flow.asStateFlow()

    private var initJob: Job? = null

    public operator fun invoke(params: Unit = Unit) {
        if (initJob?.isActive == true || _flow.value is Init.Success) {
            return
        }
        initJob = scope.launch {
            try {
                val isInitialized = preferencesDataStore.initializedApps.get().isTrue()
                val hasAppsInDb = isInitialized &&
                    appDataRepository.getAllApp(loadSettings = false).firstOrNull()?.isNotEmpty() == true

                if (isInitialized && hasAppsInDb) {
                    _flow.value = Init.Success
                    return@launch
                }

                _flow.value = Init.Uninitialized
                // 若设备已获得 Root 授权且特权服务尚未连接，尝试预连接特权隧道
                if (RootAccess.isGranted() && !LocalServices.isAlive()) {
                    runCatching {
                        LocalServices.bind(ContextUtils.getContext(), timeoutMs = 2500L)
                    }
                }

                val userIds = Users.getAllUsers().map { it.id }.ifEmpty { listOf(0) }
                val allPackages = mutableListOf<PackageInfo>()
                userIds.forEach userIds@{ userId ->
                    val packageInfoList: List<PackageInfo> = try {
                        PackageManagerCompat.getInstalledPackages(userId = userId)
                    } catch (e: Exception) {
                        logE("Could not retrieve package info list for user $userId", e)
                        return@userIds
                    }
                    allPackages.addAll(packageInfoList)
                }

                if (allPackages.isNotEmpty()) {
                    appDataRepository.deleteAllApp()
                    allPackages.forEachIndexed { index, packageInfo ->
                        PackInfoCache[packageInfo.packageName] = packageInfo
                        val app = packageInfo.asApp()
                        _flow.value = Init.Initializing((index + 1) / allPackages.size.toFloat())
                        appDataRepository.insertApp(app)
                    }
                    preferencesDataStore.initializedApps.set(value = true)
                    _flow.value = Init.Success
                } else {
                    logE("No packages retrieved during initialization! Keeping initialized=false to allow retry.")
                    _flow.value = Init.Error(IllegalStateException("No installed packages could be retrieved"))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                logE("Could not initialize apps", t)
                _flow.value = Init.Error(t)
            }
        }
    }


    public sealed class Init {
        public data class Initializing(
            val progress: Float,
        ) : Init()

        public data class Error(val throwable: Throwable) : Init()

        public data object Success : Init()

        public data object Uninitialized : Init()

        public fun needRefresh(): Boolean = this is Uninitialized
    }

}
