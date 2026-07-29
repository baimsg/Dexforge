package com.baimsg.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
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

@Stable
public data class SettingsUiState(
    public val eventSink: (SettingsUiEvent) -> Unit,
) : CircuitUiState

public sealed interface SettingsUiEvent : CircuitUiEvent {
    public data object Back : SettingsUiEvent
    public data object OpenTutorial : SettingsUiEvent
}

@CircuitInject(SettingsScreen::class, AppScope::class)
@Composable
public fun SettingsPresenter(
    navigator: Navigator,
): SettingsUiState = SettingsUiState { event ->
    when (event) {
        SettingsUiEvent.Back -> navigator.pop()
        SettingsUiEvent.OpenTutorial -> navigator.goTo(
            TutorialScreen(entryPoint = TutorialEntryPoint.SETTINGS),
        )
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
        ListItem(
            headlineContent = { Text(SettingsStrings.Tutorial.asString()) },
            supportingContent = { Text(SettingsStrings.TutorialSummary.asString()) },
            leadingContent = {
                Icon(
                    imageVector = Icons.Outlined.School,
                    contentDescription = null,
                )
            },
            modifier = Modifier
                .padding(contentPadding)
                .clickable { state.eventSink(SettingsUiEvent.OpenTutorial) },
        )
    }
}

private sealed class SettingsStrings : Strings<SettingsStrings>(Bindings) {
    data object Title : SettingsStrings()
    data object Back : SettingsStrings()
    data object Tutorial : SettingsStrings()
    data object TutorialSummary : SettingsStrings()

    private data object Bindings : StringsBindings<SettingsStrings>(
        Lang.SIMPLIFIED_CHINESE to { item, _ ->
            when (item) {
                Title -> "设置"
                Back -> "返回"
                Tutorial -> "查看使用教程"
                TutorialSummary -> "重新查看首次启动时的设置说明"
            }
        },
        Lang.TRADITIONAL_CHINESE to { item, _ ->
            when (item) {
                Title -> "設定"
                Back -> "返回"
                Tutorial -> "檢視使用教學"
                TutorialSummary -> "重新檢視首次啟動時的設定說明"
            }
        },
        Lang.ENGLISH to { item, _ ->
            when (item) {
                Title -> "Settings"
                Back -> "Back"
                Tutorial -> "View tutorial"
                TutorialSummary -> "Review the initial setup guide"
            }
        },
    )
}
