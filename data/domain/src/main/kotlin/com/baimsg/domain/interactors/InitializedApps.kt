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
import com.baimsg.domain.SubjectInteractor
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onCompletion

/**
 * Create by Baimsg on 2025/2/26
 *
 */
@Inject
public class InitializedApps(
    private val appDataRepository: AppDataRepository,
    private val preferencesDataStore: UserDataSource,
    private val dispatchers: AppCoroutineDispatchers
) : SubjectInteractor<Unit, InitializedApps.Init>() {

    override fun createObservable(params: Unit): Flow<Init> = flow {
        emit(Init.Uninitialized)
        val isInitialized = preferencesDataStore.initializedApps.get().isTrue()
        val hasAppsInDb = if (isInitialized) {
            appDataRepository.getAllApp(loadSettings = false).firstOrNull()?.isNotEmpty() == true
        } else false

        if (isInitialized && hasAppsInDb) {
            emit(Init.Initializing(1f))
        } else {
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
                    emit(Init.Initializing((index + 1) / allPackages.size.toFloat()))
                    appDataRepository.insertApp(app)
                }
                preferencesDataStore.initializedApps.set(value = true)
            } else {
                logE("No packages retrieved during initialization! Keeping initialized=false to allow retry.")
                emit(Init.Error(IllegalStateException("No installed packages could be retrieved")))
            }
        }
    }
        .onCompletion {
            if (it == null) {
                emit(Init.Success)
            }
        }
        .catch {
            logE("Could not initialize apps", it)
            emit(Init.Error(it))
        }
        .distinctUntilChanged()
        .flowOn(dispatchers.io)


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
