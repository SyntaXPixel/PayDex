package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import com.example.util.ContactsHelper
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.PhotoSourceSheet
import com.example.ui.components.AvatarPickerSheet
import com.example.ui.components.ThemedProfileAvatar
import com.example.ui.components.createReceiptPhotoUri
import coil.compose.AsyncImage
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.ErrorColor
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SecondaryBlue
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceContainerHighest
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceWhite
import com.example.ui.viewmodel.PayDexViewModel
import com.example.util.UpiAppsHelper
import java.text.DecimalFormat

private val SoftSage = Color(0xFF9ED48A)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsSheet(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
    val savedAccounts by viewModel.savedAccounts.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val installedApps = remember(context) { UpiAppsHelper.getInstalledUpiApps(context) }

    var isEditing by remember { mutableStateOf(false) }
    var name by remember(profile.name, profile.phone, profile.upiId, profile.defaultApp, profile.defaultAppPackage) { mutableStateOf(profile.name) }
    var phone by remember(profile.name, profile.phone, profile.upiId, profile.defaultApp, profile.defaultAppPackage) { mutableStateOf(profile.phone) }
    var upiId by remember(profile.name, profile.phone, profile.upiId, profile.defaultApp, profile.defaultAppPackage) { mutableStateOf(profile.upiId) }
    var defaultApp by remember(profile.name, profile.phone, profile.upiId, profile.defaultApp, profile.defaultAppPackage) { mutableStateOf(profile.defaultApp) }
    var defaultAppPackage by remember(profile.name, profile.phone, profile.upiId, profile.defaultApp, profile.defaultAppPackage) { mutableStateOf(profile.defaultAppPackage) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var showPhotoSourceSheet by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val selectedAppIcon = remember(installedApps, defaultApp, defaultAppPackage) {
        installedApps.firstOrNull { app ->
            (!defaultAppPackage.isNullOrBlank() && app.packageName == defaultAppPackage) ||
                app.shortName.equals(defaultApp, ignoreCase = true) ||
                app.label.equals(defaultApp, ignoreCase = true)
        }?.icon
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.updateUserAvatar(context, uri.toString())
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.updateUserAvatar(context, uri.toString())
        }
        pendingCameraUri = null
    }

    fun launchCameraForAvatar() {
        try {
            val uri = createReceiptPhotoUri(context)
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } catch (_: Exception) {
            pendingCameraUri = null
            viewModel.showToastMessage("Could not open camera")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCameraForAvatar()
        else viewModel.showToastMessage("Camera permission required")
    }

    ModalBottomSheet(
        onDismissRequest = { viewModel.closeProfileSheet() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 18.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Custom drag handle + header (Edit icon in view mode, Back/Cancel in edit mode)
            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = CircleShape,
                    color = OutlineVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .width(42.dp)
                        .height(4.dp)
                ) {}

                Text(
                    text = if (isEditing) "Edit profile" else "Profile",
                    style = MaterialTheme.typography.titleLarge,
                    color = OnSurface,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(top = 12.dp)
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isEditing) {
                        IconButton(
                            onClick = {
                                phoneError = null
                                isEditing = true
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(PrimaryPurple.copy(alpha = 0.18f))
                                .testTag("edit_profile_button")
                        ) {
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = "Edit profile",
                                tint = PrimaryPurple,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            if (isEditing) {
                                name = profile.name
                                phone = profile.phone
                                upiId = profile.upiId
                                defaultApp = profile.defaultApp
                                defaultAppPackage = profile.defaultAppPackage
                                phoneError = null
                                isEditing = false
                            } else {
                                viewModel.closeProfileSheet()
                            }
                        },
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(SurfaceContainer)
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = OnSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (!isEditing) {
                // SAVED VIEW MODE
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ThemedProfileAvatar(
                        onClick = { showPhotoSourceSheet = true },
                        size = 92.dp,
                        avatarUrl = profile.avatarUrl,
                        testTag = "profile_modal_avatar"
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = profile.name.ifBlank { activeAccount?.displayName ?: "Personal" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = OnSurface,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        if (activeAccount != null) {
                            Text(
                                text = "${activeAccount!!.entryCount} entries · ${activeAccount!!.lastBackupStatus}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (activeAccount!!.lastBackupStatus == "Backed up") SoftSage else OnSurfaceVariant
                            )
                        }
                    }
                }

                // Saved details card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(SurfaceContainer)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.Phone, contentDescription = null, tint = SecondaryBlue, modifier = Modifier.size(18.dp))
                            Text("Phone", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                        }
                        Text(
                            text = profile.phone.ifBlank { "Not added" },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (profile.phone.isNotBlank()) OnSurface else OnSurfaceVariant.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = SoftSage, modifier = Modifier.size(18.dp))
                            Text("UPI ID", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                        }
                        Text(
                            text = profile.upiId.ifBlank { "Not added" },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (profile.upiId.isNotBlank()) OnSurface else OnSurfaceVariant.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.Payments, contentDescription = null, tint = AmberOwed, modifier = Modifier.size(18.dp))
                            Text("Default app", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            if (selectedAppIcon != null) {
                                Image(
                                    bitmap = selectedAppIcon,
                                    contentDescription = defaultApp,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            }
                            Text(
                                text = defaultApp,
                                style = MaterialTheme.typography.titleSmall,
                                color = OnSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Quick 1-tap profile switcher when multiple books exist
                if (savedAccounts.size > 1) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "SWITCH PROFILE",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = OnSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            savedAccounts.forEach { acct ->
                                val isCurrent = activeAccount?.id == acct.id
                                Surface(
                                    onClick = { viewModel.switchProfile(acct.id, closeOverlays = true) },
                                    shape = CircleShape,
                                    color = if (isCurrent) PrimaryPurple else SurfaceContainer,
                                    border = if (isCurrent) null else androidx.compose.foundation.BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (isCurrent) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = SurfaceWhite,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = acct.displayName.ifBlank { "Personal" },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isCurrent) SurfaceWhite else OnSurface,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // My QRs shortcut button
                Surface(
                    onClick = {
                        viewModel.closeProfileSheet()
                        viewModel.openMyQrs()
                    },
                    shape = CircleShape,
                    color = PrimaryPurple,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("profile_my_qrs_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Icon(Icons.Filled.QrCode2, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "My QRs",
                            style = MaterialTheme.typography.titleMedium,
                            color = SurfaceWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                // EDIT MODE
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clickable { showPhotoSourceSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        ThemedProfileAvatar(
                            onClick = { showPhotoSourceSheet = true },
                            size = 96.dp,
                            avatarUrl = profile.avatarUrl,
                            testTag = "profile_modal_avatar"
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(PrimaryPurple)
                                .border(2.5.dp, SurfaceDark, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoCamera,
                                contentDescription = "Change photo",
                                tint = SurfaceWhite,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { showPhotoSourceSheet = true },
                            shape = CircleShape,
                            color = SurfaceContainerHigh,
                            modifier = Modifier.testTag("change_profile_photo_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.PhotoCamera, contentDescription = null, tint = OnSurface, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (profile.avatarUrl.isNullOrBlank()) "Choose avatar" else "Change avatar",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OnSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (!profile.avatarUrl.isNullOrBlank()) {
                            Surface(
                                onClick = { viewModel.removeUserAvatar() },
                                shape = CircleShape,
                                color = ErrorColor.copy(alpha = 0.14f),
                                modifier = Modifier.testTag("remove_profile_photo_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Remove photo", tint = ErrorColor, modifier = Modifier.size(14.dp))
                                    Text("Remove", style = MaterialTheme.typography.labelMedium, color = ErrorColor, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                // Friendly Rounded Inputs
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Name", style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(SurfaceContainer)
                                .border(1.dp, OutlineVariant.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(PrimaryPurple.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Person, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(18.dp))
                            }
                            BasicTextField(
                                value = name,
                                onValueChange = { name = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface, fontWeight = FontWeight.SemiBold),
                                cursorBrush = SolidColor(PrimaryPurple),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (name.isEmpty()) Text("Personal", color = OnSurfaceVariant.copy(alpha = 0.5f))
                                    inner()
                                }
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Phone (optional, 10 digits)", style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(SurfaceContainer)
                                .border(
                                    1.dp,
                                    if (phoneError != null) ErrorColor.copy(alpha = 0.7f) else OutlineVariant.copy(alpha = 0.35f),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SecondaryBlue.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Phone, contentDescription = null, tint = SecondaryBlue, modifier = Modifier.size(18.dp))
                            }
                            BasicTextField(
                                value = phone,
                                onValueChange = {
                                    phone = it
                                    phoneError = null
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface, fontWeight = FontWeight.SemiBold),
                                cursorBrush = SolidColor(PrimaryPurple),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (phone.isEmpty()) Text("e.g. 9876543210", color = OnSurfaceVariant.copy(alpha = 0.5f))
                                    inner()
                                }
                            )
                        }
                        if (phoneError != null) {
                            Text(phoneError!!, style = MaterialTheme.typography.labelSmall, color = ErrorColor, modifier = Modifier.padding(start = 4.dp))
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Personal UPI ID", style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(SurfaceContainer)
                                .border(1.dp, OutlineVariant.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SoftSage.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = SoftSage, modifier = Modifier.size(18.dp))
                            }
                            BasicTextField(
                                value = upiId,
                                onValueChange = { upiId = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface, fontWeight = FontWeight.SemiBold),
                                cursorBrush = SolidColor(PrimaryPurple),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (upiId.isEmpty()) Text("e.g. name@okaxis", color = OnSurfaceVariant.copy(alpha = 0.5f))
                                    inner()
                                }
                            )
                        }
                    }
                }

                // Default Payment App Pills
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Default payment app", style = MaterialTheme.typography.labelMedium, color = OnSurfaceVariant, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val appOptions = buildList {
                            installedApps.forEach { add(Triple(it.shortName, it.packageName, it.icon)) }
                            add(Triple("Cash", null, null))
                        }
                        appOptions.forEach { (app, pkg, iconBmp) ->
                            val isSel = if (!defaultAppPackage.isNullOrBlank() && !pkg.isNullOrBlank()) {
                                defaultAppPackage == pkg
                            } else {
                                defaultApp.equals(app, ignoreCase = true)
                            }
                            Surface(
                                onClick = {
                                    defaultApp = app
                                    defaultAppPackage = pkg
                                },
                                shape = CircleShape,
                                color = if (isSel) PrimaryPurple else SurfaceContainer,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSel) PrimaryPurple else OutlineVariant.copy(alpha = 0.45f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    if (iconBmp != null) {
                                        Image(
                                            bitmap = iconBmp,
                                            contentDescription = app,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Payments,
                                            contentDescription = "Cash",
                                            tint = if (isSel) SurfaceWhite else SoftSage,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = app,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSel) SurfaceWhite else OnSurface,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // Bold Filled Save CTA -> returns cleanly to View mode
                Surface(
                    onClick = {
                        if (!viewModel.isValidIndianPhone(phone)) {
                            phoneError = "Enter a valid 10-digit Indian phone number"
                            return@Surface
                        }
                        viewModel.updateUserProfile(
                            name = name.ifBlank { "Personal" },
                            upiId = upiId,
                            defaultApp = defaultApp,
                            defaultAppPackage = defaultAppPackage,
                            phone = phone,
                            closeSheet = false
                        )
                        isEditing = false
                    },
                    shape = CircleShape,
                    color = PrimaryPurple,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("save_profile_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Save changes",
                            style = MaterialTheme.typography.titleMedium,
                            color = SurfaceWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showPhotoSourceSheet) {
        AvatarPickerSheet(
            currentAvatarUrl = profile.avatarUrl,
            onSelectPreset = { presetSpec -> viewModel.setUserPresetAvatar(presetSpec) },
            onPickCamera = {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) launchCameraForAvatar()
                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onPickGallery = {
                galleryLauncher.launch("image/*")
            },
            onRemove = { viewModel.removeUserAvatar() },
            onDismiss = { showPhotoSourceSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsCenterSheet(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allShares by viewModel.allSplitShares.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val df = DecimalFormat("#,##0")

    val pendingRecoveries = allShares.filter { !it.isCurrentUser && !it.isSettled }
    val pendingPayables = allTransactions.filter { !it.isOwedToUser && !it.isSettled && it.transactionType != "SPLIT" }
    val directReceivables = allTransactions.filter { it.isOwedToUser && !it.isSettled && it.transactionType != "SPLIT" }

    ModalBottomSheet(
        onDismissRequest = { viewModel.closeNotificationsSheet() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(26.dp))
                    Text(
                        text = "Alerts",
                        style = MaterialTheme.typography.headlineMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                IconButton(onClick = { viewModel.closeNotificationsSheet() }) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = OnSurfaceVariant)
                }
            }

            if (pendingPayables.isEmpty() && pendingRecoveries.isEmpty() && directReceivables.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SurfaceContainer)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "All clear",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )
                }
            }

            // Payables You Owe
            pendingPayables.forEach { tx ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SurfaceContainer)
                        .border(1.dp, AmberOwed.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                        .clickable {
                            viewModel.closeNotificationsSheet()
                            viewModel.selectTransactionForDetails(tx.id)
                        }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("You Owe ${tx.payeeName}", style = MaterialTheme.typography.titleMedium, color = AmberOwed, fontWeight = FontWeight.Bold)
                        Text("${tx.title} • ₹${df.format(tx.amount)}", style = MaterialTheme.typography.bodySmall, color = OnSurface)
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(AmberOwed)
                            .clickable {
                                viewModel.payAndSettleTransaction(context, tx)
                                viewModel.closeNotificationsSheet()
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Payment, contentDescription = null, tint = PureBlack, modifier = Modifier.size(14.dp))
                            Text("Pay Now", style = MaterialTheme.typography.labelSmall, color = PureBlack, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }

            // Pending Split Recoveries
            pendingRecoveries.forEach { share ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SurfaceContainer)
                        .border(1.dp, PrimaryPurple.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
                        .clickable {
                            viewModel.closeNotificationsSheet()
                            viewModel.openSplitBreakdown(share.transactionId)
                        }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${share.participantName} owes you ₹${df.format(share.shareAmount)}", style = MaterialTheme.typography.titleMedium, color = OnSurface, fontWeight = FontWeight.Bold)
                        Text("Pending split share", style = MaterialTheme.typography.labelSmall, color = PrimaryPurple)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(AmberOwed.copy(alpha = 0.2f))
                                .clickable { viewModel.nudgeParticipant(context, share) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Nudge", tint = AmberOwed, modifier = Modifier.size(14.dp))
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(GreenSettled)
                                .clickable { viewModel.toggleSplitSettlement(share) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Settle", style = MaterialTheme.typography.labelSmall, color = PureBlack, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Direct Receivables
            directReceivables.forEach { tx ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SurfaceContainer)
                        .border(1.dp, SecondaryBlue.copy(alpha = 0.3f), RoundedCornerShape(18.dp))
                        .clickable {
                            viewModel.closeNotificationsSheet()
                            viewModel.selectTransactionForDetails(tx.id)
                        }
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${tx.payeeName} owes ₹${df.format(tx.amount)}", style = MaterialTheme.typography.titleMedium, color = OnSurface, fontWeight = FontWeight.Bold)
                        Text(tx.note.ifBlank { tx.category }, style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(GreenSettled)
                            .clickable { viewModel.toggleTransactionSettled(tx) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = PureBlack, modifier = Modifier.size(12.dp))
                            Text("Mark Settled", style = MaterialTheme.typography.labelSmall, color = PureBlack, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwitchPayeeSheet(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val draft by viewModel.draftPayment.collectAsStateWithLifecycle()
    val contacts by viewModel.customContacts.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var customName by remember(draft) { mutableStateOf(draft.payeeName) }
    var customUpi by remember(draft) { mutableStateOf(draft.payeeUpiId) }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data
            if (uri != null) {
                val match = ContactsHelper.readPickedContact(context, uri)
                if (match != null) {
                    customName = match.name
                    if (customUpi.isBlank() && match.phone.isNotBlank()) {
                        val digits = match.phone.filter { it.isDigit() }.takeLast(10)
                        if (digits.length == 10) customUpi = "$digits@upi"
                    }
                }
            }
        }
    }

    fun launchPhoneContacts() {
        try {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
            contactPickerLauncher.launch(intent)
        } catch (_: Exception) {
            viewModel.showToastMessage("Could not open contacts")
        }
    }

    val contactPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchPhoneContacts()
        else viewModel.showToastMessage("Contacts permission required")
    }

    ModalBottomSheet(
        onDismissRequest = { viewModel.closeSwitchPayeeSheet() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Payee",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OnSurface,
                    fontWeight = FontWeight.ExtraBold
                )
                IconButton(onClick = { viewModel.closeSwitchPayeeSheet() }) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = OnSurfaceVariant)
                }
            }

            // Custom Payee & UPI ID Input
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("CUSTOM MERCHANT / UPI ID", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Phone Contacts",
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryPurple,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                if (ContactsHelper.hasPermission(context)) launchPhoneContacts()
                                else contactPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                BasicTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface, fontWeight = FontWeight.Bold),
                    cursorBrush = SolidColor(PrimaryPurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceContainerHighest)
                        .padding(14.dp),
                    decorationBox = { inner ->
                        if (customName.isEmpty()) Text("Merchant or person name", color = OnSurfaceVariant.copy(alpha = 0.5f))
                        inner()
                    }
                )
                BasicTextField(
                    value = customUpi,
                    onValueChange = { customUpi = it },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = PrimaryPurple, fontWeight = FontWeight.Bold),
                    cursorBrush = SolidColor(PrimaryPurple),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceContainerHighest)
                        .padding(14.dp),
                    decorationBox = { inner ->
                        if (customUpi.isEmpty()) Text("UPI ID (e.g. merchant@upi)", color = OnSurfaceVariant.copy(alpha = 0.5f))
                        inner()
                    }
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(AmberOwed)
                        .clickable {
                            if (customName.isBlank()) {
                                viewModel.showToastMessage("Please enter a payee name")
                            } else {
                                viewModel.setDraftPayee(customName, customUpi)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Use Custom Payee", style = MaterialTheme.typography.titleSmall, color = PureBlack, fontWeight = FontWeight.Black)
                }
            }

            // Quick Pick from Contacts
            if (contacts.isNotEmpty()) {
                Text("CONTACTS", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant, fontWeight = FontWeight.Bold)
                contacts.forEach { contact ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceContainer)
                            .clickable {
                                viewModel.setDraftPayee(contact.name, contact.upiId)
                            }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(contact.name, style = MaterialTheme.typography.bodyLarge, color = OnSurface, fontWeight = FontWeight.Bold)
                            Text(contact.upiId, style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
                        }
                        Text("Pick", style = MaterialTheme.typography.labelMedium, color = PrimaryPurple, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ReceiptViewerModal(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val tx by viewModel.selectedTransaction.collectAsStateWithLifecycle()
    val receiptUri = tx?.receiptUri

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.attachReceiptToSelectedTransaction(uri.toString())
        }
    }

    Dialog(onDismissRequest = { viewModel.closeReceiptViewerModal() }) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(SurfaceDark)
                .border(1.dp, OutlineVariant.copy(alpha = 0.4f), RoundedCornerShape(28.dp))
                .padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Receipt",
                        style = MaterialTheme.typography.titleLarge,
                        color = OnSurface,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { viewModel.closeReceiptViewerModal() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = OnSurfaceVariant)
                    }
                }

                // Receipt Preview Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp, max = 460.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(SurfaceContainerHigh)
                        .border(1.dp, OutlineVariant.copy(alpha = 0.3f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (receiptUri != null && (receiptUri.startsWith("content://") || receiptUri.startsWith("http") || receiptUri.startsWith("file://"))) {
                        AsyncImage(
                            model = receiptUri,
                            contentDescription = "Receipt Image",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 220.dp, max = 460.dp)
                        )
                    } else if (receiptUri != null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = SoftSage, modifier = Modifier.size(56.dp))
                            Text("Digital Receipt Indexed", style = MaterialTheme.typography.titleMedium, color = OnSurface, fontWeight = FontWeight.Bold)
                            Text("Payee: ${tx?.payeeName ?: ""} • ₹${tx?.amount?.toInt() ?: 0}", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(48.dp))
                            Text("No receipt photo attached yet", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(PrimaryPurple)
                            .clickable { photoPickerLauncher.launch("image/*") },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (receiptUri != null) "Change Photo" else "Pick Receipt Photo",
                            style = MaterialTheme.typography.labelLarge,
                            color = SurfaceWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (receiptUri != null) {
                        IconButton(
                            onClick = {
                                viewModel.attachReceiptToSelectedTransaction(null)
                                viewModel.closeReceiptViewerModal()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(SurfaceContainerHigh)
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove Receipt", tint = ErrorColor)
                        }
                    }
                }
            }
        }
    }
}
