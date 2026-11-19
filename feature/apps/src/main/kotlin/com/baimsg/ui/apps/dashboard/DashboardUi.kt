package com.baimsg.ui.apps.dashboard

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.baimsg.ui.apps.dashboard.composable.DeviceBaselineCard
import com.baimsg.ui.apps.dashboard.composable.EngineHealthHeroCard
import com.baimsg.ui.apps.dashboard.composable.McpControlCard
import com.baimsg.ui.apps.dashboard.composable.StatActionCard
import com.baimsg.ui.apps.dashboard.strings.DashboardStrings
import com.baimsg.ui.routing.DashboardScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope

@OptIn(ExperimentalMaterial3Api::class)
@CircuitInject(DashboardScreen::class, AppScope::class)
@Composable
public fun DashboardUi(
    state: DashboardUiState,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    state.message?.let { message ->
        val text = message.asString()
        LaunchedEffect(message) {
            snackbarHostState.showSnackbar(text)
            state.eventSink(DashboardUiEvent.MessageShown)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = DashboardStrings.Title.asString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                },
                actions = {
                    IconButton(
                        enabled = !state.isCheckingEnv,
                        onClick = { state.eventSink(DashboardUiEvent.RefreshEnv) },
                    ) {
                        if (state.isCheckingEnv) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = DashboardStrings.RefreshEnv.asString(),
                            )
                        }
                    }
                    IconButton(
                        onClick = { state.eventSink(DashboardUiEvent.OpenSettings) },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = DashboardStrings.OpenSettings.asString(),
                        )
                    }
                },
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding())
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. 核心：DexForge ART 引擎与特权环境状态大看板
            EngineHealthHeroCard(
                rootGranted = state.rootGranted,
                rootServiceActive = state.rootServiceActive,
                art64Patched = state.art64Patched,
                art32Patched = state.art32Patched,
                isChecking = state.isCheckingEnv,
                onFixClick = { state.eventSink(DashboardUiEvent.RequestRootAndConnect) },
            )

            // 2. 策略与接管统计双卡片
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatActionCard(
                    icon = Icons.Outlined.Shield,
                    title = DashboardStrings.NoDexoptTitle.asString(),
                    valueText = DashboardStrings.NoDexoptCount.asString(state.noDexoptPackages.size),
                    subtitle = if (state.noDexoptPackages.isEmpty()) {
                        DashboardStrings.NoDexoptEmpty.asString()
                    } else {
                        state.noDexoptPackages.take(2).joinToString(", ")
                    },
                    modifier = Modifier.weight(1f),
                )

                StatActionCard(
                    icon = Icons.Default.CleaningServices,
                    title = DashboardStrings.InjectedConfigsTitle.asString(),
                    valueText = DashboardStrings.InjectedConfigsCount.asString(state.activeInjectedConfigsCount),
                    subtitle = if (state.activeInjectedConfigsCount > 0) {
                        DashboardStrings.InjectedConfigsCleanable.asString()
                    } else {
                        DashboardStrings.InjectedConfigsClean.asString()
                    },
                    highlight = state.activeInjectedConfigsCount > 0,
                    onClick = if (state.activeInjectedConfigsCount > 0) {
                        { state.eventSink(DashboardUiEvent.CleanAllInjectedConfigs) }
                    } else {
                        null
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            // 3. 内置 MCP AI 协同服务快捷控制卡
            McpControlCard(
                running = state.mcpRunning,
                port = state.mcpPort,
                activeClients = state.mcpActiveClients,
                onToggle = { state.eventSink(DashboardUiEvent.ToggleMcpServer) },
                onCopyAdbCommand = {
                    val cmd = "adb forward tcp:${state.mcpPort} tcp:${state.mcpPort}"
                    copyToClipboard(context, cmd)
                    state.eventSink(DashboardUiEvent.Copied(cmd))
                },
            )

            // 4. 系统与设备底座信息卡片
            DeviceBaselineCard(
                totalTasksCount = state.totalTasksCount,
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("DexForge ADB", text))
}

@Composable
private fun DashboardMessage.asString(): String = when (this) {
    DashboardMessage.RootDenied -> DashboardStrings.RootDenied.asString()
    is DashboardMessage.ConfigsCleaned -> DashboardStrings.ConfigsCleaned.asString(count)
    is DashboardMessage.Copied -> DashboardStrings.Copied.asString(text)
}
