package com.baimsg.domain.interactors

import android.content.pm.PackageInfo
import com.baimsg.common.coroutines.AppCoroutineDispatchers
import com.baimsg.common.ktx.bool.isTrue
import com.baimsg.common.ktx.log.logE
import com.baimsg.android.compat.PackageManagerCompat
import com.baimsg.android.users.Users
import com.baimsg.data.apps.AppDataRepository
import com.baimsg.data.apps.PackInfoCache
import com.baimsg.data.apps.asApp
import com.baimsg.data.user.UserDataSource
import com.baimsg.domain.SubjectInteractor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onCompletion
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

/**
 * Create by Baimsg on 2025/2/26
 *
 */
@Factory
public class InitializedApps(
    @Provided
    private val appDataRepository: AppDataRepository,
    @Provided
    private val preferencesDataStore: UserDataSource,
    @Provided
    private val dispatchers: AppCoroutineDispatchers
) : SubjectInteractor<Unit, InitializedApps.Init>() {

    override fun createObservable(params: Unit): Flow<Init> = flow {
        emit(Init.Uninitialized)
        if (preferencesDataStore.initializedApps.get().isTrue()) {
            emit(Init.Initializing(1f))
        } else {
            appDataRepository.deleteAllApp()
            // 遍历所有用户 id
            Users.getAllUsers().map { it.id }.forEach userIds@{ userId ->
                val packageInfoList: List<PackageInfo> = try {
                    PackageManagerCompat.getInstalledPackages(userId = userId)
                } catch (e: Exception) {
                    logE("Could not retrieve package info list for user $userId", e)
                    return@userIds
                }
                logE("init 2")
                packageInfoList.forEachIndexed packages@{ index, packageInfo ->
                    PackInfoCache[packageInfo.packageName] = packageInfo
                    val app = packageInfo.asApp(fetchFeature = false)
                    emit(Init.Initializing((index + 1) / packageInfoList.size.toFloat()))
                    appDataRepository.insertApp(app)
                }
            }
        }
        preferencesDataStore.initializedApps.set(value = true)
    }
        .onCompletion {
            if (it == null) {
                emit(Init.Success)
            }
        }
        .catch {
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