package com.baimsg.ui.animation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.navigation3.ui.NavDisplay

public fun <T> spatialExpressiveSpring(): SpringSpec<T> = spring<T>(
    dampingRatio = 0.8f,
    stiffness = 380f,
)

public fun <T> nonSpatialExpressiveSpring(): SpringSpec<T> = spring<T>(
    dampingRatio = 1f,
    stiffness = 1600f,
)

public object Transitions {
    public var slideDistance: Int = -1

    public lateinit var motionScheme: MotionScheme

    @Composable
    public fun InitSlideDistance() {
        val density = LocalDensity.current
        slideDistance = remember(density) {
            val slideDistanceDp = 30.dp
            with(density) { slideDistanceDp.roundToPx() }
        }
    }
}

// ########################### Fade ###########################

public fun materialFadeIn(): EnterTransition = fadeIn(
    animationSpec = tween(
        durationMillis = 100,
    ),
)

public fun materialFadeOut(): ExitTransition = fadeOut(
    animationSpec = tween(
        durationMillis = 50,
    ),
)

public fun NavDisplay.materialFade(): Map<String, Any> {
    return transitionSpec {
        materialFadeIn() togetherWith materialFadeOut()
    } + NavDisplay.popTransitionSpec {
        materialFadeIn() togetherWith materialFadeOut()
    } + NavDisplay.predictivePopTransitionSpec {
        materialFadeIn() togetherWith materialFadeOut()
    }
}

// ########################### Fade Through ###########################

public fun materialFadeThroughIn(
    motionScheme: MotionScheme,
    initialAlpha: Float = 0.0f,
): EnterTransition = fadeIn(
    animationSpec = motionScheme.defaultSpatialSpec(),
    initialAlpha = initialAlpha,
) + scaleIn(
    animationSpec = motionScheme.defaultSpatialSpec(),
    initialScale = 0.92f,
    transformOrigin = TransformOrigin.Center,
)

public fun materialFadeThroughOut(
    motionScheme: MotionScheme = Transitions.motionScheme,
    targetAlpha: Float = 0.0f,
): ExitTransition = fadeOut(
    animationSpec = motionScheme.defaultSpatialSpec(),
    targetAlpha = targetAlpha,
) + scaleOut(
    animationSpec = motionScheme.defaultSpatialSpec(),
    targetScale = 1.1f,
    transformOrigin = TransformOrigin.Center,
)

public fun materialFadeThrough(): ContentTransform =
    materialFadeThroughIn(Transitions.motionScheme) togetherWith
            materialFadeThroughOut(Transitions.motionScheme)

public fun NavDisplay.transitionMaterialFadeThrough(): Map<String, Any> =
    transitionSpec {
        materialFadeThrough()
    } +
            popTransitionSpec { materialFadeThrough() } +
            predictivePopTransitionSpec { materialFadeThrough() }

// ########################### Axis X ###########################

public fun materialSharedAxisXIn(
    motionScheme: MotionScheme = Transitions.motionScheme,
    forward: Boolean = true,
): EnterTransition = slideInHorizontally(
    animationSpec = motionScheme.defaultSpatialSpec(),
    initialOffsetX = { if (forward) Transitions.slideDistance else -Transitions.slideDistance },
) + materialFadeThroughIn(motionScheme)

public fun materialSharedAxisXOut(
    motionScheme: MotionScheme = Transitions.motionScheme,
    forward: Boolean = true,
): ExitTransition = slideOutHorizontally(
    animationSpec = motionScheme.defaultSpatialSpec(),
    targetOffsetX = { if (forward) -Transitions.slideDistance else Transitions.slideDistance },
) + materialFadeThroughOut(motionScheme)

public fun materialSharedAxisX(forward: Boolean): ContentTransform = materialSharedAxisXIn(
    forward = forward,
) togetherWith materialSharedAxisXOut(forward = forward)

public fun NavDisplay.transitionMaterialSharedAxisX(): Map<String, Any> =
    transitionSpec {
        materialSharedAxisX(true)
    } + popTransitionSpec { materialSharedAxisX(false) } +
            predictivePopTransitionSpec {
                materialSharedAxisX(false)
            }

// ########################### Axis Y ###########################

