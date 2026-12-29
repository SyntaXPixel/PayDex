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
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BorderOuter
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.repository.LocalAccount
import com.example.ui.components.PaymentAppsSheet
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.ErrorColor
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
import com.example.ui.viewmodel.DriveBackupProfileInfo
import com.example.ui.viewmodel.DriveSyncState
import com.example.ui.viewmodel.PayDexViewModel
import com.example.util.BiometricLockHelper
import com.example.util.UpiAppsHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class DriveAction {
    CONNECT,
    SWITCH_GMAIL,
    BACKUP,
    RESTORE,
    MANAGE_LIST,
    DELETE_BACKUP,
    DELETE_EVERYWHERE,
    DELETE_REMOTE_FILE,
    RESTORE_REMOTE_FILE
}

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

private fun formatRelativeTime(ts: Long): String {
    if (ts <= 0L) return ""
    val diffMs = (System.currentTimeMillis() - ts).coerceAtLeast(0L)
    return when {
        diffMs < 60_000L -> "just now"
        diffMs < 3_600_000L -> "${diffMs / 60_000L}m ago"
        diffMs < 86_400_000L -> "${diffMs / 3_600_000L}h ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(ts))
    }
}

private fun formatDriveSubtitle(state: DriveSyncState, activeAccount: LocalAccount?): String {
    if (state.isBusy) return "Syncing…"
    if (!state.connected) return "Offline only"
    if (!state.lastError.isNullOrBlank()) return "Backup failed"
    if (activeAccount?.hasUnsyncedChanges == true) return "Changes not backed up"
    val ts = maxOf(state.lastSyncedAt, activeAccount?.lastBackedUpAt ?: 0L)
    return if (ts > 0L) "Backed up ${formatRelativeTime(ts)}" else "Connected • Ready"
}

private fun backupStatusColor(status: String): Color = when {
    status.contains("Backed up", ignoreCase = true) -> SoftSageText
    status.contains("not backed up", ignoreCase = true) -> AmberOwed
    status.contains("pending", ignoreCase = true) -> AmberOwed
    status.contains("failed", ignoreCase = true) -> ErrorColor
    else -> OnSurfaceVariant
}

private fun formatProfileBackupLine(acct: LocalAccount): String = when {
    !acct.backupEnabled -> "Backup off"
    acct.lastBackupStatus.equals("Backup failed", ignoreCase = true) -> "Backup failed"
    acct.hasUnsyncedChanges -> "Changes not backed up"
    acct.lastBackedUpAt > 0L -> "Backed up ${formatRelativeTime(acct.lastBackedUpAt)}"
    else -> "Not backed up yet"
}

