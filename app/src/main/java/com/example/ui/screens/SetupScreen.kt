package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.m3PressScale
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.ErrorColor
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.LocalOutlineMode
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OrangePayment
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
import com.example.ui.viewmodel.PayDexViewModel
import com.example.util.BiometricLockHelper
import com.example.util.UpiAppStatus
import com.example.util.UpiAppsHelper
import kotlinx.coroutines.launch

private const val SETUP_PAGE_COUNT = 5

private val SetupBarcodeWeights = listOf(
    1.5f, 3f, 1f, 2f, 4f, 1f, 1.5f, 3f, 1f, 2.5f, 1f, 3.5f, 1.5f, 1f, 2f, 4f, 1f, 2f
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val settings by viewModel.appSettings.collectAsStateWithLifecycle()
    val driveSyncState by viewModel.driveSyncState.collectAsStateWithLifecycle()
    val driveFoundProfiles by viewModel.driveFoundProfiles.collectAsStateWithLifecycle()
    val showDriveFoundDialog by viewModel.showDriveFoundProfilesDialog.collectAsStateWithLifecycle()
    val outlineOnly = LocalOutlineMode.current
    val scope = rememberCoroutineScope()

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { SETUP_PAGE_COUNT })

    LaunchedEffect(Unit) {
        viewModel.refreshSavedAccounts()
    }

    // Simple offline profile book state (NO login / password / email / username!)
    var name by remember(profile.name) {
        mutableStateOf(profile.name.ifBlank { "Personal" })
    }
    var phone by remember(profile.phone) { mutableStateOf(profile.phone) }
    var upiId by remember(profile.upiId) { mutableStateOf(profile.upiId) }
    var optionalPin by remember { mutableStateOf("") }
    var enableBiometric by remember { mutableStateOf(false) }
    var inlineError by remember { mutableStateOf<String?>(null) }

    // Preferences state
    var selectedApp by remember(profile.defaultApp) { mutableStateOf(profile.defaultApp) }
    var selectedAppPackage by remember(profile.defaultAppPackage) { mutableStateOf(profile.defaultAppPackage) }
    var pureBlackChoice by remember(settings.amoledMode) { mutableStateOf(settings.amoledMode) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var showReplaceConfirm by remember { mutableStateOf(false) }

    val canUseBiometric = remember(context) { BiometricLockHelper.canUseBiometric(context) }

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
    val grantedCount = listOf(camGranted, micGranted, contactsGranted, locationGranted).count { it }
    val allGranted = grantedCount == 4

    val multiPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { refreshTick++ }

    val singlePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { refreshTick++ }

    val driveLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.data != null || result.resultCode == Activity.RESULT_OK) {
            viewModel.handleDriveAuthResult(context, result.data) { token ->
                viewModel.restoreFromDrive(context, accessToken = token)
            }
        }
    }

    fun triggerDriveRestore() {
        inlineError = null
        viewModel.clearDriveError()
        viewModel.restoreFromDrive(
            context = context,
            onResolution = { sender ->
                driveLauncher.launch(IntentSenderRequest.Builder(sender).build())
            }
        )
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
        if (list.isNotEmpty()) multiPermissionLauncher.launch(list.toTypedArray())
    }

    BackHandler(enabled = pagerState.currentPage > 0) {
        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
    }

    fun handlePrimaryAction() {
        inlineError = null
        when (pagerState.currentPage) {
            0 -> scope.launch { pagerState.animateScrollToPage(1) }
            1 -> {
                if (!viewModel.isValidIndianPhone(phone)) {
                    inlineError = "Enter a valid 10-digit Indian phone number"
                    return
                }
                if (name.isBlank()) name = "Personal"
                scope.launch { pagerState.animateScrollToPage(2) }
            }
            2 -> scope.launch { pagerState.animateScrollToPage(3) }
            3 -> {
                if (optionalPin.isNotEmpty() && optionalPin.length < 4) {
                    inlineError = "PIN must be 4 digits (or leave empty)"
                    return
                }
                scope.launch { pagerState.animateScrollToPage(4) }
            }
            4 -> {
                viewModel.updateAmoledMode(pureBlackChoice)
                if (optionalPin.length == 4) {
                    viewModel.enableAppPin(optionalPin)
                }
                if (enableBiometric && canUseBiometric) {
                    viewModel.setBiometricLockEnabled(true)
                }
                viewModel.completeSetup(
                    name = name.ifBlank { "Personal" },
                    upiId = upiId,
                    defaultApp = selectedApp,
                    defaultAppPackage = selectedAppPackage,
                    phone = phone
                )
            }
        }
    }

    val slideAccent by animateColorAsState(
        targetValue = when (pagerState.currentPage) {
            0, 4 -> GreenSettled
            1 -> PrimaryPurple
            2 -> SecondaryBlue
            else -> AmberOwed
        },
        animationSpec = tween(260),
        label = "setup_slide_accent"
    )
    val slideTextAccent by animateColorAsState(
        targetValue = when (pagerState.currentPage) {
            0, 4 -> SoftSageText
            1 -> PrimaryPurple
            2 -> SecondaryBlue
            else -> AmberOwed
        },
        animationSpec = tween(260),
        label = "setup_slide_text_accent"
    )
    val onAccentColor = if (pagerState.currentPage == 1) SurfaceWhite else PureBlack
    val hairlineColor = OutlineVariant.copy(alpha = 0.45f)
    val stepNumberText = (pagerState.currentPage + 1).toString().padStart(2, '0')

    val footerCaption = when {
        !inlineError.isNullOrBlank() -> inlineError.orEmpty()
        pagerState.currentPage == 0 -> "Start new\nNo login or password needed"
        pagerState.currentPage == 1 -> "Next\nPick your UPI app"
        pagerState.currentPage == 2 -> "Next\nDefault: $selectedApp"
        pagerState.currentPage == 3 -> "Next\nLock & permissions optional"
        else -> "Start PayDex\nEverything stays on your phone"
    }

    val selectedAppIcon = remember(installedApps, selectedApp, selectedAppPackage) {
        installedApps.firstOrNull { app ->
            (!selectedAppPackage.isNullOrBlank() && app.packageName == selectedAppPackage) ||
                app.shortName.equals(selectedApp, ignoreCase = true) ||
                app.label.equals(selectedApp, ignoreCase = true)
        }?.icon
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(amoledCanvas())
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // 1. TOP TECHNICAL STRIP
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (pagerState.currentPage > 0) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (outlineOnly) TrueBlack else Color(0xFF1D1D24))
                        .then(
                            if (outlineOnly) Modifier.border(1.dp, slideTextAccent.copy(alpha = 0.8f), CircleShape)
                            else Modifier
                        )
                        .clickable {
                            inlineError = null
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = SurfaceWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(if (outlineOnly) TrueBlack else GreenSettled.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    SetupPixelMark(color = SoftSageText, modifier = Modifier.size(22.dp))
                }
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
            ) {
                val totalWeight = SetupBarcodeWeights.sum() + (SetupBarcodeWeights.size - 1) * 1.6f
                val unit = size.width / totalWeight
                var x = 0f
                SetupBarcodeWeights.forEachIndexed { idx, w ->
                    val barW = (w * unit).coerceAtLeast(1.3f)
                    val barH = if (idx % 4 == 0) size.height else size.height * 0.72f
                    drawRect(
                        color = Color.White.copy(alpha = 0.34f),
                        topLeft = Offset(x, (size.height - barH) / 2f),
                        size = Size(barW, barH)
                    )
                    x += barW + 1.6f * unit
                }
            }

            Surface(
                shape = CircleShape,
                color = if (outlineOnly) TrueBlack else Color(0xFF1D1D24),
                border = BorderStroke(1.dp, slideTextAccent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "$stepNumberText/05",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    ),
                    color = slideTextAccent,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                )
            }
        }

        HorizontalDivider(thickness = 1.dp, color = hairlineColor)

        // 2. LEFT STEP RAIL + RIGHT CONTENT
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            SetupVerticalRail(
                currentPage = pagerState.currentPage,
                pageCount = SETUP_PAGE_COUNT,
                accentColor = slideAccent,
                textAccentColor = slideTextAccent,
                hairlineColor = hairlineColor,
                stepText = stepNumberText,
                modifier = Modifier
                    .width(72.dp)
                    .fillMaxHeight()
            )

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(1.dp)
                    .background(hairlineColor)
            )

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = false,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) { page ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (page) {
                        // SLIDE 0: CLEAN WELCOME — TWO CHOICES: START NEW OR RESTORE FROM DRIVE
                        0 -> {
                            // Green hero filled with crisp multi-color icons (NO tilted coin poles!)
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 20.dp,
                                    topEnd = 38.dp,
                                    bottomStart = 34.dp,
                                    bottomEnd = 20.dp
                                ),
                                color = amoledSurface(GreenSettled),
                                border = amoledBorder(SoftSageText),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (!outlineOnly) {
                                        Canvas(modifier = Modifier.matchParentSize()) {
                                            drawSetupSwirl(PureBlack.copy(alpha = 0.1f))
                                        }
                                    }
                                    val heroInk = if (outlineOnly) SurfaceWhite else PureBlack
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 22.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Text(
                                            text = "PAYDEX",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                letterSpacing = 2.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = heroInk.copy(alpha = 0.72f)
                                        )

                                        Text(
                                            text = "Money,\nsimple &\noffline.",
                                            style = MaterialTheme.typography.displaySmall.copy(
                                                fontSize = 33.sp,
                                                lineHeight = 35.sp,
                                                letterSpacing = (-1).sp,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = heroInk
                                        )

                                        // Crisp multi-color icon cluster
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                HeroIconBadge(Icons.Filled.CurrencyRupee, PureBlack, SurfaceWhite)
                                                HeroIconBadge(Icons.AutoMirrored.Filled.ReceiptLong, PrimaryPurple, SurfaceWhite)
                                                HeroIconBadge(Icons.AutoMirrored.Filled.CallSplit, Color(0xFFF2541B), SurfaceWhite)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                HeroIconBadge(Icons.Filled.QrCode2, SecondaryBlue, SurfaceWhite)
                                                HeroIconBadge(Icons.Filled.AccountBalanceWallet, AmberOwed, PureBlack)
                                                HeroIconBadge(Icons.Filled.CloudDone, PureBlack, GreenSettled)
                                            }
                                        }
                                    }
                                }
                            }

                            // Primary Choice 1: Start new
                            Surface(
                                onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                                shape = RoundedCornerShape(22.dp),
                                color = PrimaryPurple,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .testTag("setup_start_new_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 18.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Start new",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SurfaceWhite,
                                        fontWeight = FontWeight.Black
                                    )
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(22.dp))
                                }
                            }

                            // Primary Choice 2: Restore from Google Drive
                            Surface(
                                onClick = { triggerDriveRestore() },
                                enabled = !driveSyncState.isBusy,
                                shape = RoundedCornerShape(22.dp),
                                color = SecondaryBlue,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp)
                                    .testTag("setup_restore_drive_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 18.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (driveSyncState.isBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = PureBlack
                                            )
                                        } else {
                                            Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = PureBlack, modifier = Modifier.size(20.dp))
                                        }
                                        Text(
                                            text = if (driveSyncState.isBusy) "Checking Drive..." else "Restore from Google Drive",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = PureBlack,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = PureBlack, modifier = Modifier.size(20.dp))
                                }
                            }

                            if (!driveSyncState.lastError.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(ErrorColor.copy(alpha = 0.14f))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = driveSyncState.lastError.orEmpty(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ErrorColor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { viewModel.clearDriveError() },
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = ErrorColor, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }

                        // SLIDE 1: YOUR BOOK (Name + optional 10-digit Indian phone + optional UPI ID)
                        1 -> {
                            SetupHeading(
                                eyebrow = "YOUR BOOK",
                                title = "Name your\nprofile",
                                accent = PrimaryPurple
                            )

                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = if (outlineOnly) TrueBlack else SurfaceContainer,
                                border = if (outlineOnly) BorderStroke(1.dp, OutlineVariant) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    SetupInputBox(
                                        icon = Icons.Filled.Person,
                                        iconTint = PrimaryPurple,
                                        value = name,
                                        onValueChange = {
                                            name = it
                                            inlineError = null
                                        },
                                        placeholder = "Profile name (e.g. Personal)",
                                        testTag = "setup_name_input"
                                    )

                                    SetupInputBox(
                                        icon = Icons.Filled.Phone,
                                        iconTint = SecondaryBlue,
                                        value = phone,
                                        onValueChange = {
                                            phone = it
                                            inlineError = null
                                        },
                                        placeholder = "Phone (optional, 10 digits)",
                                        keyboardType = KeyboardType.Phone,
                                        isError = phone.isNotBlank() && !viewModel.isValidIndianPhone(phone),
                                        testTag = "setup_phone_input"
                                    )

                                    SetupInputBox(
                                        icon = Icons.Filled.AccountBalanceWallet,
                                        iconTint = SoftSageText,
                                        value = upiId,
                                        onValueChange = { upiId = it },
                                        placeholder = "UPI ID (optional)",
                                        testTag = "setup_upi_input"
                                    )
                                }
                            }

                            Text(
                                text = "Saved offline on this phone. You can add more books or connect Google Drive anytime in Settings.",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnSurfaceVariant
                            )
                        }

                        // SLIDE 2: DEFAULT UPI APP (Real icons + packageName)
                        2 -> {
                            val activeCount = installedApps.count { it.status == UpiAppStatus.UPI_READY }
                            val disabledCount = installedApps.count { it.status == UpiAppStatus.UPI_DISABLED }
                            SetupHeading(
                                eyebrow = "${installedApps.size} APPS · $activeCount READY",
                                title = "Pick your\nUPI app",
                                accent = SecondaryBlue
                            )

                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = amoledSurface(SecondaryBlue),
                                border = amoledBorder(SecondaryBlue),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (!outlineOnly) {
                                        Canvas(modifier = Modifier.matchParentSize()) {
                                            drawSetupWaves(Color.White.copy(alpha = 0.2f))
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(Color.White.copy(alpha = 0.22f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selectedAppIcon != null) {
                                                Image(
                                                    bitmap = selectedAppIcon,
                                                    contentDescription = selectedApp,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clip(RoundedCornerShape(14.dp))
                                                )
                                            } else {
                                                Icon(Icons.Filled.Payments, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(22.dp))
                                            }
                                        }
                                        Column {
                                            Text("DEFAULT METHOD", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f), fontWeight = FontWeight.Bold)
                                            Text(selectedApp, style = MaterialTheme.typography.titleLarge, color = SurfaceWhite, fontWeight = FontWeight.Black)
                                        }
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = if (outlineOnly) TrueBlack else SurfaceContainer,
                                border = if (outlineOnly) BorderStroke(1.dp, OutlineVariant) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        maxItemsInEachRow = 3,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        SetupAppIconTile(
                                            label = "Cash",
                                            selected = selectedApp.equals("Cash", ignoreCase = true) && selectedAppPackage.isNullOrBlank(),
                                            icon = null,
                                            isCash = true,
                                            badgeText = null,
                                            badgeColor = GreenSettled,
                                            outlineOnly = outlineOnly,
                                            onClick = {
                                                selectedApp = "Cash"
                                                selectedAppPackage = null
                                            }
                                        )

                                        installedApps.forEach { app ->
                                            val isSel = if (!selectedAppPackage.isNullOrBlank()) {
                                                selectedAppPackage == app.packageName
                                            } else {
                                                selectedApp.equals(app.shortName, ignoreCase = true) ||
                                                    selectedApp.equals(app.label, ignoreCase = true)
                                            }
                                            val badge = when (app.status) {
                                                UpiAppStatus.UPI_READY -> null
                                                UpiAppStatus.UPI_DISABLED -> "Off" to AmberOwed
                                                UpiAppStatus.WALLET_ONLY -> "Tap" to SecondaryBlue
                                            }
                                            SetupAppIconTile(
                                                label = app.shortName,
                                                selected = isSel,
                                                icon = app.icon,
                                                isCash = false,
                                                badgeText = badge?.first,
                                                badgeColor = badge?.second ?: GreenSettled,
                                                outlineOnly = outlineOnly,
                                                onClick = {
                                                    selectedApp = app.shortName
                                                    selectedAppPackage = app.packageName
                                                }
                                            )
                                        }
                                    }

                                    if (disabledCount > 0) {
                                        HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))
                                        Text(
                                            text = "\"Off\" apps fall back to the UPI chooser.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberOwed
                                        )
                                    }
                                }
                            }
                        }

                        // SLIDE 3: OPTIONAL LOCK (PIN/FINGERPRINT) + PERMISSIONS
                        3 -> {
                            SetupHeading(
                                eyebrow = "ALL OPTIONAL",
                                title = "Lock &\naccess",
                                accent = AmberOwed
                            )

                            // Optional App Lock Card (skippable!)
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = if (outlineOnly) TrueBlack else SurfaceContainer,
                                border = if (outlineOnly) BorderStroke(1.dp, OutlineVariant) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Filled.Lock, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(18.dp))
                                        Text("App Lock (optional)", style = MaterialTheme.typography.titleSmall, color = OnSurface, fontWeight = FontWeight.Bold)
                                    }

                                    SetupInputBox(
                                        icon = Icons.Filled.Lock,
                                        iconTint = PrimaryPurple,
                                        value = optionalPin,
                                        onValueChange = {
                                            if (it.length <= 4 && it.all(Char::isDigit)) {
                                                optionalPin = it
                                                inlineError = null
                                            }
                                        },
                                        placeholder = "Set 4-digit PIN (or skip)",
                                        keyboardType = KeyboardType.NumberPassword,
                                        isPassword = true,
                                        testTag = "setup_pin_input"
                                    )

                                    if (canUseBiometric) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { enableBiometric = !enableBiometric }
                                                .padding(top = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = SecondaryBlue, modifier = Modifier.size(20.dp))
                                                Text("Fingerprint unlock", style = MaterialTheme.typography.bodyMedium, color = OnSurface)
                                            }
                                            Switch(
                                                checked = enableBiometric,
                                                onCheckedChange = { enableBiometric = it },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = SurfaceWhite,
                                                    checkedTrackColor = SecondaryBlue,
                                                    checkedBorderColor = SecondaryBlue
                                                )
                                            )
                                        }
                                    }
                                }
                            }

                            // Permissions Card with solid filled buttons
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = if (outlineOnly) TrueBlack else SurfaceContainer,
                                border = if (outlineOnly) BorderStroke(1.dp, OutlineVariant) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Permissions ($grantedCount/4)", style = MaterialTheme.typography.titleSmall, color = OnSurface, fontWeight = FontWeight.Bold)
                                        if (!allGranted) {
                                            Surface(
                                                onClick = { requestAllPermissions() },
                                                shape = CircleShape,
                                                color = AmberOwed,
                                                modifier = Modifier.testTag("setup_allow_all_button")
                                            ) {
                                                Text(
                                                    text = "Allow all",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = PureBlack,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }

                                    SetupPermRow(Icons.Filled.CameraAlt, PrimaryPurple, SurfaceWhite, "Camera", "Scan QR & receipts", camGranted) {
                                        if (!camGranted) singlePermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))
                                    SetupPermRow(Icons.Filled.Mic, SecondaryBlue, PureBlack, "Mic", "Voice notes", micGranted) {
                                        if (!micGranted) singlePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))
                                    SetupPermRow(Icons.Filled.Contacts, OrangePayment, SurfaceWhite, "Contacts", "Name QR scans", contactsGranted) {
                                        if (!contactsGranted) singlePermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                    }
                                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))
                                    SetupPermRow(Icons.Filled.LocationOn, AmberOwed, PureBlack, "Location", "Tag places", locationGranted) {
                                        if (!locationGranted) {
                                            multiPermissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // SLIDE 4: READY SUMMARY
                        4 -> {
                            SetupHeading(
                                eyebrow = "READY TO GO",
                                title = "All set",
                                accent = SoftSageText
                            )

                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = if (outlineOnly) TrueBlack else SurfaceContainer,
                                border = if (outlineOnly) BorderStroke(1.dp, OutlineVariant) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    SetupSummaryRow("Profile", name.ifBlank { "Personal" }, PrimaryPurple)
                                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))
                                    SetupSummaryRow("Phone", phone.ifBlank { "Optional" }, SecondaryBlue)
                                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(AmberOwed))
                                            Text("Default app", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                            if (selectedAppIcon != null) {
                                                Image(
                                                    bitmap = selectedAppIcon,
                                                    contentDescription = selectedApp,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                )
                                            }
                                            Text(selectedApp, style = MaterialTheme.typography.titleSmall, color = OnSurface, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))
                                    SetupSummaryRow(
                                        "App Lock",
                                        when {
                                            optionalPin.length == 4 && enableBiometric -> "PIN + Fingerprint"
                                            optionalPin.length == 4 -> "PIN enabled"
                                            enableBiometric -> "Fingerprint"
                                            else -> "Off"
                                        },
                                        PrimaryPurple
                                    )
                                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))
                                    SetupSummaryRow("Permissions", "$grantedCount / 4", SoftSageText)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = if (outlineOnly) TrueBlack else SurfaceContainer,
                                border = if (outlineOnly) BorderStroke(1.dp, OutlineVariant) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { pureBlackChoice = !pureBlackChoice }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Icon(Icons.Filled.Contrast, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(20.dp))
                                        Column {
                                            Text("Pure Black", style = MaterialTheme.typography.titleSmall, color = OnSurface, fontWeight = FontWeight.Bold)
                                            Text("True #000000 canvas", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
                                        }
                                    }
                                    Switch(
                                        checked = pureBlackChoice,
                                        onCheckedChange = { pureBlackChoice = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = SurfaceWhite,
                                            checkedTrackColor = PrimaryPurple,
                                            checkedBorderColor = PrimaryPurple
                                        )
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }

        HorizontalDivider(thickness = 1.dp, color = hairlineColor)

        // 3. BOTTOM FOOTER STRIP
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SetupPixelMark(
                    color = if (!inlineError.isNullOrBlank()) ErrorColor else slideTextAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = footerCaption,
                    style = MaterialTheme.typography.labelLarge.copy(
                        lineHeight = 18.sp,
                        fontWeight = if (!inlineError.isNullOrBlank()) FontWeight.ExtraBold else FontWeight.SemiBold
                    ),
                    color = if (!inlineError.isNullOrBlank()) ErrorColor else OnSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val ctaInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .width(102.dp)
                    .height(60.dp)
                    .m3PressScale(ctaInteraction, scaleDown = 0.92f)
                    .clickable(
                        interactionSource = ctaInteraction,
                        indication = null,
                        onClick = { handlePrimaryAction() }
                    )
                    .testTag(if (pagerState.currentPage == 4) "setup_start_button" else "setup_next_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .offset(x = (-18).dp)
                        .size(56.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, slideTextAccent.copy(alpha = 0.85f), CircleShape)
                )
                Box(
                    modifier = Modifier
                        .offset(x = 18.dp)
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(if (outlineOnly) TrueBlack else slideAccent)
                        .then(
                            if (outlineOnly) Modifier.border(1.5.dp, slideTextAccent, CircleShape)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (pagerState.currentPage == 4) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = if (pagerState.currentPage == 4) "Start" else "Next",
                        tint = if (outlineOnly) slideTextAccent else onAccentColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }

    // Drive Found Profiles dialog (works right from Welcome Restore!)
    if (showDriveFoundDialog && driveFoundProfiles.isNotEmpty()) {
        val names = driveFoundProfiles.joinToString(", ") { "${it.name} (${it.entryCount})" }
        AlertDialog(
            onDismissRequest = { viewModel.leaveDriveProfilesInBackup() },
            containerColor = SurfaceContainer,
            title = {
                Text(
                    text = "${driveFoundProfiles.size} ${if (driveFoundProfiles.size == 1) "profile" else "profiles"} found",
                    color = OnSurface,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "$names found in your Google Drive backup.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )
                    Surface(
                        onClick = { viewModel.restoreDriveProfilesKeepAlongside(context) },
                        shape = CircleShape,
                        color = PrimaryPurple,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Keep mine and restore both",
                            style = MaterialTheme.typography.labelLarge,
                            color = SurfaceWhite,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                    Surface(
                        onClick = { showReplaceConfirm = true },
                        shape = CircleShape,
                        color = AmberOwed,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Delete mine and load these",
                            style = MaterialTheme.typography.labelLarge,
                            color = PureBlack,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.leaveDriveProfilesInBackup() }) {
                    Text("Leave in backup", color = OnSurfaceVariant)
                }
            }
        )
    }

    if (showReplaceConfirm) {
        AlertDialog(
            onDismissRequest = { showReplaceConfirm = false },
            containerColor = SurfaceContainer,
            title = { Text("Replace phone data?", color = OnSurface, fontWeight = FontWeight.Bold) },
            text = { Text("This deletes any entries currently on this phone and loads the profiles from Google Drive.", color = OnSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = {
                    showReplaceConfirm = false
                    viewModel.restoreDriveProfilesReplaceLocal(context)
                }) {
                    Text("Replace", color = ErrorColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReplaceConfirm = false }) {
                    Text("Cancel", color = OnSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun HeroIconBadge(
    icon: ImageVector,
    bgColor: Color,
    iconTint: Color
) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(23.dp))
    }
}

@Composable
private fun SetupVerticalRail(
    currentPage: Int,
    pageCount: Int,
    accentColor: Color,
    textAccentColor: Color,
    hairlineColor: Color,
    stepText: String,
    modifier: Modifier = Modifier
) {
    val progress by animateFloatAsState(
        targetValue = (currentPage + 1).toFloat() / pageCount.toFloat(),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "setup_rail_progress"
    )
    val slideFraction by animateFloatAsState(
        targetValue = currentPage.toFloat() / (pageCount - 1).coerceAtLeast(1).toFloat(),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
        label = "setup_rail_dot"
    )

    Column(
        modifier = modifier.padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .width(46.dp)
                .weight(1f)
                .clip(CircleShape)
                .background(Color(0xFF141418))
                .border(1.dp, hairlineColor, CircleShape)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            val dotSize = 30.dp
            val topPieSize = 30.dp
            val trackInnerHeight = (maxHeight - topPieSize - dotSize - 10.dp).coerceAtLeast(0.dp)
            val dotOffsetY = topPieSize + 10.dp + (trackInnerHeight * slideFraction)

            Canvas(modifier = Modifier.fillMaxSize()) {
                val centerX = size.width / 2f
                val startY = topPieSize.toPx() + 6.dp.toPx()
                val endY = size.height - 6.dp.toPx()
                if (endY > startY) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.34f),
                        start = Offset(centerX, startY),
                        end = Offset(centerX, endY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f),
                        cap = StrokeCap.Round
                    )
                }
            }

            Canvas(modifier = Modifier.size(topPieSize)) {
                val pad = 1.dp.toPx()
                val ovalSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = true,
                    topLeft = Offset(pad, pad),
                    size = ovalSize
                )
                drawCircle(
                    color = textAccentColor.copy(alpha = 0.85f),
                    radius = ovalSize.minDimension / 2f,
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            Box(
                modifier = Modifier
                    .offset(y = dotOffsetY)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stepText,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-1.5).sp,
                fontFamily = FontFamily.Monospace
            ),
            color = textAccentColor
        )
    }
}

@Composable
private fun SetupPixelMark(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cell = size.minDimension / 3f
        for (r in 0..2) {
            for (c in 0..2) {
                if ((r + c) % 2 == 0) {
                    drawRect(
                        color = color,
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell, cell)
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupHeading(eyebrow: String, title: String, accent: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = eyebrow,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.Bold
            ),
            color = accent
        )
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = 31.sp,
                lineHeight = 33.sp,
                letterSpacing = (-1).sp,
                fontWeight = FontWeight.Black
            ),
            color = SurfaceWhite
        )
    }
}

