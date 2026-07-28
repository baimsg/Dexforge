package com.baimsg.ui.layout

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationVector4D
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.animateValueAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import com.baimsg.ui.compositionlocal.LocalCanonicalScaffoldBound
import com.baimsg.ui.theme.DexforgeTheme
import kotlin.jvm.JvmInline
import kotlin.math.max

/**
 * 确保此值不大于指定的最大值
 * @param maximumPaddingValues 最小值
 * @return 如果小于或等于最大值，则返回此值；否则返回最大值.
 */
@Composable
public fun PaddingValues.coerceAtMost(
    maximumPaddingValues: PaddingValues,
): PaddingValues {
    val layoutDirection = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(layoutDirection).coerceAtMost(
            maximumPaddingValues.calculateStartPadding(layoutDirection)
        ),
        top = calculateTopPadding().coerceAtMost(maximumPaddingValues.calculateTopPadding()),
        end = calculateEndPadding(layoutDirection).coerceAtMost(
            maximumPaddingValues.calculateEndPadding(layoutDirection)
        ),
        bottom = calculateBottomPadding().coerceAtMost(maximumPaddingValues.calculateBottomPadding()),
    )
}


/**
 * 基于当前的 [PaddingValues] 创建一个新的实例，并为零值填充默认边距
 *
 * 针对每个方向（Start, Top, End, Bottom）：
 * 1. 如果原始值为 0.dp 且对应的 `skip` 参数为 `false`，则使用默认边距 [DexforgeTheme.dimension.margin] 替换
 * 2. 如果原始值大于 0.dp，或者对应的 `skip` 参数为 `true`，则保留原始值
 *
 * @param skipStart 是否跳过 Start 方向的自动填充逻辑如果为 true，即使 Start 为 0 也保持原样
 * @param skipTop 是否跳过 Top 方向的自动填充逻辑
 * @param skipEnd 是否跳过 End 方向的自动填充逻辑
 * @param skipBottom 是否跳过 Bottom 方向的自动填充逻辑
 * @return 一个经过处理的新的 [PaddingValues]
 */
@Composable
public fun PaddingValues.copyWhenZero(
    skipStart: Boolean = false,
    skipTop: Boolean = false,
    skipEnd: Boolean = false,
    skipBottom: Boolean = false,
): PaddingValues {
    val start = calculateStartPadding(LocalLayoutDirection.current).let { startPadding ->
        when {
            skipStart -> startPadding
            startPadding > ZeroDP -> startPadding
            else -> DexforgeTheme.dimension.margin
        }
    }
    val top = calculateTopPadding().let { topPadding ->
        when {
            skipTop -> topPadding
            topPadding > ZeroDP -> topPadding
            else -> DexforgeTheme.dimension.margin
        }
    }
    val end = calculateEndPadding(LocalLayoutDirection.current).let { endPadding ->
        when {
            skipEnd -> endPadding
            endPadding > ZeroDP -> endPadding
            else -> DexforgeTheme.dimension.margin
        }
    }
    val bottom = calculateBottomPadding().let { bottomPadding ->
        when {
            skipBottom -> bottomPadding
            bottomPadding > ZeroDP -> bottomPadding
            else -> DexforgeTheme.dimension.margin
        }
    }
    return PaddingValues(start, top, end, bottom)
}

/**
 * 将两个 [PaddingValues] 相加
 */
public operator fun PaddingValues.plus(other: PaddingValues): PaddingValues =
    CombinedPaddingValues(this, other, add = true)

/**
 * 从当前 [PaddingValues] 中减去另一个 [PaddingValues]
 */
public operator fun PaddingValues.minus(other: PaddingValues): PaddingValues =
    CombinedPaddingValues(this, other, add = false)

