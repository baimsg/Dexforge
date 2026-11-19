package com.baimsg.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Cable
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.baimsg.ui.routing.SettingsScreen
import com.baimsg.ui.settings.strings.SettingsStrings
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope

/**
 * 设置界面视图组件（Settings UI）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@CircuitInject(SettingsScreen::class, AppScope::class)
@Composable
public fun SettingsUi(
    state: SettingsUiState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(SettingsStrings.Title.asString()) },
                navigationIcon = {
                    IconButton(onClick = { state.eventSink(SettingsUiEvent.Back) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = SettingsStrings.Back.asString(),
                        )
                    }
                },
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            // 查看新手引导
            ListItem(
                headlineContent = { Text(SettingsStrings.Tutorial.asString()) },
                supportingContent = { Text(SettingsStrings.TutorialSummary.asString()) },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Outlined.School,
                        contentDescription = null,
                    )
                },
                modifier = Modifier.clickable {
                    state.eventSink(SettingsUiEvent.OpenTutorial)
                },
            )

            // Root 权限状态与申请
            ListItem(
                headlineContent = { Text(SettingsStrings.Root.asString()) },
                supportingContent = {
                    Text(
                        when {
                            state.isRequestingRoot -> SettingsStrings.RootRequesting.asString()
                            state.rootGranted -> SettingsStrings.RootGranted.asString()
                            state.rootRequestFailed -> SettingsStrings.RootFailed.asString()
                            else -> SettingsStrings.RootSummary.asString()
                        },
                    )
                },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                    )
                },
                modifier = Modifier.clickable(
                    enabled = !state.rootGranted && !state.isRequestingRoot,
                    onClick = { state.eventSink(SettingsUiEvent.RequestRoot) },
                ),
            )

            // 特权 Binder 隧道 (Root Service)
            ListItem(
                headlineContent = { Text(SettingsStrings.RootService.asString()) },
                supportingContent = {
                    Text(
                        when {
                            state.rootServiceActive -> SettingsStrings.RootServiceConnected.asString()
                            state.rootGranted -> SettingsStrings.RootServiceDisconnected.asString()
                            else -> SettingsStrings.RootServiceUnavailable.asString()
                        },
                    )
                },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Outlined.Cable,
                        contentDescription = null,
                    )
                },
                modifier = Modifier.clickable(
                    enabled = state.rootGranted && !state.rootServiceActive,
                    onClick = { state.eventSink(SettingsUiEvent.ConnectRootService) },
                ),
            )

            HorizontalDivider()

            // 内置 MCP Server 控制项
            ListItem(
                headlineContent = { Text(SettingsStrings.McpServer.asString()) },
                supportingContent = {
                    Text(
                        if (state.mcpRunning) {
                            SettingsStrings.McpRunning.asString(state.mcpPort, state.mcpActiveClients, state.mcpPort, state.mcpPort)
                        } else {
                            SettingsStrings.McpSummary.asString()
                        },
                    )
                },
                leadingContent = {
                    Icon(
                        imageVector = Icons.Outlined.Dns,
                        contentDescription = null,
                    )
                },
                trailingContent = {
                    Switch(
                        checked = state.mcpRunning,
                        onCheckedChange = { state.eventSink(SettingsUiEvent.ToggleMcpServer) },
                    )
                },
            )
        }
    }
}
