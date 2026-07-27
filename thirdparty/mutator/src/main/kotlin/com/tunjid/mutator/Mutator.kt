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

package com.tunjid.mutator

/**
 * 类型 [State] 的一次变更单元定义
 */
typealias Mutation<State> = State.() -> State

typealias StateHolder<State> = StateMutator<State>

/**
 * 持有 [State] 类型状态的类型
 */
interface StateMutator<out State : Any> {
    /**
     * mutator 的当前状态
     */
    val state: State
}

/**
 * 可以接收 [Action] 类型动作并据此变更状态的 [StateMutator]
 */
interface ActionStateMutator<in Action : Any, out State : Any> : StateMutator<State> {
    /**
     * 接收一个用于变更状态的动作
     */
    val accept: (Action) -> Unit
}

/**
 * 创建 [Mutation] 的语法糖
 */
inline fun <State> mutationOf(noinline mutation: State.() -> State): Mutation<State> = mutation

/**
 * 恒等 [Mutation] 函数；语义上是一个空操作 [Mutation]
 */
fun <State : Any> identity(): Mutation<State> = mutationOf { this }

/**
 * 将两个 [Mutation] 实例组合为一个 [Mutation]
 */
operator fun <T : Any> Mutation<T>.plus(other: Mutation<T>) = mutationOf<T> inner@{
    val result = this@plus(this@inner)
    other.invoke(result)
}
