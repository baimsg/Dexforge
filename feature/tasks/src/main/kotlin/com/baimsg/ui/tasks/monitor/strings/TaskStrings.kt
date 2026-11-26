package com.baimsg.ui.tasks.monitor.strings

import com.baimsg.common.strings.Lang
import com.baimsg.common.strings.Strings
import com.baimsg.common.strings.StringsBindings

/**
 * DexForge 任务实时监控界面的多语言本地化定义。
 *
 * 遵循项目的轻量级多语言机制 [Strings]，支持简体中文、繁体中文与英文。
 */
internal sealed class TaskStrings : Strings<TaskStrings>(Bindings) {
    data object Back : TaskStrings()
    data object OpenTaskConfig : TaskStrings()
    data object ShowFloatingHud : TaskStrings()
    data object HideFloatingHud : TaskStrings()
    data object StopTask : TaskStrings()
    data object StoppingTask : TaskStrings()
    data object ResumeTask : TaskStrings()
    data object ResumingTask : TaskStrings()
    data object RelaunchTask : TaskStrings()
    data object ExportArtifacts : TaskStrings()
    data object ExportingArtifacts : TaskStrings()
    data object ExportSuccess : TaskStrings()
    data object ExportFailed : TaskStrings()
    data object NothingToExport : TaskStrings()
    data object StopSuccess : TaskStrings()
    data object StopFailed : TaskStrings()
    data object ResumeSuccess : TaskStrings()
    data object ResumeFailed : TaskStrings()
    data object TaskIdCopied : TaskStrings()
    data object TaskDirCopied : TaskStrings()
    data object DexInfoCopied : TaskStrings()
    data object LogsCopied : TaskStrings()
    data object CopyAllLogs : TaskStrings()
    data object AutoScrollEnabled : TaskStrings()
    data object ScrollToBottom : TaskStrings()

    // 状态与阶段
    data object StatusRunning : TaskStrings()
    data object StatusCompleted : TaskStrings()
    data object StatusFailed : TaskStrings()
    data object StatusPaused : TaskStrings()
    data object StatusStoppedByUser : TaskStrings()
    data object StatusProcessExited : TaskStrings()
    data object StatusUnknown : TaskStrings()

    data object StageStarting : TaskStrings()
    data object StageDiscovering : TaskStrings()
    data object StageFrozen : TaskStrings()
    data object StageRestoring : TaskStrings()
    data object StagePublishing : TaskStrings()
    data object StageDone : TaskStrings()
    data object StageUnknown : TaskStrings()

    data object OutcomeComplete : TaskStrings()
    data object OutcomePartial : TaskStrings()
    data object OutcomeFailed : TaskStrings()

    data object ProcessPid : TaskStrings()
    data object ProcessStopped : TaskStrings()
    data object RevisionLabel : TaskStrings()

    // 阶段汇总与游标
    data object DiscoverSummaryTitle : TaskStrings()
    data object RestoreSummaryTitle : TaskStrings()
    data object SummaryDexes : TaskStrings()
    data object SummaryClasses : TaskStrings()
    data object SummaryMethods : TaskStrings()
    data object SummaryRestored : TaskStrings()
    data object SummarySkipped : TaskStrings()
    data object SummaryFailed : TaskStrings()

    data object CheckpointTitle : TaskStrings()
    data object CheckpointDiscoverRound : TaskStrings()
    data object CheckpointRestoreCursor : TaskStrings()
    data object CheckpointAttempt : TaskStrings()
    data object CheckpointPending : TaskStrings()

    data object DiagnosticReasonTitle : TaskStrings()
    data object Suggestion : TaskStrings()

    // 选项卡与 DEX 列表
    data object DexProjection : TaskStrings()
    data object EventLogs : TaskStrings()
    data object NoDexCaptured : TaskStrings()
    data object NoDexCapturedHint : TaskStrings()
    data object NoEvents : TaskStrings()
    data object NoEventsHint : TaskStrings()

    data object DexCanonical : TaskStrings()
    data object DexRepaired : TaskStrings()
    data object DexAvailable : TaskStrings()
    data object DexComplete : TaskStrings()
    data object DexSourceDexCache : TaskStrings()
    data object DexSourceCookie : TaskStrings()
    data object DexSourceEarlyMemory : TaskStrings()
    data object DexStatClasses : TaskStrings()
    data object DexStatMethods : TaskStrings()
    data object DexStatCoded : TaskStrings()
    data object DexStatStubs : TaskStrings()
    data object DexStatNative : TaskStrings()

