package com.baimsg.ui.tutorial.section

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.baimsg.ui.icon.BmIcons
import com.baimsg.ui.preview.MultiThemePreviews
import com.baimsg.ui.theme.DexforgePreviewTheme
import com.baimsg.ui.theme.dimension
import com.baimsg.ui.tutorial.composable.PermissionStatus
import com.baimsg.ui.tutorial.strings.TutorialStrings

/**
 * Create by Baimsg on 2026/3/23
 *
 */
@Composable
internal fun QueryAllPackagesSheet(
    contentPadding: PaddingValues,
    canQueryAllPackages: Boolean,
    onRequestInstalledAppsAccess: () -> Unit,
) {
    TutorialSheet(
        image = BmIcons.Apps,
        contentDescription = null,
        title = {
            Text(text = TutorialStrings.InstalledAppsTitle.asString())
        },
        description = {
            Text(
                text = TutorialStrings.InstalledAppsMessage.asString(),
                modifier = Modifier.widthIn(max = 420.dp),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.size(MaterialTheme.dimension.margin))
            PermissionStatus(
                isGranted = canQueryAllPackages,
                grantedText = TutorialStrings.PermissionGranted.asString(),
                actionText = TutorialStrings.GrantPermission.asString(),
                onClick = onRequestInstalledAppsAccess,
            )
        },
        contentPadding = contentPadding,
    )
}

@MultiThemePreviews
@Composable
internal fun QueryAllPackagesSheetPreview() {
    DexforgePreviewTheme {
        QueryAllPackagesSheet(
            contentPadding = PaddingValues(),
            canQueryAllPackages = false,
            onRequestInstalledAppsAccess = {},
        )
    }
}
