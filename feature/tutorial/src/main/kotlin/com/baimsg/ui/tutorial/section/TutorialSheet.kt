package com.baimsg.ui.tutorial.section

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.baimsg.ui.ktx.layout.roundedShape
import com.baimsg.ui.theme.dimension

@Composable
internal fun TutorialSheet(
    image: ImageVector,
    contentDescription: String?,
    title: @Composable () -> Unit,
    description: @Composable () -> Unit,
    contentPadding: PaddingValues,
) {
    TutorialSheet(
        illustration = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = 14.dp.roundedShape,
                    )
                    .padding(16.dp),
            ) {
                Icon(
                    imageVector = image,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(88.dp),
                )
            }
        },
        title = title,
        description = description,
        contentPadding = contentPadding,
    )
}

@Composable
internal fun TutorialSheet(
    illustration: @Composable () -> Unit,
    title: @Composable () -> Unit,
    description: @Composable () -> Unit,
    contentPadding: PaddingValues,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useTwoColumns = maxWidth >= 600.dp || maxWidth > maxHeight

        if (useTwoColumns) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(
                    MaterialTheme.dimension.margin,
                ),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(horizontal = MaterialTheme.dimension.margin),
            ) {
                CenteredScrollableColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    TutorialHeader(
                        illustration = illustration,
                        title = title,
                    )
                }
                CenteredScrollableColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    TutorialDescription(description = description)
                }
            }
        } else {
            CenteredScrollableColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
            ) {
                TutorialHeader(
                    illustration = illustration,
                    title = title,
                )
                Spacer(modifier = Modifier.size(40.dp))
                TutorialDescription(description = description)
            }
        }
    }
}

@Composable
private fun TutorialHeader(
    illustration: @Composable () -> Unit,
    title: @Composable () -> Unit,
) {
    illustration()
    Spacer(modifier = Modifier.size(MaterialTheme.dimension.margin))
    CompositionLocalProvider(
        LocalTextStyle provides MaterialTheme.typography.titleLarge.copy(
            textAlign = TextAlign.Center,
        ),
    ) {
        title()
    }
}

@Composable
private fun TutorialDescription(
    description: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalTextStyle provides MaterialTheme.typography.bodyLarge,
    ) {
        description()
    }
}

@Composable
private fun CenteredScrollableColumn(
    modifier: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(modifier = modifier) {
        val viewportHeight = maxHeight

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                content = content,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = viewportHeight)
                    .padding(MaterialTheme.dimension.margin),
            )
        }
    }
}
