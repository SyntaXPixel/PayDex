package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.repository.LocalAccount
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
import com.example.util.UpiAppStatus
import com.example.util.UpiAppsHelper
import kotlinx.coroutines.launch

private const val SETUP_PAGE_COUNT = 5

private enum class SetupDriveAction {
    CONNECT,
    RESTORE
}

private val BarcodeWeights = listOf(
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
    val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
    val savedAccounts by viewModel.savedAccounts.collectAsStateWithLifecycle()
    val driveSyncState by viewModel.driveSyncState.collectAsStateWithLifecycle()
    val startAtLogin by viewModel.setupStartAtLogin.collectAsStateWithLifecycle()
    val outlineOnly = LocalOutlineMode.current
    val scope = rememberCoroutineScope()

    val initialPage = if (startAtLogin) 1 else 0
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { SETUP_PAGE_COUNT })

    LaunchedEffect(Unit) {
        viewModel.refreshSavedAccounts()
    }

    // Account state
    var isSignInTab by remember(startAtLogin, savedAccounts.size) {
        mutableStateOf(startAtLogin && savedAccounts.isNotEmpty())
    }
    var name by remember(profile.name, activeAccount?.id) {
        mutableStateOf(activeAccount?.displayName ?: profile.name)
    }
    var accountIdInput by remember(activeAccount?.id) {
        mutableStateOf(activeAccount?.identifier ?: "")
    }
    var upiId by remember(profile.upiId, activeAccount?.id) {
        mutableStateOf(activeAccount?.upiId ?: profile.upiId)
    }
    var pinInput by remember { mutableStateOf("") }
    var signInIdentifier by remember { mutableStateOf("") }
    var signInPin by remember { mutableStateOf("") }
    var selectedSavedAccount by remember { mutableStateOf<LocalAccount?>(null) }
    var authError by remember { mutableStateOf<String?>(null) }

    // Preferences state
    var selectedApp by remember(profile.defaultApp) { mutableStateOf(profile.defaultApp) }
    var selectedAppPackage by remember(profile.defaultAppPackage) { mutableStateOf(profile.defaultAppPackage) }
    var pureBlackChoice by remember(settings.amoledMode) { mutableStateOf(settings.amoledMode) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var pendingDriveAction by remember { mutableStateOf<SetupDriveAction?>(null) }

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
        val action = pendingDriveAction
        pendingDriveAction = null
        // Forward result.data even when resultCode != RESULT_OK so GMS errors display cleanly
        if (result.data != null || result.resultCode == Activity.RESULT_OK) {
            viewModel.handleDriveAuthResult(context, result.data) { token ->
                if (action == SetupDriveAction.RESTORE) {
                    viewModel.restoreFromDrive(context, accessToken = token)
                }
            }
        }
    }

    fun triggerDriveConnect() {
        authError = null
        viewModel.clearDriveError()
        pendingDriveAction = SetupDriveAction.CONNECT
        viewModel.authorizeGoogleDrive(
            context = context,
            onResolution = { sender ->
                driveLauncher.launch(IntentSenderRequest.Builder(sender).build())
            },
            onAuthorized = { pendingDriveAction = null }
        )
    }

    fun triggerDriveRestore() {
        authError = null
        viewModel.clearDriveError()
        pendingDriveAction = SetupDriveAction.RESTORE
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

    fun hasValidProfile(): Boolean =
        activeAccount != null || (name.isNotBlank() && accountIdInput.isNotBlank())

    BackHandler(enabled = pagerState.currentPage > 0) {
        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
    }

    fun handlePrimaryAction() {
        authError = null
        when (pagerState.currentPage) {
            0 -> scope.launch { pagerState.animateScrollToPage(1) }
            1 -> {
                if (isSignInTab) {
                    val targetId = selectedSavedAccount?.identifier ?: signInIdentifier.trim()
                    if (targetId.isBlank()) {
                        authError = "Pick an account, enter ID, or restore Drive"
                        return
                    }
                    viewModel.signInAndRestoreAccount(
                        identifier = targetId,
                        pin = signInPin,
                        onError = { msg -> authError = msg }
                    )
                } else {
                    if (activeAccount != null) {
                        scope.launch { pagerState.animateScrollToPage(2) }
                    } else if (name.isBlank()) {
                        authError = "Enter your name to continue"
                    } else if (accountIdInput.isBlank()) {
                        authError = "Enter phone, email, or username"
                    } else if (pinInput.isNotEmpty() && pinInput.length < 4) {
                        authError = "PIN must be at least 4 digits"
                    } else {
                        scope.launch { pagerState.animateScrollToPage(2) }
                    }
                }
            }
            2 -> scope.launch { pagerState.animateScrollToPage(3) }
            3 -> scope.launch { pagerState.animateScrollToPage(4) }
            4 -> {
                if (!hasValidProfile()) {
                    authError = "Create a profile or sign in first"
                    scope.launch { pagerState.animateScrollToPage(1) }
                    return
                }
                if (activeAccount != null) {
                    viewModel.updateAmoledMode(pureBlackChoice)
                    viewModel.completeSetup(
                        name = name.ifBlank { activeAccount!!.displayName },
                        upiId = upiId,
                        defaultApp = selectedApp,
                        defaultAppPackage = selectedAppPackage
                    )
                } else {
                    viewModel.createAccountAndCompleteSetup(
                        name = name,
                        identifier = accountIdInput,
                        upiId = upiId,
                        defaultApp = selectedApp,
                        pin = pinInput,
                        amoledMode = pureBlackChoice,
                        defaultAppPackage = selectedAppPackage,
                        onError = { msg ->
                            authError = msg
                            scope.launch { pagerState.animateScrollToPage(1) }
                        }
                    )
                }
            }
        }
    }

    // One accent per slide on PayDex's dark M3-bento canvas (zero neon green text on black)
    val slideAccent by animateColorAsState(
        targetValue = when (pagerState.currentPage) {
            0, 4 -> GreenSettled
            1 -> PrimaryPurple
            2 -> SecondaryBlue
            else -> AmberOwed
        },
        animationSpec = tween(260),
        label = "slide_accent"
    )
    val slideTextAccent by animateColorAsState(
        targetValue = when (pagerState.currentPage) {
            0, 4 -> SoftSageText
            1 -> PrimaryPurple
            2 -> SecondaryBlue
            else -> AmberOwed
        },
        animationSpec = tween(260),
        label = "slide_text_accent"
    )
    val onAccentColor = if (pagerState.currentPage == 1) SurfaceWhite else PureBlack
    val hairlineColor = OutlineVariant.copy(alpha = 0.45f)

    val footerCaption = when {
        !authError.isNullOrBlank() -> authError.orEmpty()
        pagerState.currentPage == 0 -> "Get started\nTrack offline, split fast"
        pagerState.currentPage == 1 && isSignInTab -> "Sign in\nRestore local or Drive data"
        pagerState.currentPage == 1 -> "Continue\nProfile required to save"
        pagerState.currentPage == 2 -> "Next\nDefault: $selectedApp"
        pagerState.currentPage == 3 -> "Next\n$grantedCount of 4 permissions on"
        else -> "Start PayDex\nEverything stays private"
    }

    val stepNumberText = (pagerState.currentPage + 1).toString().padStart(2, '0')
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
        // 1. TOP TECHNICAL STRIP — generous spacing below status bar/cutout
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
                            authError = null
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
                        .background(if (outlineOnly) TrueBlack else GreenSettled.copy(alpha = 0.16f))
                        .then(
                            if (outlineOnly) Modifier.border(1.dp, SoftSageText.copy(alpha = 0.75f), RoundedCornerShape(15.dp))
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    PixelCheckerMark(
                        color = SoftSageText,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Editorial barcode stripe motif
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
            ) {
                val totalWeight = BarcodeWeights.sum() + (BarcodeWeights.size - 1) * 1.6f
                val unit = size.width / totalWeight
                var x = 0f
                BarcodeWeights.forEachIndexed { idx, w ->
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

        // 2. MIDDLE ASYMMETRIC 2-COLUMN SPLIT (Vertical Rail + Multi-color Dark M3 Bento Content)
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // LEFT VERTICAL RAIL (Pie sector + dotted line + spring-sliding dot + bold numeral)
            DarkPosterLeftRail(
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

            // RIGHT MAIN CONTENT AREA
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
                        // SLIDE 0: WELCOME (Green hero + tilted ₹ coins + multi-color feature tiles + Drive banner)
                        0 -> {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 20.dp,
                                    topEnd = 36.dp,
                                    bottomStart = 32.dp,
                                    bottomEnd = 20.dp
                                ),
                                color = amoledSurface(GreenSettled),
                                border = amoledBorder(SoftSageText),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (!outlineOnly) {
                                        Canvas(modifier = Modifier.matchParentSize()) {
                                            drawHybridTopRightSwirl(PureBlack.copy(alpha = 0.12f))
                                        }
                                    }
                                    val heroInk = if (outlineOnly) SoftSageText else PureBlack
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 20.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                            text = "Equal\nsplits,\nzero stress",
                                            style = MaterialTheme.typography.displaySmall.copy(
                                                fontSize = 31.sp,
                                                lineHeight = 33.sp,
                                                letterSpacing = (-1).sp,
                                                fontWeight = FontWeight.Black
                                            ),
                                            color = if (outlineOnly) SurfaceWhite else PureBlack
                                        )
                                        TiltedRupeeCoinsIllustration(
                                            inkColor = heroInk,
                                            symbolColor = if (outlineOnly) TrueBlack else GreenSettled,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(142.dp)
                                        )
                                    }
                                }
                            }

                            // Multi-color compact bento highlight row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MiniFeatureChip(Icons.Filled.QrCodeScanner, "Scan", SecondaryBlue, Modifier.weight(1f))
                                MiniFeatureChip(Icons.AutoMirrored.Filled.CallSplit, "Split", AmberOwed, Modifier.weight(1f))
                                MiniFeatureChip(Icons.Filled.CloudOff, "Offline", PrimaryPurple, Modifier.weight(1f))
                            }

                            // Returning user / Drive Restore dark card
                            Surface(
                                onClick = {
                                    isSignInTab = true
                                    scope.launch { pagerState.animateScrollToPage(1) }
                                },
                                shape = RoundedCornerShape(22.dp),
                                color = if (outlineOnly) TrueBlack else SurfaceContainer,
                                border = if (outlineOnly) BorderStroke(1.dp, OutlineVariant) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = if (savedAccounts.isNotEmpty()) "Returning user?" else "Have a Drive backup?",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = OnSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (savedAccounts.isNotEmpty()) {
                                                "${savedAccounts.size} saved offline"
                                            } else {
                                                "Restore from Google Drive"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OnSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = SecondaryBlue
                                    ) {
                                        Text(
                                            text = if (savedAccounts.isNotEmpty()) "Sign in" else "Restore",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = PureBlack,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // SLIDE 1: MANDATORY ACCOUNT + GOOGLE DRIVE (Purple accent + Dark Bento Inputs)
                        1 -> {
                            HybridSlideHeading(
                                eyebrow = "REQUIRED PROFILE",
                                title = if (isSignInTab) "Welcome\nback" else "Create\nprofile",
                                accent = PrimaryPurple
                            )

                            // Clean capsule switcher (dark track + white active pill)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CircleShape)
                                    .background(if (outlineOnly) TrueBlack else SurfaceContainer)
                                    .then(
                                        if (outlineOnly) Modifier.border(1.dp, OutlineVariant, CircleShape)
                                        else Modifier
                                    )
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                HybridTabPill(
                                    label = "New user",
                                    selected = !isSignInTab,
                                    onClick = {
                                        authError = null
                                        isSignInTab = false
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                HybridTabPill(
                                    label = "Sign in",
                                    selected = isSignInTab,
                                    onClick = {
                                        authError = null
                                        isSignInTab = true
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            AnimatedContent(
                                targetState = isSignInTab,
                                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                                label = "hybrid_auth_tab"
                            ) { signInMode ->
                                if (!signInMode) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                                HybridInputField(
                                                    icon = Icons.Filled.Person,
                                                    iconTint = PrimaryPurple,
                                                    value = name,
                                                    onValueChange = {
                                                        name = it
                                                        authError = null
                                                    },
                                                    placeholder = "Full name *",
                                                    testTag = "setup_name_input"
                                                )
                                                HybridInputField(
                                                    icon = Icons.Filled.AlternateEmail,
                                                    iconTint = SecondaryBlue,
                                                    value = accountIdInput,
                                                    onValueChange = {
                                                        accountIdInput = it
                                                        authError = null
                                                    },
                                                    placeholder = "Phone, email, or ID *",
                                                    enabled = activeAccount == null,
                                                    testTag = "setup_id_input"
                                                )
                                                HybridInputField(
                                                    icon = Icons.Filled.AccountBalanceWallet,
                                                    iconTint = SoftSageText,
                                                    value = upiId,
                                                    onValueChange = { upiId = it },
                                                    placeholder = "UPI ID (optional)",
                                                    testTag = "setup_upi_input"
                                                )
                                                if (activeAccount == null) {
                                                    HybridInputField(
                                                        icon = Icons.Filled.Lock,
                                                        iconTint = AmberOwed,
                                                        value = pinInput,
                                                        onValueChange = {
                                                            if (it.length <= 6 && it.all(Char::isDigit)) {
                                                                pinInput = it
                                                                authError = null
                                                            }
                                                        },
                                                        placeholder = "4-digit PIN (optional)",
                                                        keyboardType = KeyboardType.NumberPassword,
                                                        isPassword = true,
                                                        testTag = "setup_pin_input"
                                                    )
                                                }
                                            }
                                        }

                                        HybridDriveCard(
                                            connected = driveSyncState.connected,
                                            isBusy = driveSyncState.isBusy,
                                            error = driveSyncState.lastError,
                                            isRestoreMode = false,
                                            onPrimaryClick = { triggerDriveConnect() },
                                            onDismissError = { viewModel.clearDriveError() }
                                        )
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        if (savedAccounts.isNotEmpty()) {
                                            Text(
                                                text = "SAVED OFFLINE",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    letterSpacing = 1.2.sp
                                                ),
                                                color = SecondaryBlue,
                                                fontWeight = FontWeight.Bold
                                            )
                                            savedAccounts.forEach { acc ->
                                                val isPicked = selectedSavedAccount?.id == acc.id
                                                Surface(
                                                    onClick = {
                                                        selectedSavedAccount = acc
                                                        signInIdentifier = acc.identifier
                                                        signInPin = ""
                                                        authError = null
                                                    },
                                                    shape = RoundedCornerShape(18.dp),
                                                    color = if (isPicked && !outlineOnly) SecondaryBlue.copy(alpha = 0.18f)
                                                    else if (outlineOnly) TrueBlack else SurfaceContainer,
                                                    border = if (isPicked) BorderStroke(1.5.dp, SecondaryBlue) else null,
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = acc.displayName,
                                                                style = MaterialTheme.typography.titleSmall,
                                                                color = OnSurface,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = "${acc.identifier} · ${acc.transactionCount}",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = OnSurfaceVariant,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        if (acc.hasPin) {
                                                            Icon(Icons.Filled.Lock, contentDescription = "PIN", tint = AmberOwed, modifier = Modifier.size(18.dp))
                                                        } else if (isPicked) {
                                                            Icon(Icons.Filled.Check, contentDescription = "Picked", tint = SoftSageText, modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }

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
                                                HybridInputField(
                                                    icon = Icons.Filled.AlternateEmail,
                                                    iconTint = SecondaryBlue,
                                                    value = signInIdentifier,
                                                    onValueChange = {
                                                        signInIdentifier = it
                                                        selectedSavedAccount = savedAccounts.find { acc ->
                                                            acc.identifier.equals(it.trim(), ignoreCase = true)
                                                        }
                                                        authError = null
                                                    },
                                                    placeholder = "Phone, email, or ID",
                                                    testTag = "signin_id_input"
                                                )
                                                if (selectedSavedAccount?.hasPin != false) {
                                                    HybridInputField(
                                                        icon = Icons.Filled.Lock,
                                                        iconTint = AmberOwed,
                                                        value = signInPin,
                                                        onValueChange = {
                                                            if (it.length <= 6 && it.all(Char::isDigit)) {
                                                                signInPin = it
                                                                authError = null
                                                            }
                                                        },
                                                        placeholder = if (selectedSavedAccount?.hasPin == true) "Enter PIN" else "PIN (if set)",
                                                        keyboardType = KeyboardType.NumberPassword,
                                                        isPassword = true,
                                                        testTag = "signin_pin_input"
                                                    )
                                                }
                                            }
                                        }

                                        HybridDriveCard(
                                            connected = driveSyncState.connected,
                                            isBusy = driveSyncState.isBusy,
                                            error = driveSyncState.lastError,
                                            isRestoreMode = true,
                                            onPrimaryClick = { triggerDriveRestore() },
                                            onDismissError = { viewModel.clearDriveError() }
                                        )
                                    }
                                }
                            }
                        }

                        // SLIDE 2: DEFAULT UPI APP (Blue hero banner + 3-col dark icon card)
                        2 -> {
                            val activeCount = installedApps.count { it.status == UpiAppStatus.UPI_READY }
                            val disabledCount = installedApps.count { it.status == UpiAppStatus.UPI_DISABLED }
                            HybridSlideHeading(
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
                                            drawHybridWaves(Color.White.copy(alpha = 0.2f))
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
                                                Icon(
                                                    imageVector = Icons.Filled.Payments,
                                                    contentDescription = selectedApp,
                                                    tint = SurfaceWhite,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Column {
                                            Text(
                                                text = "DEFAULT METHOD",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.82f),
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = selectedApp,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = SurfaceWhite,
                                                fontWeight = FontWeight.Black
                                            )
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
                                        HybridAppTile(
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
                                            HybridAppTile(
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
                                            text = "\"Off\" apps use the UPI chooser fallback.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberOwed
                                        )
                                    }
                                }
                            }
                        }

                        // SLIDE 3: PERMISSIONS (Amber header card + multi-color solid Allow buttons)
                        3 -> {
                            HybridSlideHeading(
                                eyebrow = "$grantedCount OF 4 ALLOWED",
                                title = "Quick\naccess",
                                accent = AmberOwed
                            )

                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = amoledSurface(AmberOwed),
                                border = amoledBorder(AmberOwed),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(
                                            text = if (allGranted) "All enabled" else "Optional access",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (outlineOnly) SurfaceWhite else PureBlack,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = "$grantedCount of 4 permissions on",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (outlineOnly) OnSurfaceVariant else PureBlack.copy(alpha = 0.72f)
                                        )
                                    }
                                    if (!allGranted) {
                                        Surface(
                                            onClick = { requestAllPermissions() },
                                            shape = CircleShape,
                                            color = PureBlack,
                                            border = if (outlineOnly) BorderStroke(1.dp, AmberOwed) else null,
                                            modifier = Modifier.testTag("setup_allow_all_button")
                                        ) {
                                            Text(
                                                text = "Allow all",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = SurfaceWhite,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                            )
                                        }
                                    } else {
                                        Surface(
                                            shape = CircleShape,
                                            color = GreenSettled,
                                            border = BorderStroke(1.dp, PureBlack)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            ) {
                                                Icon(Icons.Filled.Check, contentDescription = null, tint = PureBlack, modifier = Modifier.size(14.dp))
                                                Text("All set", style = MaterialTheme.typography.labelMedium, color = PureBlack, fontWeight = FontWeight.Bold)
                                            }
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
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    HybridPermissionRow(
                                        icon = Icons.Filled.CameraAlt,
                                        accent = PrimaryPurple,
                                        buttonTextColor = SurfaceWhite,
                                        title = "Camera",
                                        subtitle = "Scan QR & receipts",
                                        granted = camGranted,
                                        onClick = { if (!camGranted) singlePermissionLauncher.launch(Manifest.permission.CAMERA) }
                                    )
                                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))
                                    HybridPermissionRow(
                                        icon = Icons.Filled.Mic,
                                        accent = SecondaryBlue,
                                        buttonTextColor = PureBlack,
                                        title = "Microphone",
                                        subtitle = "Voice notes & text",
                                        granted = micGranted,
                                        onClick = { if (!micGranted) singlePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                    )
                                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))
                                    HybridPermissionRow(
                                        icon = Icons.Filled.Contacts,
                                        accent = OrangePayment,
                                        buttonTextColor = SurfaceWhite,
                                        title = "Contacts",
                                        subtitle = "Auto-name QR scans",
                                        granted = contactsGranted,
                                        onClick = { if (!contactsGranted) singlePermissionLauncher.launch(Manifest.permission.READ_CONTACTS) }
                                    )
                                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))
                                    HybridPermissionRow(
                                        icon = Icons.Filled.LocationOn,
                                        accent = AmberOwed,
                                        buttonTextColor = PureBlack,
                                        title = "Location",
                                        subtitle = "Tag spend places",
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
                        }

                        // SLIDE 4: ALL SET SUMMARY (Green accent + dark receipt bento card)
                        4 -> {
                            HybridSlideHeading(
                                eyebrow = "READY TO TRACK",
                                title = "All set\nto go",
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
                                    HybridSummaryRow(
                                        label = "Profile",
                                        value = name.ifBlank { activeAccount?.displayName ?: "Required" },
                                        accent = PrimaryPurple
                                    )
                                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))
                                    HybridSummaryRow(
                                        label = "Account ID",
                                        value = accountIdInput.ifBlank { activeAccount?.identifier ?: "—" },
                                        accent = SecondaryBlue
                                    )
                                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))

                                    // Google Drive row w/ quick Connect pill
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Google Drive", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                                        if (driveSyncState.connected) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(Icons.Filled.CloudDone, contentDescription = null, tint = SoftSageText, modifier = Modifier.size(16.dp))
                                                Text("Connected", style = MaterialTheme.typography.titleSmall, color = SoftSageText, fontWeight = FontWeight.Bold)
                                            }
                                        } else {
                                            Surface(
                                                onClick = { triggerDriveConnect() },
                                                enabled = !driveSyncState.isBusy,
                                                shape = CircleShape,
                                                color = SecondaryBlue
                                            ) {
                                                Text(
                                                    text = if (driveSyncState.isBusy) "..." else "Connect",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = PureBlack,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))

                                    // Default App row w/ real launcher icon
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Default app", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            if (selectedAppIcon != null) {
                                                Image(
                                                    bitmap = selectedAppIcon,
                                                    contentDescription = selectedApp,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                )
                                            } else {
                                                Icon(Icons.Filled.Payments, contentDescription = null, tint = SoftSageText, modifier = Modifier.size(18.dp))
                                            }
                                            Text(
                                                text = selectedApp,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = OnSurface,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))
                                    HybridSummaryRow(
                                        label = "Permissions",
                                        value = "$grantedCount / 4",
                                        accent = AmberOwed
                                    )
                                }
                            }

                            // Pure Black toggle card
                            Surface(
                                shape = RoundedCornerShape(24.dp),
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
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(PrimaryPurple.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.Contrast, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(19.dp))
                                        }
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

        // 3. BOTTOM FOOTER STRIP — legible contrast + bigger interlocking Venn-circle CTA
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(90.dp)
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
                PixelCheckerMark(
                    color = if (!authError.isNullOrBlank()) ErrorColor else slideTextAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = footerCaption,
                    style = MaterialTheme.typography.labelLarge.copy(
                        lineHeight = 18.sp,
                        fontWeight = if (!authError.isNullOrBlank()) FontWeight.ExtraBold else FontWeight.SemiBold
                    ),
                    color = if (!authError.isNullOrBlank()) ErrorColor else OnSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Generous interlocking Venn-circle CTA (56.dp circles, 26.dp arrow/check)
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
}