@Immutable
private data class CombinedPaddingValues(
    val value1: PaddingValues,
    val value2: PaddingValues,
    val add: Boolean
) : PaddingValues {

    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp =
        combine(
            value1.calculateLeftPadding(layoutDirection),
            value2.calculateLeftPadding(layoutDirection)
        )

    override fun calculateTopPadding(): Dp =
        combine(value1.calculateTopPadding(), value2.calculateTopPadding())

    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp =
        combine(
            value1.calculateRightPadding(layoutDirection),
            value2.calculateRightPadding(layoutDirection)
        )

    override fun calculateBottomPadding(): Dp =
        combine(value1.calculateBottomPadding(), value2.calculateBottomPadding())

    // 抽取公共计算逻辑，内联以提高性能
    @Suppress("NOTHING_TO_INLINE")
    private inline fun combine(v1: Dp, v2: Dp): Dp {
        return if (add) v1 + v2 else v1 - v2
    }

    override fun toString(): String {
        val op = if (add) "+" else "-"
        return "($value1 $op $value2)"
    }
}

/**
 * 将 [PaddingValues] 转换为 [WindowInsets]
 *
 * @param layoutDirection 布局方向
 */
@Composable
public fun PaddingValues.asWindowInsets(layoutDirection: LayoutDirection = LocalLayoutDirection.current): WindowInsets =
    WindowInsets(
        left = calculateLeftPadding(layoutDirection),
        top = calculateTopPadding(),
        right = calculateRightPadding(layoutDirection),
        bottom = calculateBottomPadding(),
    )

@Composable
public fun PaddingValues.copy(
    layoutDirection: LayoutDirection = LocalLayoutDirection.current,
    start: Dp = calculateStartPadding(layoutDirection),
    top: Dp = calculateTopPadding(),
    end: Dp = calculateEndPadding(layoutDirection),
    bottom: Dp = calculateBottomPadding(),
): PaddingValues = PaddingValues(start = start, top = top, end = end, bottom = bottom)


@Composable
public fun animateMainContentPaddingValues(
    ignore: Boolean = false,
    layoutDirection: LayoutDirection = LocalLayoutDirection.current,
    animationSpec: AnimationSpec<PaddingValues> = paddingValuesDefaultSpring,
    finishedListener: ((PaddingValues) -> Unit)? = null,
): State<PaddingValues> {
    val bound = LocalCanonicalScaffoldBound.current
    return animateValueAsState(
        targetValue = PaddingValues(
            start = if (ignore || !bound.start) 0.dp else DexforgeTheme.dimension.margin,
            top = if (ignore || !bound.top) 0.dp else DexforgeTheme.dimension.margin,
            end = if (ignore || !bound.end) 0.dp else DexforgeTheme.dimension.margin,
            bottom = if (ignore || !bound.bottom) 0.dp else DexforgeTheme.dimension.margin,
        ),
        typeConverter = paddingValuesToVector(layoutDirection),
        animationSpec = animationSpec,
        label = "PaddingValuesAnimation",
        finishedListener = finishedListener,
    )
}

@Composable
public fun animatePaddingValues(
    value: PaddingValues,
    layoutDirection: LayoutDirection = LocalLayoutDirection.current,
    animationSpec: AnimationSpec<PaddingValues> = paddingValuesDefaultSpring,
    finishedListener: ((PaddingValues) -> Unit)? = null,
): State<PaddingValues> = animateValueAsState(
    targetValue = value.copy(),
    typeConverter = paddingValuesToVector(layoutDirection),
    animationSpec = animationSpec,
    label = "PaddingValuesAnimation",
    finishedListener = finishedListener,
)

public fun paddingValuesToVector(
    layoutDirection: LayoutDirection,
): TwoWayConverter<PaddingValues, AnimationVector4D> = TwoWayConverter(
    convertToVector = {
        AnimationVector4D(
            it.calculateStartPadding(layoutDirection).value,
            it.calculateTopPadding().value,
            it.calculateEndPadding(layoutDirection).value,
            it.calculateBottomPadding().value,
        )
    },
    convertFromVector = {
        PaddingValues(
            max(it.v1, 0f).dp,
            max(it.v2, 0f).dp,
            max(it.v3, 0f).dp,
            max(it.v4, 0f).dp,
        )
    },
)

private val ZeroDP = 0.dp

private val paddingValuesVisibilityThreshold = PaddingValues(1.dp)

