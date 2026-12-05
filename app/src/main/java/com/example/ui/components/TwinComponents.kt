package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CloneMode
import com.example.twin.DeviceProfileStatus
import com.example.twin.InstalledAppInfo
import com.example.twin.TwinProfileEngine

val TwinBadgePalette = listOf(
    0xFF00D2FFL,
    0xFF6366F1L,
    0xFF10B981L,
    0xFFF59E0BL,
    0xFFEC4899L
)

@Composable
fun AppIconWithTwinBadge(
    packageName: String,
    displayName: String,
    profileEngine: TwinProfileEngine,
    badgeColorHex: Long,
    showTwinBadge: Boolean = true,
    isFrozen: Boolean = false,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val iconBitmap by produceState<ImageBitmap?>(initialValue = null, packageName) {
        value = if (packageName.startsWith("web.")) null else profileEngine.getAppIcon(packageName)
    }
    val badgeColor = Color(badgeColorHex)

    Box(modifier = modifier.size(size + 4.dp)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            badgeColor.copy(alpha = 0.22f),
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            val bmp = iconBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = stringResource(R.string.cd_app_icon, displayName),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Fit,
                    alpha = if (isFrozen) 0.4f else 1f
                )
            } else {
                Text(
                    text = displayName.take(2).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = badgeColor
                )
            }
        }

        if (showTwinBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "2",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloneConfigSheet(
    app: InstalledAppInfo,
    profileStatus: DeviceProfileStatus,
    profileEngine: TwinProfileEngine,
    onDismiss: () -> Unit,
    onActivateWorkProfile: () -> Unit,
    onConfirmClone: (
        mode: CloneMode,
        cloneLabel: String,
        badgeColorHex: Long,
        webUrl: String,
        desktopMode: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMode by remember(app.packageName) {
        mutableStateOf(
            if (profileStatus.hasSecondaryProfile || app.matchingWebPresetUrl == null) {
                CloneMode.WORK_PROFILE
            } else {
                CloneMode.WEB_SANDBOX
            }
        )
    }
    var cloneLabel by remember(app.packageName) { mutableStateOf("Twin #2") }
    var selectedColor by remember(app.packageName) { mutableLongStateOf(TwinBadgePalette.first()) }
    var webUrl by remember(app.packageName) {
        mutableStateOf(app.matchingWebPresetUrl ?: "https://")
    }
    var desktopMode by remember(app.packageName) {
        mutableStateOf(
            app.packageName.contains("whatsapp", ignoreCase = true) ||
                app.packageName.contains("discord", ignoreCase = true)
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AppIconWithTwinBadge(
                    packageName = app.packageName,
                    displayName = app.appName,
                    profileEngine = profileEngine,
                    badgeColorHex = selectedColor,
                    size = 56.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Clone ${app.appName}",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Clone Engine",
                    style = MaterialTheme.typography.titleSmall
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = selectedMode == CloneMode.WORK_PROFILE,
                        onClick = { selectedMode = CloneMode.WORK_PROFILE },
                        label = { Text("Twin Profile (APK)") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.PhoneAndroid,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_work_profile_chip")
                    )
                    FilterChip(
                        selected = selectedMode == CloneMode.WEB_SANDBOX,
                        onClick = { selectedMode = CloneMode.WEB_SANDBOX },
                        label = { Text("Web Sandbox") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_web_sandbox_chip")
                    )
                }
            }

            AnimatedVisibility(visible = selectedMode == CloneMode.WORK_PROFILE) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (profileStatus.hasSecondaryProfile) {
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (profileStatus.hasSecondaryProfile) {
                                    "Isolated Android Work Profile Active"
                                } else {
                                    "Work Profile Required for Native APK Clone"
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Text(
                            text = if (profileStatus.hasSecondaryProfile) {
                                if (app.isInSecondaryProfile) {
                                    "Already installed inside your Twin Profile! Tap below to pin and launch it side-by-side."
                                } else {
                                    "Runs a completely separate 2nd copy of ${app.appName} with isolated data using Android's OS Work Profile."
                                }
                            } else {
                                "Activate Android's built-in Twin Work Profile once so any app can run as a separate 2nd copy without root or unsafe APK tampering."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!profileStatus.hasSecondaryProfile) {
                            OutlinedButton(
                                onClick = onActivateWorkProfile,
                                modifier = Modifier.testTag("activate_work_profile_sheet_btn")
                            ) {
                                Text("Activate Twin Work Profile")
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = selectedMode == CloneMode.WEB_SANDBOX) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = webUrl,
                        onValueChange = { webUrl = it },
                        label = { Text("App Web URL") },
                        placeholder = { Text("https://web.whatsapp.com") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("web_url_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Desktop Mode",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Recommended for WhatsApp Web & Discord",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = desktopMode,
                            onCheckedChange = { desktopMode = it }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = cloneLabel,
                onValueChange = { cloneLabel = it },
                label = { Text("Instance Label") },
                placeholder = { Text("Twin #2, Work, Business...") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("clone_label_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Badge Color",
                    style = MaterialTheme.typography.titleSmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TwinBadgePalette.forEach { hex ->
                        val color = Color(hex)
                        val isSelected = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 3.dp else 0.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Selected color",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onConfirmClone(selectedMode, cloneLabel, selectedColor, webUrl, desktopMode)
                    },
                    enabled = selectedMode == CloneMode.WEB_SANDBOX || profileStatus.hasSecondaryProfile,
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("confirm_clone_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (selectedMode == CloneMode.WORK_PROFILE) "Create Twin" else "Launch Sandbox"
                    )
                }
            }
        }
    }
}

@Composable
fun CustomWebCloneDialog(
    onDismiss: () -> Unit,
    onCreate: (
        name: String,
        url: String,
        label: String,
        colorHex: Long,
        desktopMode: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("https://") }
    var label by remember { mutableStateOf("Account #2") }
    var desktopMode by remember { mutableStateOf(false) }
    var selectedColor by remember { mutableLongStateOf(TwinBadgePalette[1]) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Isolated Web Clone") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Run a second account of any web app in its own cookie-isolated sandbox.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("App / Site Name") },
                    placeholder = { Text("Instagram, Gmail, X...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_web_name_input")
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Website URL") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_web_url_input")
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Twin Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Desktop Mode", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = desktopMode, onCheckedChange = { desktopMode = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, url, label, selectedColor, desktopMode) },
                modifier = Modifier.testTag("create_custom_web_button")
            ) {
                Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun RenameCloneDialog(
    initialLabel: String,
    appName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var label by remember(initialLabel) { mutableStateOf(initialLabel) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename $appName Twin") },
        text = {
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Clone Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onSave(label) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun PinLockOverlay(
    onVerifyPin: (String, (Boolean) -> Unit) -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Locked TwinSpace",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(Modifier.height(20.dp))
            Text(
                text = "TwinSpace Vault Locked",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Enter your 4-digit privacy PIN to access cloned apps",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            OutlinedTextField(
                value = pinInput,
                onValueChange = {
                    if (it.length <= 6 && it.all(Char::isDigit)) {
                        pinInput = it
                        errorMsg = null
                    }
                },
                label = { Text("Privacy PIN") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                isError = errorMsg != null,
                supportingText = errorMsg?.let { msg -> { Text(msg) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pin_lock_input")
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    onVerifyPin(pinInput) { valid ->
                        if (!valid) {
                            errorMsg = "Incorrect PIN. Try again."
                            pinInput = ""
                        }
                    }
                },
                enabled = pinInput.length >= 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("pin_unlock_button")
            ) {
                Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Unlock TwinSpace")
            }
        }
    }
}

@Composable
fun SetPinDialog(
    isPinCurrentlySet: Boolean,
    onDismiss: () -> Unit,
    onSavePin: (String?) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isPinCurrentlySet) "Manage Privacy PIN" else "Set Privacy PIN") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Lock TwinSpace with a 4 to 6 digit PIN so your cloned accounts stay private.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                    label = { Text("New PIN (4-6 digits)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSavePin(pin) },
                enabled = pin.length >= 4
            ) {
                Text("Save PIN")
            }
        },
        dismissButton = {
            Row {
                if (isPinCurrentlySet) {
                    TextButton(onClick = { onSavePin(null) }) {
                        Text("Disable Lock", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
