package com.baimsg.ui.apps.composable

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.baimsg.ui.apps.strings.AppsStrings
import com.baimsg.ui.preview.MultiThemePreviews
import com.baimsg.ui.theme.DexforgePreviewTheme

/**
 * Create by Baimsg on 2026/11/25
 *
 */
@Composable
internal fun AppsEmptyState(message: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@MultiThemePreviews
@Composable
private fun AppsEmptyStatePreview() {
    DexforgePreviewTheme {
        Surface {
            AppsEmptyState(AppsStrings.NoSearchResults.asString())
        }
    }
}