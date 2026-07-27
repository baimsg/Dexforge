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

import com.tunjid.mutator.Mutation
import com.tunjid.mutator.StateMutator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

fun <State : Any> CoroutineScope.stateFlowMutator(
    initialState: State,
    started: SharingStarted = SharingStarted.WhileSubscribed(),
    inputs: List<Flow<Mutation<State>>>,
) = StateFlowMutator(
    scope = this,
    initialState = initialState,
    started = started,
    inputs = inputs,
)

/**
 * 管理 [State] 的状态生产
 */
class StateFlowMutator<State : Any> internal constructor(
    private val scope: CoroutineScope,
    initialState: State,
    started: SharingStarted = SharingStarted.WhileSubscribed(DEFAULT_STOP_TIMEOUT_MILLIS),
    inputs: List<Flow<Mutation<State>>> = emptyList(),
    stateTransform: (Flow<State>) -> Flow<State> = { it },
) : StateMutator<StateFlow<State>> {
    private val mutationChannel = Channel<Mutation<State>>()
    private val mutationSender = FlowCollector(mutationChannel::send)

    override val state = scope.mutateState(
        initialState = initialState,
        started = started,
        stateTransform = stateTransform,
        inputs = inputs + mutationChannel.receiveAsFlow(),
    )

    /**
     * 将 [block] 与其他提交给 [launch] 的任务并行运行只有当 [state] 存在活跃收集者时，
     * [block] 才会运行，并且它受传入该 [StateMutator] 的 [SharingStarted] 策略管理
     *
     * 如果调用 [launch] 时 [state] 没有观察者，启动的协程会挂起，直到有收集者开始收集 [state]
     */
    fun launch(
        block: suspend FlowCollector<Mutation<State>>.() -> Unit,
    ): Job = scope.launch {
        block(mutationSender)
    }
}
