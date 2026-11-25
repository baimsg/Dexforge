package com.baimsg.ui.tutorial.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.baimsg.ui.composable.pager.HorizontalPagerIndicator
import com.baimsg.ui.composable.themed.TextButton
import com.baimsg.ui.theme.dimension
import com.baimsg.ui.tutorial.strings.TutorialStrings

@Composable
internal fun TutorialBottomBar(
    pagerState: PagerState,
    isLastPage: Boolean,
    enabled: Boolean,
    onNextClick: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(MaterialTheme.dimension.margin),
    ) {
        HorizontalPagerIndicator(
            pagerState = pagerState,
            activeColor = MaterialTheme.colorScheme.primary,
            pageCount = pagerState.pageCount,
        )
        TextButton(
            text = if (isLastPage) {
                TutorialStrings.Done.asString()
            } else {
                TutorialStrings.Next.asString()
            },
            enabled = enabled,
            onClick = onNextClick,
        )
    }
}
