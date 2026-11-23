package com.baimsg.ui.dashboard.strings

import com.baimsg.common.strings.Lang
import com.baimsg.common.strings.Strings
import com.baimsg.common.strings.StringsBindings

/**
 * 控制台（Dashboard Tab）多语言文案。
 */
internal sealed class DashboardStrings : Strings<DashboardStrings>(Bindings) {
    data object Title : DashboardStrings()
    data object RefreshEnv : DashboardStrings()
    data object OpenSettings : DashboardStrings()

    data object EngineHealthy : DashboardStrings()
    data object EngineVerifying : DashboardStrings()
    data object EngineEnvIncomplete : DashboardStrings()
    data object EngineNotReady : DashboardStrings()
    data object EngineSubtitle : DashboardStrings()
    data object RootCheckLabel : DashboardStrings()
    data object RootCheckGranted : DashboardStrings()
    data object RootCheckDenied : DashboardStrings()
    data object ArtCheckLabel : DashboardStrings()
    data object ArtBothPatched : DashboardStrings()
    data object Art64Patched : DashboardStrings()
    data object Art32Patched : DashboardStrings()
    data object ArtChecking : DashboardStrings()
    data object ArtMissing : DashboardStrings()
    data object InstalldCheckLabel : DashboardStrings()
    data object InstalldPatched : DashboardStrings()
    data object InstalldMissing : DashboardStrings()
    data object RootServiceLabel : DashboardStrings()
    data object RootServiceConnected : DashboardStrings()
    data object RootServiceDisconnected : DashboardStrings()
    data object RequestRoot : DashboardStrings()
    data object ReconnectRootService : DashboardStrings()

    data object NoDexoptTitle : DashboardStrings()
    data object NoDexoptCount : DashboardStrings()
    data object NoDexoptEmpty : DashboardStrings()
    data object InjectedConfigsTitle : DashboardStrings()
    data object InjectedConfigsCount : DashboardStrings()
    data object InjectedConfigsCleanable : DashboardStrings()
    data object InjectedConfigsClean : DashboardStrings()

    data object McpTitle : DashboardStrings()
    data object McpRunning : DashboardStrings()
    data object McpStopped : DashboardStrings()

    data object DeviceTitle : DashboardStrings()
    data object TotalTasks : DashboardStrings()
    data object DeviceModel : DashboardStrings()
    data object AndroidVersion : DashboardStrings()
    data object SupportedAbis : DashboardStrings()
    data object NoDexoptPolicyPath : DashboardStrings()

    data object RootDenied : DashboardStrings()
    data object ConfigsCleaned : DashboardStrings()
    data object Copied : DashboardStrings()

