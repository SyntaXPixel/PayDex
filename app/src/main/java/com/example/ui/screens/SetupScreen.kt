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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SecondaryBlue
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TrueBlack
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
        // Forward result.data even when resultCode != RESULT_OK so GMS auth errors surface cleanly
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
            onAuthorized = {
                pendingDriveAction = null
            }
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

    // Editorial poster color themes per slide (zero neon green text on black in outline mode)
    val slideAccent = when (pagerState.currentPage) {
        0, 4 -> GreenSettled
        1 -> PrimaryPurple
        2 -> SecondaryBlue
        else -> AmberOwed
    }
    val targetBg = if (outlineOnly) TrueBlack else slideAccent
    val targetInk = when {
        outlineOnly && (pagerState.currentPage == 0 || pagerState.currentPage == 4) -> SoftSageText
        outlineOnly -> slideAccent
        pagerState.currentPage == 1 -> SurfaceWhite
        else -> PureBlack
    }
    val targetOnInk = if (targetInk == SurfaceWhite) PureBlack else SurfaceWhite

    val bgColor by animateColorAsState(targetBg, tween(280), label = "poster_bg")
    val inkColor by animateColorAsState(targetInk, tween(280), label = "poster_ink")
    val onInkColor by animateColorAsState(targetOnInk, tween(280), label = "poster_on_ink")
    val hairlineColor = inkColor.copy(alpha = 0.85f)
    val mutedInk = inkColor.copy(alpha = if (pagerState.currentPage == 1 && !outlineOnly) 0.78f else 0.70f)
    val inputBg = when {
        outlineOnly -> Color(0xFF111115)
        pagerState.currentPage == 1 -> PureBlack.copy(alpha = 0.24f)
        else -> PureBlack.copy(alpha = 0.08f)
    }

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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 8.dp, vertical = 8.dp)
    ) {
        // Outer editorial poster frame
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(30.dp))
                .border(1.2.dp, hairlineColor, RoundedCornerShape(30.dp))
        ) {
            // 1. TOP HORIZONTAL TECHNICAL STRIP
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (pagerState.currentPage > 0) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(1.2.dp, hairlineColor, CircleShape)
                            .clickable {
                                authError = null
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = inkColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    PixelCheckerMark(
                        color = inkColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Barcode vertical stripe motif
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(22.dp)
                ) {
                    val totalWeight = BarcodeWeights.sum() + (BarcodeWeights.size - 1) * 1.6f
                    val unit = size.width / totalWeight
                    var x = 0f
                    BarcodeWeights.forEachIndexed { idx, w ->
                        val barW = (w * unit).coerceAtLeast(1.2f)
                        val barH = if (idx % 4 == 0) size.height else size.height * 0.78f
                        drawRect(
                            color = inkColor.copy(alpha = 0.88f),
                            topLeft = Offset(x, (size.height - barH) / 2f),
                            size = Size(barW, barH)
                        )
                        x += barW + 1.6f * unit
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PixelCheckerMark(
                        color = inkColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$stepNumberText/05",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        ),
                        color = inkColor
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = hairlineColor)

            // 2. MIDDLE ASYMMETRIC 2-COLUMN SPLIT
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // LEFT VERTICAL RAIL (~72.dp)
                PosterLeftRail(
                    currentPage = pagerState.currentPage,
                    pageCount = SETUP_PAGE_COUNT,
                    inkColor = inkColor,
                    hairlineColor = hairlineColor,
                    stepText = stepNumberText,
                    modifier = Modifier
                        .width(72.dp)
                        .fillMaxHeight()
                )

                // Continuous vertical editorial hairline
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
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (page) {
                            // SLIDE 0: WELCOME POSTER
                            0 -> {
                                Text(
                                    text = "PAYDEX",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        letterSpacing = 2.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = mutedInk
                                )
                                Text(
                                    text = "Equal\nsplits,\nzero stress",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 36.sp,
                                        lineHeight = 38.sp,
                                        letterSpacing = (-1.2).sp,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = inkColor
                                )
                                Text(
                                    text = "Fast UPI tracker, split ledger, and offline receipts.",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = mutedInk
                                )

                                Spacer(modifier = Modifier.height(2.dp))

                                // Tilted ₹ coin-pedestal editorial illustration
                                TiltedRupeeCoinsIllustration(
                                    inkColor = inkColor,
                                    symbolColor = bgColor,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(198.dp)
                                )

                                Spacer(modifier = Modifier.height(2.dp))

                                // Clean hairline returning-user / Drive Restore pill
                                Surface(
                                    onClick = {
                                        isSignInTab = true
                                        scope.launch { pagerState.animateScrollToPage(1) }
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, hairlineColor),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (savedAccounts.isNotEmpty()) "Returning user?" else "Have a Drive backup?",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = inkColor,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = if (savedAccounts.isNotEmpty()) {
                                                    "${savedAccounts.size} saved offline"
                                                } else {
                                                    "Restore privately"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = mutedInk
                                            )
                                        }
                                        Surface(
                                            shape = CircleShape,
                                            color = inkColor
                                        ) {
                                            Text(
                                                text = if (savedAccounts.isNotEmpty()) "Sign in" else "Restore",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = onInkColor,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // SLIDE 1: MANDATORY ACCOUNT + GOOGLE DRIVE
                            1 -> {
                                PosterSlideHeading(
                                    eyebrow = "REQUIRED PROFILE",
                                    title = if (isSignInTab) "Welcome\nback" else "Create\nprofile",
                                    inkColor = inkColor,
                                    mutedInk = mutedInk
                                )

                                // Editorial New | Sign in capsule
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                        .border(1.dp, hairlineColor, CircleShape)
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    EditorialTabPill(
                                        label = "New user",
                                        selected = !isSignInTab,
                                        inkColor = inkColor,
                                        onInkColor = onInkColor,
                                        onClick = {
                                            authError = null
                                            isSignInTab = false
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    EditorialTabPill(
                                        label = "Sign in",
                                        selected = isSignInTab,
                                        inkColor = inkColor,
                                        onInkColor = onInkColor,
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
                                    label = "editorial_auth_tab"
                                ) { signInMode ->
                                    if (!signInMode) {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            EditorialInputField(
                                                value = name,
                                                onValueChange = {
                                                    name = it
                                                    authError = null
                                                },
                                                placeholder = "Full name *",
                                                inkColor = inkColor,
                                                mutedInk = mutedInk,
                                                bgColor = inputBg,
                                                hairlineColor = hairlineColor,
                                                testTag = "setup_name_input"
                                            )
                                            EditorialInputField(
                                                value = accountIdInput,
                                                onValueChange = {
                                                    accountIdInput = it
                                                    authError = null
                                                },
                                                placeholder = "Phone, email, or ID *",
                                                enabled = activeAccount == null,
                                                inkColor = inkColor,
                                                mutedInk = mutedInk,
                                                bgColor = inputBg,
                                                hairlineColor = hairlineColor,
                                                testTag = "setup_id_input"
                                            )
                                            EditorialInputField(
                                                value = upiId,
                                                onValueChange = { upiId = it },
                                                placeholder = "UPI ID (optional)",
                                                inkColor = inkColor,
                                                mutedInk = mutedInk,
                                                bgColor = inputBg,
                                                hairlineColor = hairlineColor,
                                                testTag = "setup_upi_input"
                                            )
                                            if (activeAccount == null) {
                                                EditorialInputField(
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
                                                    inkColor = inkColor,
                                                    mutedInk = mutedInk,
                                                    bgColor = inputBg,
                                                    hairlineColor = hairlineColor,
                                                    testTag = "setup_pin_input"
                                                )
                                            }

                                            EditorialDriveCard(
                                                connected = driveSyncState.connected,
                                                isBusy = driveSyncState.isBusy,
                                                error = driveSyncState.lastError,
                                                isRestoreMode = false,
                                                inkColor = inkColor,
                                                onInkColor = onInkColor,
                                                hairlineColor = hairlineColor,
                                                onPrimaryClick = { triggerDriveConnect() },
                                                onDismissError = { viewModel.clearDriveError() }
                                            )
                                        }
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            if (savedAccounts.isNotEmpty()) {
                                                Text(
                                                    text = "SAVED OFFLINE",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = FontFamily.Monospace,
                                                        letterSpacing = 1.2.sp
                                                    ),
                                                    color = mutedInk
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
                                                        shape = RoundedCornerShape(14.dp),
                                                        color = if (isPicked) inkColor else Color.Transparent,
                                                        border = BorderStroke(1.dp, hairlineColor),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Text(
                                                                    text = acc.displayName,
                                                                    style = MaterialTheme.typography.titleSmall,
                                                                    color = if (isPicked) onInkColor else inkColor,
                                                                    fontWeight = FontWeight.Bold,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                                Text(
                                                                    text = "${acc.identifier} · ${acc.transactionCount}",
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    color = if (isPicked) onInkColor.copy(alpha = 0.72f) else mutedInk,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )
                                                            }
                                                            if (acc.hasPin) {
                                                                Icon(
                                                                    Icons.Filled.Lock,
                                                                    contentDescription = "PIN",
                                                                    tint = if (isPicked) onInkColor else inkColor,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            } else if (isPicked) {
                                                                Icon(
                                                                    Icons.Filled.Check,
                                                                    contentDescription = "Picked",
                                                                    tint = onInkColor,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            EditorialInputField(
                                                value = signInIdentifier,
                                                onValueChange = {
                                                    signInIdentifier = it
                                                    selectedSavedAccount = savedAccounts.find { acc ->
                                                        acc.identifier.equals(it.trim(), ignoreCase = true)
                                                    }
                                                    authError = null
                                                },
                                                placeholder = "Phone, email, or ID",
                                                inkColor = inkColor,
                                                mutedInk = mutedInk,
                                                bgColor = inputBg,
                                                hairlineColor = hairlineColor,
                                                testTag = "signin_id_input"
                                            )
                                            if (selectedSavedAccount?.hasPin != false) {
                                                EditorialInputField(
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
                                                    inkColor = inkColor,
                                                    mutedInk = mutedInk,
                                                    bgColor = inputBg,
                                                    hairlineColor = hairlineColor,
                                                    testTag = "signin_pin_input"
                                                )
                                            }

                                            EditorialDriveCard(
                                                connected = driveSyncState.connected,
                                                isBusy = driveSyncState.isBusy,
                                                error = driveSyncState.lastError,
                                                isRestoreMode = true,
                                                inkColor = inkColor,
                                                onInkColor = onInkColor,
                                                hairlineColor = hairlineColor,
                                                onPrimaryClick = { triggerDriveRestore() },
                                                onDismissError = { viewModel.clearDriveError() }
                                            )
                                        }
                                    }
                                }
                            }

                            // SLIDE 2: DEFAULT UPI APP (3-COLUMN ICON GRID)
                            2 -> {
                                val activeCount = installedApps.count { it.status == UpiAppStatus.UPI_READY }
                                val disabledCount = installedApps.count { it.status == UpiAppStatus.UPI_DISABLED }
                                PosterSlideHeading(
                                    eyebrow = "${installedApps.size} APPS · $activeCount READY",
                                    title = "Pick your\nUPI app",
                                    inkColor = inkColor,
                                    mutedInk = mutedInk
                                )

                                // Selected indicator pill
                                Surface(
                                    shape = CircleShape,
                                    color = inkColor
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (selectedAppIcon != null) {
                                            Image(
                                                bitmap = selectedAppIcon,
                                                contentDescription = selectedApp,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Filled.Payments,
                                                contentDescription = selectedApp,
                                                tint = onInkColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = "Default: $selectedApp",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = onInkColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                HorizontalDivider(thickness = 1.dp, color = hairlineColor.copy(alpha = 0.45f))

                                // 3-column grid inside right area so icons stay large & crisp
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    maxItemsInEachRow = 3,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    EditorialAppTile(
                                        label = "Cash",
                                        selected = selectedApp.equals("Cash", ignoreCase = true) && selectedAppPackage.isNullOrBlank(),
                                        icon = null,
                                        isCash = true,
                                        badgeText = null,
                                        badgeColor = GreenSettled,
                                        inkColor = inkColor,
                                        onInkColor = onInkColor,
                                        borderColor = hairlineColor,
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
                                            UpiAppStatus.WALLET_ONLY -> "Tap" to SurfaceWhite
                                        }
                                        EditorialAppTile(
                                            label = app.shortName,
                                            selected = isSel,
                                            icon = app.icon,
                                            isCash = false,
                                            badgeText = badge?.first,
                                            badgeColor = badge?.second ?: GreenSettled,
                                            inkColor = inkColor,
                                            onInkColor = onInkColor,
                                            borderColor = hairlineColor,
                                            onClick = {
                                                selectedApp = app.shortName
                                                selectedAppPackage = app.packageName
                                            }
                                        )
                                    }
                                }

                                if (disabledCount > 0) {
                                    HorizontalDivider(thickness = 1.dp, color = hairlineColor.copy(alpha = 0.45f))
                                    Text(
                                        text = "\"Off\" apps use the UPI chooser fallback.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mutedInk,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            // SLIDE 3: PERMISSIONS (HAIRLINE ROWS + SOLID FILLED BUTTONS)
                            3 -> {
                                PosterSlideHeading(
                                    eyebrow = "$grantedCount OF 4 ALLOWED",
                                    title = "Quick\naccess",
                                    inkColor = inkColor,
                                    mutedInk = mutedInk
                                )

                                if (!allGranted) {
                                    Surface(
                                        onClick = { requestAllPermissions() },
                                        shape = CircleShape,
                                        color = PureBlack,
                                        modifier = Modifier.testTag("setup_allow_all_button")
                                    ) {
                                        Text(
                                            text = "Allow all",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = SurfaceWhite,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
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
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = PureBlack, modifier = Modifier.size(14.dp))
                                            Text("All set", style = MaterialTheme.typography.labelMedium, color = PureBlack, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                HorizontalDivider(thickness = 1.dp, color = hairlineColor)

                                EditorialPermissionRow(
                                    title = "Camera",
                                    subtitle = "Scan QR & receipts",
                                    granted = camGranted,
                                    inkColor = inkColor,
                                    onClick = { if (!camGranted) singlePermissionLauncher.launch(Manifest.permission.CAMERA) }
                                )
                                HorizontalDivider(thickness = 1.dp, color = hairlineColor.copy(alpha = 0.65f))
                                EditorialPermissionRow(
                                    title = "Microphone",
                                    subtitle = "Voice notes & text",
                                    granted = micGranted,
                                    inkColor = inkColor,
                                    onClick = { if (!micGranted) singlePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                )
                                HorizontalDivider(thickness = 1.dp, color = hairlineColor.copy(alpha = 0.65f))
                                EditorialPermissionRow(
                                    title = "Contacts",
                                    subtitle = "Auto-name QR scans",
                                    granted = contactsGranted,
                                    inkColor = inkColor,
                                    onClick = { if (!contactsGranted) singlePermissionLauncher.launch(Manifest.permission.READ_CONTACTS) }
                                )
                                HorizontalDivider(thickness = 1.dp, color = hairlineColor.copy(alpha = 0.65f))
                                EditorialPermissionRow(
                                    title = "Location",
                                    subtitle = "Tag spend places",
                                    granted = locationGranted,
                                    inkColor = inkColor,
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

                            // SLIDE 4: ALL SET RECEIPT SUMMARY
                            4 -> {
                                PosterSlideHeading(
                                    eyebrow = "READY TO TRACK",
                                    title = "All set\nto go",
                                    inkColor = inkColor,
                                    mutedInk = mutedInk
                                )

                                HorizontalDivider(thickness = 1.dp, color = hairlineColor)

                                EditorialSummaryRow(
                                    label = "Profile",
                                    value = name.ifBlank { activeAccount?.displayName ?: "Required" },
                                    inkColor = inkColor,
                                    mutedInk = mutedInk
                                )
                                HorizontalDivider(thickness = 1.dp, color = hairlineColor.copy(alpha = 0.55f))

                                EditorialSummaryRow(
                                    label = "Account ID",
                                    value = accountIdInput.ifBlank { activeAccount?.identifier ?: "—" },
                                    inkColor = inkColor,
                                    mutedInk = mutedInk
                                )
                                HorizontalDivider(thickness = 1.dp, color = hairlineColor.copy(alpha = 0.55f))

                                // Google Drive row w/ quick Connect pill
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Google Drive",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = mutedInk
                                    )
                                    if (driveSyncState.connected) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Filled.CloudDone, contentDescription = null, tint = inkColor, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = "Connected",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = inkColor,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    } else {
                                        Surface(
                                            onClick = { triggerDriveConnect() },
                                            enabled = !driveSyncState.isBusy,
                                            shape = CircleShape,
                                            color = inkColor
                                        ) {
                                            Text(
                                                text = if (driveSyncState.isBusy) "..." else "Connect",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = onInkColor,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(thickness = 1.dp, color = hairlineColor.copy(alpha = 0.55f))

                                // Default app row w/ real launcher icon
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Default app",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = mutedInk
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (selectedAppIcon != null) {
                                            Image(
                                                bitmap = selectedAppIcon,
                                                contentDescription = selectedApp,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                            )
                                        } else {
                                            Icon(Icons.Filled.Payments, contentDescription = null, tint = inkColor, modifier = Modifier.size(18.dp))
                                        }
                                        Text(
                                            text = selectedApp,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = inkColor,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                HorizontalDivider(thickness = 1.dp, color = hairlineColor.copy(alpha = 0.55f))

                                EditorialSummaryRow(
                                    label = "Permissions",
                                    value = "$grantedCount / 4",
                                    inkColor = inkColor,
                                    mutedInk = mutedInk
                                )
                                HorizontalDivider(thickness = 1.dp, color = hairlineColor.copy(alpha = 0.55f))

                                // Pure Black toggle
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { pureBlackChoice = !pureBlackChoice }
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Pure Black",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = inkColor,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = "True #000000 canvas",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mutedInk
                                        )
                                    }
                                    Switch(
                                        checked = pureBlackChoice,
                                        onCheckedChange = { pureBlackChoice = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = onInkColor,
                                            checkedTrackColor = inkColor,
                                            checkedBorderColor = inkColor,
                                            uncheckedThumbColor = inkColor,
                                            uncheckedTrackColor = Color.Transparent,
                                            uncheckedBorderColor = inkColor
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = hairlineColor)

            // 3. BOTTOM HORIZONTAL FOOTER STRIP (Caption + Venn-Circle Next CTA)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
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
                        color = inkColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = footerCaption,
                        style = MaterialTheme.typography.labelMedium.copy(
                            lineHeight = 16.sp,
                            fontWeight = if (!authError.isNullOrBlank()) FontWeight.ExtraBold else FontWeight.Bold
                        ),
                        color = when {
                            !authError.isNullOrBlank() && pagerState.currentPage == 1 && !outlineOnly -> ErrorColor
                            !authError.isNullOrBlank() && outlineOnly -> ErrorColor
                            else -> inkColor
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Signature interlocking Venn-circle CTA
                val ctaInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .width(86.dp)
                        .height(54.dp)
                        .m3PressScale(ctaInteraction, scaleDown = 0.92f)
                        .clickable(
                            interactionSource = ctaInteraction,
                            indication = null,
                            onClick = { handlePrimaryAction() }
                        )
                        .testTag(if (pagerState.currentPage == 4) "setup_start_button" else "setup_next_button"),
                    contentAlignment = Alignment.Center
                ) {
                    // Left outlined interlocking circle
                    Box(
                        modifier = Modifier
                            .offset(x = (-14).dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .border(1.3.dp, inkColor, CircleShape)
                    )
                    // Right solid ink circle with arrow / checkmark
                    Box(
                        modifier = Modifier
                            .offset(x = 14.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(inkColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (pagerState.currentPage == 4) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = if (pagerState.currentPage == 4) "Start" else "Next",
                            tint = onInkColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PosterLeftRail(
    currentPage: Int,
    pageCount: Int,
    inkColor: Color,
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
        // Capsule progress track
        BoxWithConstraints(
            modifier = Modifier
                .width(44.dp)
                .weight(1f)
                .clip(CircleShape)
                .border(1.dp, hairlineColor, CircleShape)
                .padding(vertical = 7.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            val dotSize = 30.dp
            val topPieSize = 30.dp
            val trackInnerHeight = (maxHeight - topPieSize - dotSize - 10.dp).coerceAtLeast(0.dp)
            val dotOffsetY = topPieSize + 10.dp + (trackInnerHeight * slideFraction)

            // Dotted vertical track line
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                val centerX = size.width / 2f
                val startY = topPieSize.toPx() + 6.dp.toPx()
                val endY = size.height - 6.dp.toPx()
                if (endY > startY) {
                    drawLine(
                        color = inkColor.copy(alpha = 0.65f),
                        start = Offset(centerX, startY),
                        end = Offset(centerX, endY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Pie / sector graphic filling per step
            Canvas(
                modifier = Modifier.size(topPieSize)
            ) {
                val pad = 1.dp.toPx()
                val ovalSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                drawArc(
                    color = inkColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = true,
                    topLeft = Offset(pad, pad),
                    size = ovalSize
                )
                drawCircle(
                    color = inkColor,
                    radius = ovalSize.minDimension / 2f,
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            // Sliding solid ink circle
            Box(
                modifier = Modifier
                    .offset(y = dotOffsetY)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(inkColor)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Oversized bold step numeral
        Text(
            text = stepText,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 30.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-1.5).sp,
                fontFamily = FontFamily.Monospace
            ),
            color = inkColor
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
            fontSize = 26.sp,
            fontWeight = FontWeight.Black
        )
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)

        // Left cylinder pedestal
        val leftX = w * 0.28f
        val leftW = w * 0.34f
        val leftTopY = h * 0.44f
        val leftBotY = h * 0.90f
        drawLine(inkColor, Offset(leftX - leftW / 2f, leftTopY), Offset(leftX - leftW / 2f, leftBotY), 1.3.dp.toPx())
        drawLine(inkColor, Offset(leftX + leftW / 2f, leftTopY), Offset(leftX + leftW / 2f, leftBotY), 1.3.dp.toPx())
        drawArc(
            color = inkColor,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(leftX - leftW / 2f, leftBotY - 12.dp.toPx()),
            size = Size(leftW, 24.dp.toPx()),
            style = stroke
        )
        // Subtle horizontal contour lines on left cylinder
        for (i in 1..2) {
            val y = leftTopY + (leftBotY - leftTopY) * (i / 3f)
            drawArc(
                color = inkColor.copy(alpha = 0.45f),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(leftX - leftW / 2f, y - 8.dp.toPx()),
                size = Size(leftW, 16.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        // Right taller cylinder pedestal
        val rightX = w * 0.68f
        val rightW = w * 0.38f
        val rightTopY = h * 0.28f
        val rightBotY = h * 0.86f
        drawLine(inkColor, Offset(rightX - rightW / 2f, rightTopY), Offset(rightX - rightW / 2f, rightBotY), 1.3.dp.toPx())
        drawLine(inkColor, Offset(rightX + rightW / 2f, rightTopY), Offset(rightX + rightW / 2f, rightBotY), 1.3.dp.toPx())
        drawArc(
            color = inkColor,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(rightX - rightW / 2f, rightBotY - 13.dp.toPx()),
            size = Size(rightW, 26.dp.toPx()),
            style = stroke
        )
        for (i in 1..3) {
            val y = rightTopY + (rightBotY - rightTopY) * (i / 4f)
            drawArc(
                color = inkColor.copy(alpha = 0.45f),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(rightX - rightW / 2f, y - 9.dp.toPx()),
                size = Size(rightW, 18.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        val rupeeLayout = textMeasurer.measure("₹", rupeeStyle)

        // Left tilted oval ₹ coin
        rotate(degrees = -16f, pivot = Offset(leftX, leftTopY)) {
            drawOval(
                color = inkColor,
                topLeft = Offset(leftX - leftW * 0.54f, leftTopY - 24.dp.toPx()),
                size = Size(leftW * 1.08f, 48.dp.toPx())
            )
            drawText(
                textLayoutResult = rupeeLayout,
                topLeft = Offset(
                    leftX - rupeeLayout.size.width / 2f,
                    leftTopY - rupeeLayout.size.height / 2f
                )
            )
        }

        // Right tilted oval ₹ coin
        rotate(degrees = 14f, pivot = Offset(rightX, rightTopY)) {
            drawOval(
                color = inkColor,
                topLeft = Offset(rightX - rightW * 0.54f, rightTopY - 27.dp.toPx()),
                size = Size(rightW * 1.08f, 54.dp.toPx())
            )
            drawText(
                textLayoutResult = rupeeLayout,
                topLeft = Offset(
                    rightX - rupeeLayout.size.width / 2f,
                    rightTopY - rupeeLayout.size.height / 2f
                )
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
private fun PosterSlideHeading(
    eyebrow: String,
    title: String,
    inkColor: Color,
    mutedInk: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = eyebrow,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.6.sp,
                fontWeight = FontWeight.Bold
            ),
            color = mutedInk
        )
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = 32.sp,
                lineHeight = 34.sp,
                letterSpacing = (-1).sp,
                fontWeight = FontWeight.Black
            ),
            color = inkColor
        )
    }
}

@Composable
private fun EditorialTabPill(
    label: String,
    selected: Boolean,
    inkColor: Color,
    onInkColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) inkColor else Color.Transparent,
        modifier = modifier.height(38.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) onInkColor else inkColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EditorialInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    inkColor: Color,
    mutedInk: Color,
    bgColor: Color,
    hairlineColor: Color,
    testTag: String,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .border(1.dp, hairlineColor.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = if (enabled) inkColor else mutedInk,
                fontWeight = FontWeight.Bold
            ),
            cursorBrush = SolidColor(inkColor),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = mutedInk,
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
private fun EditorialDriveCard(
    connected: Boolean,
    isBusy: Boolean,
    error: String?,
    isRestoreMode: Boolean,
    inkColor: Color,
    onInkColor: Color,
    hairlineColor: Color,
    onPrimaryClick: () -> Unit,
    onDismissError: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, hairlineColor, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = when {
                        isRestoreMode -> Icons.Filled.CloudDownload
                        connected -> Icons.Filled.CloudDone
                        else -> Icons.Filled.CloudOff
                    },
                    contentDescription = "Google Drive",
                    tint = inkColor,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Google Drive",
                        style = MaterialTheme.typography.labelLarge,
                        color = inkColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = when {
                            isRestoreMode -> "Restore backup"
                            connected -> "Linked privately"
                            else -> "Optional backup"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = inkColor.copy(alpha = 0.72f)
                    )
                }
            }

            if (isRestoreMode || !connected) {
                Surface(
                    onClick = onPrimaryClick,
                    enabled = !isBusy,
                    shape = CircleShape,
                    color = inkColor,
                    modifier = Modifier.testTag(
                        if (isRestoreMode) "setup_restore_drive_button"
                        else "setup_connect_drive_button"
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 2.dp,
                                color = onInkColor
                            )
                        }
                        Text(
                            text = when {
                                isBusy && isRestoreMode -> "..."
                                isBusy -> "..."
                                isRestoreMode -> "Restore"
                                else -> "Connect"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = onInkColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Surface(
                    shape = CircleShape,
                    color = GreenSettled,
                    border = BorderStroke(1.dp, PureBlack)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = PureBlack, modifier = Modifier.size(12.dp))
                        Text("Linked", style = MaterialTheme.typography.labelSmall, color = PureBlack, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (!error.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(PureBlack.copy(alpha = 0.25f))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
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
                    modifier = Modifier.size(20.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = SurfaceWhite, modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}

@Composable
private fun EditorialAppTile(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.ImageBitmap?,
    isCash: Boolean,
    badgeText: String?,
    badgeColor: Color,
    inkColor: Color,
    onInkColor: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.width(68.dp)
    ) {
        Box(modifier = Modifier.size(58.dp)) {
            Surface(
                onClick = onClick,
                shape = RoundedCornerShape(16.dp),
                color = if (isCash) inkColor else SurfaceWhite,
                border = BorderStroke(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) PureBlack else borderColor.copy(alpha = 0.5f)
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
                            tint = onInkColor,
                            modifier = Modifier.size(26.dp)
                        )
                        else -> Text(
                            text = label.take(4),
                            style = MaterialTheme.typography.labelSmall,
                            color = PureBlack,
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
                        .border(1.5.dp, PureBlack, CircleShape),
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
                        .border(1.dp, PureBlack, CircleShape)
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
                fontWeight = if (selected) FontWeight.Black else FontWeight.Bold
            ),
            color = inkColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 68.dp)
        )
    }
}

@Composable
private fun EditorialPermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    inkColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !granted, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = inkColor,
                fontWeight = FontWeight.Black
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = inkColor.copy(alpha = 0.72f)
            )
        }

        // Solid filled high-contrast buttons (no hollow outline chips)
        Surface(
            onClick = onClick,
            enabled = !granted,
            shape = CircleShape,
            color = if (granted) GreenSettled else PureBlack,
            border = if (granted) BorderStroke(1.dp, PureBlack) else null
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                if (granted) {
                    Icon(Icons.Filled.Check, contentDescription = "Allowed", tint = PureBlack, modifier = Modifier.size(13.dp))
                }
                Text(
                    text = if (granted) "Allowed" else "Allow",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (granted) PureBlack else SurfaceWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun EditorialSummaryRow(
    label: String,
    value: String,
    inkColor: Color,
    mutedInk: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = mutedInk
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = inkColor,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