    private data object Bindings : StringsBindings<TaskStrings>(
        Lang.SIMPLIFIED_CHINESE to { item, _ ->
            when (item) {
                Back -> "返回"
                OpenTaskConfig -> "配置"
                ShowFloatingHud -> "小窗"
                HideFloatingHud -> "关小窗"
                StopTask -> "停止任务"
                StoppingTask -> "停止中..."
                ResumeTask -> "继续任务"
                ResumingTask -> "拉起中..."
                RelaunchTask -> "重新拉起"
                ExportArtifacts -> "导出产物 DEX"
                ExportingArtifacts -> "导出中..."
                ExportSuccess -> "已导出 %d 个 DEX 文件至: %s"
                ExportFailed -> "导出产物失败: %s"
                NothingToExport -> "产物目录中暂未发现可导出的 DEX 文件"
                StopSuccess -> "已停止目标进程并清理沙箱注入配置: %s"
                StopFailed -> "停止任务失败: %s"
                ResumeSuccess -> "已重新拉起目标进程继续执行: %s"
                ResumeFailed -> "重新拉起任务失败: %s"
                TaskIdCopied -> "已复制任务 ID: %s"
                TaskDirCopied -> "已复制任务目录: %s"
                DexInfoCopied -> "已复制 DEX 路径与校验信息: %s"
                LogsCopied -> "已复制 %d 条诊断事件日志"
                CopyAllLogs -> "复制日志"
                AutoScrollEnabled -> "实时跟随"
                ScrollToBottom -> "回到底部"

                StatusRunning -> "运行中"
                StatusCompleted -> "已完成"
                StatusFailed -> "执行失败"
                StatusPaused -> "已暂停 (可续跑)"
                StatusStoppedByUser -> "已手动停止"
                StatusProcessExited -> "进程已退出"
                StatusUnknown -> "等待连接"

                StageStarting -> "初始化 (STARTING)"
                StageDiscovering -> "内存扫描 (DISCOVERING)"
                StageFrozen -> "清单冻结 (FROZEN)"
                StageRestoring -> "指令还原 (RESTORING)"
                StagePublishing -> "产物发布 (PUBLISHING)"
                StageDone -> "执行完毕 (DONE)"
                StageUnknown -> "待命 (UNKNOWN)"

                OutcomeComplete -> "完整产出"
                OutcomePartial -> "部分产出"
                OutcomeFailed -> "产出异常"

                ProcessPid -> "PID %d"
                ProcessStopped -> "进程未运行"
                RevisionLabel -> "Rev #%d"

                DiscoverSummaryTitle -> "Discover 内存发现统计"
                RestoreSummaryTitle -> "Restore 指令还原进度"
                SummaryDexes -> "DEX 数"
                SummaryClasses -> "类总数"
                SummaryMethods -> "方法总数"
                SummaryRestored -> "已还原"
                SummarySkipped -> "已跳过"
                SummaryFailed -> "失败"

                CheckpointTitle -> "断点续跑游标 (checkpoint)"
                CheckpointDiscoverRound -> "扫描轮次 #%d"
                CheckpointRestoreCursor -> "类 #%d · 方法 #%d"
                CheckpointAttempt -> "尝试 #%d"
                CheckpointPending -> "待恢复 %d"

                DiagnosticReasonTitle -> "运行时状态诊断"
                Suggestion -> "处置建议：%s"

                DexProjection -> "DEX 映射清单"
                EventLogs -> "诊断事件终端"
                NoDexCaptured -> "暂未捕获到 DEX 结构"
                NoDexCapturedHint -> "正在等待目标应用进程加载 DexFile 并写入 manifest.json..."
                NoEvents -> "暂未收到运行时事件"
                NoEventsHint -> "正在监听目标任务目录下的 events.jsonl 实时事件流..."

                DexCanonical -> "权威主本"
                DexRepaired -> "已回填修复"
                DexAvailable -> "可导出"
                DexComplete -> "结构完整"
                DexSourceDexCache -> "DexCache"
                DexSourceCookie -> "Cookie"
                DexSourceEarlyMemory -> "早期内存"
                DexStatClasses -> "类 %d"
                DexStatMethods -> "方法 %d"
                DexStatCoded -> "有指令 %d"
                DexStatStubs -> "抽取桩 %d"
                DexStatNative -> "Native %d"
            }
        },
        Lang.TRADITIONAL_CHINESE to { item, _ ->
            when (item) {
                Back -> "返回"
                OpenTaskConfig -> "配置"
                ShowFloatingHud -> "小窗"
                HideFloatingHud -> "關小窗"
                StopTask -> "停止任務"
                StoppingTask -> "停止中..."
                ResumeTask -> "繼續任務"
                ResumingTask -> "拉起中..."
                RelaunchTask -> "重新拉起"
                ExportArtifacts -> "匯出產物 DEX"
                ExportingArtifacts -> "匯出中..."
                ExportSuccess -> "已匯出 %d 個 DEX 檔案至: %s"
                ExportFailed -> "匯出產物失敗: %s"
                NothingToExport -> "產物目錄中暫未發現可匯出的 DEX 檔案"
                StopSuccess -> "已停止目標程序並清理沙箱注入配置: %s"
                StopFailed -> "停止任務失敗: %s"
                ResumeSuccess -> "已重新拉起目標程序繼續執行: %s"
                ResumeFailed -> "重新拉起任務失敗: %s"
                TaskIdCopied -> "已複製任務 ID: %s"
                TaskDirCopied -> "已複製任務目錄: %s"
                DexInfoCopied -> "已複製 DEX 路徑與校驗資訊: %s"
                LogsCopied -> "已複製 %d 條診斷事件日誌"
                CopyAllLogs -> "複製日誌"
                AutoScrollEnabled -> "即時跟隨"
                ScrollToBottom -> "回到底部"

                StatusRunning -> "執行中"
                StatusCompleted -> "已完成"
                StatusFailed -> "執行失敗"
                StatusPaused -> "已暫停 (可續跑)"
                StatusStoppedByUser -> "已手動停止"
                StatusProcessExited -> "程序已退出"
                StatusUnknown -> "等待連線"

                StageStarting -> "初始化 (STARTING)"
                StageDiscovering -> "記憶體掃描 (DISCOVERING)"
                StageFrozen -> "清單凍結 (FROZEN)"
                StageRestoring -> "指令還原 (RESTORING)"
                StagePublishing -> "產物發佈 (PUBLISHING)"
                StageDone -> "執行完畢 (DONE)"
                StageUnknown -> "待命 (UNKNOWN)"

                OutcomeComplete -> "完整產出"
                OutcomePartial -> "部分產出"
                OutcomeFailed -> "產出異常"

                ProcessPid -> "PID %d"
                ProcessStopped -> "程序未執行"
                RevisionLabel -> "Rev #%d"

                DiscoverSummaryTitle -> "Discover 記憶體發現統計"
                RestoreSummaryTitle -> "Restore 指令還原進度"
                SummaryDexes -> "DEX 數"
                SummaryClasses -> "類別總數"
                SummaryMethods -> "方法總數"
                SummaryRestored -> "已還原"
                SummarySkipped -> "已跳過"
                SummaryFailed -> "失敗"

                CheckpointTitle -> "斷點續跑游標 (checkpoint)"
                CheckpointDiscoverRound -> "掃描輪次 #%d"
                CheckpointRestoreCursor -> "類別 #%d · 方法 #%d"
                CheckpointAttempt -> "嘗試 #%d"
                CheckpointPending -> "待還原 %d"

                DiagnosticReasonTitle -> "執行階段狀態診斷"
                Suggestion -> "處置建議：%s"

                DexProjection -> "DEX 映射清單"
                EventLogs -> "診斷事件終端"
                NoDexCaptured -> "暫未擷取到 DEX 結構"
                NoDexCapturedHint -> "正在等待目標應用程式載入 DexFile 並寫入 manifest.json..."
                NoEvents -> "暫未收到執行階段事件"
                NoEventsHint -> "正在監聽目標任務目錄下的 events.jsonl 即時事件流..."

                DexCanonical -> "權威主本"
                DexRepaired -> "已回填修復"
                DexAvailable -> "可匯出"
                DexComplete -> "結構完整"
                DexSourceDexCache -> "DexCache"
                DexSourceCookie -> "Cookie"
                DexSourceEarlyMemory -> "早期記憶體"
                DexStatClasses -> "類別 %d"
                DexStatMethods -> "方法 %d"
                DexStatCoded -> "有指令 %d"
                DexStatStubs -> "抽取樁 %d"
                DexStatNative -> "Native %d"
            }
        },
        Lang.ENGLISH to { item, _ ->
            when (item) {
                Back -> "Back"
                OpenTaskConfig -> "Config"
                ShowFloatingHud -> "HUD"
                HideFloatingHud -> "Hide HUD"
                StopTask -> "Stop Task"
                StoppingTask -> "Stopping..."
                ResumeTask -> "Resume Task"
                ResumingTask -> "Resuming..."
                RelaunchTask -> "Relaunch"
                ExportArtifacts -> "Export Artifact DEX"
                ExportingArtifacts -> "Exporting..."
                ExportSuccess -> "Exported %d DEX files to: %s"
                ExportFailed -> "Failed to export artifacts: %s"
                NothingToExport -> "No exportable DEX files found in artifacts"
                StopSuccess -> "Stopped process and cleaned injected config: %s"
                StopFailed -> "Failed to stop task: %s"
                ResumeSuccess -> "Relaunched target process to resume task: %s"
                ResumeFailed -> "Failed to resume task: %s"
                TaskIdCopied -> "Copied task ID: %s"
                TaskDirCopied -> "Copied task directory: %s"
                DexInfoCopied -> "Copied DEX info: %s"
                LogsCopied -> "Copied %d diagnostic event logs"
                CopyAllLogs -> "Copy Logs"
                AutoScrollEnabled -> "Live Tail"
                ScrollToBottom -> "Jump to Bottom"

                StatusRunning -> "Running"
                StatusCompleted -> "Completed"
                StatusFailed -> "Failed"
                StatusPaused -> "Paused (Resumable)"
                StatusStoppedByUser -> "Stopped"
                StatusProcessExited -> "Process Exited"
                StatusUnknown -> "Waiting"

                StageStarting -> "STARTING"
                StageDiscovering -> "DISCOVERING"
                StageFrozen -> "FROZEN"
                StageRestoring -> "RESTORING"
                StagePublishing -> "PUBLISHING"
                StageDone -> "DONE"
                StageUnknown -> "UNKNOWN"

                OutcomeComplete -> "Complete"
                OutcomePartial -> "Partial"
                OutcomeFailed -> "Failed"

                ProcessPid -> "PID %d"
                ProcessStopped -> "Not Running"
                RevisionLabel -> "Rev #%d"

                DiscoverSummaryTitle -> "Discover Memory Summary"
                RestoreSummaryTitle -> "Restore Instruction Progress"
                SummaryDexes -> "DEXes"
                SummaryClasses -> "Classes"
                SummaryMethods -> "Methods"
                SummaryRestored -> "Restored"
                SummarySkipped -> "Skipped"
                SummaryFailed -> "Failed"

                CheckpointTitle -> "Resume Cursor (checkpoint)"
                CheckpointDiscoverRound -> "Round #%d"
                CheckpointRestoreCursor -> "Class #%d · Method #%d"
                CheckpointAttempt -> "Attempt #%d"
                CheckpointPending -> "Pending %d"

                DiagnosticReasonTitle -> "Runtime Diagnostics"
                Suggestion -> "Suggestion: %s"

                DexProjection -> "DEX Projections"
                EventLogs -> "Event Console"
                NoDexCaptured -> "No DEX structures captured yet"
                NoDexCapturedHint -> "Waiting for target process to load DexFiles and emit manifest.json..."
                NoEvents -> "No runtime events received yet"
                NoEventsHint -> "Listening for real-time events from events.jsonl..."

                DexCanonical -> "Canonical"
                DexRepaired -> "Repaired"
                DexAvailable -> "Available"
                DexComplete -> "Complete"
                DexSourceDexCache -> "DexCache"
                DexSourceCookie -> "Cookie"
                DexSourceEarlyMemory -> "EarlyMem"
                DexStatClasses -> "Classes %d"
                DexStatMethods -> "Methods %d"
                DexStatCoded -> "Coded %d"
                DexStatStubs -> "Stubs %d"
                DexStatNative -> "Native %d"
            }
        },
    )
}
