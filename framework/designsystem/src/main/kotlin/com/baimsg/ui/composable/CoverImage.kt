package com.baimsg.ui.composable

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import coil3.compose.AsyncImagePainter.Companion.DefaultTransform
import coil3.compose.AsyncImagePainter.State
import coil3.compose.LocalPlatformContext
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.baimsg.ui.icon.DebuggingIcons
import com.baimsg.ui.icon.LauncherMonochrome
import com.baimsg.ui.theme.DexforgeTheme
import com.valentinilk.shimmer.ShimmerBounds
import com.valentinilk.shimmer.rememberShimmer
import com.valentinilk.shimmer.shimmer

/**
 * Create by Baimsg on 2023/4/3
 *
 * 封面图片
 * @param data 图片地址
 * @param modifier 背景修饰
 * @param size 大小「正方形」
 * @param backgroundColor 背景颜色
 * @param contentColor 内容颜色
 * @param contentScale 内容显示方式
 * @param shape 形状设置
 * @param crossfade 是否启用 Coil 图片淡入共享元素动画中可关闭该值，避免图片自身淡入和共享过渡叠加
 **/
@Composable
public fun CoverImage(
    data: Any?,
    modifier: Modifier = Modifier,
    transform: (State) -> State = DefaultTransform,
    size: Dp = Dp.Unspecified,
    backgroundColor: Color = DexforgeTheme.colorScheme.surfaceContainer,
    contentColor: Color = DexforgeTheme.colorScheme.onSurface,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
    shape: Shape = RectangleShape,
    icon: Painter? = rememberVectorPainter(DebuggingIcons.LauncherMonochrome),
    iconPadding: Dp = if (size != Dp.Unspecified) size * 0.29f else 28.dp,
    contentDescription: String? = null,
    elevation: Dp = 0.dp,
    crossfade: Boolean = true,
) {
    val sizeMod = if (size.isSpecified) Modifier.size(size) else Modifier

    val shimmerInstance = rememberShimmer(shimmerBounds = ShimmerBounds.View)

    val context = LocalPlatformContext.current

    val imagePainter = rememberAsyncImagePainter(
        model = ImageRequest.Builder(context)
            .data(data)
            .crossfade(crossfade)
            .placeholderMemoryCacheKey(contentDescription)
            .memoryCacheKey(contentDescription)
            .build(),
        transform = transform
    )

    val state by imagePainter.state.collectAsState()

    Surface(
        tonalElevation = elevation,
        shape = shape,
        color = backgroundColor,
        modifier = modifier.then(sizeMod)
    ) {

        Image(
            painter = imagePainter,
            contentDescription = contentDescription,
            contentScale = contentScale,
            alignment = alignment,
            modifier = Modifier.fillMaxSize()
        )
        when (state) {
            is State.Error, State.Empty, is State.Loading -> {

                if (icon != null) {
                    Icon(
                        painter = icon,
                        tint = contentColor.copy(alpha = 0.8f),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(backgroundColor)
                            .padding(iconPadding)
                    )
                }
                if (state is State.Loading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .shimmer(shimmerInstance)
                            .background(contentColor)
                    )
                }
            }

            else -> Unit
        }

    }
}
