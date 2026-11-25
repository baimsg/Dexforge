package androidx.compose.foundation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
public fun VerticalScrollbarBox(
    state: ScrollState,
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(),
    alignment: Alignment = Alignment.TopEnd,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier) {
        content()
        val scrollbarAdapter = rememberScrollbarAdapter(state)
        VerticalScrollbar(
            adapter = scrollbarAdapter,
            style = LocalScrollbarStyle.current,
            modifier = Modifier
                .padding(padding)
                .align(alignment),
        )
    }
}

@Composable
public fun ScrollbarBox(
    state: LazyListState,
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(),
    alignment: Alignment = Alignment.TopEnd,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier) {
        content()
        val scrollbarAdapter = rememberScrollbarAdapter(state)
        VerticalScrollbar(
            adapter = scrollbarAdapter,
            style = LocalScrollbarStyle.current,
            modifier = Modifier
                .padding(padding)
                .align(alignment),
        )
    }
}

@Composable
public fun ScrollbarBox(
    state: LazyGridState,
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(),
    scrollbarWindowInsets: WindowInsets = WindowInsets(),
    alignment: Alignment = Alignment.TopEnd,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier) {
        content()
        val scrollbarAdapter = rememberScrollbarAdapter(state)
        VerticalScrollbar(
            adapter = scrollbarAdapter,
            style = LocalScrollbarStyle.current,
            modifier = Modifier
                .windowInsetsPadding(scrollbarWindowInsets)
                .padding(padding)
                .align(alignment),
        )
    }
}

/**
 * 对话框的进度滑块风格
 */
@Composable
public fun scrollbarStyle(): ScrollbarStyle = ScrollbarStyle(
    minimalHeight = 24.dp,
    thickness = 8.dp,
    shape = RoundedCornerShape(4.dp),
    hoverDurationMillis = 300,
    unhoverColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
    hoverColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.50f),
)

