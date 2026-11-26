package com.baimsg.ui.tasks.config.strings

import com.baimsg.common.strings.Lang
import com.baimsg.common.strings.Strings
import com.baimsg.common.strings.StringsBindings

internal sealed class TaskConfigStrings : Strings<TaskConfigStrings>(Bindings) {
    data object Back : TaskConfigStrings()
    data object ConfigTitle : TaskConfigStrings()
    data object ConfigSubtitle : TaskConfigStrings()
    data object ConfigResetDefaults : TaskConfigStrings()
    data object System : TaskConfigStrings()
    data object User : TaskConfigStrings()
    data object PackageCopied : TaskConfigStrings()
    data object JsonCopied : TaskConfigStrings()
    data object NoLaunchableActivityWarning : TaskConfigStrings()
    data object StageDiscover : TaskConfigStrings()
    data object StageDiscoverShort : TaskConfigStrings()
    data object StageDiscoverDesc : TaskConfigStrings()
    data object StageRestore : TaskConfigStrings()
    data object StageRestoreShort : TaskConfigStrings()
    data object StageRestoreDesc : TaskConfigStrings()
    data object NoDexoptToggle : TaskConfigStrings()
    data object NoDexoptDesc : TaskConfigStrings()
    data object NoDexoptActive : TaskConfigStrings()
    data object NoDexoptInactive : TaskConfigStrings()
    data object NoDexoptEnabledSuccess : TaskConfigStrings()
    data object NoDexoptDisabledSuccess : TaskConfigStrings()
    data object NoDexoptUpdateFailed : TaskConfigStrings()
    data object RuntimeBudgetSection : TaskConfigStrings()
    data object DiscoverMaxRuntimeSec : TaskConfigStrings()
    data object RestoreMaxRuntimeSec : TaskConfigStrings()
    data object ActiveStage : TaskConfigStrings()
    data object DiscoverCoreSection : TaskConfigStrings()
    data object DiscoverEarlyCapture : TaskConfigStrings()
    data object DiscoverEarlyCaptureDesc : TaskConfigStrings()
    data object RestoreCoreSection : TaskConfigStrings()
    data object RestoreCandidateMode : TaskConfigStrings()
    data object RestoreModeDeclaredAll : TaskConfigStrings()
    data object RestoreModeDeclaredAllDesc : TaskConfigStrings()
    data object RestoreModeStub : TaskConfigStrings()
    data object RestoreModeStubDesc : TaskConfigStrings()
    data object RestoreStubKinds : TaskConfigStrings()
    data object RestoreIncludeConstructors : TaskConfigStrings()
    data object RestoreIncludeConstructorsDesc : TaskConfigStrings()
    data object RestoreInitializeClasses : TaskConfigStrings()
    data object RestoreInitializeClassesDesc : TaskConfigStrings()
    data object RestoreProtectionSection : TaskConfigStrings()
    data object RestoreProtectJavaTermination : TaskConfigStrings()
    data object RestoreProtectJavaTerminationDesc : TaskConfigStrings()
    data object RestoreProtectUncaughtException : TaskConfigStrings()
    data object RestoreProtectUncaughtExceptionDesc : TaskConfigStrings()
    data object AdvancedOptions : TaskConfigStrings()
    data object AdvancedOptionsDesc : TaskConfigStrings()
    data object AdvancedTargetAndTaskSection : TaskConfigStrings()
    data object TargetProcessName : TaskConfigStrings()
    data object TargetProcessMain : TaskConfigStrings()
    data object TargetProcessAny : TaskConfigStrings()
    data object TargetProcessPlaceholder : TaskConfigStrings()
    data object TargetIncludeChildProcesses : TaskConfigStrings()
    data object TargetIncludeChildProcessesDesc : TaskConfigStrings()
    data object TaskIdLabel : TaskConfigStrings()
    data object TaskSkipIfCompleted : TaskConfigStrings()
    data object TaskSkipIfCompletedDesc : TaskConfigStrings()
    data object DiscoverTimingSection : TaskConfigStrings()
    data object DiscoverFirstScanDelaySec : TaskConfigStrings()
    data object DiscoverEarlyCaptureMinSec : TaskConfigStrings()
    data object DiscoverActiveScanIntervalSec : TaskConfigStrings()
    data object DiscoverIdleScanIntervalSec : TaskConfigStrings()
    data object DiscoverFinishIdleRounds : TaskConfigStrings()
    data object DiscoverCookieMaxAttempts : TaskConfigStrings()
    data object DiscoverMaxDexRecords : TaskConfigStrings()
    data object RestoreAdvancedSection : TaskConfigStrings()
    data object RestoreStallTimeoutSec : TaskConfigStrings()
    data object RestoreStallDisabled : TaskConfigStrings()
    data object RestoreDexIdsLabel : TaskConfigStrings()
    data object RestoreDexIdsPlaceholder : TaskConfigStrings()
    data object RestoreDexIdsDesc : TaskConfigStrings()
    data object JsonPreviewTitle : TaskConfigStrings()
    data object JsonPreviewDesc : TaskConfigStrings()
    data object CopyJson : TaskConfigStrings()
    data object ConfigLoadedBadge : TaskConfigStrings()
    data object CleanConfig : TaskConfigStrings()
    data object ConfigCleanedSuccess : TaskConfigStrings()
    data object ConfigCleanFailed : TaskConfigStrings()
    data object GenerateNewTaskId : TaskConfigStrings()
    data object CustomizedCountBadge : TaskConfigStrings()
    data object ConfigSaveSuccess : TaskConfigStrings()
    data object ConfigSaveFailed : TaskConfigStrings()
    data object TaskStartFailed : TaskConfigStrings()
    data object SavingConfig : TaskConfigStrings()
    data object SaveConfig : TaskConfigStrings()
    data object StartingTask : TaskConfigStrings()
    data object SaveAndStartTask : TaskConfigStrings()

