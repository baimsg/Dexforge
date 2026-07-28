package com.baimsg.ui.composable

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.baimsg.ui.theme.DexforgeTheme
import kotlin.math.roundToInt

/**
 * 自适应大小的 CircularProgressIndicator
 * @param modifier 描述
 * @param color 颜色
 */
@Composable
public fun AutoSizedCircularProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = DexforgeTheme.colorScheme.primary,
) {
    BoxWithConstraints(modifier) {

        val diameter = with(LocalDensity.current) {
            // 我们需要减去 CircularProgressIndicator 中添加的填充
            min(
                constraints.maxWidth.toDp(),
                this@BoxWithConstraints.constraints.maxHeight.toDp()
            ) - InternalPadding
        }

        CircularProgressIndicator(
            strokeWidth = (diameter.value * StrokeDiameterFraction)
                .roundToInt().dp
                .coerceAtLeast(2.dp),
            color = color,
        )
    }
}

// Default stroke size
private val DefaultStrokeWidth = 4.dp

// CircularProgressIndicator 的首选直径
private val DefaultDiameter = 40.dp

// CircularProgressIndicator 添加的内部填充
private val InternalPadding = 4.dp

private val StrokeDiameterFraction = DefaultStrokeWidth / DefaultDiameter
