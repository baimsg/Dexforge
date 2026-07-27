package com.baimsg.ui.sharedelements

/**
 * 标记类型，用于协调共享元素过渡使用的键
 *
 * **定义**
 *
 * ```kotlin
 * /** 用于宠物屏幕共享边界过渡的过渡键 */
 * data class PetCardBoundsKey(val id: Long) : SharedTransitionKey
 * ```
 *
 * **网格**
 *
 * ```kotlin
 * ElevatedCard(
 *   modifier =
 *     modifier.sharedBounds(
 *       sharedContentState = rememberSharedContentState(key = PetCardBoundsKey(animal.id))
 *     )
 * ```
 *
 * **详情**
 *
 * ```kotlin
 * Scaffold(
 *   modifier =
 *     modifier.sharedBounds(
 *       sharedContentState = rememberSharedContentState(key = PetCardBoundsKey(animalId))
 *     )
 * ```
 */
public interface SharedTransitionKey