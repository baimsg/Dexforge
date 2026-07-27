package com.baimsg.ui.tutorial

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid11
import com.baimsg.data.user.UserDataSource
import org.koin.core.annotation.KoinViewModel
import org.koin.core.annotation.Provided

/**
 * Create by Baimsg on 2025/11/15
 *
 */
@KoinViewModel
internal class TutorialViewModel(
    @Provided val userDataSource: UserDataSource
) : ViewModel() {

    private companion object {
        private const val GET_INSTALL_APPS = "com.android.permission.GET_INSTALLED_APPS"
    }


//    @Composable
//    override fun present(): TutorialUiState = providePresenterDefaults {
//        with(uiContext) {
//            val list = TutorialSheet.entries
//            val pageState = rememberPagerState { list.size }
//
//            var batteryOptimizationPermission by remember {
//                mutableStateOf(
//                    application.applicationContext.hasBatteryOptimizationPermission()
//                )
//            }
//
//            var queryAllPackagesPermission by remember {
//                mutableStateOf(
//                    application.applicationContext.hasQueryAllPackagesPermission()
//                )
//            }
//
//            val batteryOptimizationLauncher =
//                rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
//                    batteryOptimizationPermission =
//                        application.applicationContext.hasBatteryOptimizationPermission()
//                }
//
//            val appDetailsSettingsLauncher =
//                rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
//                    queryAllPackagesPermission =
//                        application.applicationContext.hasQueryAllPackagesPermission()
//                }
//
//            val requestInstalledAppsPermission =
//                rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
//                    if (it) {
//                        queryAllPackagesPermission = true
//                    } else {
//                        appDetailsSettingsLauncher.launch(
//                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
//                                data = "package:${application.packageName}".toUri()
//                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
//                            }
//                        )
//                    }
//                }
//
//            val scope = rememberCoroutineScope()
//            LifecycleResumeEffect(Unit) {
//                val job = scope.launch {
//                    delay(1000)
//                    batteryOptimizationPermission =
//                        application.applicationContext.hasBatteryOptimizationPermission()
//                    queryAllPackagesPermission =
//                        application.applicationContext.hasQueryAllPackagesPermission()
//                }
//                onPauseOrDispose {
//                    job.cancel()
//                }
//            }
//
//            EventEffect(eventFlow = eventFlow) { event ->
//                when (event) {
//                    is TutorialUiEvent.OnBack -> pageState.animateScrollToPage(pageState.currentPage - 1)
//
//                    is TutorialUiEvent.OnNextClick -> {
//                        if (pageState.isLastPage) {
//                            event.onComplete()
//                        } else {
//                            pageState.animateScrollToPage(pageState.currentPage + 1)
//                        }
//                    }
//
//                    is TutorialUiEvent.OnSetBatteryOptimization -> {
//                        val intent = Intent(
//                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
//                            "package:${application.packageName}".toUri()
//                        )
//                        batteryOptimizationLauncher.launch(intent)
//                    }
//
//                    is TutorialUiEvent.OnRequestInstalledAppsPermission -> {
//                        requestInstalledAppsPermission.launch(GET_INSTALL_APPS)
//                    }
//                }
//            }
//
//            TutorialUiState(
//                list = list,
//                pageState = pageState,
//                batteryOptimizationPermission = batteryOptimizationPermission,
//                queryAllPackagesPermission = queryAllPackagesPermission,
//            )
//
//        }
//    }

    private fun Context.hasBatteryOptimizationPermission(): Boolean {
        val pm = ContextCompat.getSystemService(
            this,
            PowerManager::class.java
        )
        return pm?.isIgnoringBatteryOptimizations(packageName) == true
    }

    private fun Context.hasQueryAllPackagesPermission(): Boolean {
        return if (isMiuiInstalledApps()) {
            ContextCompat.checkSelfPermission(
                this, GET_INSTALL_APPS
            ) == PackageManager.PERMISSION_GRANTED
        } else if (isAtLeastAndroid11) {
            ContextCompat.checkSelfPermission(
                this, Manifest.permission.QUERY_ALL_PACKAGES
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun Context.isMiuiInstalledApps(): Boolean = runCatching {
        val permissionInfo = packageManager.getPermissionInfo(GET_INSTALL_APPS, 0)
        return permissionInfo != null && permissionInfo.packageName == "com.lbe.security.miui"
    }.getOrDefault(false)

}
