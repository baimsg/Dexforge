package com.baimsg.ui.theme

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.slack.circuit.foundation.CircuitPreview

@Composable
public fun DexforgePreviewTheme(
    content: @Composable () -> Unit,
) {
    CircuitPreview {
        Surface {
            CompositionLocalProvider(LocalDimension provides mediumDimension) {
                content()
            }
        }
    }
}
