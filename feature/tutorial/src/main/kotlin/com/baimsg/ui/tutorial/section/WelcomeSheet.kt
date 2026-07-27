package com.baimsg.ui.tutorial.section

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.movableContentWithReceiverOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.baimsg.ui.icon.DebuggingIcons
import com.baimsg.ui.icon.LauncherForeground
import com.baimsg.ui.preview.MultiThemePreviews
import com.baimsg.ui.theme.DexforgePreviewTheme
import com.baimsg.ui.theme.DexforgeTheme
import com.baimsg.ui.tutorial.strings.TutorialStrings

@Composable
internal fun WelcomeSheet(contentPadding: PaddingValues) {
    val icon = remember {
        movableContentWithReceiverOf<ColumnScope> {
            Image(
                imageVector = DebuggingIcons.LauncherForeground,
                contentDescription = null,
                modifier = Modifier.size(160.dp),
            )
            Spacer(modifier = Modifier.size(DexforgeTheme.dimension.padding))
            Text(
                text = "调试助手",
                style = DexforgeTheme.typography.headlineSmall,
            )
        }
    }
    val message = remember {
        movableContentWithReceiverOf<ColumnScope> {
            Text(
                text = TutorialStrings.WelcomeTitle.asString(),
                style = DexforgeTheme.typography.titleLarge,
            )
            Spacer(modifier = Modifier.size(DexforgeTheme.dimension.padding))
            Text(
                text = TutorialStrings.WelcomeMessage.asString(),
                style = DexforgeTheme.typography.bodyLarge,
            )
        }
    }
    BoxWithConstraints {
        if (maxWidth < maxHeight) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(DexforgeTheme.dimension.margin),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.weight(1f))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    icon()
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    message()
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .padding(DexforgeTheme.dimension.margin),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    icon()
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(modifier = Modifier.weight(0.8f))
                    message()
                    Spacer(modifier = Modifier.weight(0.2f))
                }
            }
        }
    }
}

@MultiThemePreviews
@Composable
private fun WelcomeSheetPreview() {
    DexforgePreviewTheme {
        Surface {
            WelcomeSheet(
                contentPadding = PaddingValues(),
            )
        }
    }
}
