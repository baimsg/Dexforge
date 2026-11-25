@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.baimsg.ui.composable

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateValue
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.baimsg.ui.preview.MultiThemePreviews
import com.baimsg.ui.theme.DexforgePreviewTheme

/**
 * Create by Baimsg on 2023/12/20
 *
 **/
@MultiThemePreviews
@Composable
internal fun PreViewAnimLoading() {
    DexforgePreviewTheme {
        Surface {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                LoadingIndicator(
                    modifier = Modifier,
                    polygons = listOf(
                        MaterialShapes.Oval,
                        MaterialShapes.Arch,
                        MaterialShapes.Slanted,
                    )
                )
                Loading(modifier = Modifier.size(120.dp))
            }
        }
    }
}

@Composable
public fun Loading(
    modifier: Modifier = Modifier,
    duration: Int = 600,
    lineCount: Int = 12,
    lineColor: Color = MaterialTheme.colorScheme.primary,
) {
    val transition = rememberInfiniteTransition(label = "")
    val degree = 360f / lineCount
    val rotate = transition.animateValue(
        initialValue = 0,
        targetValue = lineCount - 1,
        typeConverter = Int.VectorConverter,
        animationSpec = infiniteRepeatable(tween(duration, 0, LinearEasing)),
        label = ""
    )
    Canvas(modifier = modifier) {
        rotate(rotate.value * degree, center) {
            for (i in 0 until lineCount) {
                rotate(degree * i, center) {
                    drawLine(
                        lineColor.copy((i + 1) / lineCount.toFloat()),
                        center + Offset(this.size.width / 4f, 0f),
                        center + Offset(this.size.width / 2f, 0f),
                        this.size.width / 16f
                    )
                }
            }
        }
    }
}


