package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.auth.BiometricAvailability
import com.example.ui.theme.SageSuccess
import com.example.update.AppUpdateCheckState
import com.example.update.AppUpdateInfo
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SecurityDisplayAndUpdateSettingsCard(
    title: String = "Settings • Security, Display & Updates",
    portalLabel: String = "Customer, Admin & Rider",
    biometricEnabled: Boolean,
    biometricAvailability: BiometricAvailability,
    useSystemFont: Boolean,
    showThemeToggle: Boolean = false,
    useBlackTheme: Boolean = false,
    updateCheckState: AppUpdateCheckState,
    onToggleBiometric: (Boolean) -> Unit,
    onToggleSystemFont: (Boolean) -> Unit,
    onToggleTheme: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (AppUpdateInfo, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val fontScalePercent = (configuration.fontScale * 100f).roundToInt()

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$portalLabel • App v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Fingerprint & Face Sign-In
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Fingerprint & Face Sign-In",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = when (biometricAvailability) {
                                BiometricAvailability.AVAILABLE -> "Optional biometric lock & quick unlock"
                                BiometricAvailability.NONE_ENROLLED -> "Enroll Fingerprint/Face in Phone Settings first"
                                BiometricAvailability.UNAVAILABLE -> "Biometric hardware unavailable on device"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = biometricEnabled,
                    onCheckedChange = onToggleBiometric,
                    enabled = biometricAvailability == BiometricAvailability.AVAILABLE || biometricEnabled,
                    modifier = Modifier.testTag("settings_biometric_switch")
                )
            }

            HorizontalDivider()

            // Phone Font Style & Size
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FontDownload,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Use Phone System Font",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (useSystemFont) {
                                "Using phone default font • Scale $fontScalePercent%"
                            } else {
                                "Display + Poppins + Inter active • Scale $fontScalePercent%"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = useSystemFont,
                    onCheckedChange = onToggleSystemFont,
                    modifier = Modifier.testTag("settings_system_font_switch")
                )
            }

            if (showThemeToggle) {
                HorizontalDivider()

                // App Background Theme (Espresso Brown <-> True Black)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "App Background Theme",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (useBlackTheme) {
                                    "True black background active • Tap icon for Brown"
                                } else {
                                    "Warm coffee brown active • Tap icon for Black"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    ThemeToggleCircleButton(
                        isBlackTheme = useBlackTheme,
                        onToggle = { onToggleTheme(!useBlackTheme) },
                        modifier = Modifier.testTag("settings_theme_toggle_button")
                    )
                }
            }

            HorizontalDivider()

            // App Version & Update New Version
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = when (updateCheckState) {
                            is AppUpdateCheckState.UpdateAvailable -> Icons.Rounded.SystemUpdate
                            is AppUpdateCheckState.UpToDate -> Icons.Rounded.CheckCircle
                            else -> Icons.Rounded.SystemUpdate
                        },
                        contentDescription = null,
                        tint = when (updateCheckState) {
                            is AppUpdateCheckState.UpdateAvailable,
                            is AppUpdateCheckState.UpToDate -> SageSuccess
                            else -> MaterialTheme.colorScheme.primary
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (updateCheckState is AppUpdateCheckState.UpdateAvailable) {
                                "Update New Version (v${updateCheckState.info.latestVersionName})"
                            } else {
                                "App Updates (Current v${BuildConfig.VERSION_NAME})"
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (updateCheckState is AppUpdateCheckState.UpdateAvailable) {
                                SageSuccess
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        Text(
                            text = when (updateCheckState) {
                                AppUpdateCheckState.Idle ->
                                    "Automatic update alerts enabled for Customer, Admin & Rider"
                                AppUpdateCheckState.Checking ->
                                    "Checking server for latest version..."
                                is AppUpdateCheckState.UpdateAvailable -> {
                                    val size = updateCheckState.info.sizeLabel
                                        .takeIf { it.isNotBlank() }
                                        ?.let { "$it • " }
                                        .orEmpty()
                                    val notes = updateCheckState.info.releaseNotes
                                        .ifBlank { "Tap below to install the latest Wudu Cafe release." }
                                    "$size$notes"
                                }
                                is AppUpdateCheckState.UpToDate ->
                                    "You have the latest release (v${updateCheckState.info.latestVersionName})"
                                is AppUpdateCheckState.Failed ->
                                    updateCheckState.message
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                when (updateCheckState) {
                    AppUpdateCheckState.Checking -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(start = 34.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Checking for new version...",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    is AppUpdateCheckState.UpdateAvailable -> {
                        val info = updateCheckState.info
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onDownloadUpdate(info, false) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SageSuccess,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_update_now_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Update New Version (v${info.latestVersionName})",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (info.releaseUrl.isNotBlank() && info.releaseUrl != info.apkUrl) {
                                OutlinedButton(
                                    onClick = { onDownloadUpdate(info, true) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_update_mirror_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = SageSuccess,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Fast Mirror")
                                }
                            }

                            OutlinedButton(
                                onClick = onCheckForUpdates,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_check_updates_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Re-check")
                            }
                        }
                    }

                    else -> {
                        OutlinedButton(
                            onClick = onCheckForUpdates,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("settings_check_updates_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Check for New Version")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppUpdateBannerCard(
    updateInfo: AppUpdateInfo,
    portalName: String,
    onUpdateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onUpdateClick,
        color = SageSuccess.copy(alpha = 0.13f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SageSuccess.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("portal_update_banner_card")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = SageSuccess,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(42.dp)
            ) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Update New Version (v${updateInfo.latestVersionName})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SageSuccess
                )
                Text(
                    text = "New $portalName update ready (current v${BuildConfig.VERSION_NAME}). Tap to download.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
