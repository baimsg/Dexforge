package com.baimsg.ui.apps.strings

import com.baimsg.common.strings.Lang
import com.baimsg.common.strings.Strings
import com.baimsg.common.strings.StringsBindings

/**
 * Create by Baimsg on 2026/9/21
 *
 */
internal sealed class AppsStrings : Strings<AppsStrings>(Bindings) {
    data object Title : AppsStrings()
    data object AppsCount : AppsStrings()
    data object OpenSettings : AppsStrings()
    data object Refresh : AppsStrings()
    data object Sort : AppsStrings()
    data object SortByDateAdded : AppsStrings()
    data object SortByName : AppsStrings()
    data object SortByPackageName : AppsStrings()
    data object SortByTargetSdk : AppsStrings()
    data object FilterUser : AppsStrings()
    data object FilterSystem : AppsStrings()
    data object FilterAll : AppsStrings()
    data object FilterLaunchable : AppsStrings()
    data object FilterNoDexopt : AppsStrings()
    data object BadgeNoDexopt : AppsStrings()
    data object PackageCopied : AppsStrings()
    data object RefreshFailed : AppsStrings()
    data object SearchPlaceholder : AppsStrings()
    data object Clear : AppsStrings()
    data object Loading : AppsStrings()
    data object LoadFailed : AppsStrings()
    data object Empty : AppsStrings()
    data object NoSearchResults : AppsStrings()
    data object Version : AppsStrings()
    data object System : AppsStrings()
    data object User : AppsStrings()

    private data object Bindings : StringsBindings<AppsStrings>(
        Lang.SIMPLIFIED_CHINESE to { item, _ ->
            when (item) {
                Title -> "应用"
                AppsCount -> "共 %d 个应用"
                OpenSettings -> "设置"
                Refresh -> "刷新"
                Sort -> "排序方式"
                SortByDateAdded -> "按更新时间"
                SortByName -> "按应用名称"
                SortByPackageName -> "按应用包名"
                SortByTargetSdk -> "按 Target SDK"
                FilterUser -> "用户应用"
                FilterSystem -> "系统应用"
                FilterAll -> "全部"
                FilterLaunchable -> "可启动"
                FilterNoDexopt -> "已免编译"
                BadgeNoDexopt -> "no-dexopt"
                PackageCopied -> "已复制包名: %s"
                RefreshFailed -> "刷新应用列表失败"
                SearchPlaceholder -> "搜索应用名称、包名或 UID"
                Clear -> "清除"
                Loading -> "正在初始化应用数据库"
                LoadFailed -> "应用列表加载失败"
                Empty -> "未找到应用"
                NoSearchResults -> "没有符合筛选条件的应用"
                Version -> "版本"
                System -> "系统"
                User -> "用户"
            }
        },
        Lang.TRADITIONAL_CHINESE to { item, _ ->
            when (item) {
                Title -> "應用程式"
                AppsCount -> "共 %d 個應用程式"
                OpenSettings -> "設定"
                Refresh -> "重新整理"
                Sort -> "排序方式"
                SortByDateAdded -> "依更新時間"
                SortByName -> "依應用程式名稱"
                SortByPackageName -> "依套件名稱"
                SortByTargetSdk -> "依 Target SDK"
                FilterUser -> "使用者應用"
                FilterSystem -> "系統應用"
                FilterAll -> "全部"
                FilterLaunchable -> "可啟動"
                FilterNoDexopt -> "已免編譯"
                BadgeNoDexopt -> "no-dexopt"
                PackageCopied -> "已複製套件名稱: %s"
                RefreshFailed -> "重新整理應用程式清單失敗"
                SearchPlaceholder -> "搜尋應用程式名稱、套件名稱或 UID"
                Clear -> "清除"
                Loading -> "正在初始化應用程式資料庫"
                LoadFailed -> "應用程式清單載入失敗"
                Empty -> "找不到應用程式"
                NoSearchResults -> "沒有符合篩選條件的應用程式"
                Version -> "版本"
                System -> "系統"
                User -> "使用者"
            }
        },
        Lang.ENGLISH to { item, _ ->
            when (item) {
                Title -> "Apps"
                AppsCount -> "%d apps"
                OpenSettings -> "Settings"
                Refresh -> "Refresh"
                Sort -> "Sort by"
                SortByDateAdded -> "Last Updated"
                SortByName -> "App Name"
                SortByPackageName -> "Package Name"
                SortByTargetSdk -> "Target SDK"
                FilterUser -> "User"
                FilterSystem -> "System"
                FilterAll -> "All"
                FilterLaunchable -> "Launchable"
                FilterNoDexopt -> "no-dexopt"
                BadgeNoDexopt -> "no-dexopt"
                PackageCopied -> "Copied package: %s"
                RefreshFailed -> "Failed to refresh app list"
                SearchPlaceholder -> "Search name, package, or UID"
                Clear -> "Clear"
                Loading -> "Initializing apps database"
                LoadFailed -> "Failed to load apps"
                Empty -> "No apps found"
                NoSearchResults -> "No matching apps"
                Version -> "Version"
                System -> "System"
                User -> "User"
            }
        },
    )
}
