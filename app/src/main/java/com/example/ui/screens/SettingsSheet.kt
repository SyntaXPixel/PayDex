package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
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
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.PayDexMotion
import com.example.ui.components.PaymentAppsSheet
import com.example.ui.components.bentoClickable
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.ErrorColor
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
import com.example.ui.theme.neutralSurface
import com.example.ui.viewmodel.DriveSyncState
import com.example.ui.viewmodel.PayDexViewModel
import com.example.util.UpiAppsHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DriveAction { CONNECT, BACKUP, RESTORE }

private data class SettingsPermEntry(
    val key: String,
    val icon: ImageVector,
    val label: String,
    val granted: Boolean,
    val androidPermissions: List<String>
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun formatDriveStatus(state: DriveSyncState): String {
    if (state.isBusy) return "Syncing with Google Drive…"
    if (!state.connected) return "Hidden private backup"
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
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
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
    var showPermissionsPanel by remember { mutableStateOf(false) }
    var pendingDriveAction by remember { mutableStateOf<DriveAction?>(null) }
    var localDriveError by remember { mutableStateOf<String?>(null) }

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val action = pendingDriveAction
        pendingDriveAction = null
        if (result.resultCode == Activity.RESULT_OK && action != null) {
            localDriveError = null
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
        } else if (result.data != null) {
            localDriveError = null
            viewModel.handleDriveAuthResult(
                context = context,
                data = result.data,
                onAuthorized = { token ->
                    when (action) {
                        DriveAction.CONNECT, DriveAction.BACKUP -> viewModel.backupToDrive(context, accessToken = token)
                        DriveAction.RESTORE -> viewModel.restoreFromDrive(context, accessToken = token)
                        null -> Unit
                    }
                }
            )
        } else if (action != null) {
            localDriveError = "Google Drive sign-in didn't complete. Check SHA-1 & OAuth Client ID (see GOOGLE_DRIVE_SETUP.md)."
        }
    }

    fun launchDriveResolution(sender: android.content.IntentSender) {
        try {
            localDriveError = null
            driveAuthLauncher.launch(IntentSenderRequest.Builder(sender).build())
        } catch (e: Exception) {
            pendingDriveAction = null
            localDriveError = e.localizedMessage ?: "Could not open Google Drive sign-in."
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

    var permRefreshTick by remember { mutableIntStateOf(0) }
    var pendingPermKey by remember { mutableStateOf<String?>(null) }
    var pendingPermName by remember { mutableStateOf<String?>(null) }
    var permanentlyDeniedKeys by remember { mutableStateOf(setOf<String>()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permRefreshTick++
                permanentlyDeniedKeys = permanentlyDeniedKeys.filterNot { key ->
                    when (key) {
                        "camera" -> hasPerm(Manifest.permission.CAMERA)
                        "mic" -> hasPerm(Manifest.permission.RECORD_AUDIO)
                        "contacts" -> hasPerm(Manifest.permission.READ_CONTACTS)
                        "location" -> hasPerm(Manifest.permission.ACCESS_FINE_LOCATION) ||
                            hasPerm(Manifest.permission.ACCESS_COARSE_LOCATION)
                        else -> false
                    }
                }.toSet()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val singlePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val key = pendingPermKey
        val perm = pendingPermName
        pendingPermKey = null
        pendingPermName = null
        permRefreshTick++
        if (key != null && perm != null) {
            if (granted) {
                permanentlyDeniedKeys = permanentlyDeniedKeys - key
            } else if (activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)) {
                permanentlyDeniedKeys = permanentlyDeniedKeys + key
            }
        }
    }

    val locationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        permRefreshTick++
        val anyGranted = results.values.any { it } ||
            hasPerm(Manifest.permission.ACCESS_FINE_LOCATION) ||
            hasPerm(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (anyGranted) {
            permanentlyDeniedKeys = permanentlyDeniedKeys - "location"
        } else if (activity != null) {
            val canAskFine = ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION)
            val canAskCoarse = ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_COARSE_LOCATION)
            if (!canAskFine && !canAskCoarse) {
                permanentlyDeniedKeys = permanentlyDeniedKeys + "location"
            }
        }
    }

    val permItems = remember(permRefreshTick, context) {
        listOf(
            SettingsPermEntry("camera", Icons.Filled.CameraAlt, "Camera", hasPerm(Manifest.permission.CAMERA), listOf(Manifest.permission.CAMERA)),
            SettingsPermEntry("mic", Icons.Filled.Mic, "Mic", hasPerm(Manifest.permission.RECORD_AUDIO), listOf(Manifest.permission.RECORD_AUDIO)),
            SettingsPermEntry("contacts", Icons.Filled.Contacts, "Contacts", hasPerm(Manifest.permission.READ_CONTACTS), listOf(Manifest.permission.READ_CONTACTS)),
            SettingsPermEntry(
                "location",
                Icons.Filled.LocationOn,
                "Location",
                hasPerm(Manifest.permission.ACCESS_FINE_LOCATION) || hasPerm(Manifest.permission.ACCESS_COARSE_LOCATION),
                listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        )
    }
    val grantedPermsCount = permItems.count { it.granted }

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

    fun requestOrOpenPerm(entry: SettingsPermEntry) {
        if (entry.granted) return
        if (entry.key in permanentlyDeniedKeys) {
            openAppSettings()
            return
        }
        if (entry.androidPermissions.size > 1) {
            locationPermLauncher.launch(entry.androidPermissions.toTypedArray())
        } else {
            val perm = entry.androidPermissions.first()
            pendingPermKey = entry.key
            pendingPermName = perm
            singlePermLauncher.launch(perm)
        }
    }

    val defaultAppIcon = remember(installedApps, profile.defaultApp, profile.defaultAppPackage) {
        val pkg = profile.defaultAppPackage
        installedApps.find { !pkg.isNullOrBlank() && it.packageName == pkg }?.icon
            ?: installedApps.find {
                it.shortName.equals(profile.defaultApp, ignoreCase = true) ||
                    it.label.equals(profile.defaultApp, ignoreCase = true)
            }?.icon
    }
    val effectiveDriveError = driveState.lastError?.takeIf { it.isNotBlank() } ?: localDriveError

    ModalBottomSheet(
        onDismissRequest = { viewModel.closeSettingsSheet() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (amoled) TrueBlack else SurfaceDark,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding()
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Clean Minimal Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OnSurface,
                    fontWeight = FontWeight.Black
                )

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(neutralSurface(SurfaceContainerHigh))
                        .then(
                            if (outlineOnly) Modifier.border(1.dp, OutlineVariant.copy(alpha = 0.6f), CircleShape)
                            else Modifier
                        )
                        .bentoClickable(scaleDown = 0.9f) { viewModel.closeSettingsSheet() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = OnSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // 2. Hero Google Drive Card (bold full-color sculptural card with localized contour arcs)
            val driveAccent = if (driveState.connected) PrimaryPurple else SecondaryBlue
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(if (outlineOnly) TrueBlack else driveAccent)
                    .then(
                        if (outlineOnly) Modifier.border(1.5.dp, driveAccent.copy(alpha = 0.85f), RoundedCornerShape(30.dp))
                        else Modifier
                    )
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val center = Offset(size.width * 0.94f, size.height * 0.14f)
                    listOf(52f, 80f, 110f).forEachIndexed { idx, r ->
                        drawCircle(
                            color = Color.White.copy(alpha = if (outlineOnly) 0.06f else (0.14f - idx * 0.03f)),
                            radius = r.dp.toPx(),
                            center = center,
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = if (outlineOnly) 0.12f else 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (driveState.isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.2.dp,
                                        color = SurfaceWhite
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (driveState.connected) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                        contentDescription = "Google Drive",
                                        tint = SurfaceWhite,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = "Google Drive",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SurfaceWhite,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = formatDriveStatus(driveState),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SurfaceWhite.copy(alpha = 0.82f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (driveState.connected) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.2f))
                                    .bentoClickable(scaleDown = 0.9f) {
                                        if (!driveState.isBusy) {
                                            localDriveError = null
                                            viewModel.disconnectDrive()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LinkOff,
                                    contentDescription = "Disconnect Drive",
                                    tint = SurfaceWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Inline dismissible error banner
                    AnimatedVisibility(
                        visible = !effectiveDriveError.isNullOrBlank(),
                        enter = fadeIn(tween(180)) + expandVertically(),
                        exit = fadeOut(tween(140)) + shrinkVertically()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.Black.copy(alpha = 0.34f))
                                .border(1.dp, ErrorColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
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
                                text = effectiveDriveError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = SurfaceWhite,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        localDriveError = null
                                        viewModel.clearDriveError()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Dismiss error",
                                    tint = SurfaceWhite.copy(alpha = 0.85f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    if (!driveState.connected) {
                        Surface(
                            onClick = {
                                if (!driveState.isBusy) {
                                    localDriveError = null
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
                            shape = CircleShape,
                            color = SurfaceWhite,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("drive_connect_button")
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudUpload,
                                    contentDescription = null,
                                    tint = PureBlack,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = if (driveState.isBusy) "Connecting…" else "Connect Drive",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PureBlack,
                                    fontWeight = FontWeight.Black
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
                                        localDriveError = null
                                        pendingDriveAction = DriveAction.BACKUP
                                        viewModel.backupToDrive(
                                            context = context,
                                            onResolution = ::launchDriveResolution
                                        )
                                    }
                                },
                                enabled = !driveState.isBusy,
                                shape = CircleShape,
                                color = SurfaceWhite,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("drive_backup_button")
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudUpload,
                                        contentDescription = "Back up",
                                        tint = PureBlack,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = "Back up",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = PureBlack,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    if (!driveState.isBusy) showDriveRestoreConfirm = true
                                },
                                enabled = !driveState.isBusy,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.22f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("drive_restore_button")
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudDownload,
                                        contentDescription = "Restore",
                                        tint = SurfaceWhite,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = "Restore",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SurfaceWhite,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        // Compact inline Auto-sync toggle
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.Black.copy(alpha = 0.16f))
                                .clickable { viewModel.setDriveAutoBackup(!driveState.autoBackup) }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Auto-sync after changes",
                                style = MaterialTheme.typography.labelMedium,
                                color = SurfaceWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Switch(
                                checked = driveState.autoBackup,
                                onCheckedChange = { viewModel.setDriveAutoBackup(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = PureBlack,
                                    checkedTrackColor = SurfaceWhite,
                                    checkedBorderColor = SurfaceWhite,
                                    uncheckedThumbColor = SurfaceWhite,
                                    uncheckedTrackColor = Color.White.copy(alpha = 0.22f),
                                    uncheckedBorderColor = Color.White.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier.testTag("toggle_drive_auto_backup")
                            )
                        }
                    }
                }
            }

            // 3. Compact Account Strip (borderless, super clean)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(neutralSurface(SurfaceContainerHigh))
                            .then(
                                if (outlineOnly) Modifier.border(1.dp, OutlineVariant.copy(alpha = 0.6f), CircleShape)
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (activeAccount != null) Icons.Filled.CloudDone else Icons.Filled.Person,
                            contentDescription = "Account",
                            tint = if (activeAccount != null) SoftSageText else OnSurface,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeAccount?.displayName ?: profile.name.ifBlank { "Guest" },
                            style = MaterialTheme.typography.titleSmall,
                            color = OnSurface,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = activeAccount?.let { "${it.identifier} • Offline profile" } ?: "Local offline profile",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                val isSignedIn = activeAccount != null
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isSignedIn) AmberOwed else SecondaryBlue)
                        .bentoClickable(scaleDown = 0.93f) {
                            if (isSignedIn) showLogoutConfirm = true
                            else viewModel.openSetup(startAtLogin = true)
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (isSignedIn) Icons.AutoMirrored.Filled.Logout else Icons.Filled.Person,
                            contentDescription = null,
                            tint = if (isSignedIn) PureBlack else SurfaceWhite,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isSignedIn) "Switch" else "Sign in",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSignedIn) PureBlack else SurfaceWhite,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            // 4. 2x2 Sculptural Bento Toggle Grid
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BentoToggleTile(
                        icon = Icons.Filled.Contrast,
                        label = "Pure Black",
                        active = settings.amoledMode,
                        accent = PrimaryPurple,
                        onDarkText = SurfaceWhite,
                        onClick = { viewModel.updateAmoledMode(!settings.amoledMode) },
                        testTag = "toggle_amoled_mode",
                        modifier = Modifier.weight(1f)
                    )
                    BentoToggleTile(
                        icon = Icons.Filled.QrCode2,
                        label = "Auto-learn QR",
                        active = settings.autoLearnQrNames,
                        accent = SecondaryBlue,
                        onDarkText = SurfaceWhite,
                        onClick = { viewModel.updateAutoLearnQrNames(!settings.autoLearnQrNames) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BentoToggleTile(
                        icon = Icons.Filled.Vibration,
                        label = "Haptics",
                        active = settings.hapticsEnabled,
                        accent = AmberOwed,
                        onDarkText = PureBlack,
                        onClick = { viewModel.updateHapticsEnabled(!settings.hapticsEnabled) },
                        modifier = Modifier.weight(1f)
                    )

                    // Default App Tile (shows real app icon + count!)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(104.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(neutralSurface(SurfaceContainer))
                            .then(
                                if (outlineOnly) Modifier.border(1.2.dp, GreenSettled.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                                else Modifier
                            )
                            .bentoClickable(scaleDown = 0.95f) { showAllAppsSheet = true }
                            .padding(14.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().height(76.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (defaultAppIcon != null) {
                                    Image(
                                        bitmap = defaultAppIcon,
                                        contentDescription = profile.defaultApp,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(GreenSettled.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (profile.defaultApp.equals("Cash", true)) Icons.Filled.Payments else Icons.Filled.AccountBalanceWallet,
                                            contentDescription = profile.defaultApp,
                                            tint = SoftSageText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.1f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${installedApps.size}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = OnSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Default App",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = OnSurfaceVariant,
                                    maxLines = 1
                                )
                                Text(
                                    text = profile.defaultApp.ifBlank { "Cash" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OnSurface,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Compact Outline Mode chip slides in cleanly when Pure Black is ON
                AnimatedVisibility(
                    visible = settings.amoledMode,
                    enter = fadeIn(tween(180)) + expandVertically(),
                    exit = fadeOut(tween(140)) + shrinkVertically()
                ) {
                    val active = settings.outlineMode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (active) TrueBlack else SurfaceContainer)
                            .border(
                                width = 1.dp,
                                color = if (active) PrimaryPurple else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .bentoClickable(scaleDown = 0.97f) { viewModel.updateOutlineMode(!active) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("toggle_outline_mode"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BorderOuter,
                                contentDescription = "Outline mode",
                                tint = if (active) PrimaryPurple else OnSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Outline mode",
                                style = MaterialTheme.typography.labelLarge,
                                color = OnSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) PrimaryPurple else Color.White.copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (active) "ON" else "OFF",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (active) SurfaceWhite else OnSurfaceVariant,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }

            // 5. Compact Action Pills (Setup, Perms, Demo, Backup, Restore, CSV, Clear)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactActionPill(
                        icon = Icons.Filled.RocketLaunch,
                        label = "Setup",
                        tint = PrimaryPurple,
                        onClick = { viewModel.openSetup() },
                        modifier = Modifier.weight(1f)
                    )
                    CompactActionPill(
                        icon = Icons.Filled.Shield,
                        label = "Perms $grantedPermsCount/4",
                        tint = if (grantedPermsCount == 4) SoftSageText else AmberOwed,
                        onClick = { showPermissionsPanel = !showPermissionsPanel },
                        modifier = Modifier.weight(1.25f)
                    )
                    CompactActionPill(
                        icon = Icons.Filled.AutoAwesome,
                        label = "Demo",
                        tint = AmberOwed,
                        onClick = { viewModel.seedTestData() },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_demo_data_button")
                    )
                }

                // Expandable inline permissions strip
                AnimatedVisibility(
                    visible = showPermissionsPanel,
                    enter = fadeIn(tween(180)) + expandVertically(),
                    exit = fadeOut(tween(140)) + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(neutralSurface(SurfaceContainer))
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            permItems.forEach { entry ->
                                val isPermDenied = !entry.granted && entry.key in permanentlyDeniedKeys
                                val chipTint = if (entry.granted) SoftSageText else AmberOwed
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (entry.granted) GreenSettled.copy(alpha = 0.14f) else AmberOwed.copy(alpha = 0.14f))
                                        .clickable(enabled = !entry.granted) { requestOrOpenPerm(entry) }
                                        .padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(entry.icon, contentDescription = entry.label, tint = chipTint, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = entry.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = chipTint,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    if (isPermDenied) {
                                        Text(
                                            text = "Settings",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = OnSurfaceVariant,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        if (permanentlyDeniedKeys.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .clickable { openAppSettings() }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Blocked by Android — tap to enable",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "App Settings",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberOwed,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactActionPill(
                        icon = Icons.Filled.Save,
                        label = "Backup",
                        tint = SecondaryBlue,
                        onClick = { viewModel.exportBackupJson(context) },
                        modifier = Modifier.weight(1f)
                    )
                    CompactActionPill(
                        icon = Icons.Filled.FileUpload,
                        label = "Restore",
                        tint = PrimaryPurple,
                        onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "text/*")) },
                        modifier = Modifier.weight(1f)
                    )
                    CompactActionPill(
                        icon = Icons.Filled.FileDownload,
                        label = "CSV",
                        tint = SoftSageText,
                        onClick = { viewModel.exportCsv(context) },
                        modifier = Modifier.weight(1f)
                    )
                }

                CompactActionPill(
                    icon = Icons.Filled.DeleteForever,
                    label = "Clear all data",
                    tint = ErrorColor,
                    onClick = { showClearConfirm = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showAllAppsSheet) {
        PaymentAppsSheet(
            apps = installedApps,
            customApps = customApps,
            selectedApp = profile.defaultApp,
            onSelectApp = { name, pkg -> viewModel.updateUserProfile(profile.name, profile.upiId, name, pkg) },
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
                    localDriveError = null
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
private fun BentoToggleTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    onDarkText: Color,
    onClick: () -> Unit,
    testTag: String = "",
    modifier: Modifier = Modifier
) {
    val outlineOnly = LocalOutlineMode.current
    val bg by animateColorAsState(
        targetValue = when {
            active && outlineOnly -> TrueBlack
            active -> accent
            else -> neutralSurface(SurfaceContainer)
        },
        animationSpec = tween(PayDexMotion.DURATION_QUICK),
        label = "bento_tile_bg"
    )
    val contentTint by animateColorAsState(
        targetValue = when {
            active && outlineOnly -> accent
            active -> onDarkText
            else -> OnSurface
        },
        animationSpec = tween(PayDexMotion.DURATION_QUICK),
        label = "bento_tile_fg"
    )
    val borderColor = when {
        active && outlineOnly -> accent
        outlineOnly -> OutlineVariant.copy(alpha = 0.5f)
        else -> Color.Transparent
    }

    Box(
        modifier = modifier
            .height(104.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(bg)
            .then(
                if (borderColor != Color.Transparent) Modifier.border(1.2.dp, borderColor, RoundedCornerShape(24.dp))
                else Modifier
            )
            .bentoClickable(scaleDown = 0.94f, onClick = onClick)
            .padding(14.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().height(76.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentTint,
                    modifier = Modifier.size(26.dp)
                )
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                active && outlineOnly -> accent
                                active -> onDarkText.copy(alpha = 0.85f)
                                else -> Color.White.copy(alpha = 0.18f)
                            }
                        )
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = contentTint,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactActionPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val outlineOnly = LocalOutlineMode.current
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (outlineOnly) TrueBlack else SurfaceContainer)
            .border(
                width = 1.dp,
                color = if (outlineOnly) tint.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.06f),
                shape = RoundedCornerShape(16.dp)
            )
            .bentoClickable(scaleDown = 0.94f, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.size(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = OnSurface,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
