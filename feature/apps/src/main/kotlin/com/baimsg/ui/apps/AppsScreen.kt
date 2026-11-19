package com.baimsg.ui.apps

import android.content.pm.ApplicationInfo
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.baimsg.data.apps.PackInfoCache
import com.baimsg.domain.interactors.InitializedApps
import com.baimsg.model.AppInfo
import com.baimsg.ui.apps.strings.AppsStrings
import com.baimsg.ui.apps.task.TaskConfigBottomSheet
import com.baimsg.ui.ktx.painter.toPainter
import com.baimsg.ui.routing.AppsScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext


@CircuitInject(AppsScreen::class, AppScope::class)
@Composable
public fun AppsUi(
    state: AppsUiState,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val refreshFailedMessage = AppsStrings.RefreshFailed.asString()
    val taskStartFailedPrefix = AppsStrings.TaskStartFailed.asString()

    if (state.refreshFailed) {
        LaunchedEffect(state.refreshFailed) {
            snackbarHostState.showSnackbar(refreshFailedMessage)
            state.eventSink(AppsUiEvent.RefreshErrorShown)
        }
    }

    state.taskStartError?.let { errorMessage ->
        LaunchedEffect(errorMessage) {
            val message = if (errorMessage.isNotBlank()) {
                "$taskStartFailedPrefix: $errorMessage"
            } else {
                taskStartFailedPrefix
            }
            snackbarHostState.showSnackbar(message)
            state.eventSink(AppsUiEvent.TaskStartErrorShown)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(AppsStrings.Title.asString()) },
                actions = {
                    IconButton(
                        enabled = !state.isRefreshing,
                        onClick = { state.eventSink(AppsUiEvent.Refresh) },
                    ) {
                        if (state.isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = AppsStrings.Refresh.asString(),
                            )
                        }
                    }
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = { state.eventSink(AppsUiEvent.QueryChanged(it)) },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                    )
                },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                state.eventSink(AppsUiEvent.QueryChanged(""))
                            },
                        ) {
                            Text(AppsStrings.Clear.asString())
                        }
                    }
                },
                placeholder = { Text(AppsStrings.SearchPlaceholder.asString()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            val currentInitialization = state.initialization
            if (currentInitialization is InitializedApps.Init.Initializing) {
                LinearProgressIndicator(
                    progress = { currentInitialization.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            when {
                currentInitialization is InitializedApps.Init.Uninitialized ||
                    currentInitialization is InitializedApps.Init.Initializing -> {
                    AppsLoadingState(
                        progress = (currentInitialization as? InitializedApps.Init.Initializing)
                            ?.progress,
                    )
                }

                currentInitialization is InitializedApps.Init.Error && state.apps.isEmpty() -> {
                    AppsErrorState(onRefresh = { state.eventSink(AppsUiEvent.Refresh) })
                }

                state.apps.isEmpty() && state.query.isNotBlank() -> {
                    AppsEmptyState(message = AppsStrings.NoSearchResults.asString())
                }

                state.apps.isEmpty() -> {
                    AppsEmptyState(message = AppsStrings.Empty.asString())
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 8.dp,
                            top = 8.dp,
                            end = 8.dp,
                            bottom = 16.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(
                            items = state.apps,
                            key = { it.packageName },
                        ) { app ->
                            AppListItem(
                                app = app,
                                onClick = { state.eventSink(AppsUiEvent.SelectApp(app)) },
                            )
                        }
                    }
                }
            }
        }

        // 脱壳任务前置配置底部弹窗
        state.selectedAppForConfig?.let { targetApp ->
            TaskConfigBottomSheet(
                app = targetApp,
                onDismissRequest = { state.eventSink(AppsUiEvent.DismissConfigSheet) },
                onStartTask = { config, autoNoDexopt ->
                    state.eventSink(AppsUiEvent.StartTask(targetApp, config, autoNoDexopt))
                },
            )
        }
    }
}

@Composable
private fun AppListItem(
    app: AppInfo,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val icon by produceState<Drawable?>(
        initialValue = null,
        key1 = app.packageName,
    ) {
        value = withContext(Dispatchers.IO) {
            PackInfoCache[app.packageName]
                ?.applicationInfo
                ?.loadIcon(context.packageManager)
        }
    }

    ListItem(
        headlineContent = {
            Text(
                text = app.packageLabel.ifBlank { app.packageName },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Column {
                Text(
                    text = app.packageName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = buildString {
                        append(AppsStrings.Version.asString())
                        append(" ")
                        append(app.versionName.ifBlank { "—" })
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        leadingContent = {
            Image(
                painter = icon.toPainter(),
                contentDescription = app.packageLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(MaterialTheme.shapes.medium),
            )
        },
        trailingContent = {
            Text(
                text = if (app.flags and ApplicationInfo.FLAG_SYSTEM != 0) {
                    AppsStrings.System.asString()
                } else {
                    AppsStrings.User.asString()
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    )
}

@Composable
private fun AppsLoadingState(progress: Float?) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Text(
                text = if (progress == null) {
                    AppsStrings.Loading.asString()
                } else {
                    buildString {
                        append(AppsStrings.Loading.asString())
                        append(" ")
                        append((progress.coerceIn(0f, 1f) * 100).toInt())
                        append("%")
                    }
                },
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun AppsErrorState(onRefresh: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(AppsStrings.LoadFailed.asString())
            Button(
                onClick = onRefresh,
                modifier = Modifier.padding(top = 12.dp),
            ) {
                Text(AppsStrings.Refresh.asString())
            }
        }
    }
}

@Composable
private fun AppsEmptyState(message: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize(),
    ) {
        Text(message)
    }
}

