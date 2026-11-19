package com.baimsg.ui.tasks.monitor.strings

import com.baimsg.common.strings.Lang
import com.baimsg.common.strings.Strings
import com.baimsg.common.strings.StringsBindings

/**
 * DexForge 任务配置与实时监控界面的多语言本地化定义。
 *
 * 遵循项目的轻量级多语言机制 [Strings]，支持简体中文、繁体中文与英文。
 */
internal sealed class TaskStrings : Strings<TaskStrings>(Bindings) {
    data object ConfigTitle : TaskStrings()
    data object StageDiscover : TaskStrings()
    data object StageDiscoverDesc : TaskStrings()
    data object StageRestore : TaskStrings()
    data object StageRestoreDesc : TaskStrings()
    data object NoDexoptToggle : TaskStrings()
    data object NoDexoptDesc : TaskStrings()
    data object MaxRuntimeSec : TaskStrings()
    data object WaitMethodCount : TaskStrings()
    data object StartTask : TaskStrings()
    data object Cancel : TaskStrings()
    data object StopTask : TaskStrings()
    data object ExportArtifacts : TaskStrings()
    data object ExportSuccess : TaskStrings()
    data object ExportFailed : TaskStrings()
    data object NothingToExport : TaskStrings()
    data object StopFailed : TaskStrings()
    data object Back : TaskStrings()
    data object DexInventory : TaskStrings()
    data object DexByteSize : TaskStrings()
    data object Suggestion : TaskStrings()
    data object StatusRunning : TaskStrings()
    data object StatusCompleted : TaskStrings()
    data object StatusFailed : TaskStrings()
    data object StatusPaused : TaskStrings()
    data object StatusTimedOut : TaskStrings()
    data object StatusUnknown : TaskStrings()
    data object DexProjection : TaskStrings()
    data object EventLogs : TaskStrings()
    data object NoDexCaptured : TaskStrings()
    data object NoEvents : TaskStrings()
    data object ProcessPid : TaskStrings()
    data object ProcessStopped : TaskStrings()
    data object ActiveStage : TaskStrings()
    data object MethodsRestored : TaskStrings()
    data object ClassesRestored : TaskStrings()

