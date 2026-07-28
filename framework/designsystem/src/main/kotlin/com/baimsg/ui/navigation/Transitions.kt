package com.baimsg.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.baimsg.ui.theme.DexforgeTheme

public object Transitions {
    public var slideDistance: Int = -1

    @Composable
    public fun InitSlideDistance() {
        val slideDistanceDp = 30.dp
        val density = LocalDensity.current
        slideDistance = remember(density, slideDistanceDp) {
            with(density) { slideDistanceDp.roundToPx() }
        }
    }
}

@Composable
public fun materialFadeThroughIn(initialAlpha: Float = 0.0f): EnterTransition = fadeIn(
    animationSpec = DexforgeTheme.motionScheme.slowSpatialSpec(),
    initialAlpha = initialAlpha,
) + scaleIn(
    animationSpec = DexforgeTheme.motionScheme.slowSpatialSpec(),
    initialScale = 0.92f,
    transformOrigin = TransformOrigin.Center,
)

@Composable
public fun materialFadeThroughOut(targetAlpha: Float = 0.0f): ExitTransition = fadeOut(
    animationSpec = DexforgeTheme.motionScheme.slowSpatialSpec(),
    targetAlpha = targetAlpha,
) + scaleOut(
    animationSpec = DexforgeTheme.motionScheme.slowSpatialSpec(),
    targetScale = 1.1f,
    transformOrigin = TransformOrigin.Center,
)

@Composable
public fun materialSharedAxisXIn(): EnterTransition = slideInHorizontally(
    animationSpec = DexforgeTheme.motionScheme.slowSpatialSpec(),
    initialOffsetX = { Transitions.slideDistance },
) + materialFadeThroughIn()

@Composable
public fun materialSharedAxisXOut(): ExitTransition = slideOutHorizontally(
    animationSpec = DexforgeTheme.motionScheme.slowSpatialSpec(),
    targetOffsetX = { -Transitions.slideDistance },
) + materialFadeThroughOut()

@Composable
public fun materialSharedAxisYIn(): EnterTransition = slideInVertically(
    animationSpec = DexforgeTheme.motionScheme.slowSpatialSpec(),
    initialOffsetY = { Transitions.slideDistance },
) + materialFadeThroughIn()

@Composable
public fun materialSharedAxisYOut(): ExitTransition = slideOutVertically(
    animationSpec = DexforgeTheme.motionScheme.slowSpatialSpec(),
    targetOffsetY = { Transitions.slideDistance },
) + materialFadeThroughOut()

@Composable
public fun materialSharedAxisZIn(): EnterTransition = scaleIn(
    animationSpec = DexforgeTheme.motionScheme.slowSpatialSpec(),
    initialScale = 0.8f,
    transformOrigin = TransformOrigin.Center,
) + materialFadeThroughIn()

@Composable
public fun materialSharedAxisZOut(): ExitTransition = scaleOut(
    animationSpec = DexforgeTheme.motionScheme.slowSpatialSpec(),
    targetScale = 1.1f,
    transformOrigin = TransformOrigin.Center,
) + materialFadeThroughOut()