private val paddingValuesDefaultSpring =
    spring(visibilityThreshold = paddingValuesVisibilityThreshold)


@JvmInline
public value class PaddingValuesSides private constructor(private val value: Int) {
    /** Returns a [PaddingValuesSides] containing sides defied in [sides] and the sides in `this`. */
    public operator fun plus(sides: PaddingValuesSides): PaddingValuesSides =
        PaddingValuesSides(value or sides.value)

    internal fun hasAny(sides: PaddingValuesSides): Boolean = (value and sides.value) != 0

    override fun toString(): String = "PaddingValuesSides(${valueToString()})"

    private fun valueToString(): String = buildString {
        fun appendPlus(text: String) {
            if (isNotEmpty()) append('+')
            append(text)
        }

        if (value and Start.value == Start.value) appendPlus("Start")
        if (value and Left.value == Left.value) appendPlus("Left")
        if (value and Top.value == Top.value) appendPlus("Top")
        if (value and End.value == End.value) appendPlus("End")
        if (value and Right.value == Right.value) appendPlus("Right")
        if (value and Bottom.value == Bottom.value) appendPlus("Bottom")
    }

    public companion object {
        internal val AllowLeftInLtr = PaddingValuesSides(1 shl 3)
        internal val AllowRightInLtr = PaddingValuesSides(1 shl 2)
        internal val AllowLeftInRtl = PaddingValuesSides(1 shl 1)
        internal val AllowRightInRtl = PaddingValuesSides(1 shl 0)

        public val Start: PaddingValuesSides = AllowLeftInLtr + AllowRightInRtl

        public val End: PaddingValuesSides = AllowRightInLtr + AllowLeftInRtl

        public val Top: PaddingValuesSides = PaddingValuesSides(1 shl 4)

        public val Bottom: PaddingValuesSides = PaddingValuesSides(1 shl 5)

        public val Left: PaddingValuesSides = AllowLeftInLtr + AllowLeftInRtl

        public val Right: PaddingValuesSides = AllowRightInLtr + AllowRightInRtl

        public val Horizontal: PaddingValuesSides = Left + Right

        public val Vertical: PaddingValuesSides = Top + Bottom
    }
}

public fun PaddingValues.only(sides: PaddingValuesSides): PaddingValues =
    LimitPaddingValues(this, sides)

@Stable
private class LimitPaddingValues(val paddingValues: PaddingValues, val sides: PaddingValuesSides) :
    PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp {
        val layoutDirectionSide =
            if (layoutDirection == LayoutDirection.Ltr) {
                PaddingValuesSides.AllowLeftInLtr
            } else {
                PaddingValuesSides.AllowLeftInRtl
            }
        val allowLeft = sides.hasAny(layoutDirectionSide)
        return if (allowLeft) {
            paddingValues.calculateLeftPadding(layoutDirection)
        } else {
            0.dp
        }
    }

    override fun calculateTopPadding(): Dp = if (sides.hasAny(
            PaddingValuesSides.Top,
        )
    ) {
        paddingValues.calculateTopPadding()
    } else {
        0.dp
    }

    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp {
        val layoutDirectionSide =
            if (layoutDirection == LayoutDirection.Ltr) {
                PaddingValuesSides.AllowRightInLtr
            } else {
                PaddingValuesSides.AllowRightInRtl
            }
        val allowRight = sides.hasAny(layoutDirectionSide)
        return if (allowRight) {
            paddingValues.calculateRightPadding(layoutDirection)
        } else {
            0.dp
        }
    }

    override fun calculateBottomPadding(): Dp = if (sides.hasAny(
            PaddingValuesSides.Bottom,
        )
    ) {
        paddingValues.calculateBottomPadding()
    } else {
        0.dp
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) {
            return true
        }
        if (other !is LimitPaddingValues) {
            return false
        }
        return paddingValues == other.paddingValues && sides == other.sides
    }

    override fun hashCode(): Int {
        var result = paddingValues.hashCode()
        result = 31 * result + sides.hashCode()
        return result
    }

    override fun toString(): String = "($paddingValues only $sides)"
}
