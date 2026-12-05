package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CloneMode
import com.example.data.local.ClonedAppEntity
import com.example.twin.DeviceProfileStatus
import com.example.twin.TwinProfileEngine
import com.example.twin.WebClonePreset
import com.example.twin.WebClonePresets
import com.example.ui.TwinDashboardState
import com.example.ui.components.AppIconWithTwinBadge

@Composable
fun TwinDashboardScreen(
    state: TwinDashboardState,
    profileEngine: TwinProfileEngine,
    onLaunchTwin: (ClonedAppEntity) -> Unit,
    onLaunchPrimary: (String) -> Unit,
    onNavigateToCatalog: () -> Unit,
    onActivateWorkProfile: () -> Unit,
    onToggleQuietMode: () -> Unit,
    onQuickWebPreset: (WebClonePreset) -> Unit,
    onOpenCustomWebDialog: () -> Unit,
    onRenameClone: (ClonedAppEntity) -> Unit,
    onToggleFreeze: (ClonedAppEntity) -> Unit,
    onPinShortcut: (ClonedAppEntity) -> Unit,
    onDeleteClone: (ClonedAppEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 310.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            HeroEngineCard(
                status = state.profileStatus,
                cloneCount = state.clones.size,
                onActivateWorkProfile = onActivateWorkProfile,
                onToggleQuietMode = onToggleQuietMode,
                onNavigateToCatalog = onNavigateToCatalog
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            QuickWebClonesStrip(
                onQuickWebPreset = onQuickWebPreset,
                onOpenCustomWebDialog = onOpenCustomWebDialog
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Your Cloned Apps",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Run a 2nd account alongside your main app",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (state.clones.isNotEmpty()) {
                    AssistChip(
                        onClick = onNavigateToCatalog,
                        label = { Text("+ Clone App") },
                        modifier = Modifier.testTag("add_clone_chip")
                    )
                }
            }
        }

        if (state.clones.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyTwinSpaceCard(
                    onNavigateToCatalog = onNavigateToCatalog,
                    onOpenCustomWebDialog = onOpenCustomWebDialog
                )
            }
        } else {
            items(state.clones, key = { it.id }) { clone ->
                ClonedAppCard(
                    clone = clone,
                    profileEngine = profileEngine,
                    onLaunchTwin = { onLaunchTwin(clone) },
                    onLaunchPrimary = { onLaunchPrimary(clone.packageName) },
                    onRename = { onRenameClone(clone) },
                    onToggleFreeze = { onToggleFreeze(clone) },
                    onPinShortcut = { onPinShortcut(clone) },
                    onDelete = { onDeleteClone(clone) }
                )
            }
        }
    }
}

@Composable
private fun HeroEngineCard(
    status: DeviceProfileStatus,
    cloneCount: Int,
    onActivateWorkProfile: () -> Unit,
    onToggleQuietMode: () -> Unit,
    onNavigateToCatalog: () -> Unit
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                shape = MaterialTheme.shapes.large
            )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_twin_hero_1796453939196),
                contentDescription = stringResource(R.string.cd_twin_hero),
                contentScale = ContentScale.Crop,
                alpha = 0.28f,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.35f),
                                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column {
                            Text(
                                text = "TwinSpace Engine",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = when {
                                    status.hasSecondaryProfile && status.isQuietModeEnabled ->
                                        "Twin Profile Paused (Quiet Mode)"
                                    status.hasSecondaryProfile ->
                                        "Isolated Work Profile Active • ${status.secondaryAppCount} apps"
                                    else ->
                                        "Web Sandboxes Ready • Work Profile Off"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (status.hasSecondaryProfile) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        Text(
                            text = if (status.hasSecondaryProfile) "DUAL ACTIVE" else "$cloneCount CLONES",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (status.hasSecondaryProfile) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onNavigateToCatalog,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hero_clone_app_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Clone Any App")
                    }

                    if (status.hasSecondaryProfile) {
                        OutlinedButton(
                            onClick = onToggleQuietMode,
                            modifier = Modifier.testTag("hero_quiet_mode_button")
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
                            Text(if (status.isQuietModeEnabled) "Resume" else "Pause Twin")
                        }
                    } else {
                        FilledTonalButton(
                            onClick = onActivateWorkProfile,
                            modifier = Modifier.testTag("hero_activate_profile_button")
                        ) {
                            Text("Enable APK Mode")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickWebClonesStrip(
    onQuickWebPreset: (WebClonePreset) -> Unit,
    onOpenCustomWebDialog: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Instant 2nd Accounts",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Custom URL +",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenCustomWebDialog)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("custom_url_quick_button")
            )
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(WebClonePresets.presets, key = { it.id }) { preset ->
                val accent = Color(preset.badgeColorHex)
                Surface(
                    onClick = { onQuickWebPreset(preset) },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        accent.copy(alpha = 0.32f)
                    ),
                    modifier = Modifier.testTag("quick_preset_${preset.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset.name.take(2).uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column {
                            Text(
                                text = "${preset.name} #2",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Isolated Sandbox",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClonedAppCard(
    clone: ClonedAppEntity,
    profileEngine: TwinProfileEngine,
    onLaunchTwin: () -> Unit,
    onLaunchPrimary: () -> Unit,
    onRename: () -> Unit,
    onToggleFreeze: () -> Unit,
    onPinShortcut: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val accent = Color(clone.badgeColorHex)

    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                shape = MaterialTheme.shapes.medium
            )
            .testTag("cloned_app_card_${clone.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppIconWithTwinBadge(
                    packageName = clone.packageName,
                    displayName = clone.displayName,
                    profileEngine = profileEngine,
                    badgeColorHex = clone.badgeColorHex,
                    isFrozen = clone.isFrozen,
                    size = 50.dp
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = clone.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = clone.cloneLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (clone.mode == CloneMode.WORK_PROFILE) {
                                Icons.Filled.PhoneAndroid
                            } else {
                                Icons.Filled.Language
                            },
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = when {
                                clone.isFrozen -> "Frozen • Tap menu to unfreeze"
                                clone.mode == CloneMode.WORK_PROFILE -> "Isolated Work Profile"
                                else -> "Multi-Profile Web Sandbox"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("clone_menu_${clone.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Clone options"
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Rename label") },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onRename()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Pin shortcut to Home") },
                            leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onPinShortcut()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (clone.isFrozen) "Unfreeze clone" else "Freeze clone") },
                            leadingIcon = { Icon(Icons.Filled.AcUnit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onToggleFreeze()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Remove from TwinSpace") },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onLaunchTwin,
                    enabled = !clone.isFrozen,
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("launch_twin_${clone.id}"),
                    colors = ButtonDefaults.buttonColors(containerColor = accent)
                ) {
                    Icon(
                        imageVector = Icons.Filled.RocketLaunch,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = Color.White
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Open 2nd", color = Color.White)
                }

                if (!clone.packageName.startsWith("web.")) {
                    OutlinedButton(
                        onClick = onLaunchPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("launch_primary_${clone.id}")
                    ) {
                        Text("Open 1st")
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyTwinSpaceCard(
    onNavigateToCatalog: () -> Unit,
    onOpenCustomWebDialog: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = "No Cloned Apps Yet",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Pick any installed app from your phone to run a 2nd copy via Android Work Profile, or tap any Instant 2nd Account above.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onNavigateToCatalog) {
                    Text("Browse Installed Apps")
                }
                OutlinedButton(onClick = onOpenCustomWebDialog) {
                    Text("Add Web App")
                }
            }
        }
    }
}
