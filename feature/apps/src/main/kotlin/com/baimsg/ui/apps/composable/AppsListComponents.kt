package com.baimsg.ui.apps.composable

import android.content.pm.ApplicationInfo
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.baimsg.data.apps.PackInfoCache
import com.baimsg.model.AppInfo
import com.baimsg.ui.apps.strings.AppsStrings
import com.baimsg.ui.ktx.painter.toPainter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun AppListItem(
    app: AppInfo,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val icon by produceState<Drawable?>(
        initialValue = null,
        key1 = app.packageName,
    ) {
        value = withContext(Dispatchers.IO) {
            PackInfoCache[app.packageName]
                ?.applicationInfo
                ?.loadIcon(context.packageManager)
        }
    }

    ListItem(
        headlineContent = {
            Text(
                text = app.packageLabel.ifBlank { app.packageName },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Column {
                Text(
                    text = app.packageName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = buildString {
                        append(AppsStrings.Version.asString())
                        append(" ")
                        append(app.versionName.ifBlank { "—" })
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        leadingContent = {
            Image(
                painter = icon.toPainter(),
                contentDescription = app.packageLabel,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(MaterialTheme.shapes.medium),
            )
        },
        trailingContent = {
            Text(
                text = if (app.flags and ApplicationInfo.FLAG_SYSTEM != 0) {
                    AppsStrings.System.asString()
                } else {
                    AppsStrings.User.asString()
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    )
}

@Composable
internal fun AppsLoadingState(progress: Float?) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Text(
                text = if (progress == null) {
                    AppsStrings.Loading.asString()
                } else {
                    buildString {
                        append(AppsStrings.Loading.asString())
                        append(" ")
                        append((progress.coerceIn(0f, 1f) * 100).toInt())
                        append("%")
                    }
                },
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
internal fun AppsErrorState(onRefresh: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(AppsStrings.LoadFailed.asString())
            Button(
                onClick = onRefresh,
                modifier = Modifier.padding(top = 12.dp),
            ) {
                Text(AppsStrings.Refresh.asString())
            }
        }
    }
}

@Composable
internal fun AppsEmptyState(message: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxSize(),
    ) {
        Text(message)
    }
}
