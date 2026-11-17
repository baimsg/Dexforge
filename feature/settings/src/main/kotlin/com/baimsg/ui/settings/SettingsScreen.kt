package com.baimsg.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.baimsg.android.root.RootAccess
import com.baimsg.common.strings.Lang
import com.baimsg.common.strings.Strings
import com.baimsg.common.strings.StringsBindings
import com.baimsg.ui.routing.SettingsScreen
import com.baimsg.ui.routing.TutorialEntryPoint
import com.baimsg.ui.routing.TutorialScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.Navigator
import dev.zacsweers.metro.AppScope
import java.util.concurrent.CancellationException
import kotlinx.coroutines.launch

@Stable
public data class SettingsUiState(
    public val rootGranted: Boolean,
    public val isRequestingRoot: Boolean,
    public val rootRequestFailed: Boolean,
    public val eventSink: (SettingsUiEvent) -> Unit,
) : CircuitUiState

public sealed interface SettingsUiEvent : CircuitUiEvent {
    public data object Back : SettingsUiEvent
    public data object OpenTutorial : SettingsUiEvent
    public data object RequestRoot : SettingsUiEvent
}

@CircuitInject(SettingsScreen::class, AppScope::class)
@Composable
public fun SettingsPresenter(
    navigator: Navigator,
): SettingsUiState {
    var rootGranted by remember { mutableStateOf(RootAccess.isGranted()) }
    var isRequestingRoot by remember { mutableStateOf(false) }
    var rootRequestFailed by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    return SettingsUiState(
        rootGranted = rootGranted,
        isRequestingRoot = isRequestingRoot,
        rootRequestFailed = rootRequestFailed,
    ) { event ->
        when (event) {
            SettingsUiEvent.Back -> navigator.pop()
            SettingsUiEvent.OpenTutorial -> navigator.goTo(
                TutorialScreen(entryPoint = TutorialEntryPoint.SETTINGS),
            )

            SettingsUiEvent.RequestRoot -> {
                if (!rootGranted && !isRequestingRoot) {
                    isRequestingRoot = true
                    rootRequestFailed = false
                    coroutineScope.launch {
                        try {
                            rootGranted = RootAccess.request()
                            rootRequestFailed = !rootGranted
                        } catch (cancellation: CancellationException) {
                            throw cancellation
                        } catch (_: Throwable) {
                            rootGranted = false
                            rootRequestFailed = true
                        } finally {
                            isRequestingRoot = false
                        }
                    }
                }
            }
        }
    }
}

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
        }
    }
}

private sealed class SettingsStrings : Strings<SettingsStrings>(Bindings) {
    data object Title : SettingsStrings()
    data object Back : SettingsStrings()
    data object Tutorial : SettingsStrings()
    data object TutorialSummary : SettingsStrings()
    data object Root : SettingsStrings()
    data object RootSummary : SettingsStrings()
    data object RootRequesting : SettingsStrings()
    data object RootGranted : SettingsStrings()
    data object RootFailed : SettingsStrings()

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
            }
        },
    )
}
