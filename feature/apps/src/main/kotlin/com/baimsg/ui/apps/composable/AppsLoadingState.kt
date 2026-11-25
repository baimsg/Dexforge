package com.baimsg.ui.apps.composable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.baimsg.ui.apps.strings.AppsStrings
import com.baimsg.ui.composable.Loading
import com.baimsg.ui.preview.MultiThemePreviews
import com.baimsg.ui.theme.DexforgePreviewTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Create by Baimsg on 2026/11/25
 *
 */

@Composable
internal fun AppsLoadingState(progress: Float?) {
    val thickStrokeWidth = with(LocalDensity.current) { 5.dp.toPx() }
    val thickStroke =
        remember(thickStrokeWidth) { Stroke(width = thickStrokeWidth, cap = StrokeCap.Round) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AnimatedVisibility(progress == null) {
                CircularWavyProgressIndicator(
                    stroke = thickStroke,
                    trackStroke = thickStroke,
                )
            }
            Text(
                text = if (progress == null) {
                    AppsStrings.Loading.asString()
                } else {
                    buildString {
                        append(AppsStrings.Loading.asString())
                        append(" ")
                        append((progress.coerceIn(0f, 1f) * 100).toInt())
                        append("%")
                    }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AnimatedVisibility(progress != null) {
                val animatedProgress by
                animateFloatAsState(
                    targetValue = progress?.coerceIn(0f, 1f) ?: 0f,
                    animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
                )

                LinearWavyProgressIndicator(
                    progress = { animatedProgress },
                    stroke = thickStroke,
                    trackStroke = thickStroke,
                    gapSize = 1.dp,
                )
            }
        }
    }
}

@MultiThemePreviews
@Composable
private fun AppsLoadingStatePreview() {
    DexforgePreviewTheme {
        var progress: Float? by remember { mutableStateOf(null) }
        val scope = rememberCoroutineScope()
        var job: Job? by remember(scope) { mutableStateOf(null) }

        Surface {
            Box {
                AppsLoadingState(progress)
                Button(modifier = Modifier.align(Alignment.BottomCenter), onClick = {
                    if (job != null && job?.isActive == true) {
                        job?.cancel()
                        job = null
                        progress = null
                    } else {
                        job = scope.launch {
                            var num = 0;
                            while (num < 100) {
                                delay(Random.nextInt(1000, 1200).microseconds)
                                num += Random.nextInt(5)
                                progress = num / 100f
                            }
                            delay(1.seconds)
                            progress = null
                        }
                    }
                }) {
                    Text(if (job != null && job?.isActive == true) "取消加载" else "开始加载")
                }
            }
        }

    }
}