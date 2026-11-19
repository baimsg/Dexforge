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
    data object OpenSettings : AppsStrings()
    data object Refresh : AppsStrings()
    data object RefreshFailed : AppsStrings()
    data object TaskStartFailed : AppsStrings()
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
                OpenSettings -> "设置"
                Refresh -> "刷新"
                RefreshFailed -> "刷新应用列表失败"
                TaskStartFailed -> "启动脱壳任务失败"
                SearchPlaceholder -> "搜索应用名称或包名"
                Clear -> "清除"
                Loading -> "正在加载应用列表"
                LoadFailed -> "应用列表加载失败"
                Empty -> "未找到应用"
                NoSearchResults -> "没有匹配的应用"
                Version -> "版本"
                System -> "系统"
                User -> "用户"
            }
        },
        Lang.TRADITIONAL_CHINESE to { item, _ ->
            when (item) {
                Title -> "應用程式"
                OpenSettings -> "設定"
                Refresh -> "重新整理"
                RefreshFailed -> "重新整理應用程式清單失敗"
                TaskStartFailed -> "啟動脫殼任務失敗"
                SearchPlaceholder -> "搜尋應用程式名稱或套件名稱"
                Clear -> "清除"
                Loading -> "正在載入應用程式清單"
                LoadFailed -> "應用程式清單載入失敗"
                Empty -> "找不到應用程式"
                NoSearchResults -> "沒有符合的應用程式"
                Version -> "版本"
                System -> "系統"
                User -> "使用者"
            }
        },
        Lang.ENGLISH to { item, _ ->
            when (item) {
                Title -> "Apps"
                OpenSettings -> "Settings"
                Refresh -> "Refresh"
                RefreshFailed -> "Failed to refresh app list"
                TaskStartFailed -> "Failed to start unpacking task"
                SearchPlaceholder -> "Search app name or package"
                Clear -> "Clear"
                Loading -> "Loading apps"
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
