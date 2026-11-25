package com.baimsg.ui.theme

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.baimsg.model.theme.Theme
import com.slack.circuit.foundation.CircuitPreview

@Composable
public fun DexforgePreviewTheme(
    content: @Composable () -> Unit,
) {
    DexforgeTheme(
        theme = Theme.Default
    ) {
        CircuitPreview {
            Surface {
                CompositionLocalProvider(LocalDimension provides mediumDimension) {
                    content()
                }
            }
        }
    }
}
