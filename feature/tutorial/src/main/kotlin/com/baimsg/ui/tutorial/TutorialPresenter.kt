package com.baimsg.ui.tutorial

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid11
import com.baimsg.data.user.UserDataSource
import com.baimsg.ui.routing.AppsScreen
import com.baimsg.ui.routing.TutorialEntryPoint
import com.baimsg.ui.routing.TutorialScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import dev.zacsweers.metro.AppScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@CircuitInject(TutorialScreen::class, AppScope::class)
@Composable
public fun TutorialPresenter(
    screen: TutorialScreen,
    application: Application,
    userDataSource: UserDataSource,
    navigator: Navigator,
): TutorialUiState {
    var permissions by remember { mutableStateOf(application.readTutorialPermissions()) }
    var isCompleting by remember { mutableStateOf(false) }
    var showCompletionFailure by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val canComplete = screen.entryPoint == TutorialEntryPoint.SETTINGS ||
            permissions.canQueryAllPackages

    return TutorialUiState(
        isIgnoringBatteryOptimizations = permissions.isIgnoringBatteryOptimizations,
        canQueryAllPackages = permissions.canQueryAllPackages,
        installedAppsRuntimePermission = permissions.installedAppsRuntimePermission,
        canComplete = canComplete,
        isCompleting = isCompleting,
        showCompletionFailure = showCompletionFailure,
    ) { event ->
        when (event) {
            TutorialUiEvent.RefreshPermissions -> {
                permissions = application.readTutorialPermissions()
            }

            TutorialUiEvent.Complete -> {
                if (!isCompleting && canComplete) {
                    isCompleting = true
                    coroutineScope.launch {
                        try {
                            userDataSource.doneTutorial.set(true)
                            when (screen.entryPoint) {
                                TutorialEntryPoint.FIRST_RUN -> navigator.resetRoot(AppsScreen)
                                TutorialEntryPoint.SETTINGS -> navigator.pop()
                            }
                        } catch (cancellation: CancellationException) {
                            throw cancellation
                        } catch (throwable: Throwable) {
                            throwable.printStackTrace()
                            isCompleting = false
                            showCompletionFailure = true
                        }
                    }
                }
            }

            TutorialUiEvent.CompletionFailureShown -> {
                showCompletionFailure = false
            }
        }
    }
}

private data class TutorialPermissions(
    val isIgnoringBatteryOptimizations: Boolean,
    val canQueryAllPackages: Boolean,
    val installedAppsRuntimePermission: String?,
)

private fun Context.readTutorialPermissions(): TutorialPermissions = TutorialPermissions(
    isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations(),
    canQueryAllPackages = canQueryAllPackages(),
    installedAppsRuntimePermission = installedAppsRuntimePermission(),
)

private const val GET_INSTALLED_APPS_PERMISSION =
    "com.android.permission.GET_INSTALLED_APPS"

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
