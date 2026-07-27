package com.baimsg.ui.tutorial.section

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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

/**
 * Create by Baimsg on 2026/3/23
 *
 */
@Composable
internal fun QueryAllPackagesSheet(
    contentPadding: PaddingValues,
    queryAllPackagesPermission: Boolean,
    onRequestInstalledAppsPermission: () -> Unit
) {
    TutorialSheet(
        image = DebuggingIcons.apps,
        contentDescription = null,
        title = {
            Text(text = "获取应用列表权限")
        },
        description = {
            Text(
                text = "为了保证应用能够在查看和管理您的应用列表",
                modifier = Modifier.widthIn(max = 420.dp),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.size(DexforgeTheme.dimension.margin))
            AnimatedVisibility(visible = queryAllPackagesPermission.not()) {
                TextButton("前往设置", onClick = onRequestInstalledAppsPermission)
            }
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
            queryAllPackagesPermission = false,
            onRequestInstalledAppsPermission = {}
        )
    }
}