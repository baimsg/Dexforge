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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.stateIn

/**
 * 在 [this] [CoroutineScope] 中合并 [inputs]，并将它们归约到
 * [initialState] 状态上，从而产生一个 [StateFlow]
 */
fun <State : Any> CoroutineScope.mutateState(
    initialState: State,
    started: SharingStarted,
    inputs: List<Flow<Mutation<State>>>,
    stateTransform: (Flow<State>) -> Flow<State> = { it },
): StateFlow<State> {
    // 设置状态种子
    var seed = initialState

    // 使用 flow 工厂函数捕获 seed 变量
    return stateTransform(
        flow {
            emitAll(
                merge(*inputs.toTypedArray())
                    // 归约到 seed 中，这样重新订阅并再次启动 flow 管道时，
                    // 可以保留上一次的状态值
                    .reduceInto(seed)
                    // 每次发射后更新 seed
                    .onEach { seed = it },
            )
        },
    )
        .stateIn(
            scope = this,
            started = started,
            initialValue = seed,
        )
}

fun <State : Any> Flow<Mutation<State>>.reduceInto(initialState: State): Flow<State> =
    scan(initialState) { state, mutation -> mutation(state) }
