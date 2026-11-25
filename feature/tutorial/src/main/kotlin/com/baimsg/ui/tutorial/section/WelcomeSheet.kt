package com.baimsg.ui.tutorial.section

import androidx.compose.foundation.Image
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
import com.baimsg.ui.icon.BmIcons
import com.baimsg.ui.icon.LauncherForeground
import com.baimsg.ui.preview.MultiThemePreviews
import com.baimsg.ui.theme.DexforgePreviewTheme
import com.baimsg.ui.theme.dimension
import com.baimsg.ui.tutorial.strings.TutorialStrings

@Composable
internal fun WelcomeSheet(contentPadding: PaddingValues) {
    TutorialSheet(
        illustration = {
            Image(
                imageVector = BmIcons.LauncherForeground,
                contentDescription = null,
                modifier = Modifier.size(160.dp),
            )
        },
        title = {
            Text(
                text = TutorialStrings.ProductName.asString(),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        description = {
            Text(
                text = TutorialStrings.WelcomeTitle.asString(),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.size(MaterialTheme.dimension.padding))
            Text(
                text = TutorialStrings.WelcomeMessage.asString(),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 420.dp),
            )
        },
        contentPadding = contentPadding,
    )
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
