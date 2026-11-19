package com.baimsg.ui.apps.taskcenter

import androidx.compose.runtime.Composable
import com.baimsg.ui.routing.TasksScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope

@CircuitInject(TasksScreen::class, AppScope::class)
@Composable
public fun TasksPresenter(): TasksUiState = TasksUiState
