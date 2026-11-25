package com.baimsg.ui.tutorial.section

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.baimsg.ui.tutorial.composable.PermissionStatus
import com.baimsg.ui.icon.BmIcons
import com.baimsg.ui.preview.MultiThemePreviews
import com.baimsg.ui.theme.DexforgePreviewTheme
import com.baimsg.ui.theme.dimension
import com.baimsg.ui.tutorial.strings.TutorialStrings

@Composable
internal fun BatteryOptimizationSheet(
    contentPadding: PaddingValues,
    isIgnoringBatteryOptimizations: Boolean,
    onSetBatteryOptimization: () -> Unit = {},
) {
    TutorialSheet(
        image = BmIcons.BatterySaver,
        contentDescription = null,
        title = {
            Text(text = TutorialStrings.BatteryOptimizationTitle.asString())
        },
        description = {
            Text(
                text = TutorialStrings.BatteryOptimizationMessage.asString(),
                modifier = Modifier.widthIn(max = 420.dp),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.size(MaterialTheme.dimension.margin))
            PermissionStatus(
                isGranted = isIgnoringBatteryOptimizations,
                grantedText = TutorialStrings.PermissionGranted.asString(),
                actionText = TutorialStrings.OpenSettings.asString(),
                onClick = onSetBatteryOptimization,
            )
        },
        contentPadding = contentPadding,
    )
}

@MultiThemePreviews
@Composable
private fun BatteryOptimizationSheetPreview() {
    DexforgePreviewTheme {
        Surface {
            BatteryOptimizationSheet(
                contentPadding = PaddingValues(),
                isIgnoringBatteryOptimizations = false,
            )
        }
    }
}
