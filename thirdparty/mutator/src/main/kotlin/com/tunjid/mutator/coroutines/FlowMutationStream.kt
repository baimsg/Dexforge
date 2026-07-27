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
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * 持有已发射 [Action] 的上下文；该 [Action] 会被拆分到一个 [Mutation] [Flow] 中
 *
 * 典型用法是先调用 [type] 识别正在转换的 [Action] 流，
 * 然后调用 [flow] 对拆分出来的 [Flow] 执行自定义转换
 */
class TransformationContext<Action : Any>(
    private val type: Action,
    val backing: Flow<Action>,
) {

    /**
     * 从父 [Flow] 中获取 [Action] 子类型对应的底层 [Flow] 的便捷属性
     */
    @Suppress("unused", "UNCHECKED_CAST", "UnusedReceiverParameter")
    inline val <reified Subtype : Action> Subtype.flow: Flow<Subtype>
        get() = backing as Flow<Subtype>

    /**
     * 父 [Flow] 发射的指定类型的第一个 [Action]
     */
    fun type() = type
}

/**
 * 将 [Action] 的 [Flow] 转换为 [State] 的 [Mutation] [Flow]，并允许对 [Action] 的子类型
 * 进行更细粒度的转换这使得不同 action 可以采用不同处理方式例如：某个 action 可能只需要在
 * 不同发射值上产生 mutation，而其他 action 可能需要使用更复杂的 [Flow] 转换，例如
 * [Flow.flatMapMerge] 等该函数会为每个子类型创建一个 [Channel] 来实现这一点
 *
 * 顺序：共享同一个 [keySelector] key 的 action 会被路由到同一个子 [Flow]，
 * 并按 FIFO 顺序处理不同 key 的 action 会并发处理，其结果 mutation 可能在输出 [Flow] 中交错
 *
 * [capacity]：为每个子类型创建的 [Channel] 容量详情见 [Channel] 工厂函数
 *
 * [onBufferOverflow]：[Channel] 溢出时的行为详情见 [BufferOverflow]
 *
 * [keySelector]：将 [Action] 映射为用于识别它的 key它对嵌套类层级很有用默认情况下，
 * 每个不同类型都会被拆分出来；如果你希望把某些子类型当成同一种类型处理，可以通过它实现
 * 返回的 key 集合应当小且有界，通常是 action 的运行时 [kotlin.reflect.KClass]在该 [Flow]
 * 的生命周期内，每个不同 key 都会保留一个子 [Channel]，因此如果 [keySelector] 返回动态或无界值
 * 例如用户 id，会导致 channel 不断累积
 *
 * [transform]：将独立的 [Action] [Flow] 映射为 [State] [Mutation] [Flow] 的函数
 * @see [splitByType]
 */
fun <Action : Any, State : Any> Flow<Action>.toMutationStream(
    capacity: Int = Channel.BUFFERED,
    onBufferOverflow: BufferOverflow = BufferOverflow.SUSPEND,
    keySelector: (Action) -> Any = Any::defaultKeySelector,
    // 用于模拟多个 receiver 的人体工学 hack
    transform: suspend TransformationContext<Action>.() -> Flow<Mutation<State>>,
): Flow<Mutation<State>> = splitByType(
    capacity = capacity,
    onBufferOverflow = onBufferOverflow,
    typeSelector = { it },
    keySelector = keySelector,
    transform = transform,
)

/**
 * 在给定的 [productionScope] 中处理 [Action] 的 [Flow]，并允许对 [Action] 的子类型
 * 进行更细粒度的处理这使得不同 action 可以采用不同处理方式例如：某个 action 可能只需要在
 * 不同发射值上处理，而其他 action 可能需要使用更复杂的 [Flow] 转换，例如 [Flow.flatMapMerge] 等
 * 该函数会为每个子类型创建一个 [Channel] 来实现这一点
 *
 * 顺序：共享同一个 [keySelector] key 的 action 会被路由到同一个子 [Flow]，
 * 并按 FIFO 顺序处理不同 key 的 action 会并发处理使用 [keySelector] 可以把必须相对彼此
 * 顺序处理的 action 分到同一组
 *
 * [productionScope]：用于处理转换后 flow 的 [CoroutineScope]
 * [capacity]：为每个子类型创建的 [Channel] 容量详情见 [Channel] 工厂函数
 *
 * [onBufferOverflow]：[Channel] 溢出时的行为详情见 [BufferOverflow]
 *
 * [keySelector]：将 [Action] 映射为用于识别它的 key它对嵌套类层级很有用默认情况下，
 * 每个不同类型都会被拆分出来；如果你希望把某些子类型当成同一种类型处理，可以通过它实现
 * 返回的 key 集合应当小且有界，通常是 action 的运行时 [kotlin.reflect.KClass]在该 [Flow]
 * 的生命周期内，每个不同 key 都会保留一个子 [Channel]，因此如果 [keySelector] 返回动态或无界值
 * 例如用户 id，会导致 channel 不断累积
 *
 * [transform]：处理独立 [Action] [Flow] 的函数每个独立 flow 都应在该代码块中被收集
 *
 * @see [splitByType]
 */
