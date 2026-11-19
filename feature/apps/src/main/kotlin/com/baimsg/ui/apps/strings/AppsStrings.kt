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
    data object ConfigTitle : AppsStrings()
    data object StageDiscover : AppsStrings()
    data object StageDiscoverDesc : AppsStrings()
    data object StageRestore : AppsStrings()
    data object StageRestoreDesc : AppsStrings()
    data object NoDexoptToggle : AppsStrings()
    data object NoDexoptDesc : AppsStrings()
    data object MaxRuntimeSec : AppsStrings()
    data object ActiveStage : AppsStrings()
    data object StartTask : AppsStrings()
    data object Cancel : AppsStrings()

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
                ConfigTitle -> "脱壳任务配置"
                StageDiscover -> "Discover 模式（内存 DEX 扫描转储）"
                StageDiscoverDesc -> "快速枚举并转储进程中已加载的所有 DexFile 内存快照。"
                StageRestore -> "Restore 模式（指令级抽取与还原）"
                StageRestoreDesc -> "针对函数抽取壳，动态拦截 CodeItem 填回，重构标准 DEX。"
                NoDexoptToggle -> "启用 no-dexopt 免预编译"
                NoDexoptDesc -> "将目标应用写入系统免编译白名单，防止 AOT 预编译破坏运行时钩子。"
                MaxRuntimeSec -> "运行超时预算 (秒)"
                ActiveStage -> "执行阶段"
                StartTask -> "启动脱壳任务"
                Cancel -> "取消"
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
                ConfigTitle -> "脫殼任務配置"
                StageDiscover -> "Discover 模式（記憶體 DEX 掃描轉儲）"
                StageDiscoverDesc -> "快速列舉並轉儲程序中已載入的所有 DexFile 記憶體快照。"
                StageRestore -> "Restore 模式（指令級抽取與還原）"
                StageRestoreDesc -> "針對函數抽取殼，動態攔截 CodeItem 填回，重構標準 DEX。"
                NoDexoptToggle -> "啟用 no-dexopt 免預編譯"
                NoDexoptDesc -> "將目標應用程式寫入系統免編譯白名單，防止 AOT 預編譯破壞執行階段鉤子。"
                MaxRuntimeSec -> "執行逾時預算 (秒)"
                ActiveStage -> "執行階段"
                StartTask -> "啟動脫殼任務"
                Cancel -> "取消"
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
                ConfigTitle -> "DexForge Task Configuration"
                StageDiscover -> "Discover Mode (Memory DEX Dump)"
                StageDiscoverDesc -> "Quickly enumerate and dump all loaded DexFiles in process memory."
                StageRestore -> "Restore Mode (Instruction Recovery)"
                StageRestoreDesc -> "Counter method extraction packers by intercepting and reconstructing CodeItems."
                NoDexoptToggle -> "Enable no-dexopt whitelist"
                NoDexoptDesc -> "Add package to no-dexopt whitelist to prevent AOT compilation from bypassing hooks."
                MaxRuntimeSec -> "Max runtime budget (seconds)"
                ActiveStage -> "Stage"
                StartTask -> "Start Task"
                Cancel -> "Cancel"
            }
        },
    )
}