    private data object Bindings : StringsBindings<TaskConfigStrings>(
        Lang.SIMPLIFIED_CHINESE to { item, _ ->
            when (item) {
                Back -> "返回"
                ConfigTitle -> "脱壳任务配置"
                ConfigSubtitle -> "Protocol V1"
                ConfigResetDefaults -> "重置默认"
                System -> "系统"
                User -> "用户"
                PackageCopied -> "已复制包名: %s"
                JsonCopied -> "已复制 task.json 配置"
                NoLaunchableActivityWarning -> "该应用未声明 Launcher 入口 Activity，冷启动可能需手动拉起进程"
                StageDiscover -> "Discover 模式（内存 DEX 扫描转储）"
                StageDiscoverShort -> "Discover 扫描转储"
                StageDiscoverDesc -> "快速枚举并转储目标进程内存中已加载的所有 DexFile 快照。"
                StageRestore -> "Restore 模式（指令级抽取与还原）"
                StageRestoreShort -> "Restore 指令还原"
                StageRestoreDesc -> "先执行内存 DEX 发现，再动态拦截并回填被抽取的 CodeItem 指令。"
                NoDexoptToggle -> "no-dexopt 免预编译白名单"
                NoDexoptDesc -> "实时写入系统 installd 免编译名单，强制解释执行以保障 ART 钩子生效。"
                NoDexoptActive -> "已生效"
                NoDexoptInactive -> "未开启"
                NoDexoptEnabledSuccess -> "已加入 no-dexopt 免编译白名单: %s"
                NoDexoptDisabledSuccess -> "已从 no-dexopt 免编译白名单移除: %s"
                NoDexoptUpdateFailed -> "更新 no-dexopt 策略失败"
                RuntimeBudgetSection -> "运行超时预算"
                DiscoverMaxRuntimeSec -> "Discover 扫描超时预算"
                RestoreMaxRuntimeSec -> "Restore 还原超时预算"
                ActiveStage -> "执行阶段"
                DiscoverCoreSection -> "Discover 核心策略"
                DiscoverEarlyCapture -> "启用早期内存捕获"
                DiscoverEarlyCaptureDesc -> "在应用进程初始化早期主动介入扫描内存 DEX，防止加固壳提前卸载。"
                RestoreCoreSection -> "Restore 还原策略与保护"
                RestoreCandidateMode -> "候选方法选择策略"
                RestoreModeDeclaredAll -> "全量声明方法 (declared_all)"
                RestoreModeDeclaredAllDesc -> "遍历并尝试还原类定义中所有已声明的方法指令，覆盖最完整。"
                RestoreModeStub -> "桩函数特征过滤 (stub)"
                RestoreModeStubDesc -> "仅针对命中典型抽取桩指令特征的方法执行还原，速度更快。"
                RestoreStubKinds -> "匹配的抽取桩指令类型 (stub_kinds)"
                RestoreIncludeConstructors -> "包含构造函数 (<init> / <clinit>)"
                RestoreIncludeConstructorsDesc -> "一并还原实例构造器与静态类初始化块中的指令。"
                RestoreInitializeClasses -> "还原前主动初始化目标类"
                RestoreInitializeClassesDesc -> "强制触发类初始化以促使加固壳完成静态解密回填。"
                RestoreProtectionSection -> "运行时安全保护 (protection)"
                RestoreProtectJavaTermination -> "拦截进程自杀调用"
                RestoreProtectJavaTerminationDesc -> "阻止 fake invoke 期间触发 System.exit 或 Process.killProcess。"
                RestoreProtectUncaughtException -> "拦截未捕获 Java 异常"
                RestoreProtectUncaughtExceptionDesc -> "吞掉指令还原试探期间抛出的异常，防止目标进程崩溃退出。"
                AdvancedOptions -> "高级协议参数"
                AdvancedOptionsDesc -> "进程目标、扫描时序、Cookie 探测与看门狗参数"
                AdvancedTargetAndTaskSection -> "进程目标与任务标识 (target & task)"
                TargetProcessName -> "目标限定进程名"
                TargetProcessMain -> "主进程"
                TargetProcessAny -> "不限进程"
                TargetProcessPlaceholder -> "留空表示匹配应用下任意进程"
                TargetIncludeChildProcesses -> "同时监控并脱壳子进程"
                TargetIncludeChildProcessesDesc -> "对目标包名派生的 :push / :webview 等子进程一并注入生效。"
                TaskIdLabel -> "任务唯一标识 (task.id)"
                TaskSkipIfCompleted -> "已完成则跳过 (skip_if_completed)"
                TaskSkipIfCompletedDesc -> "当相同 task.id 的输出目录已标记完成时不再重复执行。"
                DiscoverTimingSection -> "Discover 扫描时序与容量 (discover)"
                DiscoverFirstScanDelaySec -> "首次全量扫描延迟"
                DiscoverEarlyCaptureMinSec -> "早期捕获最短观察时长"
                DiscoverActiveScanIntervalSec -> "活跃期轮询扫描间隔"
                DiscoverIdleScanIntervalSec -> "空闲期轮询扫描间隔"
                DiscoverFinishIdleRounds -> "无新增 DEX 收敛轮数"
                DiscoverCookieMaxAttempts -> "Cookie 最大探测尝试次数"
                DiscoverMaxDexRecords -> "最大捕获 DEX 数量上限"
                RestoreAdvancedSection -> "Restore 看门狗与目标过滤 (restore)"
                RestoreStallTimeoutSec -> "还原停滞看门狗超时"
                RestoreStallDisabled -> "0s (关闭)"
                RestoreDexIdsLabel -> "限定还原 DEX ID 列表 (dex_ids)"
                RestoreDexIdsPlaceholder -> "如 dex_0, dex_1（留空表示还原全部 DEX）"
                RestoreDexIdsDesc -> "多个 dex_id 用逗号分隔；留空时自动对 Discover 发现的全部 DEX 执行还原。"
                JsonPreviewTitle -> "协议 JSON 实时预览 (task.json)"
                JsonPreviewDesc -> "检视即将注入到目标沙箱的完整 Protocol V1 配置"
                CopyJson -> "复制 JSON"
                ConfigLoadedBadge -> "已加载现有配置"
                CleanConfig -> "清除配置"
                ConfigCleanedSuccess -> "已清除注入配置: %s"
                ConfigCleanFailed -> "清除注入配置失败"
                GenerateNewTaskId -> "刷新生成新任务 ID"
                CustomizedCountBadge -> "已自定义 %d 项"
                ConfigSaveSuccess -> "配置已保存: %s"
                ConfigSaveFailed -> "保存任务配置失败"
                TaskStartFailed -> "启动脱壳任务失败"
                SavingConfig -> "保存中..."
                SaveConfig -> "保存配置"
                StartingTask -> "正在启动..."
                SaveAndStartTask -> "保存并启动"
            }
        },
        Lang.TRADITIONAL_CHINESE to { item, _ ->
            when (item) {
                Back -> "返回"
                ConfigTitle -> "脫殼任務配置"
                ConfigSubtitle -> "Protocol V1"
                ConfigResetDefaults -> "重置預設"
                System -> "系統"
                User -> "使用者"
                PackageCopied -> "已複製套件名稱: %s"
                JsonCopied -> "已複製 task.json 配置"
                NoLaunchableActivityWarning -> "該應用未宣告 Launcher 入口 Activity，冷啟動可能需手動拉起程序"
                StageDiscover -> "Discover 模式（記憶體 DEX 掃描轉儲）"
                StageDiscoverShort -> "Discover 掃描轉儲"
                StageDiscoverDesc -> "快速列舉並轉儲目標程序記憶體中已載入的所有 DexFile 快照。"
                StageRestore -> "Restore 模式（指令級抽取與還原）"
                StageRestoreShort -> "Restore 指令還原"
                StageRestoreDesc -> "先執行記憶體 DEX 發現，再動態攔截並回填被抽取的 CodeItem 指令。"
                NoDexoptToggle -> "no-dexopt 免預編譯白名單"
                NoDexoptDesc -> "即時寫入系統 installd 免編譯名單，強制直譯執行以保障 ART 鉤子生效。"
                NoDexoptActive -> "已生效"
                NoDexoptInactive -> "未開啟"
                NoDexoptEnabledSuccess -> "已加入 no-dexopt 免編譯白名單: %s"
                NoDexoptDisabledSuccess -> "已從 no-dexopt 免編譯白名單移除: %s"
                NoDexoptUpdateFailed -> "更新 no-dexopt 策略失敗"
                RuntimeBudgetSection -> "執行逾時預算"
                DiscoverMaxRuntimeSec -> "Discover 掃描逾時預算"
                RestoreMaxRuntimeSec -> "Restore 還原逾時預算"
                ActiveStage -> "執行階段"
                DiscoverCoreSection -> "Discover 核心策略"
                DiscoverEarlyCapture -> "啟用早期記憶體捕獲"
                DiscoverEarlyCaptureDesc -> "在應用程式初始化早期主動介入掃描記憶體 DEX，防止加固殼提前卸載。"
                RestoreCoreSection -> "Restore 還原策略與保護"
                RestoreCandidateMode -> "候選方法選擇策略"
                RestoreModeDeclaredAll -> "全量宣告方法 (declared_all)"
                RestoreModeDeclaredAllDesc -> "遍歷並嘗試還原類別定義中所有已宣告的方法指令，覆蓋最完整。"
                RestoreModeStub -> "樁函數特徵過濾 (stub)"
                RestoreModeStubDesc -> "僅針對命中典型抽取樁指令特徵的方法執行還原，速度更快。"
                RestoreStubKinds -> "匹配的抽取樁指令類型 (stub_kinds)"
                RestoreIncludeConstructors -> "包含建構子 (<init> / <clinit>)"
                RestoreIncludeConstructorsDesc -> "一併還原實例建構子與靜態類別初始化區塊中的指令。"
                RestoreInitializeClasses -> "還原前主動初始化目標類別"
                RestoreInitializeClassesDesc -> "強制觸發類別初始化以促使加固殼完成靜態解密回填。"
                RestoreProtectionSection -> "執行階段安全保護 (protection)"
                RestoreProtectJavaTermination -> "攔截程序自殺呼叫"
                RestoreProtectJavaTerminationDesc -> "阻止 fake invoke 期間觸發 System.exit 或 Process.killProcess。"
                RestoreProtectUncaughtException -> "攔截未捕獲 Java 例外"
                RestoreProtectUncaughtExceptionDesc -> "吞掉指令還原試探期間拋出的例外，防止目標程序崩潰退出。"
                AdvancedOptions -> "進階協定參數"
                AdvancedOptionsDesc -> "程序目標、掃描時序、Cookie 探測與看門狗參數"
                AdvancedTargetAndTaskSection -> "程序目標與任務標識 (target & task)"
                TargetProcessName -> "目標限定程序名"
                TargetProcessMain -> "主程序"
                TargetProcessAny -> "不限程序"
                TargetProcessPlaceholder -> "留空表示匹配應用下任意程序"
                TargetIncludeChildProcesses -> "同時監控並脫殼子程序"
                TargetIncludeChildProcessesDesc -> "對目標套件派生的 :push / :webview 等子程序一併注入生效。"
                TaskIdLabel -> "任務唯一標識 (task.id)"
                TaskSkipIfCompleted -> "已完成則跳過 (skip_if_completed)"
                TaskSkipIfCompletedDesc -> "當相同 task.id 的輸出目錄已標記完成時不再重複執行。"
                DiscoverTimingSection -> "Discover 掃描時序與容量 (discover)"
                DiscoverFirstScanDelaySec -> "首次全量掃描延遲"
                DiscoverEarlyCaptureMinSec -> "早期捕獲最短觀察時長"
                DiscoverActiveScanIntervalSec -> "活躍期輪詢掃描間隔"
                DiscoverIdleScanIntervalSec -> "閒置期輪詢掃描間隔"
                DiscoverFinishIdleRounds -> "無新增 DEX 收斂輪數"
                DiscoverCookieMaxAttempts -> "Cookie 最大探測嘗試次數"
                DiscoverMaxDexRecords -> "最大捕獲 DEX 數量上限"
                RestoreAdvancedSection -> "Restore 看門狗與目標過濾 (restore)"
                RestoreStallTimeoutSec -> "還原停滯看門狗逾時"
                RestoreStallDisabled -> "0s (關閉)"
                RestoreDexIdsLabel -> "限定還原 DEX ID 清單 (dex_ids)"
                RestoreDexIdsPlaceholder -> "如 dex_0, dex_1（留空表示還原全部 DEX）"
                RestoreDexIdsDesc -> "多個 dex_id 用逗號分隔；留空時自動對 Discover 發現的全部 DEX 執行還原。"
                JsonPreviewTitle -> "協定 JSON 即時預覽 (task.json)"
                JsonPreviewDesc -> "檢視即將注入到目標沙箱的完整 Protocol V1 配置"
                CopyJson -> "複製 JSON"
                ConfigLoadedBadge -> "已載入現有配置"
                CleanConfig -> "清除配置"
                ConfigCleanedSuccess -> "已清除注入配置: %s"
                ConfigCleanFailed -> "清除注入配置失敗"
                GenerateNewTaskId -> "重新整理生成新任務 ID"
                CustomizedCountBadge -> "已自訂 %d 項"
                ConfigSaveSuccess -> "配置已儲存: %s"
                ConfigSaveFailed -> "儲存任務配置失敗"
                TaskStartFailed -> "啟動脫殼任務失敗"
                SavingConfig -> "儲存中..."
                SaveConfig -> "儲存配置"
                StartingTask -> "正在啟動..."
                SaveAndStartTask -> "儲存並啟動"
            }
        },
        Lang.ENGLISH to { item, _ ->
            when (item) {
                Back -> "Back"
                ConfigTitle -> "Task Configuration"
                ConfigSubtitle -> "Protocol V1"
                ConfigResetDefaults -> "Reset Defaults"
                System -> "System"
                User -> "User"
                PackageCopied -> "Copied package: %s"
                JsonCopied -> "Copied task.json configuration"
                NoLaunchableActivityWarning -> "No launchable activity declared; process may need manual launch"
                StageDiscover -> "Discover Mode (Memory DEX Dump)"
                StageDiscoverShort -> "Discover Dump"
                StageDiscoverDesc -> "Quickly enumerate and dump all loaded DexFiles in process memory."
                StageRestore -> "Restore Mode (Instruction Recovery)"
                StageRestoreShort -> "Restore Instructions"
                StageRestoreDesc -> "Discover in-memory DEX files and dynamically reconstruct extracted CodeItems."
                NoDexoptToggle -> "no-dexopt Whitelist Policy"
                NoDexoptDesc -> "Update installd whitelist in real time to force interpreter mode for ART hooks."
                NoDexoptActive -> "Active"
                NoDexoptInactive -> "Off"
                NoDexoptEnabledSuccess -> "Added to no-dexopt whitelist: %s"
                NoDexoptDisabledSuccess -> "Removed from no-dexopt whitelist: %s"
                NoDexoptUpdateFailed -> "Failed to update no-dexopt policy"
                RuntimeBudgetSection -> "Runtime Timeout Budgets"
                DiscoverMaxRuntimeSec -> "Discover Stage Timeout"
                RestoreMaxRuntimeSec -> "Restore Stage Timeout"
                ActiveStage -> "Execution Stage"
                DiscoverCoreSection -> "Discover Core Strategy"
                DiscoverEarlyCapture -> "Early in-memory capture"
                DiscoverEarlyCaptureDesc -> "Actively scan in-memory DEX files during early process startup."
                RestoreCoreSection -> "Restore Strategy & Protection"
                RestoreCandidateMode -> "Candidate Selection Mode"
                RestoreModeDeclaredAll -> "All Declared Methods (declared_all)"
                RestoreModeDeclaredAllDesc -> "Iterate and restore instructions for all declared methods."
                RestoreModeStub -> "Stub Pattern Filter (stub)"
                RestoreModeStubDesc -> "Restore only methods matching typical stub instructions."
                RestoreStubKinds -> "Matched stub instruction kinds (stub_kinds)"
                RestoreIncludeConstructors -> "Include constructors (<init> / <clinit>)"
                RestoreIncludeConstructorsDesc -> "Restore instructions for instance and static class initializers."
                RestoreInitializeClasses -> "Actively initialize classes before restore"
                RestoreInitializeClassesDesc -> "Trigger class initialization to force static decryption hooks."
                RestoreProtectionSection -> "Runtime Safety Protection (protection)"
                RestoreProtectJavaTermination -> "Intercept process termination"
                RestoreProtectJavaTerminationDesc -> "Block System.exit and Process.killProcess during fake invoke."
                RestoreProtectUncaughtException -> "Intercept uncaught exceptions"
                RestoreProtectUncaughtExceptionDesc -> "Swallow uncaught Java exceptions during method restoration."
                AdvancedOptions -> "Advanced Protocol Parameters"
                AdvancedOptionsDesc -> "Process target, scan timings, cookie attempts, and watchdog"
                AdvancedTargetAndTaskSection -> "Target Process & Task Identity (target & task)"
                TargetProcessName -> "Target process filter"
                TargetProcessMain -> "Main Process"
                TargetProcessAny -> "Any Process"
                TargetProcessPlaceholder -> "Leave empty to match any process of this package"
                TargetIncludeChildProcesses -> "Include child processes"
                TargetIncludeChildProcessesDesc -> "Inject and hook child processes (:push, :webview, etc.) spawned by target."
                TaskIdLabel -> "Task Identifier (task.id)"
                TaskSkipIfCompleted -> "Skip if completed (skip_if_completed)"
                TaskSkipIfCompletedDesc -> "Skip execution if the same task.id is already marked completed."
                DiscoverTimingSection -> "Discover Scan Timings & Limits (discover)"
                DiscoverFirstScanDelaySec -> "First full scan delay"
                DiscoverEarlyCaptureMinSec -> "Early capture min duration"
                DiscoverActiveScanIntervalSec -> "Active scan polling interval"
                DiscoverIdleScanIntervalSec -> "Idle scan polling interval"
                DiscoverFinishIdleRounds -> "Idle rounds before convergence"
                DiscoverCookieMaxAttempts -> "Cookie max probe attempts"
                DiscoverMaxDexRecords -> "Max captured DEX records"
                RestoreAdvancedSection -> "Restore Watchdog & DEX Filter (restore)"
                RestoreStallTimeoutSec -> "Restore stall watchdog timeout"
                RestoreStallDisabled -> "0s (Off)"
                RestoreDexIdsLabel -> "Target DEX IDs filter (dex_ids)"
                RestoreDexIdsPlaceholder -> "e.g. dex_0, dex_1 (empty = restore all DEXes)"
                RestoreDexIdsDesc -> "Comma-separated dex_id list; leave empty to restore all discovered DEX files."
                JsonPreviewTitle -> "Live Protocol JSON Preview (task.json)"
                JsonPreviewDesc -> "Inspect the exact Protocol V1 payload to be injected"
                CopyJson -> "Copy JSON"
                ConfigLoadedBadge -> "Loaded Existing Config"
                CleanConfig -> "Clean"
                ConfigCleanedSuccess -> "Cleaned injected config: %s"
                ConfigCleanFailed -> "Failed to clean injected config"
                GenerateNewTaskId -> "Generate new task ID"
                CustomizedCountBadge -> "%d customized"
                ConfigSaveSuccess -> "Config saved: %s"
                ConfigSaveFailed -> "Failed to save task config"
                TaskStartFailed -> "Failed to start unpacking task"
                SavingConfig -> "Saving..."
                SaveConfig -> "Save"
                StartingTask -> "Starting..."
                SaveAndStartTask -> "Save & Start"
            }
        },
    )
}
