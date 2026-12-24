package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.PayDexMotion
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.ErrorColor
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.LocalAmoledMode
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
import com.example.ui.theme.amoledSurface
import com.example.ui.viewmodel.PayDexViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by viewModel.appSettings.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val amoled = LocalAmoledMode.current
    var showClearConfirm by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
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
                            .background(if (amoled) TrueBlack else PrimaryPurple.copy(alpha = 0.2f))
                            .then(
                                if (amoled) Modifier.border(1.5.dp, PrimaryPurple, CircleShape) else Modifier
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

            // 1. Display & AMOLED Pure Black
            SettingsSectionCard(title = "DISPLAY", accent = PrimaryPurple) {
                SettingsToggleRow(
                    icon = Icons.Filled.Contrast,
                    accent = PrimaryPurple,
                    title = "AMOLED Pure Black",
                    subtitle = "#000000 canvas with colored outlines only",
                    checked = settings.amoledMode,
                    onCheckedChange = { viewModel.updateAmoledMode(it) },
                    testTag = "toggle_amoled_mode"
                )

                AnimatedVisibility(
                    visible = settings.amoledMode,
                    enter = fadeIn(tween(180)) + expandVertically(),
                    exit = fadeOut(tween(140)) + shrinkVertically()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalDivider(
                            color = OutlineVariant.copy(alpha = 0.25f),
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Outline Style",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OnSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlineStyleChip(
                                    label = "Vivid",
                                    selected = !settings.amoledMinimalOutlines,
                                    onClick = { viewModel.updateAmoledMinimalOutlines(false) }
                                )
                                OutlineStyleChip(
                                    label = "Minimal",
                                    selected = settings.amoledMinimalOutlines,
                                    onClick = { viewModel.updateAmoledMinimalOutlines(true) }
                                )
                            }
                        }
                    }
                }
            }

            // 2. Smart & Feedback
            SettingsSectionCard(title = "EXPERIENCE", accent = SecondaryBlue) {
                SettingsToggleRow(
                    icon = Icons.Filled.QrCode2,
                    accent = SecondaryBlue,
                    title = "Auto-learn QR Payees",
                    subtitle = "Remember custom names for generic QRs",
                    checked = settings.autoLearnQrNames,
                    onCheckedChange = { viewModel.updateAutoLearnQrNames(it) }
                )
                HorizontalDivider(
                    color = OutlineVariant.copy(alpha = 0.25f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                SettingsToggleRow(
                    icon = Icons.Filled.Vibration,
                    accent = AmberOwed,
                    title = "Haptic Feedback",
                    subtitle = "Subtle tactile response on taps",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = { viewModel.updateHapticsEnabled(it) }
                )
            }

            // 3. Default Payment App
            SettingsSectionCard(title = "DEFAULT PAYMENT APP", accent = GreenSettled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Cash", "GPay", "PhonePe", "Paytm", "Amazon").forEach { app ->
                        val selected = profile.defaultApp == app
                        val bg by animateColorAsState(
                            targetValue = when {
                                amoled -> TrueBlack
                                selected -> PrimaryPurple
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
                                width = if (selected && amoled) 1.5.dp else 1.dp,
                                color = if (selected) PrimaryPurple else OutlineVariant.copy(alpha = 0.4f)
                            )
                        ) {
                            Text(
                                text = app,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected && !amoled) SurfaceWhite else if (selected) PrimaryPurple else OnSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            // 4. Permissions
            SettingsSectionCard(title = "PERMISSIONS", accent = AmberOwed) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PermissionRow(Icons.Filled.CameraAlt, "Camera", hasPerm(Manifest.permission.CAMERA)) { openAppSettings() }
                    PermissionRow(Icons.Filled.Mic, "Microphone", hasPerm(Manifest.permission.RECORD_AUDIO)) { openAppSettings() }
                    PermissionRow(Icons.Filled.Contacts, "Contacts", hasPerm(Manifest.permission.READ_CONTACTS)) { openAppSettings() }
                    PermissionRow(
                        Icons.Filled.LocationOn,
                        "Location",
                        hasPerm(Manifest.permission.ACCESS_FINE_LOCATION) || hasPerm(Manifest.permission.ACCESS_COARSE_LOCATION)
                    ) { openAppSettings() }
                }
            }

            // 5. Data Management
            SettingsSectionCard(title = "DATA", accent = GreenSettled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = { viewModel.exportCsv(context) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (amoled) TrueBlack else GreenSettled.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, GreenSettled.copy(alpha = if (amoled) 0.9f else 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.FileDownload, contentDescription = "Export CSV", tint = GreenSettled, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Export CSV", style = MaterialTheme.typography.labelLarge, color = GreenSettled, fontWeight = FontWeight.Bold)
                        }
                    }

                    Surface(
                        onClick = { showClearConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        color = if (amoled) TrueBlack else ErrorColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ErrorColor.copy(alpha = if (amoled) 0.9f else 0.4f)),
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
    val amoled = LocalAmoledMode.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = amoledSurface(SurfaceContainer),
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
                color = if (amoled) accent else OnSurfaceVariant,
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
    val amoled = LocalAmoledMode.current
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
                    .background(if (amoled) TrueBlack else accent.copy(alpha = 0.16f))
                    .then(if (amoled) Modifier.border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(12.dp)) else Modifier),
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
                checkedThumbColor = if (amoled) accent else SurfaceWhite,
                checkedTrackColor = if (amoled) TrueBlack else accent,
                checkedBorderColor = accent,
                uncheckedThumbColor = OnSurfaceVariant,
                uncheckedTrackColor = if (amoled) TrueBlack else SurfaceContainerHigh,
                uncheckedBorderColor = OutlineVariant
            ),
            modifier = if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun OutlineStyleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = TrueBlack,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) PrimaryPurple else OutlineVariant.copy(alpha = 0.6f)
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) PrimaryPurple else OnSurfaceVariant,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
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
    val amoled = LocalAmoledMode.current
    val badgeColor = if (granted) GreenSettled else AmberOwed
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
            color = if (amoled) TrueBlack else badgeColor.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, badgeColor.copy(alpha = if (amoled) 0.85f else 0.4f))
        ) {
            Text(
                text = if (granted) "Allowed" else "Enable",
                style = MaterialTheme.typography.labelSmall,
                color = badgeColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}
