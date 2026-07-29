package com.baimsg.ui.tutorial.strings

import com.baimsg.common.strings.Lang
import com.baimsg.common.strings.Strings
import com.baimsg.common.strings.StringsBindings

/**
 * Create by Baimsg on 2025/11/17
 *
 */
internal sealed class TutorialStrings : Strings<TutorialStrings>(Bindings) {
    object ProductName : TutorialStrings()
    object WelcomeTitle : TutorialStrings()
    object WelcomeMessage : TutorialStrings()
    object BatteryOptimizationTitle : TutorialStrings()
    object BatteryOptimizationMessage : TutorialStrings()
    object InstalledAppsTitle : TutorialStrings()
    object InstalledAppsMessage : TutorialStrings()
    object PermissionGranted : TutorialStrings()
    object OpenSettings : TutorialStrings()
    object GrantPermission : TutorialStrings()
    object CompletionFailed : TutorialStrings()
    object Next : TutorialStrings()
    object Done : TutorialStrings()

    private object Bindings : StringsBindings<TutorialStrings>(
        Lang.SIMPLIFIED_CHINESE to { item, _ ->
            when (item) {
                ProductName -> "Dexforge"
                WelcomeTitle -> "欢迎使用"
                WelcomeMessage -> "完成几项必要设置后，即可开始查看和管理设备上的应用。"
                BatteryOptimizationTitle -> "保持应用在后台运行"
                BatteryOptimizationMessage ->
                    "为了让后台任务持续工作，请允许 Dexforge 忽略系统的电池优化。"
                InstalledAppsTitle -> "访问应用列表"
                InstalledAppsMessage ->
                    "为了展示和管理设备上的应用，需要授予应用列表访问权限。"
                PermissionGranted -> "已完成"
                OpenSettings -> "前往设置"
                GrantPermission -> "授予权限"
                CompletionFailed -> "保存教程状态失败，请重试。"
                Next -> "下一步"
                Done -> "完成"
            }
        },
        Lang.TRADITIONAL_CHINESE to { item, _ ->
            when (item) {
                ProductName -> "Dexforge"
                WelcomeTitle -> "歡迎使用"
                WelcomeMessage -> "完成幾項必要設定後，即可開始查看和管理裝置上的應用程式。"
                BatteryOptimizationTitle -> "讓應用程式在背景持續運作"
                BatteryOptimizationMessage ->
                    "為了讓背景工作持續執行，請允許 Dexforge 忽略系統的電池最佳化。"
                InstalledAppsTitle -> "存取應用程式清單"
                InstalledAppsMessage ->
                    "為了顯示和管理裝置上的應用程式，需要授予清單存取權限。"
                PermissionGranted -> "已完成"
                OpenSettings -> "前往設定"
                GrantPermission -> "授予權限"
                CompletionFailed -> "儲存教學狀態失敗，請重試。"
                Next -> "下一步"
                Done -> "完成"
            }
        },
        Lang.ENGLISH to { item, _ ->
            when (item) {
                ProductName -> "Dexforge"
                WelcomeTitle -> "Welcome"
                WelcomeMessage ->
                    "Complete a few required settings to start viewing and managing apps on this device."
                BatteryOptimizationTitle -> "Keep the app running in the background"
                BatteryOptimizationMessage ->
                    "Allow Dexforge to ignore battery optimizations so background work can continue."
                InstalledAppsTitle -> "Access installed apps"
                InstalledAppsMessage ->
                    "App-list access is required to display and manage apps on this device."
                PermissionGranted -> "Completed"
                OpenSettings -> "Open settings"
                GrantPermission -> "Grant permission"
                CompletionFailed -> "Couldn't save the tutorial state. Try again."
                Next -> "Next"
                Done -> "Done"
            }
        }
    )
}