fun <Action : Any> Flow<Action>.launchMutationsIn(
    productionScope: CoroutineScope,
    capacity: Int = Channel.BUFFERED,
    onBufferOverflow: BufferOverflow = BufferOverflow.SUSPEND,
    keySelector: (Action) -> Any = Any::defaultKeySelector,
    transform: suspend TransformationContext<Action>.() -> Unit,
) {
    productionScope.launch {
        splitByType(
            capacity = capacity,
            onBufferOverflow = onBufferOverflow,
            typeSelector = { it },
            keySelector = keySelector,
            transform = transformation@{
                flow {
                    transform(this@transformation)
                    emit(Unit)
                }
            },
        )
            .collect()
    }
}

/**
 * 将 [Input] 的 [Flow] 转换为 [Output] 的 [Flow]：先把原始流拆分为 [Selector] 类型的 [Flow]，
 * 然后每个独立的 [Selector] [Flow] 都可以被转换为 [Output] 的 [Flow]
 *
 * 顺序：共享同一个 [keySelector] key 的条目会按 FIFO 顺序路由到同一个子 [Flow]
 * 不同 key 的条目会并发处理，并且可能在输出 [Flow] 中交错
 *
 * [typeSelector]：指定 [Input] [Flow] 应拆分成哪种类型的映射
 *
 * [keySelector]：将 [Selector] 映射为用于识别它的 key它对嵌套类层级很有用默认情况下，
 * 每个不同类型都会被拆分出来；如果你希望把某些子类型当成同一种类型处理，可以通过它实现
 * 返回的 key 集合应当小且有界在该 [Flow] 的生命周期内，每个不同 key 都会保留一个子 [Channel]，
 * 因此如果 [keySelector] 返回动态或无界值，会持续累积 channel，直到上游完成或被取消
 * [transform]：将独立的 [Selector] [Flow] 映射为 [Output] [Flow] 的函数
 */
fun <Input : Any, Selector : Any, Output : Any> Flow<Input>.splitByType(
    capacity: Int,
    onBufferOverflow: BufferOverflow,
    typeSelector: (Input) -> Selector,
    keySelector: (Selector) -> Any = Any::defaultKeySelector,
    // 用于模拟多个 receiver 的人体工学 hack
    transform: suspend TransformationContext<Selector>.() -> Flow<Output>,
): Flow<Output> =
    channelFlow mutationFlow@{
        val keysToFlowHolders = mutableMapOf<Any, FlowHolder<Selector>>()
        try {
            this@splitByType
                .collect { item ->
                    val selected = typeSelector(item)
                    val flowKey = keySelector(selected)
                    when (val existingHolder = keysToFlowHolders[flowKey]) {
                        null -> {
                            val holder = FlowHolder(
                                capacity = capacity,
                                onBufferOverflow = onBufferOverflow,
                                firstEmission = selected,
                            )
                            keysToFlowHolders[flowKey] = holder
                            val context = TransformationContext(selected, holder.exposedFlow)
                            val mutationFlow = transform(context)
                            channel.send(mutationFlow)
                        }

                        else -> {
                            existingHolder.channel.send(selected)
                        }
                    }
                }
        } finally {
            keysToFlowHolders.values.forEach { it.channel.close() }
        }
    }
        .flatMapMerge(
            concurrency = Int.MAX_VALUE,
            transform = { it },
        )

/**
 * 表示从 [Action] [Flow] 中拆分出来的某个 [Action] 子类型 [Flow] 的容器
 */
private data class FlowHolder<Action>(
    val capacity: Int,
    val onBufferOverflow: BufferOverflow,
    val firstEmission: Action,
) {
    val channel: Channel<Action> = Channel(
        capacity = capacity,
        onBufferOverflow = onBufferOverflow,
    )
    val exposedFlow: Flow<Action> = channel
        .receiveAsFlow()
        .onStart { emit(firstEmission) }
}

private fun Any.defaultKeySelector(): Any = this::class