public fun materialSharedAxisYIn(
    motionScheme: MotionScheme = Transitions.motionScheme,
    forward: Boolean = true,
): EnterTransition = slideInVertically(
    animationSpec = motionScheme.defaultSpatialSpec(),
    initialOffsetY = { if (forward) Transitions.slideDistance else -Transitions.slideDistance },
) + materialFadeThroughIn(motionScheme)

public fun materialSharedAxisYOut(
    motionScheme: MotionScheme = Transitions.motionScheme,
    forward: Boolean = true,
): ExitTransition = slideOutVertically(
    animationSpec = motionScheme.defaultSpatialSpec(),
    targetOffsetY = { if (forward) -Transitions.slideDistance else Transitions.slideDistance },
) + materialFadeThroughOut(motionScheme)

public fun materialSharedAxisY(forward: Boolean): ContentTransform = materialSharedAxisYIn(
    forward = forward,
) togetherWith materialSharedAxisYOut(forward = forward)

public fun NavDisplay.transitionMaterialSharedAxisY(): Map<String, Any> =
    transitionSpec {
        materialSharedAxisY(true)
    } + popTransitionSpec { materialSharedAxisY(false) } +
            predictivePopTransitionSpec {
                materialSharedAxisY(false)
            }

// ########################### Axis Z ###########################

public fun materialSharedAxisZIn(motionScheme: MotionScheme = Transitions.motionScheme): EnterTransition =
    scaleIn(
        animationSpec = motionScheme.defaultSpatialSpec(),
        initialScale = 0.8f,
        transformOrigin = TransformOrigin.Center,
    ) + materialFadeThroughIn(motionScheme)

public fun materialSharedAxisZOut(motionScheme: MotionScheme = Transitions.motionScheme): ExitTransition =
    scaleOut(
        animationSpec = motionScheme.defaultSpatialSpec(),
        targetScale = 1.1f,
        transformOrigin = TransformOrigin.Center,
    ) + materialFadeThroughOut(motionScheme)

public fun materialSharedAxisZ(): ContentTransform =
    materialSharedAxisZIn() togetherWith materialSharedAxisZOut()

public fun NavDisplay.transitionMaterialSharedAxisZ(): Map<String, Any> =
    transitionSpec {
        materialSharedAxisZ()
    } + popTransitionSpec { materialSharedAxisZ() } +
            predictivePopTransitionSpec { materialSharedAxisZ() }


// ########################### 平滑滑动的动画 ###########################

private val FastOutExtraSlowInBezier = CubicBezierEasing(0.25f, 0.43f, 0.58f, 0.92f)

/**
 * Work around a Compose seek bug where this easing can throw very close to 1f during
 * predictive/shared transition scrubbing.
 */
public val fastOutExtraSlowIn: Easing = Easing { fraction ->
    val clampedFraction = fraction.coerceIn(0f, 1f)
    when {
        clampedFraction <= 0f -> 0f
        clampedFraction >= 1f -> 1f
        else -> try {
            FastOutExtraSlowInBezier.transform(clampedFraction)
        } catch (_: IllegalArgumentException) {
            when {
                clampedFraction >= 0.999f -> 1f
                clampedFraction <= 0.001f -> 0f
                else -> clampedFraction
            }
        }
    }
}

/**
 * 从底部滑入
 */
public fun slideInBottom(
    durationMillis: Int = 300,
    easing: Easing = fastOutExtraSlowIn
): EnterTransition =
    slideInVertically(
        animationSpec = tween(durationMillis = durationMillis, easing = easing),
        initialOffsetY = { it })

/**
 * 从底部滑出
 */
public fun slideOutBottom(
    durationMillis: Int = 250,
    easing: Easing = fastOutExtraSlowIn
): ExitTransition =
    slideOutVertically(
        animationSpec = tween(durationMillis = durationMillis, easing = easing),
        targetOffsetY = { it })

/**
 * 从顶部滑入
 */
public fun slideInTop(
    durationMillis: Int = 300,
    easing: Easing = fastOutExtraSlowIn
): EnterTransition = slideInVertically(
    animationSpec = tween(durationMillis = durationMillis, easing = easing),
    initialOffsetY = { -it })

/**
 * 从顶部滑出
 */
public fun slideOutTop(
    durationMillis: Int = 250,
    easing: Easing = fastOutExtraSlowIn
): ExitTransition =
    slideOutVertically(
        animationSpec = tween(durationMillis, easing = easing),
        targetOffsetY = { -it })

