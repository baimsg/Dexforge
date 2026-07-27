package com.baimsg.ui.tutorial.section

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.baimsg.ui.composable.themed.TextButton
import com.baimsg.ui.icon.DebuggingIcons
import com.baimsg.ui.preview.MultiThemePreviews
import com.baimsg.ui.theme.DexforgePreviewTheme
import com.baimsg.ui.theme.DexforgeTheme

@Composable
internal fun BatteryOptimizationSheet(
    contentPadding: PaddingValues,
    batteryOptimizationPermission: Boolean,
    onSetBatteryOptimization: () -> Unit = {}
) {
    TutorialSheet(
        image = DebuggingIcons.BatterySaver,
        contentDescription = null,
        title = {
            Text(text = "保持应用后台运行")
        },
        description = {
            Text(
                text = "为了保证应用能够在后台持续工作您需要忽略电池优化",
                modifier = Modifier.widthIn(max = 420.dp),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.size(DexforgeTheme.dimension.margin))
            AnimatedVisibility(visible = batteryOptimizationPermission.not()) {
                TextButton("前往设置", onClick = onSetBatteryOptimization)
            }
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
                batteryOptimizationPermission = false
            )
        }
    }
}