@Composable
private fun DarkPosterLeftRail(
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
        label = "rail_progress"
    )
    val slideFraction by animateFloatAsState(
        targetValue = currentPage.toFloat() / (pageCount - 1).coerceAtLeast(1).toFloat(),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
        label = "rail_dot_fraction"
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
private fun TiltedRupeeCoinsIllustration(
    inkColor: Color,
    symbolColor: Color,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val rupeeStyle = remember(symbolColor) {
        TextStyle(
            color = symbolColor,
            fontSize = 22.sp,
            fontWeight = FontWeight.Black
        )
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)

        val leftX = w * 0.28f
        val leftW = w * 0.34f
        val leftTopY = h * 0.44f
        val leftBotY = h * 0.90f
        drawLine(inkColor, Offset(leftX - leftW / 2f, leftTopY), Offset(leftX - leftW / 2f, leftBotY), 1.3.dp.toPx())
        drawLine(inkColor, Offset(leftX + leftW / 2f, leftTopY), Offset(leftX + leftW / 2f, leftBotY), 1.3.dp.toPx())
        drawArc(
            color = inkColor, startAngle = 0f, sweepAngle = 180f, useCenter = false,
            topLeft = Offset(leftX - leftW / 2f, leftBotY - 10.dp.toPx()),
            size = Size(leftW, 20.dp.toPx()), style = stroke
        )
        for (i in 1..2) {
            val y = leftTopY + (leftBotY - leftTopY) * (i / 3f)
            drawArc(
                color = inkColor.copy(alpha = 0.45f), startAngle = 0f, sweepAngle = 180f, useCenter = false,
                topLeft = Offset(leftX - leftW / 2f, y - 6.dp.toPx()),
                size = Size(leftW, 12.dp.toPx()), style = Stroke(width = 1.dp.toPx())
            )
        }

        val rightX = w * 0.68f
        val rightW = w * 0.38f
        val rightTopY = h * 0.26f
        val rightBotY = h * 0.86f
        drawLine(inkColor, Offset(rightX - rightW / 2f, rightTopY), Offset(rightX - rightW / 2f, rightBotY), 1.3.dp.toPx())
        drawLine(inkColor, Offset(rightX + rightW / 2f, rightTopY), Offset(rightX + rightW / 2f, rightBotY), 1.3.dp.toPx())
        drawArc(
            color = inkColor, startAngle = 0f, sweepAngle = 180f, useCenter = false,
            topLeft = Offset(rightX - rightW / 2f, rightBotY - 11.dp.toPx()),
            size = Size(rightW, 22.dp.toPx()), style = stroke
        )
        for (i in 1..2) {
            val y = rightTopY + (rightBotY - rightTopY) * (i / 3f)
            drawArc(
                color = inkColor.copy(alpha = 0.45f), startAngle = 0f, sweepAngle = 180f, useCenter = false,
                topLeft = Offset(rightX - rightW / 2f, y - 7.dp.toPx()),
                size = Size(rightW, 14.dp.toPx()), style = Stroke(width = 1.dp.toPx())
            )
        }

        val rupeeLayout = textMeasurer.measure("₹", rupeeStyle)

        rotate(degrees = -16f, pivot = Offset(leftX, leftTopY)) {
            drawOval(
                color = inkColor,
                topLeft = Offset(leftX - leftW * 0.54f, leftTopY - 20.dp.toPx()),
                size = Size(leftW * 1.08f, 40.dp.toPx())
            )
            drawText(
                textLayoutResult = rupeeLayout,
                topLeft = Offset(leftX - rupeeLayout.size.width / 2f, leftTopY - rupeeLayout.size.height / 2f)
            )
        }

        rotate(degrees = 14f, pivot = Offset(rightX, rightTopY)) {
            drawOval(
                color = inkColor,
                topLeft = Offset(rightX - rightW * 0.54f, rightTopY - 22.dp.toPx()),
                size = Size(rightW * 1.08f, 44.dp.toPx())
            )
            drawText(
                textLayoutResult = rupeeLayout,
                topLeft = Offset(rightX - rupeeLayout.size.width / 2f, rightTopY - rupeeLayout.size.height / 2f)
            )
        }
    }
}

