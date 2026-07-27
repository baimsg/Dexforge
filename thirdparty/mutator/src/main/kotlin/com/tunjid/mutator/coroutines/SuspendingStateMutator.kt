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

import com.tunjid.mutator.StateMutator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingCommand
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 可以挂起的 [StateMutator]
 *
 * 该接口允许将状态生产绑定到收集者的生命周期
 * 调用 [collect] 时，表示状态生产应处于活跃状态
 */
interface SuspendingStateMutator<out State : Any> : StateMutator<State> {
    /**
     * 挂起并在该函数运行期间保持上游生产者活跃
     *
     * 调用方应在协程中启动它当协程被取消时，引用计数会递减
     * 该函数不会正常返回；它会一直挂起直到被取消
     */
    suspend fun collect()
}

/**
 * 创建一个从 [producer] 派生状态的 [SuspendingStateMutator]
 *
 * @param state mutator 使用的状态持有者它应当是可变持有者，例如由
 * `androidx.compose.runtime.mutableStateOf` 支撑的对象、`MutableStateFlow`，或其他可观察的
 * 可变容器每次 [SharingCommand.START] 时，[producer] 都会使用同一个实例重新调用，因此应用到它
 * 上的任何 mutation 都会在停止→重启周期中保留如果需要不可变状态语义，请改用 [actionStateFlowMutator]
 * @param started 控制 producer 何时活跃的 [SharingStarted] 策略
 * @param producer 产生状态变化的挂起 lambda当 [started] 策略指示 producer 应处于活跃状态时调用
 */
fun <State : Any> CoroutineScope.suspendingStateMutator(
    state: State,
    started: SharingStarted = SharingStarted.WhileSubscribed(DEFAULT_STOP_TIMEOUT_MILLIS),
    producer: suspend CoroutineScope.(State) -> Unit,
): SuspendingStateMutator<State> {
    val subscriptionCount = MutableStateFlow(0)
    val mutator = RefCountingSuspendingStateMutator(
        state = state,
        subscriptionCount = subscriptionCount,
    )

    launch {
        var producerJob: Job? = null
        started.command(subscriptionCount).collect { command ->
            when (command) {
                SharingCommand.START -> {
                    if (producerJob == null || producerJob?.isActive == false) {
                        producerJob = launch { producer(state) }
                    }
                }

                SharingCommand.STOP,
                SharingCommand.STOP_AND_RESET_REPLAY_CACHE,
                -> {
                    producerJob?.cancel()
                    producerJob = null
                }
            }
        }
    }

    return mutator
}

private class RefCountingSuspendingStateMutator<State : Any>(
    override val state: State, // 稳定的状态持有者
    private val subscriptionCount: MutableStateFlow<Int>,
) : SuspendingStateMutator<State> {
    override suspend fun collect() {
        try {
            subscriptionCount.update { it + 1 }
            awaitCancellation()
        } finally {
            subscriptionCount.update { it - 1 }
        }
    }
}