@Composable
private fun SetupInputBox(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    isError: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceContainerHigh)
            .then(
                if (isError) Modifier.border(1.2.dp, ErrorColor, RoundedCornerShape(16.dp))
                else Modifier
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (isError) ErrorColor else iconTint, modifier = Modifier.size(20.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface, fontWeight = FontWeight.SemiBold),
            cursorBrush = SolidColor(PrimaryPurple),
            singleLine = true,
            modifier = Modifier
                .weight(1f)
                .testTag(testTag),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant.copy(alpha = 0.55f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                inner()
            }
        )
    }
}

@Composable
private fun SetupAppIconTile(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.ImageBitmap?,
    isCash: Boolean,
    badgeText: String?,
    badgeColor: Color,
    outlineOnly: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.width(68.dp)
    ) {
        Box(modifier = Modifier.size(58.dp)) {
            Surface(
                onClick = onClick,
                shape = RoundedCornerShape(16.dp),
                color = when {
                    isCash && outlineOnly -> TrueBlack
                    isCash -> SurfaceWhite
                    else -> SurfaceContainerHigh
                },
                border = BorderStroke(
                    width = if (selected) 2.5.dp else if (isCash && outlineOnly) 1.dp else 0.dp,
                    color = when {
                        selected -> SecondaryBlue
                        isCash && outlineOnly -> SoftSageText
                        else -> Color.Transparent
                    }
                ),
                modifier = Modifier
                    .size(54.dp)
                    .align(Alignment.BottomCenter)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    when {
                        icon != null -> Image(
                            bitmap = icon,
                            contentDescription = label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        isCash -> Icon(Icons.Filled.Payments, contentDescription = "Cash", tint = if (outlineOnly) SoftSageText else PureBlack, modifier = Modifier.size(26.dp))
                        else -> Text(label.take(4), style = MaterialTheme.typography.labelSmall, color = OnSurface, fontWeight = FontWeight.Black)
                    }
                }
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(GreenSettled)
                        .border(2.dp, amoledCanvas(), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = PureBlack, modifier = Modifier.size(12.dp))
                }
            } else if (badgeText != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(badgeColor)
                        .border(1.5.dp, amoledCanvas(), CircleShape)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(badgeText, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 9.sp), color = PureBlack, fontWeight = FontWeight.Black)
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) SecondaryBlue else OnSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 68.dp)
        )
    }
}