private fun LocalAccount.hasDriveBackup(): Boolean =
    lastBackedUpAt > 0L || lastBackupStatus.contains("Backed up", ignoreCase = true)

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
    val savedAccounts by viewModel.savedAccounts.collectAsStateWithLifecycle()
    val customApps by viewModel.customPaymentApps.collectAsStateWithLifecycle()
    val driveState by viewModel.driveSyncState.collectAsStateWithLifecycle()
    val driveFoundProfiles by viewModel.driveFoundProfiles.collectAsStateWithLifecycle()
    val showDriveFoundProfilesDialog by viewModel.showDriveFoundProfilesDialog.collectAsStateWithLifecycle()
    val driveRemoteBackups by viewModel.driveRemoteBackups.collectAsStateWithLifecycle()
    val showDriveManageDialog by viewModel.showDriveManageDialog.collectAsStateWithLifecycle()
    val isLoadingRemoteBackups by viewModel.isLoadingRemoteBackups.collectAsStateWithLifecycle()
    val appLockState by viewModel.appLockState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.ensureDriveEmailLoaded(context)
    }

    val installedApps = remember(context) { UpiAppsHelper.getInstalledUpiApps(context) }
    val canBiometric = remember(context) { BiometricLockHelper.canUseBiometric(context) }
    val amoled = LocalAmoledMode.current
    val outlineOnly = LocalOutlineMode.current

    var showClearConfirm by remember { mutableStateOf(false) }
    var showAllAppsSheet by remember { mutableStateOf(false) }
    var showNewProfileDialog by remember { mutableStateOf(false) }
    var profileToDelete by remember { mutableStateOf<LocalAccount?>(null) }
    var profileBackupToDelete by remember { mutableStateOf<LocalAccount?>(null) }
    var profileToDeleteEverywhereConfirm by remember { mutableStateOf<LocalAccount?>(null) }
    var remoteBackupToDelete by remember { mutableStateOf<DriveBackupProfileInfo?>(null) }
    var showReplaceLocalConfirm by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }

    var pendingDriveAction by remember { mutableStateOf<DriveAction?>(null) }
    var pendingDriveProfileId by remember { mutableStateOf<String?>(null) }
    var pendingRemoteBackup by remember { mutableStateOf<DriveBackupProfileInfo?>(null) }
    var localDriveError by remember { mutableStateOf<String?>(null) }

    // Runtime permissions (native Allow popup first, App Settings only if permanently denied)
    var permRefreshTick by remember { mutableIntStateOf(0) }
    var pendingPermKey by remember { mutableStateOf<String?>(null) }
    var pendingPermName by remember { mutableStateOf<String?>(null) }
    var permanentlyDeniedKeys by remember { mutableStateOf(setOf<String>()) }

    fun hasPerm(perm: String) =
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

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
            SettingsPermEntry("mic", Icons.Filled.Mic, "Microphone", hasPerm(Manifest.permission.RECORD_AUDIO), listOf(Manifest.permission.RECORD_AUDIO)),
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

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val action = pendingDriveAction
        val targetId = pendingDriveProfileId
        val targetRemote = pendingRemoteBackup
        pendingDriveAction = null
        pendingDriveProfileId = null
        pendingRemoteBackup = null

        val runAuthorized: (String) -> Unit = { token ->
            when (action) {
                DriveAction.CONNECT, DriveAction.SWITCH_GMAIL -> {
                    viewModel.connectDriveAndCheck(context, accessToken = token)
                }
                DriveAction.BACKUP -> {
                    viewModel.backupToDrive(context, accessToken = token)
                }
                DriveAction.RESTORE -> {
                    viewModel.restoreFromDrive(context, accessToken = token)
                }
                DriveAction.MANAGE_LIST -> {
                    viewModel.openDriveManageBackups(context, accessToken = token)
                }
                DriveAction.DELETE_BACKUP -> {
                    if (targetId != null) viewModel.deleteProfileBackupOnly(context, targetId, accessToken = token)
                }
                DriveAction.DELETE_EVERYWHERE -> {
                    if (targetId != null) viewModel.deleteProfileEverywhere(context, targetId, accessToken = token)
                }
                DriveAction.DELETE_REMOTE_FILE -> {
                    if (targetRemote != null) viewModel.deleteSingleDriveBackup(context, targetRemote, accessToken = token)
                }
                DriveAction.RESTORE_REMOTE_FILE -> {
                    if (targetRemote != null) viewModel.restoreSingleDriveBackup(context, targetRemote, accessToken = token)
                }
                null -> Unit
            }
        }

        if (result.resultCode == Activity.RESULT_OK && action != null) {
            localDriveError = null
            viewModel.handleDriveAuthResult(context, result.data, onAuthorized = runAuthorized)
        } else if (result.data != null) {
            localDriveError = null
            viewModel.handleDriveAuthResult(context, result.data, onAuthorized = runAuthorized)
        } else if (action != null) {
            localDriveError = "Google Drive authorization canceled."
        }
    }

    fun launchDriveResolution(sender: android.content.IntentSender) {
        try {
            localDriveError = null
            driveAuthLauncher.launch(IntentSenderRequest.Builder(sender).build())
        } catch (e: Exception) {
            pendingDriveAction = null
            pendingDriveProfileId = null
            pendingRemoteBackup = null
            localDriveError = e.localizedMessage ?: "Could not open Google Drive picker."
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
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    color = OnSurface,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(neutralSurface(SurfaceContainerHigh))
                        .clickable { viewModel.closeSettingsSheet() },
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

            // 1. PROFILES (Offline Books — clean 1-tap switcher)
            UtilitySection(title = "Profiles") {
                if (savedAccounts.isEmpty()) {
                    SettingsRow(
                        icon = Icons.Filled.Person,
                        iconTint = PrimaryPurple,
                        title = profile.name.ifBlank { "Personal" },
                        subtitle = "Stored on this phone",
                        trailing = {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(PrimaryPurple.copy(alpha = 0.18f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrimaryPurple,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    )
                } else {
                    savedAccounts.forEachIndexed { idx, acct ->
                        val isActive = activeAccount?.id == acct.id
                        val entryLabel = "${acct.entryCount} ${if (acct.entryCount == 1) "entry" else "entries"}"
                        val phonePart = if (acct.phone.isNotBlank()) " · ${acct.phone}" else ""
                        val initial = acct.displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "P"

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.switchProfile(acct.id, closeOverlays = true)
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (isActive) PrimaryPurple else SurfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = initial,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isActive) SurfaceWhite else OnSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = acct.displayName.ifBlank { "Personal" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OnSurface,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$entryLabel$phonePart",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isActive) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(PrimaryPurple.copy(alpha = 0.18f))
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "Active",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PrimaryPurple,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(SurfaceContainerHigh)
                                            .clickable { viewModel.switchProfile(acct.id, closeOverlays = true) }
                                            .padding(horizontal = 12.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "Use",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OnSurface,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .clickable { profileToDelete = acct },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete profile",
                                        tint = OnSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (idx < savedAccounts.lastIndex) {
                            UtilityDivider()
                        }
                    }
                }

                UtilityDivider()

                SettingsRow(
                    icon = Icons.Filled.Add,
                    iconTint = PrimaryPurple,
                    title = "New profile",
                    onClick = { showNewProfileDialog = true },
                    testTag = "settings_new_profile_row"
                )
            }

            // 2. BACKUP (Google Drive shelf)
            UtilitySection(title = "Backup") {
                val gmailLabel = when {
                    !driveState.connected -> "Not connected"
                    !driveState.connectedEmail.isNullOrBlank() -> driveState.connectedEmail.orEmpty()
                    else -> "Connected"
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    driveState.connected -> SoftSageText.copy(alpha = 0.16f)
                                    else -> SurfaceContainerHigh
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (driveState.isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = SecondaryBlue
                            )
                        } else {
                            Icon(
                                imageVector = if (driveState.connected) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                contentDescription = "Google Drive",
                                tint = if (driveState.connected) SoftSageText else OnSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Google Drive",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = gmailLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = OnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = formatDriveSubtitle(driveState, activeAccount),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = when {
                                !driveState.lastError.isNullOrBlank() -> ErrorColor
                                activeAccount?.hasUnsyncedChanges == true -> AmberOwed
                                driveState.connected && !driveState.isBusy -> SoftSageText
                                else -> OnSurfaceVariant
                            }
                        )
                    }
                }

                AnimatedVisibility(
                    visible = !effectiveDriveError.isNullOrBlank(),
                    enter = fadeIn(tween(160)) + expandVertically(),
                    exit = fadeOut(tween(120)) + shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ErrorColor.copy(alpha = 0.12f))
                            .border(1.dp, ErrorColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = "Backup error",
                            tint = ErrorColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = effectiveDriveError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = ErrorColor,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Dismiss",
                            tint = ErrorColor,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable {
                                    localDriveError = null
                                    viewModel.clearDriveError()
                                }
                        )
                    }
                }

                if (!driveState.connected) {
                    UtilityDivider()
                    SettingsRow(
                        icon = Icons.Filled.CloudUpload,
                        iconTint = SecondaryBlue,
                        title = if (driveState.isBusy) "Connecting…" else "Connect Google Drive",
                        onClick = {
                            if (!driveState.isBusy) {
                                localDriveError = null
                                pendingDriveAction = DriveAction.CONNECT
                                viewModel.connectDriveAndCheck(
                                    context = context,
                                    onResolution = ::launchDriveResolution
                                )
                            }
                        },
                        testTag = "drive_connect_button"
                    )
                } else {
                    // Quick Back up / Restore pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (!driveState.isBusy) {
                                    localDriveError = null
                                    pendingDriveAction = DriveAction.BACKUP
                                    viewModel.backupToDrive(context, onResolution = ::launchDriveResolution)
                                }
                            },
                            enabled = !driveState.isBusy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryPurple,
                                contentColor = SurfaceWhite
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("drive_backup_button")
                        ) {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Back up", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                if (!driveState.isBusy) {
                                    localDriveError = null
                                    pendingDriveAction = DriveAction.RESTORE
                                    viewModel.restoreFromDrive(context, onResolution = ::launchDriveResolution)
                                }
                            },
                            enabled = !driveState.isBusy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberOwed,
                                contentColor = PureBlack
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("drive_restore_button")
                        ) {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restore", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }

                    UtilityDivider()

                    SettingsSwitchRow(
                        icon = Icons.Filled.Sync,
                        title = "Auto-backup",
                        checked = driveState.autoBackup,
                        onCheckedChange = { viewModel.setDriveAutoBackup(it) },
                        testTag = "toggle_drive_auto_backup"
                    )

                    if (savedAccounts.isNotEmpty()) {
                        UtilityDivider()
                        Text(
                            text = "PROFILE BACKUPS",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.7.sp, fontSize = 10.sp),
                            color = OnSurfaceVariant.copy(alpha = 0.8f),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 2.dp)
                        )
                        savedAccounts.forEachIndexed { idx, acct ->
                            val line = formatProfileBackupLine(acct)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = acct.displayName.ifBlank { "Personal" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnSurface,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = line,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = backupStatusColor(line),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Switch(
                                    checked = acct.backupEnabled,
                                    onCheckedChange = { enabled ->
                                        viewModel.toggleProfileBackup(acct.id, enabled)
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = SurfaceWhite,
                                        checkedTrackColor = PrimaryPurple,
                                        checkedBorderColor = PrimaryPurple,
                                        uncheckedThumbColor = OnSurfaceVariant,
                                        uncheckedTrackColor = SurfaceContainerHigh,
                                        uncheckedBorderColor = OutlineVariant
                                    )
                                )
                                if (acct.hasDriveBackup()) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .clickable { profileBackupToDelete = acct },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete backup for ${acct.displayName}",
                                            tint = OnSurfaceVariant,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                            if (idx < savedAccounts.lastIndex) {
                                UtilityDivider()
                            }
                        }
                    }

                    UtilityDivider()
                    SettingsRow(
                        icon = Icons.Filled.FolderOpen,
                        iconTint = SecondaryBlue,
                        title = "Manage Drive backups",
                        onClick = {
                            localDriveError = null
                            pendingDriveAction = DriveAction.MANAGE_LIST
                            viewModel.openDriveManageBackups(
                                context = context,
                                onResolution = ::launchDriveResolution
                            )
                        },
                        testTag = "drive_manage_backups_row"
                    )
                    UtilityDivider()
                    SettingsRow(
                        icon = Icons.Filled.SwapHoriz,
                        title = "Switch Gmail",
                        onClick = {
                            if (!driveState.isBusy) {
                                localDriveError = null
                                pendingDriveAction = DriveAction.SWITCH_GMAIL
                                viewModel.authorizeGoogleDrive(
                                    context = context,
                                    onResolution = ::launchDriveResolution,
                                    onAuthorized = { token ->
                                        pendingDriveAction = null
                                        viewModel.connectDriveAndCheck(context, accessToken = token)
                                    }
                                )
                            }
                        }
                    )
                    UtilityDivider()
                    SettingsRow(
                        icon = Icons.Filled.LinkOff,
                        title = "Disconnect",
                        onClick = {
                            if (!driveState.isBusy) {
                                localDriveError = null
                                viewModel.disconnectDrive()
                            }
                        }
                    )
                }
            }

            // 3. APP LOCK
            UtilitySection(title = "App Lock") {
                SettingsRow(
                    icon = Icons.Filled.Lock,
                    iconTint = if (appLockState.hasPin) PrimaryPurple else OnSurfaceVariant,
                    title = "PIN lock",
                    onClick = { showPinDialog = true },
                    trailing = {
                        Text(
                            text = if (appLockState.hasPin) "Change" else "Set",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimaryPurple,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    testTag = "settings_pin_lock_row"
                )
                UtilityDivider()
                SettingsSwitchRow(
                    icon = Icons.Filled.Fingerprint,
                    title = "Fingerprint",
                    checked = appLockState.biometricEnabled,
                    enabled = canBiometric && appLockState.hasPin,
                    onCheckedChange = { viewModel.setBiometricLockEnabled(it) },
                    testTag = "toggle_biometric_lock"
                )
            }

            // 4. PREFERENCES
            UtilitySection(title = "Preferences") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAllAppsSheet = true }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (defaultAppIcon != null) {
                        Image(
                            bitmap = defaultAppIcon,
                            contentDescription = profile.defaultApp,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SurfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (profile.defaultApp.equals("Cash", true)) Icons.Filled.Payments else Icons.Filled.AccountBalanceWallet,
                                contentDescription = profile.defaultApp,
                                tint = OnSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Default app",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurface,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = profile.defaultApp.ifBlank { "Cash" },
                        style = MaterialTheme.typography.labelMedium,
                        color = OnSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = OnSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                UtilityDivider()

                SettingsSwitchRow(
                    icon = Icons.Filled.Contrast,
                    title = "Pure black",
                    checked = settings.amoledMode,
                    onCheckedChange = { viewModel.updateAmoledMode(it) },
                    testTag = "toggle_amoled_mode"
                )

                AnimatedVisibility(
                    visible = settings.amoledMode,
                    enter = fadeIn(tween(160)) + expandVertically(),
                    exit = fadeOut(tween(120)) + shrinkVertically()
                ) {
                    Column {
                        UtilityDivider()
                        SettingsSwitchRow(
                            icon = Icons.Filled.BorderOuter,
                            title = "Outline mode",
                            checked = settings.outlineMode,
                            onCheckedChange = { viewModel.updateOutlineMode(it) },
                            testTag = "toggle_outline_mode"
                        )
                    }
                }

                UtilityDivider()

                SettingsSwitchRow(
                    icon = Icons.Filled.QrCode2,
                    title = "Auto-learn QR names",
                    checked = settings.autoLearnQrNames,
                    onCheckedChange = { viewModel.updateAutoLearnQrNames(it) }
                )

                UtilityDivider()

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BlurOn,
                            contentDescription = "Translucent",
                            tint = OnSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Translucent",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurface,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(settings.glassStrength * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = OnSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Slider(
                        value = settings.glassStrength,
                        onValueChange = { viewModel.updateGlassStrength(it) },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = SurfaceWhite,
                            activeTrackColor = PrimaryPurple,
                            inactiveTrackColor = SurfaceContainerHigh
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 28.dp)
                            .testTag("settings_glass_slider")
                    )
                }

                UtilityDivider()

                SettingsSwitchRow(
                    icon = Icons.Filled.Vibration,
                    title = "Haptics",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = { viewModel.updateHapticsEnabled(it) }
                )
            }

            // 5. PERMISSIONS
            UtilitySection(title = "Permissions") {
                permItems.forEachIndexed { idx, entry ->
                    val isPermDenied = !entry.granted && entry.key in permanentlyDeniedKeys
                    SettingsRow(
                        icon = entry.icon,
                        iconTint = if (entry.granted) SoftSageText else AmberOwed,
                        title = entry.label,
                        onClick = if (!entry.granted) ({ requestOrOpenPerm(entry) }) else null,
                        trailing = {
                            Text(
                                text = when {
                                    entry.granted -> "Allowed"
                                    isPermDenied -> "Settings"
                                    else -> "Allow"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (entry.granted) SoftSageText else AmberOwed,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    )
                    if (idx < permItems.lastIndex) UtilityDivider()
                }
            }

            // 6. DATA
            UtilitySection(title = "Data") {
                SettingsRow(
                    icon = Icons.Filled.FileDownload,
                    title = "Export CSV",
                    onClick = { viewModel.exportCsv(context) }
                )
                UtilityDivider()
                SettingsRow(
                    icon = Icons.Filled.Save,
                    title = "Save backup JSON",
                    onClick = { viewModel.exportBackupJson(context) }
                )
                UtilityDivider()
                SettingsRow(
                    icon = Icons.Filled.FileUpload,
                    title = "Import backup JSON",
                    onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "text/*")) }
                )
                UtilityDivider()
                SettingsRow(
                    icon = Icons.Filled.AutoAwesome,
                    iconTint = AmberOwed,
                    title = "Demo data",
                    onClick = { viewModel.seedTestData() },
                    testTag = "settings_demo_data_button"
                )
                UtilityDivider()
                SettingsRow(
                    icon = Icons.Filled.RocketLaunch,
                    title = "Open setup",
                    onClick = { viewModel.openSetup() }
                )
                UtilityDivider()
                SettingsRow(
                    icon = Icons.Filled.DeleteForever,
                    iconTint = ErrorColor,
                    title = "Clear all data",
                    onClick = { showClearConfirm = true }
                )
            }
        }
    }

    // Default App Sheet
    if (showAllAppsSheet) {
        PaymentAppsSheet(
            apps = installedApps,
            customApps = customApps,
            selectedApp = profile.defaultApp,
            onSelectApp = { name, pkg -> viewModel.updateUserProfile(profile.name, profile.upiId, name, pkg) },
            onDismiss = { showAllAppsSheet = false }
        )
    }

    // New Profile Dialog (name default "Personal", optional valid 10-digit phone, no email/password)
    if (showNewProfileDialog) {
        var newName by remember { mutableStateOf("Personal") }
        var newPhone by remember { mutableStateOf("") }
        var newUpi by remember { mutableStateOf("") }
        var phoneError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showNewProfileDialog = false },
            containerColor = if (amoled) TrueBlack else SurfaceContainer,
            shape = RoundedCornerShape(24.dp),
            title = { Text("New profile", color = OnSurface, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Profile name") },
                        singleLine = true,
                        colors = utilityTextFieldColors()
                    )
                    OutlinedTextField(
                        value = newPhone,
                        onValueChange = {
                            newPhone = it
                            phoneError = null
                        },
                        label = { Text("Phone (optional)") },
                        placeholder = { Text("10-digit mobile") },
                        singleLine = true,
                        isError = phoneError != null,
                        supportingText = phoneError?.let { err -> { Text(err, color = ErrorColor) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        colors = utilityTextFieldColors()
                    )
                    OutlinedTextField(
                        value = newUpi,
                        onValueChange = { newUpi = it },
                        label = { Text("UPI ID (optional)") },
                        singleLine = true,
                        colors = utilityTextFieldColors()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmedPhone = newPhone.trim()
                        if (trimmedPhone.isNotEmpty() && !viewModel.isValidIndianPhone(trimmedPhone)) {
                            phoneError = "Enter a valid 10-digit Indian phone number"
                            return@Button
                        }
                        viewModel.createNewProfile(
                            name = newName.trim().ifBlank { "Personal" },
                            phone = trimmedPhone,
                            upiId = newUpi.trim(),
                            defaultApp = profile.defaultApp,
                            defaultAppPackage = profile.defaultAppPackage
                        )
                        showNewProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple, contentColor = SurfaceWhite)
                ) {
                    Text("Create", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewProfileDialog = false }) {
                    Text("Cancel", color = OnSurfaceVariant)
                }
            }
        )
    }

    // Smart Profile Delete Warning Dialog (only shows Drive options when a backup exists)
    profileToDelete?.let { acct ->
        val entriesText = "${acct.entryCount} ${if (acct.entryCount == 1) "entry" else "entries"}"
        val hasBackup = acct.hasDriveBackup()
        val isLastProfile = savedAccounts.size <= 1
        AlertDialog(
            onDismissRequest = { profileToDelete = null },
            containerColor = if (amoled) TrueBlack else SurfaceContainer,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Delete \"${acct.displayName}\"?", color = OnSurface, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "$entriesText stored on this phone${if (hasBackup) " and backed up to Google Drive" else " (offline only)"}." +
                            if (isLastProfile) " Since this is your only profile, deleting it from the phone will reopen Setup." else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant
                    )
                    DeleteChoiceRow(
                        title = "Delete from phone",
                        subtitle = if (hasBackup) "Removes locally. Google Drive backup stays safe." else "Permanently removes this profile and its entries.",
                        tint = if (hasBackup) OnSurface else ErrorColor,
                        onClick = {
                            viewModel.deleteProfileFromPhone(acct.id)
                            profileToDelete = null
                        }
                    )
                    if (hasBackup) {
                        DeleteChoiceRow(
                            title = "Delete backup only",
                            subtitle = "Removes Drive backup and turns backup off. Phone copy stays.",
                            tint = AmberOwed,
                            onClick = {
                                pendingDriveAction = DriveAction.DELETE_BACKUP
                                pendingDriveProfileId = acct.id
                                viewModel.deleteProfileBackupOnly(context, acct.id, onResolution = ::launchDriveResolution)
                                profileToDelete = null
                            }
                        )
                        DeleteChoiceRow(
                            title = "Delete everywhere",
                            subtitle = "Deletes both phone copy and Drive backup.",
                            tint = ErrorColor,
                            onClick = {
                                profileToDelete = null
                                profileToDeleteEverywhereConfirm = acct
                            }
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { profileToDelete = null }) {
                    Text("Cancel", color = OnSurfaceVariant)
                }
            }
        )
    }

    // Manage Drive Backups Dialog (view, restore, or delete any saved/orphan backup in Google Drive)
    if (showDriveManageDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.closeDriveManageBackups() },
            containerColor = if (amoled) TrueBlack else SurfaceContainer,
            shape = RoundedCornerShape(24.dp),
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Drive backups", color = OnSurface, fontWeight = FontWeight.Bold)
                        driveState.connectedEmail?.takeIf { it.isNotBlank() }?.let { email ->
                            Text(
                                text = email,
                                style = MaterialTheme.typography.labelSmall,
                                color = OnSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isLoadingRemoteBackups) {
                                pendingDriveAction = DriveAction.MANAGE_LIST
                                viewModel.openDriveManageBackups(context, onResolution = ::launchDriveResolution)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh",
                            tint = OnSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isLoadingRemoteBackups) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = PrimaryPurple)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Loading Drive backups…", style = MaterialTheme.typography.bodySmall, color = OnSurfaceVariant)
                        }
                    } else if (driveRemoteBackups.isEmpty()) {
                        Text(
                            text = "No backups stored in Google Drive yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    } else {
                        driveRemoteBackups.forEach { info ->
                            val entryText = "${info.entryCount} ${if (info.entryCount == 1) "entry" else "entries"}"
                            val dateText = if (info.modifiedAt > 0L) " · ${formatRelativeTime(info.modifiedAt)}" else ""
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SurfaceContainerHigh.copy(alpha = 0.65f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = info.name.ifBlank { "Personal" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = OnSurface,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$entryText$dateText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OnSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(SecondaryBlue.copy(alpha = 0.16f))
                                        .clickable {
                                            pendingDriveAction = DriveAction.RESTORE_REMOTE_FILE
                                            pendingRemoteBackup = info
                                            viewModel.restoreSingleDriveBackup(
                                                context = context,
                                                info = info,
                                                onResolution = ::launchDriveResolution
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudDownload,
                                        contentDescription = "Restore ${info.name}",
                                        tint = SecondaryBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(ErrorColor.copy(alpha = 0.14f))
                                        .clickable { remoteBackupToDelete = info },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete Drive backup ${info.name}",
                                        tint = ErrorColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.closeDriveManageBackups() }) {
                    Text("Done", color = PrimaryPurple, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Confirm deleting a single backup file from Google Drive (from Profile Backups row)
    profileBackupToDelete?.let { acct ->
        AlertDialog(
            onDismissRequest = { profileBackupToDelete = null },
            containerColor = if (amoled) TrueBlack else SurfaceContainer,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Delete backup for \"${acct.displayName}\"?", color = ErrorColor, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Removes the Google Drive backup (${acct.entryCount} ${if (acct.entryCount == 1) "entry" else "entries"}) and turns backup off for this profile. Your phone copy stays safe.",
                    color = OnSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = acct
                    profileBackupToDelete = null
                    pendingDriveAction = DriveAction.DELETE_BACKUP
                    pendingDriveProfileId = target.id
                    viewModel.deleteProfileBackupOnly(
                        context = context,
                        profileId = target.id,
                        onResolution = ::launchDriveResolution
                    )
                }) {
                    Text("Delete backup", color = ErrorColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { profileBackupToDelete = null }) {
                    Text("Cancel", color = OnSurfaceVariant)
                }
            }
        )
    }

    // Confirm deleting a single backup file from Google Drive
    remoteBackupToDelete?.let { info ->
        AlertDialog(
            onDismissRequest = { remoteBackupToDelete = null },
            containerColor = if (amoled) TrueBlack else SurfaceContainer,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Delete Drive backup?", color = ErrorColor, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "\"${info.name}\" (${info.entryCount} ${if (info.entryCount == 1) "entry" else "entries"}) will be removed from Google Drive only. Any copy on this phone stays safe (and its backup toggle will turn off).",
                    color = OnSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = info
                    remoteBackupToDelete = null
                    pendingDriveAction = DriveAction.DELETE_REMOTE_FILE
                    pendingRemoteBackup = target
                    viewModel.deleteSingleDriveBackup(
                        context = context,
                        info = target,
                        onResolution = ::launchDriveResolution
                    )
                }) {
                    Text("Delete backup", color = ErrorColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { remoteBackupToDelete = null }) {
                    Text("Cancel", color = OnSurfaceVariant)
                }
            }
        )
    }

    // Double Confirm for "Delete everywhere"
    profileToDeleteEverywhereConfirm?.let { acct ->
        AlertDialog(
            onDismissRequest = { profileToDeleteEverywhereConfirm = null },
            containerColor = if (amoled) TrueBlack else SurfaceContainer,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Delete permanently?", color = ErrorColor, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "\"${acct.displayName}\" (${acct.entryCount} entries) will be permanently deleted from BOTH this phone and Google Drive. This cannot be undone.",
                    color = OnSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingDriveAction = DriveAction.DELETE_EVERYWHERE
                    pendingDriveProfileId = acct.id
                    viewModel.deleteProfileEverywhere(context, acct.id, onResolution = ::launchDriveResolution)
                    profileToDeleteEverywhereConfirm = null
                }) {
                    Text("Delete everywhere", color = ErrorColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { profileToDeleteEverywhereConfirm = null }) {
                    Text("Cancel", color = OnSurfaceVariant)
                }
            }
        )
    }

    // Found Profiles in Google Drive Dialog
    if (showDriveFoundProfilesDialog && driveFoundProfiles.isNotEmpty()) {
        val namesSummary = driveFoundProfiles.joinToString(", ") { it.name.ifBlank { "Profile" } }
        AlertDialog(
            onDismissRequest = { viewModel.leaveDriveProfilesInBackup() },
            containerColor = if (amoled) TrueBlack else SurfaceContainer,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "${driveFoundProfiles.size} ${if (driveFoundProfiles.size == 1) "profile" else "profiles"} found in backup",
                    color = OnSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = namesSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.Medium
                    )
                    driveFoundProfiles.take(4).forEach { found ->
                        Text(
                            text = "${found.name} · ${found.entryCount} ${if (found.entryCount == 1) "entry" else "entries"}${if (found.modifiedAt > 0L) " · ${formatRelativeTime(found.modifiedAt)}" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { viewModel.restoreDriveProfilesKeepAlongside(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple, contentColor = SurfaceWhite),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Keep mine and restore both", fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = { showReplaceLocalConfirm = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Delete mine and load these", color = ErrorColor, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(
                        onClick = { viewModel.leaveDriveProfilesInBackup() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Leave them in backup", color = OnSurfaceVariant)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {}
        )
    }

    // Extra confirm for "Delete mine and load these"
    if (showReplaceLocalConfirm) {
        val localSummary = if (savedAccounts.isNotEmpty()) {
            savedAccounts.joinToString(", ") { "${it.displayName} (${it.entryCount})" }
        } else {
            "${profile.name.ifBlank { "Personal" }} (current entries)"
        }
        AlertDialog(
            onDismissRequest = { showReplaceLocalConfirm = false },
            containerColor = if (amoled) TrueBlack else SurfaceContainer,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Replace phone profiles?", color = ErrorColor, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This deletes local profiles on this phone ($localSummary) and replaces them with the selected Google Drive backup.",
                    color = OnSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showReplaceLocalConfirm = false
                    viewModel.restoreDriveProfilesReplaceLocal(context)
                }) {
                    Text("Replace", color = ErrorColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReplaceLocalConfirm = false }) {
                    Text("Cancel", color = OnSurfaceVariant)
                }
            }
        )
    }

    // Set / Change / Remove 4-Digit App PIN Dialog
    if (showPinDialog) {
        var pinInput by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = if (amoled) TrueBlack else SurfaceContainer,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = if (appLockState.hasPin) "Change PIN" else "Set 4-digit PIN",
                    color = OnSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(4)
                            pinInput = digits
                            pinError = null
                        },
                        label = { Text("4-digit PIN") },
                        singleLine = true,
                        isError = pinError != null,
                        supportingText = pinError?.let { err -> { Text(err, color = ErrorColor) } },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        colors = utilityTextFieldColors()
                    )
                    if (appLockState.hasPin) {
                        TextButton(
                            onClick = {
                                viewModel.disableAppLock()
                                showPinDialog = false
                            }
                        ) {
                            Text("Remove PIN lock", color = ErrorColor, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pinInput.length != 4) {
                            pinError = "Enter exactly 4 digits"
                            return@Button
                        }
                        viewModel.enableAppPin(pinInput)
                        showPinDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple, contentColor = SurfaceWhite)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) {
                    Text("Cancel", color = OnSurfaceVariant)
                }
            }
        )
    }

    // Clear All Data Confirm Dialog
    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = if (amoled) TrueBlack else SurfaceContainer,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Clear all data?", color = OnSurface, fontWeight = FontWeight.Bold) },
            text = { Text("This deletes all transactions, splits, contacts, and groups on this phone permanently.", color = OnSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = {
                    showClearConfirm = false
                    viewModel.clearAllData()
                }) {
                    Text("Delete all", color = ErrorColor, fontWeight = FontWeight.Bold)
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
private fun UtilitySection(
    title: String,
    content: @Composable () -> Unit
) {
    val outlineOnly = LocalOutlineMode.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = OnSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(neutralSurface(SurfaceContainer))
                .then(
                    if (outlineOnly) Modifier.border(1.dp, OutlineVariant.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    else Modifier
                )
        ) {
            content()
        }
    }
}

@Composable
private fun UtilityDivider() {
    HorizontalDivider(
        color = OutlineVariant.copy(alpha = 0.2f),
        thickness = 0.75.dp,
        modifier = Modifier.padding(start = 52.dp, end = 14.dp)
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    iconTint: Color = OnSurfaceVariant,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    testTag: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (iconTint == ErrorColor) ErrorColor else OnSurface,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            trailing()
        } else if (onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = OnSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (enabled) OnSurfaceVariant else OnSurfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) OnSurface else OnSurface.copy(alpha = 0.45f),
                fontWeight = FontWeight.Medium
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant.copy(alpha = if (enabled) 1f else 0.5f)
                )
            }
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SurfaceWhite,
                checkedTrackColor = PrimaryPurple,
                checkedBorderColor = PrimaryPurple,
                uncheckedThumbColor = OnSurfaceVariant,
                uncheckedTrackColor = SurfaceContainerHigh,
                uncheckedBorderColor = OutlineVariant
            ),
            modifier = if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun DeleteChoiceRow(
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceContainerHigh.copy(alpha = 0.65f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium, color = tint, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
    }
}

@Composable
private fun utilityTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = PrimaryPurple,
    unfocusedBorderColor = OutlineVariant.copy(alpha = 0.5f),
    focusedTextColor = OnSurface,
    unfocusedTextColor = OnSurface,
    focusedLabelColor = PrimaryPurple,
    unfocusedLabelColor = OnSurfaceVariant,
    cursorColor = PrimaryPurple
)