/**
 * 从右边滑入
 */
public fun slideInRight(
    durationMillis: Int = 300,
    easing: Easing = fastOutExtraSlowIn
): EnterTransition =
    slideInHorizontally(
        animationSpec = tween(
            durationMillis = durationMillis, easing = easing
        ), initialOffsetX = { it })

/**
 * 向右边滑出
 */
public fun slideOutRight(
    durationMillis: Int = 250,
    easing: Easing = fastOutExtraSlowIn
): ExitTransition =
    slideOutHorizontally(
        animationSpec = tween(
            durationMillis = durationMillis, easing = easing
        ), targetOffsetX = { it })

/**
 * 向左边滑入
 */
public fun slideInLift(
    durationMillis: Int = 300,
    easing: Easing = fastOutExtraSlowIn
): EnterTransition =
    slideInHorizontally(
        animationSpec = tween(
            durationMillis = durationMillis, easing = easing,
        ), initialOffsetX = { -it })

/**
 * 向左边滑出
 */
public fun slideOutLift(
    durationMillis: Int = 250,
    easing: Easing = fastOutExtraSlowIn
): ExitTransition =
    slideOutHorizontally(
        animationSpec = tween(
            durationMillis = durationMillis, easing = easing
        ), targetOffsetX = { -it })

/**
 * 淡入动画
 */
public fun fadeEnter(): EnterTransition = fadeIn(animationSpec = tween(150))

/**
 * 淡出动画
 */
public fun fadeExit(): ExitTransition = fadeOut(animationSpec = tween(150))


// ------------------->  转场动画  <-------------------


/**
 * 放大进场动画
 */
public fun transitionZoomEnter(): EnterTransition = fadeIn(
    animationSpec = tween(
        durationMillis = 50, delayMillis = 66, easing = LinearEasing
    )
) + scaleIn(
    initialScale = 0.85f, animationSpec = tween(300, easing = fastOutExtraSlowIn)
)

/**
 * 放大退场动画
 */
public fun transitionZoomExit(): ExitTransition = fadeOut(
    animationSpec = tween(
        durationMillis = 50, delayMillis = 66, easing = LinearEasing
    )
) + scaleOut(targetScale = 1.15f, animationSpec = tween(300, easing = fastOutExtraSlowIn))

/**
 * 缩小进场动画
 */
public fun transitionZoomOutEnter(): EnterTransition = fadeIn(
    animationSpec = tween(
        durationMillis = 50, delayMillis = 66, easing = LinearEasing
    )
) + scaleIn(
    animationSpec = tween(durationMillis = 300, easing = fastOutExtraSlowIn),
    initialScale = 1.1f,
)

/**
 * 向上滑动淡入动画
 */
public fun transitionSlideTopEnter(): EnterTransition = fadeIn(
    animationSpec = tween(
        durationMillis = 50, delayMillis = 66, easing = LinearEasing
    )
) + slideInVertically(
    animationSpec = tween(durationMillis = 300, easing = fastOutExtraSlowIn),
    initialOffsetY = {
        it / 8
    })

/**
 * 向下滑动淡出动画
 */
public fun transitionSlideBottomExit(): ExitTransition = fadeOut(
    animationSpec = tween(
        durationMillis = 150, delayMillis = 100, easing = LinearEasing
    )
) + slideOutVertically(
    animationSpec = tween(durationMillis = 250, easing = fastOutExtraSlowIn),
    targetOffsetY = { it / 8 })

public fun transitionSlideLiftExit(): ExitTransition =
    slideOutHorizontally(
        animationSpec = tween(durationMillis = 250, easing = fastOutExtraSlowIn),
        targetOffsetX = { -it / 8 })

public fun transitionSlideRightExit(): ExitTransition =
    slideOutHorizontally(
        animationSpec = tween(durationMillis = 250, easing = fastOutExtraSlowIn),
        targetOffsetX = { it })

/**
 * 无进场动画
 */
public fun fadeNoChangEnter(): EnterTransition =
    fadeIn(initialAlpha = 0.9f, animationSpec = tween(300, easing = LinearEasing))

/**
 * 无退场动画
 */
public fun fadeNoChangExit(): ExitTransition =
    fadeOut(targetAlpha = 0.9f, animationSpec = tween(300, easing = LinearEasing))