@Composable
private fun SetupPermRow(
    icon: ImageVector,
    accent: Color,
    buttonTextColor: Color,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !granted, onClick = onClick)
            .padding(vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = OnSurface, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
            }
        }

        Surface(
            onClick = onClick,
            enabled = !granted,
            shape = CircleShape,
            color = if (granted) GreenSettled else accent
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                if (granted) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = PureBlack, modifier = Modifier.size(13.dp))
                }
                Text(
                    text = if (granted) "Allowed" else "Allow",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (granted) PureBlack else buttonTextColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SetupSummaryRow(label: String, value: String, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accent))
            Text(label, style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
        }
        Text(value, style = MaterialTheme.typography.titleSmall, color = OnSurface, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun DrawScope.drawSetupSwirl(color: Color) {
    val cx = size.width * 0.92f
    val cy = size.height * 0.12f
    val baseR = size.minDimension * 0.2f
    val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
    for (i in 0..4) {
        val r = baseR + i * 11.dp.toPx()
        drawCircle(
            color = color.copy(alpha = (color.alpha * (1f - i * 0.16f)).coerceAtLeast(0.04f)),
            radius = r,
            center = Offset(cx, cy),
            style = stroke
        )
    }
}

private fun DrawScope.drawSetupWaves(color: Color) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
    for (i in 0..3) {
        val yBase = h * (0.22f + i * 0.18f)
        val amp = 8.dp.toPx()
        val path = Path().apply {
            moveTo(w * 0.42f, yBase + amp * 0.35f)
            cubicTo(
                w * 0.62f, yBase - amp,
                w * 0.80f, yBase + amp,
                w * 1.05f, yBase - amp * 0.4f
            )
        }
        drawPath(
            path = path,
            color = color.copy(alpha = (color.alpha * (1f - i * 0.15f)).coerceAtLeast(0.05f)),
            style = stroke
        )
    }
}
