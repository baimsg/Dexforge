package com.baimsg.ui.apps

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.baimsg.common.strings.Lang
import com.baimsg.common.strings.Strings
import com.baimsg.common.strings.StringsBindings
import com.baimsg.ui.routing.AppsScreen
import com.baimsg.ui.routing.SettingsScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.Navigator
import dev.zacsweers.metro.AppScope

@Stable
public data class AppsUiState(
    public val eventSink: (AppsUiEvent) -> Unit,
) : CircuitUiState

public sealed interface AppsUiEvent : CircuitUiEvent {
    public data object OpenSettings : AppsUiEvent
}

@CircuitInject(AppsScreen::class, AppScope::class)
@Composable
public fun AppsPresenter(
    navigator: Navigator,
): AppsUiState = AppsUiState { event ->
    when (event) {
        AppsUiEvent.OpenSettings -> navigator.goTo(SettingsScreen)
    }
}

@CircuitInject(AppsScreen::class, AppScope::class)
@Composable
public fun AppsUi(
    state: AppsUiState,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(AppsStrings.Title.asString()) },
                actions = {
                    IconButton(
                        onClick = { state.eventSink(AppsUiEvent.OpenSettings) },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = AppsStrings.OpenSettings.asString(),
                        )
                    }
                },
            )
        },
    ) { contentPadding ->
        AppsPlaceholder(contentPadding = contentPadding)
    }
}

@Composable
private fun AppsPlaceholder(contentPadding: PaddingValues) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        Text(AppsStrings.Placeholder.asString())
    }
}

private sealed class AppsStrings : Strings<AppsStrings>(Bindings) {
    data object Title : AppsStrings()
    data object OpenSettings : AppsStrings()
    data object Placeholder : AppsStrings()

    private data object Bindings : StringsBindings<AppsStrings>(
        Lang.SIMPLIFIED_CHINESE to { item, _ ->
            when (item) {
                Title -> "应用"
                OpenSettings -> "设置"
                Placeholder -> "应用列表功能待接入"
            }
        },
        Lang.TRADITIONAL_CHINESE to { item, _ ->
            when (item) {
                Title -> "應用程式"
                OpenSettings -> "設定"
                Placeholder -> "應用程式清單功能待接入"
            }
        },
        Lang.ENGLISH to { item, _ ->
            when (item) {
                Title -> "Apps"
                OpenSettings -> "Settings"
                Placeholder -> "App list integration is pending"
            }
        },
    )
}
