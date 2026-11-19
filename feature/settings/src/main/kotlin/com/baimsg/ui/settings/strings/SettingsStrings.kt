package com.baimsg.ui.settings.strings

import com.baimsg.common.strings.Lang
import com.baimsg.common.strings.Strings
import com.baimsg.common.strings.StringsBindings

internal sealed class SettingsStrings : Strings<SettingsStrings>(Bindings) {
    data object Title : SettingsStrings()
    data object Back : SettingsStrings()
    data object Tutorial : SettingsStrings()
    data object TutorialSummary : SettingsStrings()
    data object Root : SettingsStrings()
    data object RootSummary : SettingsStrings()
    data object RootRequesting : SettingsStrings()
    data object RootGranted : SettingsStrings()
    data object RootFailed : SettingsStrings()
    data object RootService : SettingsStrings()
    data object RootServiceConnected : SettingsStrings()
    data object RootServiceDisconnected : SettingsStrings()
    data object RootServiceUnavailable : SettingsStrings()
    data object McpServer : SettingsStrings()
    data object McpRunning : SettingsStrings()
    data object McpSummary : SettingsStrings()

    private data object Bindings : StringsBindings<SettingsStrings>(
        Lang.SIMPLIFIED_CHINESE to { item, _ ->
            when (item) {
                Title -> "设置"
                Back -> "返回"
                Tutorial -> "查看使用教程"
                TutorialSummary -> "重新查看首次启动时的设置说明"
                Root -> "获取 Root 权限"
                RootSummary -> "请求设备上已有的 su 授权"
                RootRequesting -> "正在请求 Root 权限…"
                RootGranted -> "Root 权限已获取"
                RootFailed -> "未获取 Root 权限，点击重试"
                RootService -> "特权 Binder 隧道 (Root Service)"
                RootServiceConnected -> "已连接 (UID: 0) | 系统级 API 直接通过 Binder IPC 特权执行"
                RootServiceDisconnected -> "未连接 (点击连接) | 当前通过 Shell 命令行执行"
                RootServiceUnavailable -> "未就绪 | 需要先授予 Root 权限"
                McpServer -> "内置 MCP Server (AI 协同)"
                McpRunning -> "运行中 (端口: %d, 活跃连接: %d) | adb forward tcp:%d tcp:%d"
                McpSummary -> "轻量级 Model Context Protocol 服务端，支持接入 Cursor / Claude / Antigravity"
            }
        },
        Lang.TRADITIONAL_CHINESE to { item, _ ->
            when (item) {
                Title -> "設定"
                Back -> "返回"
                Tutorial -> "檢視使用教學"
                TutorialSummary -> "重新檢視首次啟動時的設定說明"
                Root -> "取得 Root 權限"
                RootSummary -> "請求裝置上現有的 su 授權"
                RootRequesting -> "正在請求 Root 權限…"
                RootGranted -> "Root 權限已取得"
                RootFailed -> "未取得 Root 權限，點擊重試"
                RootService -> "特權 Binder 隧道 (Root Service)"
                RootServiceConnected -> "已連線 (UID: 0) | 系統級 API 直接透過 Binder IPC 特權執行"
                RootServiceDisconnected -> "未連線 (點擊連線) | 目前透過 Shell 命令列執行"
                RootServiceUnavailable -> "未就緒 | 需要先授予 Root 權限"
                McpServer -> "內建 MCP Server (AI 協同)"
                McpRunning -> "執行中 (連接埠: %d, 活躍連線: %d) | adb forward tcp:%d tcp:%d"
                McpSummary -> "輕量級 Model Context Protocol 服務端，支援接入 Cursor / Claude / Antigravity"
            }
        },
        Lang.ENGLISH to { item, _ ->
            when (item) {
                Title -> "Settings"
                Back -> "Back"
                Tutorial -> "View tutorial"
                TutorialSummary -> "Review the initial setup guide"
                Root -> "Get root access"
                RootSummary -> "Request su access available on this device"
                RootRequesting -> "Requesting root access…"
                RootGranted -> "Root access granted"
                RootFailed -> "Root access was not granted; tap to retry"
                RootService -> "Privileged Binder tunnel (Root Service)"
                RootServiceConnected -> "Connected (UID: 0) | system APIs run via privileged Binder IPC"
                RootServiceDisconnected -> "Not connected (tap to connect) | using shell commands"
                RootServiceUnavailable -> "Unavailable | grant root access first"
                McpServer -> "Built-in MCP server (AI)"
                McpRunning -> "Running (port: %d, active clients: %d) | adb forward tcp:%d tcp:%d"
                McpSummary -> "Lightweight Model Context Protocol server for Cursor / Claude / Antigravity"
            }
        },
    )
}
