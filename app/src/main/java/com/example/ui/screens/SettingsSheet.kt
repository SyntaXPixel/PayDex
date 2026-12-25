package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.PayDexMotion
import com.example.ui.components.PaymentAppsSheet
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.ErrorColor
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.LocalAmoledMode
import com.example.ui.theme.LocalOutlineMode
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SecondaryBlue
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TrueBlack
import com.example.ui.theme.amoledBorder
import com.example.ui.theme.neutralSurface
import com.example.ui.viewmodel.DriveSyncState
import com.example.ui.viewmodel.PayDexViewModel
import com.example.util.UpiAppsHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DriveAction { CONNECT, BACKUP, RESTORE }

private fun formatDriveStatus(state: DriveSyncState): String {
    if (state.isBusy) return "Syncing with Google Drive…"
    if (!state.connected) return "Hidden app folder • Private"
    if (state.lastSyncedAt <= 0L) return "Connected • Ready to back up"

    val diffMs = (System.currentTimeMillis() - state.lastSyncedAt).coerceAtLeast(0L)
    val whenLabel = when {
        diffMs < 60_000L -> "just now"
        diffMs < 3_600_000L -> "${diffMs / 60_000L}m ago"
        diffMs < 86_400_000L -> "${diffMs / 3_600_000L}h ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(state.lastSyncedAt))
    }
    val sizeSuffix = if (state.lastBackupBytes > 0L) {
        val kb = state.lastBackupBytes / 1024.0
        val kbText = if (kb >= 10.0) "${kb.toInt()} KB" else String.format(Locale.US, "%.1f KB", kb.coerceAtLeast(0.1))
        " • $kbText"
    } else ""
    return "Synced $whenLabel$sizeSuffix"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by viewModel.appSettings.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
    val customApps by viewModel.customPaymentApps.collectAsStateWithLifecycle()
    val driveState by viewModel.driveSyncState.collectAsStateWithLifecycle()
    val installedApps = remember(context) { UpiAppsHelper.getInstalledUpiApps(context) }
    val amoled = LocalAmoledMode.current
    val outlineOnly = LocalOutlineMode.current
    var showClearConfirm by remember { mutableStateOf(false) }
    var showAllAppsSheet by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showDriveRestoreConfirm by remember { mutableStateOf(false) }
    var pendingDriveAction by remember { mutableStateOf<DriveAction?>(null) }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val action = pendingDriveAction
        pendingDriveAction = null
        if (result.resultCode == Activity.RESULT_OK && action != null) {
            viewModel.handleDriveAuthResult(
                context = context,
                data = result.data,
                onAuthorized = { token ->
                    when (action) {
                        DriveAction.CONNECT, DriveAction.BACKUP -> viewModel.backupToDrive(context, accessToken = token)
                        DriveAction.RESTORE -> viewModel.restoreFromDrive(context, accessToken = token)
                    }
                }
            )
        }
    }

    fun launchDriveResolution(sender: android.content.IntentSender) {
        try {
            driveAuthLauncher.launch(IntentSenderRequest.Builder(sender).build())
        } catch (_: Exception) {
            pendingDriveAction = null
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!json.isNullOrBlank()) viewModel.importBackupJson(json)
                else viewModel.showToastMessage("Empty backup file")
            } catch (_: Exception) {
                viewModel.showToastMessage("Could not read backup")
            }
        }
    }

    fun hasPerm(perm: String) =
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

    fun openAppSettings() {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            viewModel.showToastMessage("Could not open app settings")
        }
    }

    ModalBottomSheet(
        onDismissRequest = { viewModel.closeSettingsSheet() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (amoled) TrueBlack else SurfaceDark,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (outlineOnly) TrueBlack else PrimaryPurple.copy(alpha = 0.2f))
                            .then(
                                if (outlineOnly) Modifier.border(1.dp, PrimaryPurple, CircleShape) else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings",
                            tint = PrimaryPurple,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                IconButton(onClick = { viewModel.closeSettingsSheet() }) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = OnSurfaceVariant)
                }
            }

            // 0. Offline Account Card
            SettingsSectionCard(title = "ACCOUNT", accent = SecondaryBlue) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (outlineOnly) TrueBlack else SecondaryBlue.copy(alpha = 0.2f))
                                .then(if (outlineOnly) Modifier.border(1.dp, SecondaryBlue, CircleShape) else Modifier),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (activeAccount != null) Icons.Filled.CloudOff else Icons.Filled.Person,
                                contentDescription = "Account",
                                tint = SecondaryBlue,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column {
                            Text(
                                text = activeAccount?.displayName ?: profile.name.ifBlank { "Guest" },
                                style = MaterialTheme.typography.titleSmall,
                                color = OnSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = activeAccount?.let { "${it.identifier} • Saved offline" } ?: "Sign in to save & restore offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            if (activeAccount != null) showLogoutConfirm = true
                            else viewModel.openSetup(startAtLogin = true)
                        },
                        shape = CircleShape,
                        color = if (outlineOnly) TrueBlack else (if (activeAccount != null) AmberOwed else SecondaryBlue).copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, (if (activeAccount != null) AmberOwed else SecondaryBlue).copy(alpha = 0.45f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (activeAccount != null) Icons.AutoMirrored.Filled.Logout else Icons.Filled.Person,
                                contentDescription = null,
                                tint = if (activeAccount != null) AmberOwed else SecondaryBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (activeAccount != null) "Switch" else "Sign in",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeAccount != null) AmberOwed else SecondaryBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 0b. Google Drive App-Data Cloud Backup
            SettingsSectionCard(title = "GOOGLE DRIVE", accent = if (driveState.connected) GreenSettled else SecondaryBlue) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    ) {
                        val iconAccent = if (driveState.connected) GreenSettled else SecondaryBlue
                        val iconTint = if (driveState.connected) SoftSageText else SecondaryBlue
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (outlineOnly) TrueBlack else iconAccent.copy(alpha = 0.18f))
                                .then(
                                    if (outlineOnly) Modifier.border(1.dp, iconAccent.copy(alpha = 0.8f), CircleShape)
                                    else Modifier
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (driveState.isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = iconTint
                                )
                            } else {
                                Icon(
                                    imageVector = if (driveState.connected) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                    contentDescription = "Google Drive",
                                    tint = iconTint,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Google Drive",
                                style = MaterialTheme.typography.titleSmall,
                                color = OnSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = formatDriveStatus(driveState),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (driveState.connected && !driveState.isBusy) SoftSageText else OnSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (driveState.connected) {
                        Surface(
                            onClick = { if (!driveState.isBusy) viewModel.disconnectDrive() },
                            shape = CircleShape,
                            color = if (outlineOnly) TrueBlack else SurfaceContainerHigh,
                            border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "Disconnect",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !driveState.lastError.isNullOrBlank(),
                    enter = fadeIn(tween(180)) + expandVertically(),
                    exit = fadeOut(tween(140)) + shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (outlineOnly) TrueBlack else ErrorContainer.copy(alpha = 0.28f))
                            .border(1.dp, ErrorColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = "Drive Error",
                            tint = ErrorColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = driveState.lastError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ErrorColor,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.clearDriveError() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss error",
                                tint = ErrorColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                if (!driveState.connected) {
                    Surface(
                        onClick = {
                            if (!driveState.isBusy) {
                                pendingDriveAction = DriveAction.CONNECT
                                viewModel.authorizeGoogleDrive(
                                    context = context,
                                    onResolution = ::launchDriveResolution,
                                    onAuthorized = { token ->
                                        pendingDriveAction = null
                                        viewModel.backupToDrive(context, accessToken = token)
                                    }
                                )
                            }
                        },
                        enabled = !driveState.isBusy,
                        shape = RoundedCornerShape(14.dp),
                        color = if (outlineOnly) TrueBlack else SecondaryBlue,
                        border = if (outlineOnly) BorderStroke(1.dp, SecondaryBlue) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("drive_connect_button")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudUpload,
                                contentDescription = null,
                                tint = if (outlineOnly) SecondaryBlue else SurfaceWhite,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = if (driveState.isBusy) "Connecting…" else "Connect Drive",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (outlineOnly) SecondaryBlue else SurfaceWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = {
                                if (!driveState.isBusy) {
                                    pendingDriveAction = DriveAction.BACKUP
                                    viewModel.backupToDrive(
                                        context = context,
                                        onResolution = ::launchDriveResolution
                                    )
                                }
                            },
                            enabled = !driveState.isBusy,
                            shape = RoundedCornerShape(14.dp),
                            color = if (outlineOnly) TrueBlack else PrimaryPurple,
                            border = if (outlineOnly) BorderStroke(1.dp, PrimaryPurple) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("drive_backup_button")
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudUpload,
                                    contentDescription = "Back up now",
                                    tint = if (outlineOnly) PrimaryPurple else SurfaceWhite,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = "Back up now",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (outlineOnly) PrimaryPurple else SurfaceWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                if (!driveState.isBusy) showDriveRestoreConfirm = true
                            },
                            enabled = !driveState.isBusy,
                            shape = RoundedCornerShape(14.dp),
                            color = if (outlineOnly) TrueBlack else AmberOwed,
                            border = if (outlineOnly) BorderStroke(1.dp, AmberOwed) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("drive_restore_button")
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudDownload,
                                    contentDescription = "Restore",
                                    tint = if (outlineOnly) AmberOwed else PureBlack,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = "Restore",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (outlineOnly) AmberOwed else PureBlack,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    HorizontalDivider(
                        color = OutlineVariant.copy(alpha = 0.22f),
                        modifier = Modifier.padding(vertical = 2.dp)
                    )

                    SettingsToggleRow(
                        icon = Icons.Filled.Sync,
                        accent = SecondaryBlue,
                        title = "Auto-backup",
                        subtitle = "Sync quietly after changes",
                        checked = driveState.autoBackup,
                        onCheckedChange = { viewModel.setDriveAutoBackup(it) },
                        testTag = "toggle_drive_auto_backup"
                    )
                }
            }

            // 1. Display: Pure Black + Outline Mode (simple on/off!)
            SettingsSectionCard(title = "DISPLAY", accent = PrimaryPurple) {
                SettingsToggleRow(
                    icon = Icons.Filled.Contrast,
                    accent = PrimaryPurple,
                    title = "Pure Black",
                    subtitle = "True #000000 background",
                    checked = settings.amoledMode,
                    onCheckedChange = { viewModel.updateAmoledMode(it) },
                    testTag = "toggle_amoled_mode"
                )

                AnimatedVisibility(
                    visible = settings.amoledMode,
                    enter = fadeIn(tween(180)) + expandVertically(),
                    exit = fadeOut(tween(140)) + shrinkVertically()
                ) {
                    Column {
                        HorizontalDivider(
                            color = OutlineVariant.copy(alpha = 0.22f),
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                        SettingsToggleRow(
                            icon = Icons.Filled.BorderOuter,
                            accent = PrimaryPurple,
                            title = "Outline",
                            subtitle = "Minimal colored outlines",
                            checked = settings.outlineMode,
                            onCheckedChange = { viewModel.updateOutlineMode(it) },
                            testTag = "toggle_outline_mode"
                        )
                    }
                }
            }

            // 2. Smart & Feedback
            SettingsSectionCard(title = "EXPERIENCE", accent = SecondaryBlue) {
                SettingsToggleRow(
                    icon = Icons.Filled.QrCode2,
                    accent = SecondaryBlue,
                    title = "Auto-learn QR",
                    subtitle = "Remember custom names",
                    checked = settings.autoLearnQrNames,
                    onCheckedChange = { viewModel.updateAutoLearnQrNames(it) }
                )
                HorizontalDivider(
                    color = OutlineVariant.copy(alpha = 0.22f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                SettingsToggleRow(
                    icon = Icons.Filled.Vibration,
                    accent = AmberOwed,
                    title = "Haptics",
                    subtitle = "Tactile response on taps",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = { viewModel.updateHapticsEnabled(it) }
                )
            }

            // 3. Default Payment App (Real Installed UPI Apps + Real Icons + Count)
            SettingsSectionCard(title = "DEFAULT APP (${installedApps.size})", accent = GreenSettled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${installedApps.size} apps detected",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnSurfaceVariant
                    )
                    Surface(
                        onClick = { showAllAppsSheet = true },
                        shape = CircleShape,
                        color = if (outlineOnly) TrueBlack else PrimaryPurple.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, PrimaryPurple.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "View all",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryPurple,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val appOptions = buildList {
                        add("Cash" to null)
                        installedApps.forEach { add(it.shortName to it.icon) }
                    }
                    appOptions.forEach { (app, iconBmp) ->
                        val selected = profile.defaultApp == app
                        val bg by animateColorAsState(
                            targetValue = when {
                                outlineOnly -> TrueBlack
                                selected -> PrimaryPurple
                                amoled -> Color(0xFF141414)
                                else -> SurfaceContainerHigh
                            },
                            animationSpec = tween(PayDexMotion.DURATION_QUICK),
                            label = "def_app_bg"
                        )
                        Surface(
                            onClick = { viewModel.updateUserProfile(profile.name, profile.upiId, app) },
                            shape = CircleShape,
                            color = bg,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) PrimaryPurple else OutlineVariant.copy(alpha = 0.35f)
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                if (iconBmp != null) {
                                    Image(
                                        bitmap = iconBmp,
                                        contentDescription = app,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                    )
                                }
                                Text(
                                    text = app,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected && !outlineOnly) SurfaceWhite else if (selected) PrimaryPurple else OnSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 4. Permissions & Setup
            SettingsSectionCard(title = "PERMISSIONS & SETUP", accent = AmberOwed) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PermissionRow(Icons.Filled.CameraAlt, "Camera", hasPerm(Manifest.permission.CAMERA)) { openAppSettings() }
                    PermissionRow(Icons.Filled.Mic, "Microphone", hasPerm(Manifest.permission.RECORD_AUDIO)) { openAppSettings() }
                    PermissionRow(Icons.Filled.Contacts, "Contacts", hasPerm(Manifest.permission.READ_CONTACTS)) { openAppSettings() }
                    PermissionRow(
                        Icons.Filled.LocationOn,
                        "Location",
                        hasPerm(Manifest.permission.ACCESS_FINE_LOCATION) || hasPerm(Manifest.permission.ACCESS_COARSE_LOCATION)
                    ) { openAppSettings() }

                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.22f))

                    Surface(
                        onClick = { viewModel.openSetup() },
                        shape = RoundedCornerShape(14.dp),
                        color = if (outlineOnly) TrueBlack else PrimaryPurple.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, PrimaryPurple.copy(alpha = if (outlineOnly) 0.85f else 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.RocketLaunch, contentDescription = "Setup", tint = PrimaryPurple, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.size(8.dp))
                            Text("Open Setup", style = MaterialTheme.typography.labelLarge, color = PrimaryPurple, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 5. Data Management & Offline Backup
            SettingsSectionCard(title = "DATA & BACKUP", accent = GreenSettled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { viewModel.exportBackupJson(context) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (outlineOnly) TrueBlack else SecondaryBlue.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, SecondaryBlue.copy(alpha = if (outlineOnly) 0.85f else 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Save, contentDescription = "Backup JSON", tint = SecondaryBlue, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Backup", style = MaterialTheme.typography.labelLarge, color = SecondaryBlue, fontWeight = FontWeight.Bold)
                        }
                    }

                    Surface(
                        onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "text/*")) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (outlineOnly) TrueBlack else PrimaryPurple.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, PrimaryPurple.copy(alpha = if (outlineOnly) 0.85f else 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.FileUpload, contentDescription = "Restore JSON", tint = PrimaryPurple, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Restore", style = MaterialTheme.typography.labelLarge, color = PrimaryPurple, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { viewModel.exportCsv(context) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (outlineOnly) TrueBlack else GreenSettled.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, GreenSettled.copy(alpha = if (outlineOnly) 0.85f else 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.FileDownload, contentDescription = "Export CSV", tint = SoftSageText, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Export CSV", style = MaterialTheme.typography.labelLarge, color = SoftSageText, fontWeight = FontWeight.Bold)
                        }
                    }

                    Surface(
                        onClick = { showClearConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        color = if (outlineOnly) TrueBlack else ErrorColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ErrorColor.copy(alpha = if (outlineOnly) 0.85f else 0.4f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.DeleteForever, contentDescription = "Clear Data", tint = ErrorColor, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Clear Data", style = MaterialTheme.typography.labelLarge, color = ErrorColor, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showAllAppsSheet) {
        PaymentAppsSheet(
            apps = installedApps,
            customApps = customApps,
            selectedApp = profile.defaultApp,
            onSelectApp = { name, _ -> viewModel.updateUserProfile(profile.name, profile.upiId, name) },
            onDismiss = { showAllAppsSheet = false }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            containerColor = if (amoled) TrueBlack else SurfaceContainer,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Save & sign out?", color = OnSurface, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Your entries, splits, contacts, and settings stay saved offline for ${activeAccount?.displayName ?: "this account"}. Sign back in anytime to restore them.",
                    color = OnSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutConfirm = false
                    viewModel.logoutAndSaveOffline()
                }) {
                    Text("Sign out", color = AmberOwed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text("Cancel", color = OnSurfaceVariant)
                }
            }
        )
    }

    if (showDriveRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showDriveRestoreConfirm = false },
            containerColor = if (amoled) TrueBlack else SurfaceContainer,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Restore from Google Drive?", color = OnSurface, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Restoring will replace your current local transactions, splits, contacts, groups, and settings with the backup stored in your Google Drive app folder.",
                    color = OnSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDriveRestoreConfirm = false
                    pendingDriveAction = DriveAction.RESTORE
                    viewModel.restoreFromDrive(
                        context = context,
                        onResolution = ::launchDriveResolution
                    )
                }) {
                    Text("Restore", color = AmberOwed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDriveRestoreConfirm = false }) {
                    Text("Cancel", color = OnSurfaceVariant)
                }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = if (amoled) TrueBlack else SurfaceContainer,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Clear all data?", color = OnSurface, fontWeight = FontWeight.Bold) },
            text = { Text("This deletes all transactions, splits, contacts, and groups permanently.", color = OnSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = {
                    showClearConfirm = false
                    viewModel.clearAllData()
                }) {
                    Text("Delete All", color = ErrorColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel", color = OnSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    accent: Color,
    content: @Composable () -> Unit
) {
    val outlineOnly = LocalOutlineMode.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = neutralSurface(SurfaceContainer),
        border = amoledBorder(accent = accent, normalWidth = 1.dp, normalColor = OutlineVariant.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                color = if (outlineOnly) (if (accent == GreenSettled) SoftSageText else accent) else OnSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String = ""
) {
    val outlineOnly = LocalOutlineMode.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (outlineOnly) TrueBlack else accent.copy(alpha = 0.16f))
                    .then(if (outlineOnly) Modifier.border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(12.dp)) else Modifier),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = OnSurface, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (outlineOnly) accent else SurfaceWhite,
                checkedTrackColor = if (outlineOnly) TrueBlack else accent,
                checkedBorderColor = accent,
                uncheckedThumbColor = OnSurfaceVariant,
                uncheckedTrackColor = if (outlineOnly) TrueBlack else SurfaceContainerHigh,
                uncheckedBorderColor = OutlineVariant
            ),
            modifier = if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    label: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    val outlineOnly = LocalOutlineMode.current
    val badgeColor = if (granted) GreenSettled else AmberOwed
    val badgeTextColor = if (granted) SoftSageText else AmberOwed
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = label, tint = OnSurfaceVariant, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = OnSurface, fontWeight = FontWeight.Medium)
        }
        Surface(
            shape = CircleShape,
            color = if (outlineOnly) TrueBlack else badgeColor.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, badgeColor.copy(alpha = if (outlineOnly) 0.85f else 0.4f))
        ) {
            Text(
                text = if (granted) "Allowed" else "Enable",
                style = MaterialTheme.typography.labelSmall,
                color = badgeTextColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
