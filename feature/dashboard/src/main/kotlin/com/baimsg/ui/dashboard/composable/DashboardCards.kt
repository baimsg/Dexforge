package com.baimsg.ui.dashboard.composable

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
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
import com.baimsg.type.environment.ArtifactVerifyStatus
import com.baimsg.ui.dashboard.strings.DashboardStrings
import com.baimsg.ui.icon.BmIcons
import com.baimsg.ui.ktx.theme.end
import com.baimsg.ui.preview.MultiThemePreviews
import com.baimsg.ui.theme.DexforgeTheme

@Composable
internal fun EngineHealthHeroCard(
    rootGranted: Boolean,
    rootServiceActive: Boolean,
    releaseId: String?,
    releaseLabel: String?,
    art64PatchedStatus: ArtifactVerifyStatus,
    art32PatchedStatus: ArtifactVerifyStatus,
    installdPatchedStatus: ArtifactVerifyStatus,
    isChecking: Boolean,
    onFixClick: () -> Unit,
) {
    val allHealthy = rootGranted && (art64PatchedStatus.isMatch() || art32PatchedStatus.isMatch()) && installdPatchedStatus.isMatch()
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
                            allHealthy -> BmIcons.CheckCircle
                            rootGranted -> BmIcons.Warning
                            else -> BmIcons.Error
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
                            rootGranted && isChecking -> DashboardStrings.EngineVerifying.asString()
                            rootGranted -> DashboardStrings.EngineEnvIncomplete.asString()
                            else -> DashboardStrings.EngineNotReady.asString()
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    val subtitleText = if (!releaseId.isNullOrBlank()) {
                        if (!releaseLabel.isNullOrBlank()) "$releaseId ($releaseLabel)" else releaseId
                    } else {
                        DashboardStrings.EngineSubtitle.asString()
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelMedium,
                        color = contentColor.copy(alpha = 0.8f),
                    )
                }
            }

            HorizontalDivider(color = contentColor.copy(alpha = 0.15f))

            // 四项核心指标明细
            EngineCheckRow(
                icon = BmIcons.Security,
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
                icon = BmIcons.Memory,
                label = DashboardStrings.ArtCheckLabel.asString(),
                statusText = when {
                    isChecking -> DashboardStrings.ArtChecking.asString()
                    art64PatchedStatus.isMatch() && art32PatchedStatus.isMatch() -> DashboardStrings.ArtBothPatched.asString()
                    art64PatchedStatus.isMatch() -> DashboardStrings.Art64Patched.asString()
                    art32PatchedStatus.isMatch() -> DashboardStrings.Art32Patched.asString()
                    else -> DashboardStrings.ArtMissing.asString()
                },
                ok = art64PatchedStatus.isMatch() || art32PatchedStatus.isMatch(),
                contentColor = contentColor,
            )

            EngineCheckRow(
                icon = BmIcons.Memory,
                label = DashboardStrings.InstalldCheckLabel.asString(),
                statusText = when {
                    isChecking -> DashboardStrings.ArtChecking.asString()
                    installdPatchedStatus.isMatch() -> DashboardStrings.InstalldPatched.asString()
                    else -> DashboardStrings.InstalldMissing.asString()
                },
                ok = installdPatchedStatus.isMatch(),
                contentColor = contentColor,
            )

            EngineCheckRow(
                icon = BmIcons.Cable,
                label = DashboardStrings.RootServiceLabel.asString(),
                statusText = if (rootServiceActive) {
                    DashboardStrings.RootServiceConnected.asString()
                } else {
                    DashboardStrings.RootServiceDisconnected.asString()
                },
                ok = rootServiceActive,
                contentColor = contentColor,
            )

            AnimatedVisibility(!rootGranted || !rootServiceActive) {
                OutlinedButton(
                    onClick = onFixClick,
                    enabled = !isChecking,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor= MaterialTheme.colorScheme.onErrorContainer
                    ),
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
                        imageVector = BmIcons.Dns,
                        contentDescription = null,
                        tint = if (running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column {
                        Text(
                            text = DashboardStrings.McpTitle.asString(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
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
                        imageVector = BmIcons.ContentCopy,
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
                    onClick = {

                    },
                    label = { Text(DashboardStrings.TotalTasks.asString(totalTasksCount)) },
                )
            }

            InfoLine(label = DashboardStrings.DeviceModel.asString(), value = "${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
            InfoLine(
                label = DashboardStrings.AndroidVersion.asString(),
                value = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
            )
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
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            modifier = Modifier.weight(1f),
            text = value,
            style = MaterialTheme.typography.bodySmall.end,
            fontWeight = FontWeight.Medium,
        )
    }
}

@MultiThemePreviews
@Composable
private fun EngineHealthHeroCardPreview() {
    DexforgeTheme {
        Surface {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                EngineHealthHeroCard(
                    rootGranted = false,
                    rootServiceActive = false,
                    releaseId = null,
                    releaseLabel = null,
                    art32PatchedStatus = ArtifactVerifyStatus.MATCH,
                    art64PatchedStatus = ArtifactVerifyStatus.MATCH,
                    installdPatchedStatus = ArtifactVerifyStatus.MATCH,
                    isChecking = false,
                    onFixClick = {},
                )
                DeviceBaselineCard(1)
                McpControlCard(
                    running = false,
                    port = 5555,
                    activeClients = 1,
                    onToggle = {},
                    onCopyAdbCommand = {},
                )
            }
        }
    }
}
