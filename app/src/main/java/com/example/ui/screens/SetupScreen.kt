package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.m3PressScale
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.LocalOutlineMode
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SecondaryBlue
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TrueBlack
import com.example.ui.theme.amoledBorder
import com.example.ui.theme.amoledCanvas
import com.example.ui.theme.amoledSurface
import com.example.ui.theme.neutralSurface
import com.example.ui.viewmodel.PayDexViewModel
import com.example.util.UpiAppsHelper

@Composable
fun SetupScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val outlineOnly = LocalOutlineMode.current

    var name by remember(profile) { mutableStateOf(profile.name) }
    var upiId by remember(profile) { mutableStateOf(profile.upiId) }
    var selectedApp by remember(profile) { mutableStateOf(profile.defaultApp) }
    var refreshTick by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val installedApps = remember(context, refreshTick) {
        UpiAppsHelper.getInstalledUpiApps(context)
    }

    fun isGranted(perm: String) =
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

    val camGranted = remember(refreshTick) { isGranted(Manifest.permission.CAMERA) }
    val micGranted = remember(refreshTick) { isGranted(Manifest.permission.RECORD_AUDIO) }
    val contactsGranted = remember(refreshTick) { isGranted(Manifest.permission.READ_CONTACTS) }
    val locationGranted = remember(refreshTick) {
        isGranted(Manifest.permission.ACCESS_FINE_LOCATION) ||
            isGranted(Manifest.permission.ACCESS_COARSE_LOCATION)
    }
    val allGranted = camGranted && micGranted && contactsGranted && locationGranted

    val multiPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshTick++
    }

    val singlePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        refreshTick++
    }

    fun requestAllPermissions() {
        val list = mutableListOf<String>()
        if (!camGranted) list.add(Manifest.permission.CAMERA)
        if (!micGranted) list.add(Manifest.permission.RECORD_AUDIO)
        if (!contactsGranted) list.add(Manifest.permission.READ_CONTACTS)
        if (!locationGranted) {
            list.add(Manifest.permission.ACCESS_FINE_LOCATION)
            list.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (list.isNotEmpty()) {
            multiPermissionLauncher.launch(list.toTypedArray())
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(amoledCanvas())
            .statusBarsPadding()
            .imePadding()
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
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
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (outlineOnly) TrueBlack else PrimaryPurple.copy(alpha = 0.2f))
                        .then(
                            if (outlineOnly) Modifier.border(1.dp, PrimaryPurple, RoundedCornerShape(12.dp))
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalanceWallet,
                        contentDescription = "PayDex",
                        tint = PrimaryPurple,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "Setup",
                        style = MaterialTheme.typography.headlineMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Quick start",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnSurfaceVariant
                    )
                }
            }

            TextButton(
                onClick = { viewModel.skipSetup() },
                modifier = Modifier.testTag("setup_skip_button")
            ) {
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.labelLarge,
                    color = OnSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Scrollable Setup Content
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Profile Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = neutralSurface(SurfaceContainer),
                border = amoledBorder(PrimaryPurple, 1.dp, OutlineVariant.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(0)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "PROFILE",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                        color = PrimaryPurple,
                        fontWeight = FontWeight.Bold
                    )

                    SetupInputRow(
                        icon = Icons.Filled.Person,
                        iconTint = PrimaryPurple,
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "Your name",
                        testTag = "setup_name_input"
                    )

                    SetupInputRow(
                        icon = Icons.Filled.AlternateEmail,
                        iconTint = GreenSettled,
                        value = upiId,
                        onValueChange = { upiId = it },
                        placeholder = "Your UPI ID (optional)",
                        testTag = "setup_upi_input"
                    )
                }
            }

            // 2. Default Payment App (Real Installed Apps + Real Icons)
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = neutralSurface(SurfaceContainer),
                border = amoledBorder(SecondaryBlue, 1.dp, OutlineVariant.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(1)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "DEFAULT APP",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                        color = SecondaryBlue,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        installedApps.forEach { app ->
                            val isSel = selectedApp.equals(app.shortName, ignoreCase = true) ||
                                selectedApp.equals(app.label, ignoreCase = true)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.clickable { selectedApp = app.shortName }
                            ) {
                                Box(modifier = Modifier.size(58.dp)) {
                                    Surface(
                                        onClick = { selectedApp = app.shortName },
                                        shape = RoundedCornerShape(16.dp),
                                        color = SurfaceContainerHigh,
                                        border = BorderStroke(
                                            if (isSel) 2.5.dp else 0.dp,
                                            if (isSel) PrimaryPurple else Color.Transparent
                                        ),
                                        modifier = Modifier
                                            .size(54.dp)
                                            .align(Alignment.BottomStart)
                                    ) {
                                        if (app.icon != null) {
                                            Image(
                                                bitmap = app.icon,
                                                contentDescription = app.label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = app.shortName.take(4),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = OnSurface,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }
                                        }
                                    }
                                    if (isSel) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(GreenSettled)
                                                .border(2.dp, amoledCanvas(), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = "Selected",
                                                tint = PureBlack,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = app.shortName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (isSel) PrimaryPurple else OnSurfaceVariant,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 58.dp)
                                )
                            }
                        }

                        // Cash option
                        val cashSel = selectedApp.equals("Cash", ignoreCase = true)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(modifier = Modifier.size(58.dp)) {
                                Surface(
                                    onClick = { selectedApp = "Cash" },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (outlineOnly) TrueBlack else SurfaceWhite,
                                    border = BorderStroke(
                                        if (cashSel) 2.5.dp else if (outlineOnly) 1.dp else 0.dp,
                                        if (cashSel) PrimaryPurple else if (outlineOnly) GreenSettled else Color.Transparent
                                    ),
                                    modifier = Modifier
                                        .size(54.dp)
                                        .align(Alignment.BottomStart)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Filled.Payments,
                                            contentDescription = "Cash",
                                            tint = if (outlineOnly) GreenSettled else PureBlack,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }
                                if (cashSel) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(GreenSettled)
                                            .border(2.dp, amoledCanvas(), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            tint = PureBlack,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Cash",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (cashSel) PrimaryPurple else OnSurfaceVariant,
                                fontWeight = if (cashSel) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // 3. Permissions Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = neutralSurface(SurfaceContainer),
                border = amoledBorder(AmberOwed, 1.dp, OutlineVariant.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(2)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PERMISSIONS",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                            color = AmberOwed,
                            fontWeight = FontWeight.Bold
                        )

                        if (!allGranted) {
                            Surface(
                                onClick = { requestAllPermissions() },
                                shape = CircleShape,
                                color = if (outlineOnly) TrueBlack else PrimaryPurple.copy(alpha = 0.2f),
                                border = if (outlineOnly) BorderStroke(1.dp, PrimaryPurple) else null,
                                modifier = Modifier.testTag("setup_allow_all_button")
                            ) {
                                Text(
                                    text = "Allow all",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PrimaryPurple,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    SetupPermissionRow(
                        icon = Icons.Filled.CameraAlt,
                        accent = PrimaryPurple,
                        title = "Camera",
                        subtitle = "Scan QR & receipt photos",
                        granted = camGranted,
                        onClick = { if (!camGranted) singlePermissionLauncher.launch(Manifest.permission.CAMERA) }
                    )
                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.22f))
                    SetupPermissionRow(
                        icon = Icons.Filled.Mic,
                        accent = SecondaryBlue,
                        title = "Microphone",
                        subtitle = "Voice notes & transcribe",
                        granted = micGranted,
                        onClick = { if (!micGranted) singlePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                    )
                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.22f))
                    SetupPermissionRow(
                        icon = Icons.Filled.Contacts,
                        accent = GreenSettled,
                        title = "Contacts",
                        subtitle = "Match saved names on QR",
                        granted = contactsGranted,
                        onClick = { if (!contactsGranted) singlePermissionLauncher.launch(Manifest.permission.READ_CONTACTS) }
                    )
                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.22f))
                    SetupPermissionRow(
                        icon = Icons.Filled.LocationOn,
                        accent = AmberOwed,
                        title = "Location",
                        subtitle = "Lock place & coordinates",
                        granted = locationGranted,
                        onClick = {
                            if (!locationGranted) {
                                multiPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }

        // Sticky Start Button
        val startInteraction = remember { MutableInteractionSource() }
        val startInk = if (outlineOnly) GreenSettled else PureBlack
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(amoledCanvas())
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .navigationBarsPadding()
        ) {
            Button(
                onClick = { viewModel.completeSetup(name, upiId, selectedApp) },
                shape = RoundedCornerShape(24.dp),
                border = amoledBorder(GreenSettled),
                colors = ButtonDefaults.buttonColors(
                    containerColor = amoledSurface(GreenSettled),
                    contentColor = startInk
                ),
                contentPadding = PaddingValues(horizontal = 28.dp),
                interactionSource = startInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .m3PressScale(startInteraction, scaleDown = 0.96f)
                    .testTag("setup_start_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Start",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                        color = startInk,
                        fontWeight = FontWeight.Black
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Start",
                        tint = startInk,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupInputRow(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceContainerHigh)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = OnSurface,
                fontWeight = FontWeight.Bold
            ),
            cursorBrush = SolidColor(PrimaryPurple),
            singleLine = true,
            modifier = Modifier
                .weight(1f)
                .testTag(testTag),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(placeholder, color = OnSurfaceVariant.copy(alpha = 0.55f))
                }
                inner()
            }
        )
    }
}

@Composable
private fun SetupPermissionRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    val outlineOnly = LocalOutlineMode.current
    val badgeColor = if (granted) GreenSettled else accent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = !granted, onClick = onClick)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (outlineOnly) TrueBlack else accent.copy(alpha = 0.16f))
                    .then(
                        if (outlineOnly) Modifier.border(1.dp, accent.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                        else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = OnSurface, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
            }
        }

        Surface(
            shape = CircleShape,
            color = if (outlineOnly) TrueBlack else badgeColor.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, badgeColor.copy(alpha = if (outlineOnly) 0.9f else 0.4f)),
            onClick = onClick,
            enabled = !granted
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                if (granted) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = "Allowed",
                        tint = badgeColor,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = if (granted) "Allowed" else "Allow",
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
