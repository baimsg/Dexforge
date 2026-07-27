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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingCommand
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * 可以挂起的 [ActionStateMutator]
 *
 * 该接口组合了 [ActionStateMutator] 和 [SuspendingStateMutator] 的能力，
 * 允许由 action 驱动状态生产，并将其绑定到收集者的生命周期
 */
interface ActionSuspendingStateMutator<in Action : Any, out State : Any> :
    ActionStateMutator<Action, State>,
    SuspendingStateMutator<State>

/**
 * 创建一个 [ActionSuspendingStateMutator]，其状态由消费 [Action] 流的 [producer] 派生
 *
 * @param state mutator 使用的状态持有者它应当是可变持有者，例如由
 * `androidx.compose.runtime.mutableStateOf` 支撑的对象、`MutableStateFlow`，或其他可观察的
 * 可变容器每次 [SharingCommand.START] 时，[producer] 都会使用同一个实例重新调用，因此应用到它
 * 上的任何 mutation 都会在停止→重启周期中保留如果需要不可变状态语义，请改用 [actionStateFlowMutator]
 *
 * [ActionSuspendingStateMutator.accept] 与 [started] 生命周期解耦：
 * 没有活跃收集者时发送的 action 会被缓冲，并在 producer 下次变为活跃时处理
 * action 顺序不保证；如果需要按顺序处理相关 action，请使用带 key 的 `launchMutationsIn`
 *
 * @param started 控制 producer 何时活跃的 [SharingStarted] 策略
 * @param producer 产生状态变化的挂起 lambda当 [started] 策略指示 producer 应处于活跃状态时调用
 * 它会接收 [state] 持有者和一个 action 的 [Flow]
 */
fun <Action : Any, State : Any> CoroutineScope.actionSuspendingStateMutator(
    state: State,
    started: SharingStarted = SharingStarted.WhileSubscribed(DEFAULT_STOP_TIMEOUT_MILLIS),
    producer: suspend CoroutineScope.(State, Flow<Action>) -> Unit,
): ActionSuspendingStateMutator<Action, State> = DelegatingActionSuspendingStateMutator(
    coroutineScope = this,
    state = state,
    started = started,
    producer = producer,
)

private class DelegatingActionSuspendingStateMutator<Action : Any, State : Any>(
    coroutineScope: CoroutineScope,
    state: State,
    started: SharingStarted,
    producer: suspend CoroutineScope.(State, Flow<Action>) -> Unit,
) : ActionSuspendingStateMutator<Action, State> {

    private val actions = Channel<Action>()

    val mutator = coroutineScope.suspendingStateMutator(
        state = state,
        started = started,
        producer = { state ->
            producer(
                state,
                actions.receiveAsFlow(),
            )
        },
    )

    override val state: State
        get() = mutator.state

    override val accept: (Action) -> Unit = { action ->
        coroutineScope.launch {
            actions.send(action)
        }
    }

    override suspend fun collect() =
        mutator.collect()
}