    private data object Bindings : StringsBindings<DashboardStrings>(
        Lang.SIMPLIFIED_CHINESE to { item, _ ->
            when (item) {
                Title -> "DexForge 控制台"
                RefreshEnv -> "刷新环境状态"
                OpenSettings -> "设置"
                EngineHealthy -> "DexForge ART 引擎运行正常"
                EngineVerifying -> "Root 已就绪 · 正在校验 ART 补丁"
                EngineEnvIncomplete -> "Root 已就绪 · ART 补丁或 install 校验失败"
                EngineNotReady -> "运行环境未就绪 (缺少 Root 权限)"
                EngineSubtitle -> "Protocol Schema v1 · Global Mount Namespace"
                RootCheckLabel -> "Root 特权与全局命名空间"
                RootCheckGranted -> "已授权 (MOUNT_MASTER)"
                RootCheckDenied -> "未授权"
                ArtCheckLabel -> "ART 运行时补丁 (libart.so)"
                ArtBothPatched -> "arm64 + armv7a SHA-256 校验通过"
                Art64Patched -> "arm64-v8a SHA-256 校验通过"
                Art32Patched -> "armeabi-v7a SHA-256 校验通过"
                ArtChecking -> "检测中…"
                ArtMissing -> "未通过 release.json 校验"
                InstalldCheckLabel -> "免编译守护进程 (installd)"
                InstalldPatched -> "SHA-256 校验通过"
                InstalldMissing -> "未校验通过"
                RootServiceLabel -> "特权 Binder 隧道 (RootService)"
                RootServiceConnected -> "已连接 (UID: 0)"
                RootServiceDisconnected -> "未连接 (使用 Shell 回退)"
                RequestRoot -> "立即请求 Root 权限并连接"
                ReconnectRootService -> "重新连接特权 Binder 隧道"
                NoDexoptTitle -> "免预编译 (no-dexopt)"
                NoDexoptCount -> "%d 个应用"
                NoDexoptEmpty -> "暂未接管应用"
                InjectedConfigsTitle -> "注入配置管控"
                InjectedConfigsCount -> "%d 个生效中"
                InjectedConfigsCleanable -> "点击一键清理残留"
                InjectedConfigsClean -> "环境干净无残留"
                McpTitle -> "MCP AI 协同服务 (SSE Server)"
                McpRunning -> "运行中 · 端口 %d · 活跃连接 %d"
                McpStopped -> "已关闭 · 开启后可通过 Cursor / Claude / Antigravity 操控脱壳"
                DeviceTitle -> "系统环境与任务概览"
                TotalTasks -> "累计任务: %d"
                DeviceModel -> "设备型号"
                AndroidVersion -> "Android 版本"
                SupportedAbis -> "支持指令集 (ABIs)"
                NoDexoptPolicyPath -> "免编译白名单路径"
                RootDenied -> "未获取到 Root 授权，请检查 KernelSU / Magisk"
                ConfigsCleaned -> "已清理 %d 个应用的残留脱壳配置"
                Copied -> "已复制: %s"
            }
        },
        Lang.TRADITIONAL_CHINESE to { item, _ ->
            when (item) {
                Title -> "DexForge 控制台"
                RefreshEnv -> "重新整理環境狀態"
                OpenSettings -> "設定"
                EngineHealthy -> "DexForge ART 引擎運作正常"
                EngineVerifying -> "Root 已就緒 · 正在校驗 ART 修補"
                EngineEnvIncomplete -> "Root 已就緒 · ART 修補或 install 驗證失敗"
                EngineNotReady -> "執行環境未就緒 (缺少 Root 權限)"
                EngineSubtitle -> "Protocol Schema v1 · Global Mount Namespace"
                RootCheckLabel -> "Root 特權與全域命名空間"
                RootCheckGranted -> "已授權 (MOUNT_MASTER)"
                RootCheckDenied -> "未授權"
                ArtCheckLabel -> "ART 執行階段修補 (libart.so)"
                ArtBothPatched -> "arm64 + armv7a SHA-256 校驗通過"
                Art64Patched -> "arm64-v8a SHA-256 校驗通過"
                Art32Patched -> "armeabi-v7a SHA-256 校驗通過"
                ArtChecking -> "檢測中…"
                ArtMissing -> "未通過 release.json 校驗"
                InstalldCheckLabel -> "免編譯守護程序 (installd)"
                InstalldPatched -> "SHA-256 校驗通過"
                InstalldMissing -> "未校驗通過"
                RootServiceLabel -> "特權 Binder 隧道 (RootService)"
                RootServiceConnected -> "已連線 (UID: 0)"
                RootServiceDisconnected -> "未連線 (使用 Shell 備援)"
                RequestRoot -> "立即請求 Root 權限並連線"
                ReconnectRootService -> "重新連線特權 Binder 隧道"
                NoDexoptTitle -> "免預編譯 (no-dexopt)"
                NoDexoptCount -> "%d 個應用程式"
                NoDexoptEmpty -> "暫未接管應用程式"
                InjectedConfigsTitle -> "注入配置管控"
                InjectedConfigsCount -> "%d 個生效中"
                InjectedConfigsCleanable -> "點擊一鍵清理殘留"
                InjectedConfigsClean -> "環境乾淨無殘留"
                McpTitle -> "MCP AI 協同服務 (SSE Server)"
                McpRunning -> "執行中 · 連接埠 %d · 活躍連線 %d"
                McpStopped -> "已關閉 · 開啟後可透過 Cursor / Claude / Antigravity 操控脫殼"
                DeviceTitle -> "系統環境與任務概覽"
                TotalTasks -> "累計任務: %d"
                DeviceModel -> "裝置型號"
                AndroidVersion -> "Android 版本"
                SupportedAbis -> "支援指令集 (ABIs)"
                NoDexoptPolicyPath -> "免編譯白名單路徑"
                RootDenied -> "未取得 Root 授權，請檢查 KernelSU / Magisk"
                ConfigsCleaned -> "已清理 %d 個應用程式的殘留脫殼配置"
                Copied -> "已複製: %s"
            }
        },
        Lang.ENGLISH to { item, _ ->
            when (item) {
                Title -> "DexForge Dashboard"
                RefreshEnv -> "Refresh environment"
                OpenSettings -> "Settings"
                EngineHealthy -> "DexForge ART engine is healthy"
                EngineVerifying -> "Root ready · verifying ART patch"
                EngineEnvIncomplete -> "Root ready · ART patch or install failed"
                EngineNotReady -> "Environment not ready (root missing)"
                EngineSubtitle -> "Protocol Schema v1 · Global Mount Namespace"
                RootCheckLabel -> "Root & global mount namespace"
                RootCheckGranted -> "Granted (MOUNT_MASTER)"
                RootCheckDenied -> "Not granted"
                ArtCheckLabel -> "ART runtime patch (libart.so)"
                ArtBothPatched -> "arm64 + armv7a SHA-256 verified"
                Art64Patched -> "arm64-v8a SHA-256 verified"
                Art32Patched -> "armeabi-v7a SHA-256 verified"
                ArtChecking -> "Checking…"
                ArtMissing -> "Failed release.json verification"
                InstalldCheckLabel -> "No-dexopt daemon (installd)"
                InstalldPatched -> "SHA-256 verified"
                InstalldMissing -> "Not verified"
                RootServiceLabel -> "Privileged Binder tunnel (RootService)"
                RootServiceConnected -> "Connected (UID: 0)"
                RootServiceDisconnected -> "Not connected (shell fallback)"
                RequestRoot -> "Request root and connect"
                ReconnectRootService -> "Reconnect Binder tunnel"
                NoDexoptTitle -> "No-dexopt"
                NoDexoptCount -> "%d apps"
                NoDexoptEmpty -> "No apps managed"
                InjectedConfigsTitle -> "Injected configs"
                InjectedConfigsCount -> "%d active"
                InjectedConfigsCleanable -> "Tap to clean up"
                InjectedConfigsClean -> "Clean, nothing left over"
                McpTitle -> "MCP AI service (SSE server)"
                McpRunning -> "Running · port %d · %d active clients"
                McpStopped -> "Off · turn on to drive DexForge from Cursor / Claude / Antigravity"
                DeviceTitle -> "System & task overview"
                TotalTasks -> "Total tasks: %d"
                DeviceModel -> "Device"
                AndroidVersion -> "Android version"
                SupportedAbis -> "Supported ABIs"
                NoDexoptPolicyPath -> "No-dexopt list path"
                RootDenied -> "Root access denied; check KernelSU / Magisk"
                ConfigsCleaned -> "Cleaned leftover configs for %d apps"
                Copied -> "Copied: %s"
            }
        },
    )
}
