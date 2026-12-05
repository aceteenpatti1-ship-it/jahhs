package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode
import com.example.ui.TwinDashboardState

@Composable
fun EngineSettingsScreen(
    state: TwinDashboardState,
    onActivateWorkProfile: () -> Unit,
    onToggleQuietMode: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onRefreshEnvironment: () -> Unit,
    onOpenPinDialog: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val status = state.profileStatus

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Twin Engine & Diagnostics",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Manage isolated Android profiles, privacy lock, and appearance",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            SettingsCard(title = "Android Work Profile Engine", icon = Icons.Filled.AdminPanelSettings) {
                DiagnosticRow(
                    label = "Managed Users Support",
                    value = if (status.managedUsersSupported) "Supported" else "Unavailable",
                    isGood = status.managedUsersSupported
                )
                DiagnosticRow(
                    label = "Secondary / Twin Profile",
                    value = if (status.hasSecondaryProfile) "Active (${status.secondaryAppCount} apps)" else "Not created",
                    isGood = status.hasSecondaryProfile
                )
                DiagnosticRow(
                    label = "TwinSpace Profile Owner",
                    value = if (status.isProfileOwner) "Yes" else "Standard Mode",
                    isGood = status.isProfileOwner
                )
                DiagnosticRow(
                    label = "Multi-Profile WebView",
                    value = if (status.multiProfileWebSupported) "Isolated Profiles Ready" else "Basic Sandbox",
                    isGood = status.multiProfileWebSupported
                )

                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!status.hasSecondaryProfile) {
                        Button(
                            onClick = onActivateWorkProfile,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_activate_work_profile")
                        ) {
                            Icon(Icons.Filled.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Create Twin Profile")
                        }
                    } else {
                        Button(
                            onClick = onToggleQuietMode,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_quiet_mode")
                        ) {
                            Icon(
                                imageVector = if (status.isQuietModeEnabled) {
                                    Icons.Filled.PlayArrow
                                } else {
                                    Icons.Filled.PauseCircleOutline
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (status.isQuietModeEnabled) "Resume Twin" else "Pause Twin")
                        }
                    }

                    OutlinedButton(
                        onClick = onRefreshEnvironment,
                        modifier = Modifier.testTag("settings_refresh_btn")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Scan")
                    }
                }

                OutlinedButton(
                    onClick = onOpenSystemSettings,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Device Account & Profile Settings")
                }
            }
        }

        item {
            SettingsCard(title = "Privacy Vault", icon = Icons.Filled.Lock) {
                Text(
                    text = if (state.isPinEnabled) {
                        "Privacy PIN is active. TwinSpace asks for your PIN whenever opened."
                    } else {
                        "Protect your cloned accounts with a local 4-to-6 digit Privacy PIN."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onOpenPinDialog,
                    modifier = Modifier.testTag("settings_pin_button")
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.isPinEnabled) "Change or Disable PIN" else "Enable Privacy PIN")
                }
            }
        }

        item {
            SettingsCard(title = "Appearance", icon = Icons.Filled.DarkMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.themeMode == mode,
                            onClick = { onSelectThemeMode(mode) },
                            label = {
                                Text(
                                    when (mode) {
                                        ThemeMode.DARK -> "Dark"
                                        ThemeMode.LIGHT -> "Light"
                                        ThemeMode.SYSTEM -> "System"
                                    }
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = when (mode) {
                                        ThemeMode.DARK -> Icons.Filled.DarkMode
                                        ThemeMode.LIGHT -> Icons.Filled.LightMode
                                        ThemeMode.SYSTEM -> Icons.Filled.PhoneAndroid
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            SettingsCard(title = "How TwinSpace Isolates 2 Accounts", icon = Icons.Filled.Info) {
                Text(
                    text = "1. Native Twin Profile: Uses Android's official OS Work Profile sandbox so a second copy of any app runs completely separately from your primary account.\n\n" +
                        "2. Multi-Profile Web Sandbox: Uses Android WebView isolated storage profiles so WhatsApp Web, Facebook, Instagram, Telegram, Gmail, and any website stay signed into a 2nd account safely.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                MaterialTheme.shapes.medium
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            content()
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    isGood: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = if (isGood) {
                MaterialTheme.colorScheme.tertiary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    }
}
