/*
 * Copyright 2021 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.tunjid.mutator.coroutines

import com.tunjid.mutator.ActionStateMutator
import com.tunjid.mutator.Mutation
import com.tunjid.mutator.StateHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

typealias SuspendingStateHolder<State> = StateHolder<suspend () -> State>

/**
 * 定义一个 [ActionStateMutator]，用于将 [Action] 的 [Flow] 转换为 [State] 的 [StateFlow]
 *
 * [this@actionStateFlowMutator]：结果 [StateFlow] 所在的 [CoroutineScope]如果输出
 * [StateFlow] 没有订阅者，发送的任何 [Action] 都会挂起，直到至少有一个订阅者
 *
 * [initialState]：结果 [StateFlow] 的种子状态
 *
 * [started]：输出 [StateFlow] 的“热度”语义@see [Flow.stateIn]
 *
 * [stateTransform]：应用到输出 [StateFlow] 上的额外转换
 *
 * [actionTransform]：定义如何转换 [Action] [Flow]，以创建状态 [Mutation]；这些 mutation
 * 会被归约到 [initialState] 上通常通过 [toMutationStream] 这个 [Flow] 扩展函数实现
 */
fun <Action : Any, State : Any> CoroutineScope.actionStateFlowMutator(
    initialState: State,
    started: SharingStarted = SharingStarted.WhileSubscribed(DEFAULT_STOP_TIMEOUT_MILLIS),
    inputs: List<Flow<Mutation<State>>> = emptyList(),
    stateTransform: (Flow<State>) -> Flow<State> = { it },
    actionTransform: SuspendingStateHolder<State>.(Flow<Action>) -> Flow<Mutation<State>> = { emptyFlow() },
): ActionStateMutator<Action, StateFlow<State>> = ActionStateFlowMutator(
    coroutineScope = this,
    initialState = initialState,
    started = started,
    inputs = inputs,
    stateTransform = stateTransform,
    actionTransform = actionTransform,
)

private class ActionStateFlowMutator<Action : Any, State : Any>(
    coroutineScope: CoroutineScope,
    initialState: State,
    started: SharingStarted,
    inputs: List<Flow<Mutation<State>>>,
    stateTransform: (Flow<State>) -> Flow<State> = { it },
    actionTransform: SuspendingStateHolder<State>.(Flow<Action>) -> Flow<Mutation<State>>,
) : ActionStateMutator<Action, StateFlow<State>>,
    suspend () -> State {

    private val actions = Channel<Action>()

    // 允许在并发上下文中读取当前状态
    // 注意这里会挂起，以避免在该类完全构造完成前读取状态
    private val stateReader = object : SuspendingStateHolder<State> {
        override val state: suspend () -> State = this@ActionStateFlowMutator
    }

    override val state: StateFlow<State> =
        coroutineScope.mutateState(
            initialState = initialState,
            started = started,
            stateTransform = stateTransform,
            inputs = inputs + actionTransform(stateReader, actions.receiveAsFlow()),
        )

    override val accept: (Action) -> Unit = { action ->
        coroutineScope.launch {
            actions.send(action)
        }
    }

    // 读取 value 本身不需要挂起，但调用方必须以挂起方式调用它
    override suspend fun invoke(): State = state.value
}

/**
 * 将一个类型表示为以自身为状态、且 [Action] 为空操作的 StateFlowMutator
 *
 * 这通常用于测试或预览
 */
fun <Action : Any, State : Any> State.asNoOpStateFlowMutator(): ActionStateMutator<Action, StateFlow<State>> =
    object : ActionStateMutator<Action, StateFlow<State>> {
        override val accept: (Action) -> Unit = {}
        override val state: StateFlow<State> = MutableStateFlow(this@asNoOpStateFlowMutator)
    }

internal const val DEFAULT_STOP_TIMEOUT_MILLIS = 5000L