    private data object Bindings : StringsBindings<TaskStrings>(
        Lang.SIMPLIFIED_CHINESE to { item, _ ->
            when (item) {
                ConfigTitle -> "脱壳任务配置"
                StageDiscover -> "Discover 模式（内存 DEX 扫描转储）"
                StageDiscoverDesc -> "快速枚举并转储进程中已加载的所有 DexFile 内存快照。"
                StageRestore -> "Restore 模式（指令级抽取与还原）"
                StageRestoreDesc -> "针对函数抽取壳，动态拦截 CodeItem 填回，重构标准 DEX。"
                NoDexoptToggle -> "启用 no-dexopt 免预编译"
                NoDexoptDesc -> "将目标应用写入系统免编译白名单，防止 AOT 预编译破坏运行时钩子。"
                WaitMethodCount -> "最小等待恢复方法数阈值"
                StartTask -> "启动脱壳任务"
                Cancel -> "取消"
                StopTask -> "停止任务"
                ExportArtifacts -> "导出产物 DEX"
                ExportSuccess -> "已成功导出 %d 个 DEX 文件至: %s"
                ExportFailed -> "导出产物失败: %s"
                NothingToExport -> "未在产物目录中发现可导出的 DEX 文件"
                StopFailed -> "停止任务失败: %s"
                Back -> "返回"
                DexInventory -> "方法数: %d | 类数: %d"
                DexByteSize -> "大小: %d B"
                Suggestion -> "建议: %s"
                MaxRuntimeSec -> "运行超时预算 (秒)"
                StatusRunning -> "运行中"
                StatusCompleted -> "已完成"
                StatusFailed -> "失败"
                StatusPaused -> "已暂停"
                StatusTimedOut -> "超时中断"
                StatusUnknown -> "准备就绪"
                DexProjection -> "DEX 映射列表"
                EventLogs -> "诊断事件日志终端"
                NoDexCaptured -> "暂未捕获到 DEX 结构，等待应用加载..."
                NoEvents -> "等待运行时事件流发射..."
                ProcessPid -> "进程 PID"
                ProcessStopped -> "进程已结束"
                ActiveStage -> "执行阶段"
                MethodsRestored -> "已恢复方法数"
                ClassesRestored -> "已恢复类数"
            }
        },
        Lang.TRADITIONAL_CHINESE to { item, _ ->
            when (item) {
                ConfigTitle -> "脫殼任務配置"
                StageDiscover -> "Discover 模式（記憶體 DEX 掃描轉儲）"
                StageDiscoverDesc -> "快速列舉並轉儲程序中已載入的所有 DexFile 記憶體快照。"
                StageRestore -> "Restore 模式（指令級抽取與還原）"
                StageRestoreDesc -> "針對函數抽取殼，動態攔截 CodeItem 填回，重構標準 DEX。"
                NoDexoptToggle -> "啟用 no-dexopt 免預編譯"
                NoDexoptDesc -> "將目標應用程式寫入系統免編譯白名單，防止 AOT 預編譯破壞執行階段鉤子。"
                WaitMethodCount -> "最小等待還原方法數閾值"
                StartTask -> "啟動脫殼任務"
                Cancel -> "取消"
                StopTask -> "停止任務"
                ExportArtifacts -> "匯出產物 DEX"
                ExportSuccess -> "已成功匯出 %d 個 DEX 檔案至: %s"
                ExportFailed -> "匯出產物失敗: %s"
                NothingToExport -> "未在產物目錄中發現可匯出的 DEX 檔案"
                StopFailed -> "停止任務失敗: %s"
                Back -> "返回"
                DexInventory -> "方法數: %d | 類別數: %d"
                DexByteSize -> "大小: %d B"
                Suggestion -> "建議: %s"
                MaxRuntimeSec -> "執行逾時預算 (秒)"
                StatusRunning -> "執行中"
                StatusCompleted -> "已完成"
                StatusFailed -> "失敗"
                StatusPaused -> "已暫停"
                StatusTimedOut -> "逾時中斷"
                StatusUnknown -> "準備就緒"
                DexProjection -> "DEX 映射清單"
                EventLogs -> "診斷事件記錄終端"
                NoDexCaptured -> "暫未擷取到 DEX 結構，等待應用程式載入..."
                NoEvents -> "等待執行階段事件流發射..."
                ProcessPid -> "程序 PID"
                ProcessStopped -> "程序已結束"
                ActiveStage -> "執行階段"
                MethodsRestored -> "已還原方法數"
                ClassesRestored -> "已還原類別數"
            }
        },
        Lang.ENGLISH to { item, _ ->
            when (item) {
                ConfigTitle -> "DexForge Task Configuration"
                StageDiscover -> "Discover Mode (Memory DEX Dump)"
                StageDiscoverDesc -> "Quickly enumerate and dump all loaded DexFiles in process memory."
                StageRestore -> "Restore Mode (Instruction Recovery)"
                StageRestoreDesc -> "Counter method extraction packers by intercepting and reconstructing CodeItems."
                NoDexoptToggle -> "Enable no-dexopt whitelist"
                NoDexoptDesc -> "Add package to no-dexopt whitelist to prevent AOT compilation from bypassing hooks."
                WaitMethodCount -> "Min Wait Method Count Threshold"
                StartTask -> "Start Task"
                Cancel -> "Cancel"
                StopTask -> "Stop Task"
                ExportArtifacts -> "Export Artifact DEX"
                ExportSuccess -> "Exported %d DEX files to: %s"
                ExportFailed -> "Failed to export artifacts: %s"
                NothingToExport -> "No exportable DEX files found in artifacts"
                StopFailed -> "Failed to stop task: %s"
                Back -> "Back"
                DexInventory -> "Methods: %d | Classes: %d"
                DexByteSize -> "Size: %d B"
                Suggestion -> "Suggestion: %s"
                MaxRuntimeSec -> "Max runtime budget (seconds)"
                StatusRunning -> "Running"
                StatusCompleted -> "Completed"
                StatusFailed -> "Failed"
                StatusPaused -> "Paused"
                StatusTimedOut -> "Timed Out"
                StatusUnknown -> "Ready"
                DexProjection -> "DEX Projections"
                EventLogs -> "Diagnostic Event Log"
                NoDexCaptured -> "No DEX structures captured yet, awaiting app load..."
                NoEvents -> "Awaiting runtime event stream..."
                ProcessPid -> "Process PID"
                ProcessStopped -> "Process Terminated"
                ActiveStage -> "Stage"
                MethodsRestored -> "Restored Methods"
                ClassesRestored -> "Restored Classes"
            }
        },
    )
}
