package com.baimsg.ui.tasks.config.composable

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.baimsg.database.model.isSystemApp
import com.baimsg.model.AppInfo
import com.baimsg.ui.composable.CoverImage
import com.baimsg.ui.icon.BmIcons
import com.baimsg.ui.ktx.layout.roundedShape
import com.baimsg.ui.preview.MultiThemePreviews
import com.baimsg.ui.tasks.config.strings.TaskConfigStrings
import com.baimsg.ui.theme.DexforgePreviewTheme

/**
 * Create by Baimsg on 2026/11/25
 *
 * 顶部一体式「目标应用信息 + no-dexopt 实时免编译策略 + 配置重置/清理操作栏」头部卡片。
 */
@Composable
internal fun TargetAppAndPolicyHeaderCard(
    packageName: String,
    app: AppInfo?,
    isAlreadyNoDexopt: Boolean,
    hasLoadedConfig: Boolean,
    isCleaningConfig: Boolean,
    actionsEnabled: Boolean,
    onCopyContent: (String) -> Unit,
    onToggleNoDexopt: (Boolean) -> Unit,
    onResetDefaults: () -> Unit,
    onCleanConfig: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSystem = app?.isSystemApp() == true

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        shape = 18.dp.roundedShape,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 上半部分：应用图标与包元数据
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CoverImage(
                        data = app,
                        size = 58.dp,
                        shape = 14.dp.roundedShape,
                        contentDescription = packageName,
                        backgroundColor = Color.Transparent
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = app?.packageLabel?.ifBlank { packageName } ?: packageName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f, fill = false),
                            )

                            if (app != null) {
                                Surface(
                                    shape = 6.dp.roundedShape,
                                    color = if (isSystem) {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    },
                                ) {
                                    Text(
                                        text = if (isSystem) {
                                            TaskConfigStrings.System.asString()
                                        } else {
                                            TaskConfigStrings.User.asString()
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSystem) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onCopyContent(packageName) }
                        ) {
                            Text(
                                text = packageName,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        if (app != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { onCopyContent("v${app.versionName.ifBlank { "—" }} (${app.versionCode})") }
                            ) {
                                Text(
                                    text = "UID ${app.uid} · API ${app.targetSdkVersion} · v${app.versionName.ifBlank { "—" }} (${app.versionCode})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                if (app != null && !app.hasActivities) {
                    Surface(
                        shape = 10.dp.roundedShape,
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = BmIcons.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = TaskConfigStrings.NoLaunchableActivityWarning.asString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )

            // 下半部分：实时 no-dexopt 免编译白名单控制栏
            val policyContainerColor by animateColorAsState(
                targetValue = if (isAlreadyNoDexopt) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "NoDexoptBarColor",
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(policyContainerColor)
                    .clickable { onToggleNoDexopt(!isAlreadyNoDexopt) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = BmIcons.Shield,
                        contentDescription = null,
                        tint = if (isAlreadyNoDexopt) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = TaskConfigStrings.NoDexoptToggle.asString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isAlreadyNoDexopt) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                            ) {
                                Text(
                                    text = if (isAlreadyNoDexopt) {
                                        TaskConfigStrings.NoDexoptActive.asString()
                                    } else {
                                        TaskConfigStrings.NoDexoptInactive.asString()
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isAlreadyNoDexopt) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = TaskConfigStrings.NoDexoptDesc.asString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Switch(
                    checked = isAlreadyNoDexopt,
                    onCheckedChange = onToggleNoDexopt,
                )
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )

            // 底部操作栏：重置默认参数 +（当存在已注入配置时）清除沙箱配置
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    enabled = actionsEnabled,
                    onClick = onResetDefaults,
                    shape = 10.dp.roundedShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp),
                ) {
                    Icon(
                        imageVector = BmIcons.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = TaskConfigStrings.ConfigResetDefaults.asString(),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                if (hasLoadedConfig) {
                    OutlinedButton(
                        enabled = actionsEnabled,
                        onClick = onCleanConfig,
                        shape = 10.dp.roundedShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp),
                    ) {
                        if (isCleaningConfig) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.error,
                            )
                        } else {
                            Icon(
                                imageVector = BmIcons.CleaningServices,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = TaskConfigStrings.CleanConfig.asString(),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@MultiThemePreviews
@Composable
private fun TargetAppAndPolicyHeaderCardPreview() {
    DexforgePreviewTheme {
        Surface {
            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 32.dp)) {
                TargetAppAndPolicyHeaderCard(
                    packageName = "com.baimsg.dexforge",
                    app = AppInfo.PREVIEW,
                    isAlreadyNoDexopt = false,
                    hasLoadedConfig = false,
                    isCleaningConfig = false,
                    actionsEnabled = true,
                    onCopyContent = {},
                    onToggleNoDexopt = {},
                    onResetDefaults = {},
                    onCleanConfig = {},
                )
            }
        }
    }
}