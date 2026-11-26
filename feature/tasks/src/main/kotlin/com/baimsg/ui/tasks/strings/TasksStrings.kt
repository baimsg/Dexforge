package com.baimsg.ui.tasks.strings

import com.baimsg.common.strings.Lang
import com.baimsg.common.strings.Strings
import com.baimsg.common.strings.StringsBindings

/**
 * 任务中心 Tab 多语言文案。
 */
internal sealed class TasksStrings : Strings<TasksStrings>(Bindings) {
    data object Title : TasksStrings()
    data object SubtitleSummary : TasksStrings()
    data object Refresh : TasksStrings()
    data object SearchPlaceholder : TasksStrings()
    data object ClearSearch : TasksStrings()

    // 概览统计卡片
    data object MetricActiveTasks : TasksStrings()
    data object MetricArmedConfigs : TasksStrings()
    data object MetricCompletedTasks : TasksStrings()
    data object MetricFailedTasks : TasksStrings()
    data object CleanAllConfigs : TasksStrings()
    data object CleanHistoryRecords : TasksStrings()

    // 筛选分类胶囊
    data object FilterAll : TasksStrings()
    data object FilterActive : TasksStrings()
    data object FilterCompleted : TasksStrings()
    data object FilterFailed : TasksStrings()

    // 待命配置区与任务记录区标题
    data object ArmedConfigsSectionTitle : TasksStrings()
    data object ArmedConfigsSectionDesc : TasksStrings()
    data object TaskRecordsSectionTitle : TasksStrings()
    data object ArmedStatusBadge : TasksStrings()
    data object ArmedProcessWaiting : TasksStrings()

    // 任务状态与阶段标签
    data object StatusRunning : TasksStrings()
    data object StatusPaused : TasksStrings()
    data object StatusCompleted : TasksStrings()
    data object StatusFailed : TasksStrings()
    data object StatusProcessExited : TasksStrings()
    data object StatusUnknown : TasksStrings()

    data object StageDiscoverShort : TasksStrings()
    data object StageRestoreShort : TasksStrings()
    data object OutcomeComplete : TasksStrings()
    data object OutcomePartial : TasksStrings()
    data object ExportedBadge : TasksStrings()
    data object PidLabel : TasksStrings()

    // 卡片统计指标
    data object StatDexes : TasksStrings()
    data object StatClasses : TasksStrings()
    data object StatMethods : TasksStrings()
    data object StatRestored : TasksStrings()
    data object StatSkipped : TasksStrings()
    data object StatFailed : TasksStrings()

    // 卡片操作按钮
    data object ActionStartNow : TasksStrings()
    data object ActionResume : TasksStrings()
    data object ActionStop : TasksStrings()
    data object ActionMonitor : TasksStrings()
    data object ActionExportDex : TasksStrings()
    data object ActionEditConfig : TasksStrings()
    data object ActionCleanConfig : TasksStrings()
    data object ActionDeleteRecord : TasksStrings()

    // 空状态与 Toast 反馈
    data object EmptyAllTitle : TasksStrings()
    data object EmptyAllDesc : TasksStrings()
    data object EmptyFilteredTitle : TasksStrings()
    data object EmptyFilteredDesc : TasksStrings()
    data object BrowseAppsToStart : TasksStrings()

    data object ToastConfigCleaned : TasksStrings()
    data object ToastAllConfigsCleaned : TasksStrings()
    data object ToastTaskStopped : TasksStrings()
    data object ToastTaskResumed : TasksStrings()
    data object ToastRecordDeleted : TasksStrings()
    data object ToastHistoryCleaned : TasksStrings()
    data object ToastExportSuccess : TasksStrings()
    data object ToastNothingToExport : TasksStrings()
    data object ToastOperationFailed : TasksStrings()
    data object ToastCopied : TasksStrings()

