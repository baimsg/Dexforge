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
    data object NoDexoptActive : AppsStrings()
    data object MaxRuntimeSec : AppsStrings()
    data object ActiveStage : AppsStrings()
    data object DiscoverEarlyCapture : AppsStrings()
    data object DiscoverEarlyCaptureDesc : AppsStrings()
    data object RestoreCandidateMode : AppsStrings()
    data object RestoreModeDeclaredAll : AppsStrings()
    data object RestoreModeDeclaredAllDesc : AppsStrings()
    data object RestoreModeStub : AppsStrings()
    data object RestoreModeStubDesc : AppsStrings()
    data object RestoreIncludeConstructors : AppsStrings()
    data object RestoreInitializeClasses : AppsStrings()
    data object StartTask : AppsStrings()
    data object Cancel : AppsStrings()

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
                TaskStartFailed -> "启动脱壳任务失败"
                SearchPlaceholder -> "搜索应用名称、包名或 UID"
                Clear -> "清除"
                Loading -> "正在初始化应用数据库"
                LoadFailed -> "应用列表加载失败"
                Empty -> "未找到应用"
                NoSearchResults -> "没有符合筛选条件的应用"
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
                NoDexoptActive -> "已在免编译名单"
                MaxRuntimeSec -> "运行超时预算 (秒)"
                ActiveStage -> "执行阶段"
                DiscoverEarlyCapture -> "启用早期内存捕获"
                DiscoverEarlyCaptureDesc -> "在应用进程初始化早期主动介入扫描内存 DEX。"
                RestoreCandidateMode -> "候选方法选择策略"
                RestoreModeDeclaredAll -> "全量声明方法 (declared_all)"
                RestoreModeDeclaredAllDesc -> "遍历并尝试还原类定义中所有已声明的方法指令。"
                RestoreModeStub -> "桩函数特征过滤 (stub)"
                RestoreModeStubDesc -> "仅针对 nop / goto / return 等典型抽取桩特征的方法执行还原。"
                RestoreIncludeConstructors -> "包含构造函数 (<init> / <clinit>)"
                RestoreInitializeClasses -> "还原前主动初始化目标类"
                StartTask -> "启动脱壳任务"
                Cancel -> "取消"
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
                TaskStartFailed -> "啟動脫殼任務失敗"
                SearchPlaceholder -> "搜尋應用程式名稱、套件名稱或 UID"
                Clear -> "清除"
                Loading -> "正在初始化應用程式資料庫"
                LoadFailed -> "應用程式清單載入失敗"
                Empty -> "找不到應用程式"
                NoSearchResults -> "沒有符合篩選條件的應用程式"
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
                NoDexoptActive -> "已在免編譯名單"
                MaxRuntimeSec -> "執行逾時預算 (秒)"
                ActiveStage -> "執行階段"
                DiscoverEarlyCapture -> "啟用早期記憶體捕獲"
                DiscoverEarlyCaptureDesc -> "在應用程式初始化早期主動介入掃描記憶體 DEX。"
                RestoreCandidateMode -> "候選方法選擇策略"
                RestoreModeDeclaredAll -> "全量宣告方法 (declared_all)"
                RestoreModeDeclaredAllDesc -> "遍歷並嘗試還原類別定義中所有已宣告的方法指令。"
                RestoreModeStub -> "樁函數特徵過濾 (stub)"
                RestoreModeStubDesc -> "僅針對 nop / goto / return 等典型抽取樁特徵的方法執行還原。"
                RestoreIncludeConstructors -> "包含建構子 (<init> / <clinit>)"
                RestoreInitializeClasses -> "還原前主動初始化目標類別"
                StartTask -> "啟動脫殼任務"
                Cancel -> "取消"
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
                TaskStartFailed -> "Failed to start unpacking task"
                SearchPlaceholder -> "Search name, package, or UID"
                Clear -> "Clear"
                Loading -> "Initializing apps database"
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
                NoDexoptActive -> "Active"
                MaxRuntimeSec -> "Max runtime budget (seconds)"
                ActiveStage -> "Stage"
                DiscoverEarlyCapture -> "Early in-memory capture"
                DiscoverEarlyCaptureDesc -> "Actively scan in-memory DEX files during early process startup."
                RestoreCandidateMode -> "Candidate Selection Mode"
                RestoreModeDeclaredAll -> "All Declared Methods (declared_all)"
                RestoreModeDeclaredAllDesc -> "Iterate and restore instructions for all declared methods."
                RestoreModeStub -> "Stub Pattern Filter (stub)"
                RestoreModeStubDesc -> "Restore only methods matching typical stub instructions (nop / goto / return)."
                RestoreIncludeConstructors -> "Include constructors (<init> / <clinit>)"
                RestoreInitializeClasses -> "Actively initialize classes before restore"
                StartTask -> "Start Task"
                Cancel -> "Cancel"
            }
        },
    )
}
