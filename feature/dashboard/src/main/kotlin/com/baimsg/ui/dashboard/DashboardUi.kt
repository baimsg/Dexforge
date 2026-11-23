package com.baimsg.ui.dashboard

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.baimsg.ui.dashboard.composable.DeviceBaselineCard
import com.baimsg.ui.dashboard.composable.EngineHealthHeroCard
import com.baimsg.ui.dashboard.composable.McpControlCard
import com.baimsg.ui.dashboard.composable.StatActionCard
import com.baimsg.ui.dashboard.strings.DashboardStrings
import com.baimsg.ui.icon.BmIcons
import com.baimsg.ui.ktx.modifier.scroll.overScrollVertical
import com.baimsg.ui.ktx.modifier.scroll.parabolaScrollEasing
import com.baimsg.ui.routing.DashboardScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope

@CircuitInject(DashboardScreen::class, AppScope::class)
@Composable
internal fun DashboardUi(
    state: DashboardUiState,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val density = LocalDensity.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = DashboardStrings.Title.asString(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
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
                                imageVector = BmIcons.Refresh,
                                contentDescription = DashboardStrings.RefreshEnv.asString(),
                            )
                        }
                    }
                    IconButton(
                        onClick = { state.eventSink(DashboardUiEvent.OpenSettings) },
                    ) {
                        Icon(
                            imageVector = BmIcons.Settings,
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
                .overScrollVertical(
                    scrollEasing = { x1, x2 ->
                        parabolaScrollEasing(
                            currentOffset = x1,
                            newOffset = x2,
                            density = density.density
                        )
                    }
                )
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. 核心：DexForge ART 引擎与特权环境状态大看板
            EngineHealthHeroCard(
                rootGranted = state.rootGranted,
                rootServiceActive = state.rootServiceActive,
                releaseId = state.releaseId,
                releaseLabel = state.releaseLabel,
                art64PatchedStatus = state.art64PatchedStatus,
                art32PatchedStatus = state.art32PatchedStatus,
                installdPatchedStatus = state.installdPatchedStatus,
                isChecking = state.isCheckingEnv,
                onFixClick = { state.eventSink(DashboardUiEvent.RequestRootAndConnect) },
            )

            // 2. 策略与接管统计双卡片
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatActionCard(
                    icon = BmIcons.Shield,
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
                    icon = BmIcons.ElectricalServices,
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
