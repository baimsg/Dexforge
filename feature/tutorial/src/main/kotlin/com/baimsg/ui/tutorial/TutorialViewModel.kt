package com.baimsg.ui.tutorial

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid11
import com.baimsg.data.user.UserDataSource
import com.tunjid.mutator.ActionStateMutator
import com.tunjid.mutator.coroutines.actionStateFlowMutator
import com.tunjid.mutator.coroutines.mapLatestToManyMutations
import com.tunjid.mutator.coroutines.mapToManyMutations
import com.tunjid.mutator.coroutines.mapToMutation
import com.tunjid.mutator.coroutines.toMutationStream
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.receiveAsFlow

internal typealias TutorialStateHolder = ActionStateMutator<TutorialAction, StateFlow<TutorialUiState>>

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
public class TutorialViewModel(
    application: Application,
    userDataSource: UserDataSource,
) : ViewModel() {

    private val effectsChannel = Channel<TutorialEffect>(capacity = Channel.BUFFERED)

    internal val effects: Flow<TutorialEffect> = effectsChannel.receiveAsFlow()

    private val stateHolder: TutorialStateHolder = viewModelScope.tutorialStateHolder(
        application = application,
        userDataSource = userDataSource,
        effectSink = { effectsChannel.send(it) },
    )

    internal val state: StateFlow<TutorialUiState> = stateHolder.state

    internal fun accept(action: TutorialAction) {
        stateHolder.accept(action)
    }

    override fun onCleared() {
        effectsChannel.close()
    }
}

private fun CoroutineScope.tutorialStateHolder(
    application: Application,
    userDataSource: UserDataSource,
    effectSink: suspend (TutorialEffect) -> Unit,
): TutorialStateHolder = actionStateFlowMutator(
    initialState = application.tutorialUiState(),
    actionTransform = { actions ->
        actions.toMutationStream(
            keySelector = TutorialAction::key,
        ) {
            when (val action = type()) {
                is TutorialAction.RefreshPermissions -> action.flow.mapToMutation {
                    copy(
                        isIgnoringBatteryOptimizations =
                            application.isIgnoringBatteryOptimizations(),
                        canQueryAllPackages = application.canQueryAllPackages(),
                    )
                }

                is TutorialAction.RequestBatteryOptimization ->
                    action.flow.mapToManyMutations {
                        effectSink(TutorialEffect.OpenBatteryOptimizationSettings)
                    }

                is TutorialAction.RequestInstalledAppsAccess ->
                    action.flow.mapToManyMutations {
                        effectSink(
                            TutorialEffect.RequestInstalledAppsAccess(
                                runtimePermission = application
                                    .installedAppsRuntimePermission(),
                            ),
                        )
                    }

                is TutorialAction.Complete -> action.flow
                    .mapLatestToManyMutations<TutorialAction, TutorialUiState> {
                        emit { copy(isCompleting = true) }
                        userDataSource.doneTutorial.set(true)
                        effectSink(TutorialEffect.Completed)
                    }
                    .catch { throwable ->
                        throwable.printStackTrace()
                        emit { copy(isCompleting = false) }
                        effectSink(TutorialEffect.CompletionFailed)
                    }
            }
        }
    },
)

private const val GET_INSTALLED_APPS_PERMISSION =
    "com.android.permission.GET_INSTALLED_APPS"

private fun Context.tutorialUiState(): TutorialUiState = TutorialUiState(
    isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations(),
    canQueryAllPackages = canQueryAllPackages(),
)

private fun Context.isIgnoringBatteryOptimizations(): Boolean =
    ContextCompat.getSystemService(this, PowerManager::class.java)
        ?.isIgnoringBatteryOptimizations(packageName) == true

private fun Context.canQueryAllPackages(): Boolean = when {
    isMiuiInstalledAppsPermissionAvailable() -> hasPermission(GET_INSTALLED_APPS_PERMISSION)
    isAtLeastAndroid11 -> hasPermission(Manifest.permission.QUERY_ALL_PACKAGES)
    else -> true
}

private fun Context.installedAppsRuntimePermission(): String? =
    GET_INSTALLED_APPS_PERMISSION.takeIf { isMiuiInstalledAppsPermissionAvailable() }

private fun Context.hasPermission(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private fun Context.isMiuiInstalledAppsPermissionAvailable(): Boolean = runCatching {
    packageManager.getPermissionInfo(GET_INSTALLED_APPS_PERMISSION, 0)
        .packageName == "com.lbe.security.miui"
}.getOrDefault(false)
