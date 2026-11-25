package com.baimsg.ui.apps.composable

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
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
internal fun AppsErrorState(onRefresh: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = AppsStrings.LoadFailed.asString(),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onRefresh,
                modifier = Modifier.padding(top = 12.dp),
            ) {
                Text(AppsStrings.Refresh.asString())
            }
        }
    }
}

@MultiThemePreviews
@Composable
private fun AppsErrorStatePreview() {
    DexforgePreviewTheme {
        Surface {
            AppsErrorState {

            }
        }
    }
}