    private data object Bindings : StringsBindings<TasksStrings>(
        Lang.SIMPLIFIED_CHINESE to { item, _ ->
            when (item) {
                Title -> "任务中心"
                SubtitleSummary -> "%d 个待命配置 · %d 条任务记录"
                Refresh -> "刷新任务状态"
                SearchPlaceholder -> "搜索应用名称、包名或 task_id..."
                ClearSearch -> "清除搜索"

                MetricActiveTasks -> "运行/待续跑"
                MetricArmedConfigs -> "已注入配置"
                MetricCompletedTasks -> "已完成"
                MetricFailedTasks -> "异常/中断"
                CleanAllConfigs -> "清理全部配置 (%d)"
                CleanHistoryRecords -> "清理历史记录 (%d)"

                FilterAll -> "全部"
                FilterActive -> "活跃 / 待命"
                FilterCompleted -> "已完成"
                FilterFailed -> "异常 / 中断"

                ArmedConfigsSectionTitle -> "已注入待启动配置"
                ArmedConfigsSectionDesc -> "配置已写入沙箱，冷启动目标应用或点击下方「立即启动」即可触发脱壳"
                TaskRecordsSectionTitle -> "任务执行记录"
                ArmedStatusBadge -> "已注入待命"
                ArmedProcessWaiting -> "待冷启动触发"

                StatusRunning -> "运行中"
                StatusPaused -> "已暂停 (可续跑)"
                StatusCompleted -> "已完成"
                StatusFailed -> "执行失败"
                StatusProcessExited -> "进程已退出"
                StatusUnknown -> "准备中"

                StageDiscoverShort -> "Discover 扫描"
                StageRestoreShort -> "Restore 还原"
                OutcomeComplete -> "完整产出"
                OutcomePartial -> "部分产出"
                ExportedBadge -> "已导出 %d DEX"
                PidLabel -> "PID %d"

                StatDexes -> "DEX %d"
                StatClasses -> "类 %d"
                StatMethods -> "方法 %d"
                StatRestored -> "已还原 %d"
                StatSkipped -> "跳过 %d"
                StatFailed -> "失败 %d"

                ActionStartNow -> "立即启动"
                ActionResume -> "继续任务"
                ActionStop -> "停止"
                ActionMonitor -> "实时监控"
                ActionExportDex -> "导出 DEX"
                ActionEditConfig -> "配置"
                ActionCleanConfig -> "清除配置"
                ActionDeleteRecord -> "删除"

                EmptyAllTitle -> "暂无脱壳任务或已注入配置"
                EmptyAllDesc -> "前往「应用列表」选择目标应用，配置参数后即可保存或启动脱壳任务"
                EmptyFilteredTitle -> "当前筛选条件下暂无记录"
                EmptyFilteredDesc -> "尝试切换其他筛选分类或清空搜索关键词"
                BrowseAppsToStart -> "前往应用列表"

                ToastConfigCleaned -> "已清除 %s 的沙箱注入配置"
                ToastAllConfigsCleaned -> "已清理 %d 个应用的残留注入配置"
                ToastTaskStopped -> "已停止任务并清理注入配置: %s"
                ToastTaskResumed -> "已重新拉起目标进程继续任务: %s"
                ToastRecordDeleted -> "已删除任务记录: %s"
                ToastHistoryCleaned -> "已清理 %d 条已结束的历史任务记录"
                ToastExportSuccess -> "已导出 %d 个 DEX 至: %s"
                ToastNothingToExport -> "该任务目录下没有可导出的 DEX 产物"
                ToastOperationFailed -> "操作失败: %s"
                ToastCopied -> "已复制: %s"
            }
        },
        Lang.TRADITIONAL_CHINESE to { item, _ ->
            when (item) {
                Title -> "任務中心"
                SubtitleSummary -> "%d 個待命配置 · %d 條任務記錄"
                Refresh -> "重新整理任務狀態"
                SearchPlaceholder -> "搜尋應用程式名稱、套件名或 task_id..."
                ClearSearch -> "清除搜尋"

                MetricActiveTasks -> "執行/待續跑"
                MetricArmedConfigs -> "已注入配置"
                MetricCompletedTasks -> "已完成"
                MetricFailedTasks -> "異常/中斷"
                CleanAllConfigs -> "清理全部配置 (%d)"
                CleanHistoryRecords -> "清理歷史記錄 (%d)"

                FilterAll -> "全部"
                FilterActive -> "活躍 / 待命"
                FilterCompleted -> "已完成"
                FilterFailed -> "異常 / 中斷"

                ArmedConfigsSectionTitle -> "已注入待啟動配置"
                ArmedConfigsSectionDesc -> "配置已寫入沙箱，冷啟動目標應用或點擊下方「立即啟動」即可觸發脫殼"
                TaskRecordsSectionTitle -> "任務執行記錄"
                ArmedStatusBadge -> "已注入待命"
                ArmedProcessWaiting -> "待冷啟動觸發"

                StatusRunning -> "執行中"
                StatusPaused -> "已暫停 (可續跑)"
                StatusCompleted -> "已完成"
                StatusFailed -> "執行失敗"
                StatusProcessExited -> "程序已退出"
                StatusUnknown -> "準備中"

                StageDiscoverShort -> "Discover 掃描"
                StageRestoreShort -> "Restore 還原"
                OutcomeComplete -> "完整產出"
                OutcomePartial -> "部分產出"
                ExportedBadge -> "已匯出 %d DEX"
                PidLabel -> "PID %d"

                StatDexes -> "DEX %d"
                StatClasses -> "類別 %d"
                StatMethods -> "方法 %d"
                StatRestored -> "已還原 %d"
                StatSkipped -> "跳過 %d"
                StatFailed -> "失敗 %d"

                ActionStartNow -> "立即啟動"
                ActionResume -> "繼續任務"
                ActionStop -> "停止"
                ActionMonitor -> "即時監控"
                ActionExportDex -> "匯出 DEX"
                ActionEditConfig -> "配置"
                ActionCleanConfig -> "清除配置"
                ActionDeleteRecord -> "刪除"

                EmptyAllTitle -> "暫無脫殼任務或已注入配置"
                EmptyAllDesc -> "前往「應用清單」選擇目標應用，配置參數後即可儲存或啟動脫殼任務"
                EmptyFilteredTitle -> "目前篩選條件下暫無記錄"
                EmptyFilteredDesc -> "嘗試切換其他篩選分類或清空搜尋關鍵字"
                BrowseAppsToStart -> "前往應用清單"

                ToastConfigCleaned -> "已清除 %s 的沙箱注入配置"
                ToastAllConfigsCleaned -> "已清理 %d 個應用的殘留注入配置"
                ToastTaskStopped -> "已停止任務並清理注入配置: %s"
                ToastTaskResumed -> "已重新拉起目標程序繼續任務: %s"
                ToastRecordDeleted -> "已刪除任務記錄: %s"
                ToastHistoryCleaned -> "已清理 %d 條已結束的歷史任務記錄"
                ToastExportSuccess -> "已匯出 %d 個 DEX 至: %s"
                ToastNothingToExport -> "該任務目錄下沒有可匯出的 DEX 產物"
                ToastOperationFailed -> "操作失敗: %s"
                ToastCopied -> "已複製: %s"
            }
        },
        Lang.ENGLISH to { item, _ ->
            when (item) {
                Title -> "Task Center"
                SubtitleSummary -> "%d armed configs · %d task records"
                Refresh -> "Refresh tasks"
                SearchPlaceholder -> "Search app name, package or task_id..."
                ClearSearch -> "Clear search"

                MetricActiveTasks -> "Active / Paused"
                MetricArmedConfigs -> "Armed Configs"
                MetricCompletedTasks -> "Completed"
                MetricFailedTasks -> "Failed / Exited"
                CleanAllConfigs -> "Clean Configs (%d)"
                CleanHistoryRecords -> "Clean History (%d)"

                FilterAll -> "All"
                FilterActive -> "Active / Armed"
                FilterCompleted -> "Completed"
                FilterFailed -> "Failed / Exited"

                ArmedConfigsSectionTitle -> "Armed Injected Configs"
                ArmedConfigsSectionDesc -> "Configs injected in sandbox; cold-start the app or tap 'Start Now' below"
                TaskRecordsSectionTitle -> "Task Execution Records"
                ArmedStatusBadge -> "Armed"
                ArmedProcessWaiting -> "Awaiting cold launch"

                StatusRunning -> "Running"
                StatusPaused -> "Paused (Resumable)"
                StatusCompleted -> "Completed"
                StatusFailed -> "Failed"
                StatusProcessExited -> "Process Exited"
                StatusUnknown -> "Preparing"

                StageDiscoverShort -> "Discover"
                StageRestoreShort -> "Restore"
                OutcomeComplete -> "Complete"
                OutcomePartial -> "Partial"
                ExportedBadge -> "Exported %d DEX"
                PidLabel -> "PID %d"

                StatDexes -> "DEX %d"
                StatClasses -> "Classes %d"
                StatMethods -> "Methods %d"
                StatRestored -> "Restored %d"
                StatSkipped -> "Skipped %d"
                StatFailed -> "Failed %d"

                ActionStartNow -> "Start Now"
                ActionResume -> "Resume"
                ActionStop -> "Stop"
                ActionMonitor -> "Monitor"
                ActionExportDex -> "Export DEX"
                ActionEditConfig -> "Config"
                ActionCleanConfig -> "Clean Config"
                ActionDeleteRecord -> "Delete"

                EmptyAllTitle -> "No unpacking tasks or armed configs"
                EmptyAllDesc -> "Select a target app from the Apps tab to save or launch an unpacking task"
                EmptyFilteredTitle -> "No matching task records"
                EmptyFilteredDesc -> "Try switching filter tabs or clearing your search query"
                BrowseAppsToStart -> "Browse Apps"

                ToastConfigCleaned -> "Cleaned injected config for %s"
                ToastAllConfigsCleaned -> "Cleaned %d injected configs"
                ToastTaskStopped -> "Stopped task and cleaned config: %s"
                ToastTaskResumed -> "Relaunched process to resume task: %s"
                ToastRecordDeleted -> "Deleted task record: %s"
                ToastHistoryCleaned -> "Cleaned %d finished task records"
                ToastExportSuccess -> "Exported %d DEX files to: %s"
                ToastNothingToExport -> "No exportable DEX files found in task directory"
                ToastOperationFailed -> "Operation failed: %s"
                ToastCopied -> "Copied: %s"
            }
        },
    )
}
