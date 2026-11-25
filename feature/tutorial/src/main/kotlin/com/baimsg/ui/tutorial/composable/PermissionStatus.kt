package com.baimsg.ui.tutorial.composable

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.baimsg.ui.composable.themed.TextButton

@Composable
internal fun PermissionStatus(
    isGranted: Boolean,
    grantedText: String,
    actionText: String,
    onClick: () -> Unit,
) {
    AnimatedContent(
        targetState = isGranted,
        contentAlignment = Alignment.Center,
        label = "TutorialPermissionStatus",
        modifier = Modifier.heightIn(min = 40.dp),
    ) { granted ->
        if (granted) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = grantedText,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        } else {
            TextButton(
                text = actionText,
                onClick = onClick,
            )
        }
    }
}