@Composable
private fun PixelCheckerMark(
    color: Color,
    modifier: Modifier = Modifier
) {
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
private fun HybridSlideHeading(
    eyebrow: String,
    title: String,
    accent: Color
) {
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
private fun MiniFeatureChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val outlineOnly = LocalOutlineMode.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (outlineOnly) TrueBlack else SurfaceContainer,
        border = if (outlineOnly) BorderStroke(1.dp, accent.copy(alpha = 0.7f)) else null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = OnSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HybridTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) SurfaceWhite else Color.Transparent,
        modifier = modifier.height(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) PureBlack else OnSurfaceVariant,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HybridInputField(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceContainerHigh)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = if (enabled) OnSurface else OnSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            ),
            cursorBrush = SolidColor(PrimaryPurple),
            singleLine = true,
            modifier = Modifier
                .weight(1f)
                .testTag(testTag),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant.copy(alpha = 0.55f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                inner()
            }
        )
    }
}

@Composable
private fun HybridDriveCard(
    connected: Boolean,
    isBusy: Boolean,
    error: String?,
    isRestoreMode: Boolean,
    onPrimaryClick: () -> Unit,
    onDismissError: () -> Unit
) {
    val outlineOnly = LocalOutlineMode.current
    val cardColor = if (connected && !isRestoreMode) PrimaryPurple else SecondaryBlue

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = amoledSurface(cardColor),
        border = amoledBorder(cardColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (!outlineOnly) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawHybridTopRightSwirl(Color.White.copy(alpha = 0.18f))
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    isRestoreMode -> Icons.Filled.CloudDownload
                                    connected -> Icons.Filled.CloudDone
                                    else -> Icons.Filled.CloudOff
                                },
                                contentDescription = "Google Drive",
                                tint = SurfaceWhite,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Google Drive",
                                style = MaterialTheme.typography.titleSmall,
                                color = SurfaceWhite,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = when {
                                    isRestoreMode -> "Restore backup"
                                    connected -> "Linked privately"
                                    else -> "Optional backup"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.84f)
                            )
                        }
                    }

                    if (isRestoreMode || !connected) {
                        Surface(
                            onClick = onPrimaryClick,
                            enabled = !isBusy,
                            shape = CircleShape,
                            color = SurfaceWhite,
                            modifier = Modifier.testTag(
                                if (isRestoreMode) "setup_restore_drive_button"
                                else "setup_connect_drive_button"
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = PureBlack
                                    )
                                }
                                Text(
                                    text = when {
                                        isBusy -> "..."
                                        isRestoreMode -> "Restore"
                                        else -> "Connect"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureBlack,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = GreenSettled
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = PureBlack, modifier = Modifier.size(13.dp))
                                Text("Linked", style = MaterialTheme.typography.labelSmall, color = PureBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (!error.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(PureBlack.copy(alpha = 0.28f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.labelSmall,
                            color = SurfaceWhite,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismissError,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = SurfaceWhite, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HybridAppTile(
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
                        isCash -> Icon(
                            Icons.Filled.Payments,
                            contentDescription = "Cash",
                            tint = if (outlineOnly) SoftSageText else PureBlack,
                            modifier = Modifier.size(26.dp)
                        )
                        else -> Text(
                            text = label.take(4),
                            style = MaterialTheme.typography.labelSmall,
                            color = OnSurface,
                            fontWeight = FontWeight.Black
                        )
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
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 9.sp),
                        color = PureBlack,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) SecondaryBlue else OnSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 68.dp)
        )
    }
}

@Composable
private fun HybridPermissionRow(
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
            .padding(vertical = 12.dp, horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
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
            onClick = onClick,
            enabled = !granted,
            shape = CircleShape,
            color = if (granted) GreenSettled else accent
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                if (granted) {
                    Icon(Icons.Filled.Check, contentDescription = "Allowed", tint = PureBlack, modifier = Modifier.size(14.dp))
                }
                Text(
                    text = if (granted) "Allowed" else "Allow",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (granted) PureBlack else buttonTextColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun HybridSummaryRow(
    label: String,
    value: String,
    accent: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(label, style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = OnSurface,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun DrawScope.drawHybridTopRightSwirl(color: Color) {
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

private fun DrawScope.drawHybridWaves(color: Color) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
    for (i in 0..3) {
        val yBase = h * (0.22f + i * 0.18f)
        val amp = 8.dp.toPx()
        val path = androidx.compose.ui.graphics.Path().apply {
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
