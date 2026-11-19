package com.baimsg.ui.apps.dashboard.composable

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Cable
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.baimsg.data.task.DexforgePaths
import com.baimsg.ui.apps.dashboard.strings.DashboardStrings

@Composable
internal fun EngineHealthHeroCard(
    rootGranted: Boolean,
    rootServiceActive: Boolean,
    art64Patched: Boolean,
    art32Patched: Boolean,
    isChecking: Boolean,
    onFixClick: () -> Unit,
) {
    val allHealthy = rootGranted && (art64Patched || art32Patched)
    val containerColor = when {
        allHealthy -> MaterialTheme.colorScheme.primaryContainer
        rootGranted -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.errorContainer
    }
    val contentColor = when {
        allHealthy -> MaterialTheme.colorScheme.onPrimaryContainer
        rootGranted -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onErrorContainer
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(contentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = when {
                            allHealthy -> Icons.Default.CheckCircle
                            rootGranted -> Icons.Default.Warning
                            else -> Icons.Default.Error
                        },
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            allHealthy -> DashboardStrings.EngineHealthy.asString()
                            rootGranted -> DashboardStrings.EngineVerifying.asString()
                            else -> DashboardStrings.EngineNotReady.asString()
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = DashboardStrings.EngineSubtitle.asString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor.copy(alpha = 0.8f),
                    )
                }
            }

            HorizontalDivider(color = contentColor.copy(alpha = 0.15f))

            // 三项核心指标明细
            EngineCheckRow(
                icon = Icons.Outlined.Security,
                label = DashboardStrings.RootCheckLabel.asString(),
                statusText = if (rootGranted) {
                    DashboardStrings.RootCheckGranted.asString()
                } else {
                    DashboardStrings.RootCheckDenied.asString()
                },
                ok = rootGranted,
                contentColor = contentColor,
            )

            EngineCheckRow(
                icon = Icons.Default.Memory,
                label = DashboardStrings.ArtCheckLabel.asString(),
                statusText = when {
                    art64Patched && art32Patched -> DashboardStrings.ArtBothPatched.asString()
                    art64Patched -> DashboardStrings.Art64Patched.asString()
                    art32Patched -> DashboardStrings.Art32Patched.asString()
                    isChecking -> DashboardStrings.ArtChecking.asString()
                    else -> DashboardStrings.ArtMissing.asString()
                },
                ok = art64Patched || art32Patched,
                contentColor = contentColor,
            )

            EngineCheckRow(
                icon = Icons.Outlined.Cable,
                label = DashboardStrings.RootServiceLabel.asString(),
                statusText = if (rootServiceActive) {
                    DashboardStrings.RootServiceConnected.asString()
                } else {
                    DashboardStrings.RootServiceDisconnected.asString()
                },
                ok = rootServiceActive,
                contentColor = contentColor,
            )

            if (!rootGranted || !rootServiceActive) {
                Button(
                    onClick = onFixClick,
                    enabled = !isChecking,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (!rootGranted) {
                            DashboardStrings.RequestRoot.asString()
                        } else {
                            DashboardStrings.ReconnectRootService.asString()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun EngineCheckRow(
    icon: ImageVector,
    label: String,
    statusText: String,
    ok: Boolean,
    contentColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor.copy(alpha = 0.9f),
            )
        }
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (ok) contentColor else contentColor.copy(alpha = 0.75f),
        )
    }
}

@Composable
internal fun StatActionCard(
    icon: ImageVector,
    title: String,
    valueText: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    OutlinedCard(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun McpControlCard(
    running: Boolean,
    port: Int,
    activeClients: Int,
    onToggle: () -> Unit,
    onCopyAdbCommand: () -> Unit,
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Dns,
                        contentDescription = null,
                        tint = if (running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column {
                        Text(
                            text = DashboardStrings.McpTitle.asString(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = if (running) {
                                DashboardStrings.McpRunning.asString(port, activeClients)
                            } else {
                                DashboardStrings.McpStopped.asString()
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(
                    checked = running,
                    onCheckedChange = { onToggle() },
                )
            }

            if (running) {
                FilledTonalButton(
                    onClick = onCopyAdbCommand,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "adb forward tcp:$port tcp:$port",
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

@Composable
internal fun DeviceBaselineCard(
    totalTasksCount: Int,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = DashboardStrings.DeviceTitle.asString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                AssistChip(
                    onClick = {},
                    label = { Text(DashboardStrings.TotalTasks.asString(totalTasksCount)) },
                )
            }

            InfoLine(label = DashboardStrings.DeviceModel.asString(), value = "${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
            InfoLine(label = DashboardStrings.AndroidVersion.asString(), value = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            InfoLine(label = DashboardStrings.SupportedAbis.asString(), value = Build.SUPPORTED_ABIS.joinToString(", "))
            InfoLine(label = DashboardStrings.NoDexoptPolicyPath.asString(), value = DexforgePaths.NO_DEXOPT_POLICY_PATH)
        }
    }
}

@Composable
private fun InfoLine(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
        )
    }
}
