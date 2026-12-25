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
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.Login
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
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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

private val SetupHeroShape = RoundedCornerShape(
    topStart = 24.dp,
    topEnd = 42.dp,
    bottomStart = 42.dp,
    bottomEnd = 24.dp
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
        // Forward result.data even when resultCode != RESULT_OK so GMS auth errors display cleanly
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
                        authError = "Pick an account, enter your ID, or restore from Drive"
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
                        authError = "Enter your name"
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

    val ctaLabel = when (pagerState.currentPage) {
        0 -> "Get started"
        1 -> if (isSignInTab) "Sign in" else "Continue"
        2, 3 -> "Next"
        else -> "Start"
    }

    val ctaColor = when (pagerState.currentPage) {
        0, 4 -> GreenSettled
        1 -> if (isSignInTab) SecondaryBlue else PrimaryPurple
        2 -> SecondaryBlue
        else -> AmberOwed
    }

    val ctaIcon = when (pagerState.currentPage) {
        1 -> if (isSignInTab) Icons.AutoMirrored.Filled.Login else Icons.AutoMirrored.Filled.ArrowForward
        4 -> Icons.Filled.Check
        else -> Icons.AutoMirrored.Filled.ArrowForward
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
            .imePadding()
    ) {
        // Minimal Top Navigation Bar (NO Skip button — mandatory profile creation)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (pagerState.currentPage > 0) {
                IconButton(
                    onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A1A1F))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = OnSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.size(40.dp))
            }

            // Animated step indicator pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(SETUP_PAGE_COUNT) { idx ->
                    val isCurrent = pagerState.currentPage == idx
                    val isPast = idx < pagerState.currentPage
                    val pillWidth by animateDpAsState(
                        targetValue = if (isCurrent) 26.dp else 8.dp,
                        animationSpec = spring(dampingRatio = 0.76f, stiffness = 420f),
                        label = "step_pill_w"
                    )
                    val pillColor by animateColorAsState(
                        targetValue = when {
                            isCurrent -> PrimaryPurple
                            isPast -> GreenSettled
                            else -> OutlineVariant.copy(alpha = 0.45f)
                        },
                        animationSpec = tween(200),
                        label = "step_pill_c"
                    )
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(pillWidth)
                            .clip(CircleShape)
                            .background(pillColor)
                    )
                }
            }

            Spacer(modifier = Modifier.size(40.dp))
        }

        // Slide-by-Slide Pager (free swipe disabled so mandatory Slide 1 cannot be bypassed)
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (page) {
                    // SLIDE 0: SCULPTURAL WELCOME HERO
                    0 -> {
                        Spacer(modifier = Modifier.height(6.dp))

                        Surface(
                            shape = SetupHeroShape,
                            color = amoledSurface(PrimaryPurple),
                            border = amoledBorder(PrimaryPurple),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (!outlineOnly) {
                                    Canvas(modifier = Modifier.matchParentSize()) {
                                        drawSetupTopRightSwirl(Color.White.copy(alpha = 0.22f))
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 26.dp, vertical = 34.dp),
                                    verticalArrangement = Arrangement.spacedBy(18.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(
                                                if (outlineOnly) TrueBlack
                                                else Color.White.copy(alpha = 0.22f)
                                            )
                                            .then(
                                                if (outlineOnly) Modifier.border(
                                                    1.dp,
                                                    PrimaryPurple,
                                                    RoundedCornerShape(20.dp)
                                                ) else Modifier
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AccountBalanceWallet,
                                            contentDescription = "PayDex",
                                            tint = if (outlineOnly) PrimaryPurple else SurfaceWhite,
                                            modifier = Modifier.size(32.dp)
                                        )
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "PAYDEX",
                                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp),
                                            color = if (outlineOnly) PrimaryPurple else Color.White.copy(alpha = 0.85f),
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "Every rupee,\ntracked offline.",
                                            style = MaterialTheme.typography.displaySmall.copy(
                                                fontSize = 34.sp,
                                                lineHeight = 40.sp,
                                                letterSpacing = (-0.5).sp
                                            ),
                                            color = SurfaceWhite,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = "Fast UPI logs, clean bill splits, and private Google Drive backup when you want it.",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = if (outlineOnly) OnSurfaceVariant else Color.White.copy(alpha = 0.84f)
                                        )
                                    }
                                }
                            }
                        }

                        // Borderless sculptural feature row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            WelcomeHighlightItem(
                                icon = Icons.Filled.QrCodeScanner,
                                label = "Scan QR",
                                accent = SecondaryBlue,
                                modifier = Modifier.weight(1f)
                            )
                            WelcomeHighlightItem(
                                icon = Icons.AutoMirrored.Filled.CallSplit,
                                label = "Split",
                                accent = AmberOwed,
                                modifier = Modifier.weight(1f)
                            )
                            WelcomeHighlightItem(
                                icon = Icons.Filled.CloudOff,
                                label = "Offline",
                                accent = SoftSageText,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Returning user / Drive quick entry
                        Surface(
                            onClick = {
                                isSignInTab = true
                                scope.launch { pagerState.animateScrollToPage(1) }
                            },
                            shape = RoundedCornerShape(24.dp),
                            color = SurfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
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
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(SecondaryBlue.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (savedAccounts.isNotEmpty()) Icons.AutoMirrored.Filled.Login
                                            else Icons.Filled.CloudDownload,
                                            contentDescription = null,
                                            tint = SecondaryBlue,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = if (savedAccounts.isNotEmpty()) "Returning user?" else "Have a Drive backup?",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = OnSurface,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (savedAccounts.isNotEmpty()) {
                                                "${savedAccounts.size} saved offline ${if (savedAccounts.size == 1) "account" else "accounts"}"
                                            } else {
                                                "Restore from Google Drive"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OnSurfaceVariant
                                        )
                                    }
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
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    // SLIDE 1: MANDATORY ACCOUNT + GOOGLE DRIVE
                    1 -> {
                        SetupSlideHeader(
                            step = "1 of 4 · Required",
                            title = if (isSignInTab) "Welcome back" else "Create profile",
                            subtitle = if (isSignInTab) "Sign in offline or restore from Drive"
                            else "Required to save your ledger safely"
                        )

                        // Dark capsule switcher with solid white active pill (matches AnalyticsScreen)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .background(Color(0xFF1A1A1F))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AuthModePill(
                                label = "New user",
                                icon = Icons.Filled.PersonAdd,
                                selected = !isSignInTab,
                                onClick = {
                                    authError = null
                                    isSignInTab = false
                                },
                                modifier = Modifier.weight(1f)
                            )
                            AuthModePill(
                                label = "Sign in",
                                icon = Icons.AutoMirrored.Filled.Login,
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
                            label = "auth_tab"
                        ) { signInMode ->
                            if (!signInMode) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(28.dp),
                                        color = SurfaceContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(18.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            SetupInputRow(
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
                                            SetupInputRow(
                                                icon = Icons.Filled.AlternateEmail,
                                                iconTint = SecondaryBlue,
                                                value = accountIdInput,
                                                onValueChange = {
                                                    accountIdInput = it
                                                    authError = null
                                                },
                                                placeholder = "Phone, email, or username *",
                                                testTag = "setup_id_input",
                                                enabled = activeAccount == null
                                            )
                                            SetupInputRow(
                                                icon = Icons.Filled.AccountBalanceWallet,
                                                iconTint = SoftSageText,
                                                value = upiId,
                                                onValueChange = { upiId = it },
                                                placeholder = "UPI ID (optional)",
                                                testTag = "setup_upi_input"
                                            )
                                            if (activeAccount == null) {
                                                SetupInputRow(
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

                                    // Compact sculptural Google Drive quick connect card
                                    SetupDriveCard(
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
                                            text = "SAVED ON THIS PHONE",
                                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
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
                                                shape = RoundedCornerShape(20.dp),
                                                color = if (isPicked && !outlineOnly) SecondaryBlue.copy(alpha = 0.16f)
                                                else SurfaceContainer,
                                                border = if (isPicked) BorderStroke(1.5.dp, SecondaryBlue) else null,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(14.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(42.dp)
                                                                .clip(CircleShape)
                                                                .background(PrimaryPurple.copy(alpha = 0.22f)),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                text = acc.displayName.take(2).uppercase(),
                                                                style = MaterialTheme.typography.titleSmall,
                                                                color = PrimaryPurple,
                                                                fontWeight = FontWeight.Black
                                                            )
                                                        }
                                                        Column {
                                                            Text(
                                                                text = acc.displayName,
                                                                style = MaterialTheme.typography.titleSmall,
                                                                color = OnSurface,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                            Text(
                                                                text = "${acc.identifier} • ${acc.transactionCount} entries",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = OnSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                    if (acc.hasPin) {
                                                        Icon(Icons.Filled.Lock, contentDescription = "PIN protected", tint = AmberOwed, modifier = Modifier.size(18.dp))
                                                    } else if (isPicked) {
                                                        Icon(Icons.Filled.Check, contentDescription = "Selected", tint = SoftSageText, modifier = Modifier.size(20.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(28.dp),
                                        color = SurfaceContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(18.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            SetupInputRow(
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
                                                placeholder = "Phone, email, or username",
                                                testTag = "signin_id_input"
                                            )
                                            if (selectedSavedAccount?.hasPin != false) {
                                                SetupInputRow(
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

                                    // Compact sculptural Google Drive Restore card
                                    SetupDriveCard(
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

                        if (!authError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ErrorColor.copy(alpha = 0.14f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = authError.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ErrorColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                                )
                            }
                        }
                    }

                    // SLIDE 2: DEFAULT PAYMENT APP
                    2 -> {
                        val activeCount = installedApps.count { it.status == UpiAppStatus.UPI_READY }
                        val disabledCount = installedApps.count { it.status == UpiAppStatus.UPI_DISABLED }
                        SetupSlideHeader(
                            step = "2 of 4",
                            title = "Default app",
                            subtitle = if (disabledCount > 0) {
                                "${installedApps.size} apps found · $activeCount UPI ready"
                            } else {
                                "Used automatically for Pay & Add"
                            }
                        )

                        // Sculptural mini banner with real count & wave
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = amoledSurface(SecondaryBlue),
                            border = amoledBorder(SecondaryBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (!outlineOnly) {
                                    Canvas(modifier = Modifier.matchParentSize()) {
                                        drawSetupWaves(Color.White.copy(alpha = 0.22f))
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 16.dp),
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
                                            text = "Selected",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.8f),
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
                            shape = RoundedCornerShape(28.dp),
                            color = SurfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    maxItemsInEachRow = 4,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    SetupAppTile(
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
                                        SetupAppTile(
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
                                        text = "\"Off\" apps have UPI links disabled in their own settings; PayDex will open the UPI chooser as fallback.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberOwed
                                    )
                                }
                            }
                        }
                    }

                    // SLIDE 3: PERMISSIONS (SOLID FILLED COMPLEMENTARY BUTTONS)
                    3 -> {
                        SetupSlideHeader(
                            step = "3 of 4",
                            title = "Permissions",
                            subtitle = if (allGranted) "All 4 permissions enabled" else "$grantedCount of 4 enabled — all optional"
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "OPTIONAL ACCESS",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                                color = OnSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                            if (!allGranted) {
                                Surface(
                                    onClick = { requestAllPermissions() },
                                    shape = CircleShape,
                                    color = PrimaryPurple,
                                    modifier = Modifier.testTag("setup_allow_all_button")
                                ) {
                                    Text(
                                        text = "Allow all",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SurfaceWhite,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = GreenSettled
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = "All allowed",
                                            tint = PureBlack,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "All set",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = PureBlack,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = SurfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SetupPermissionRow(
                                    icon = Icons.Filled.CameraAlt,
                                    accent = PrimaryPurple,
                                    buttonTextColor = SurfaceWhite,
                                    title = "Camera",
                                    subtitle = "Scan QR & receipt photos",
                                    granted = camGranted,
                                    onClick = { if (!camGranted) singlePermissionLauncher.launch(Manifest.permission.CAMERA) }
                                )
                                HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))
                                SetupPermissionRow(
                                    icon = Icons.Filled.Mic,
                                    accent = SecondaryBlue,
                                    buttonTextColor = PureBlack,
                                    title = "Microphone",
                                    subtitle = "Voice notes & transcribe",
                                    granted = micGranted,
                                    onClick = { if (!micGranted) singlePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                )
                                HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))
                                SetupPermissionRow(
                                    icon = Icons.Filled.Contacts,
                                    accent = OrangePayment,
                                    buttonTextColor = SurfaceWhite,
                                    title = "Contacts",
                                    subtitle = "Match saved names on QR",
                                    granted = contactsGranted,
                                    onClick = { if (!contactsGranted) singlePermissionLauncher.launch(Manifest.permission.READ_CONTACTS) }
                                )
                                HorizontalDivider(color = OutlineVariant.copy(alpha = 0.2f))
                                SetupPermissionRow(
                                    icon = Icons.Filled.LocationOn,
                                    accent = AmberOwed,
                                    buttonTextColor = PureBlack,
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

                        Text(
                            text = "You can change these anytime in Android Settings.",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnSurfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    // SLIDE 4: ALL SET SUMMARY
                    4 -> {
                        SetupSlideHeader(
                            step = "4 of 4",
                            title = "All set",
                            subtitle = "Review your setup & start tracking"
                        )

                        Surface(
                            shape = RoundedCornerShape(30.dp),
                            color = SurfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                SummaryLine(
                                    icon = Icons.Filled.Person,
                                    label = "Profile",
                                    value = name.ifBlank { activeAccount?.displayName ?: "Required" },
                                    accent = PrimaryPurple
                                )
                                HorizontalDivider(color = OutlineVariant.copy(alpha = 0.18f))
                                SummaryLine(
                                    icon = Icons.Filled.AlternateEmail,
                                    label = "Account ID",
                                    value = accountIdInput.ifBlank { activeAccount?.identifier ?: "—" },
                                    accent = SecondaryBlue
                                )
                                HorizontalDivider(color = OutlineVariant.copy(alpha = 0.18f))

                                // Google Drive row with quick Connect pill when not connected
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (driveSyncState.connected) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                            contentDescription = null,
                                            tint = if (driveSyncState.connected) SoftSageText else SecondaryBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text("Google Drive", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                                    }
                                    if (driveSyncState.connected) {
                                        Text(
                                            text = "Connected",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SoftSageText,
                                            fontWeight = FontWeight.Bold
                                        )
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
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = OutlineVariant.copy(alpha = 0.18f))

                                // Default app row with real icon
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = AmberOwed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text("Default app", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                                    }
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
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Filled.Payments,
                                                contentDescription = selectedApp,
                                                tint = SoftSageText,
                                                modifier = Modifier.size(18.dp)
                                            )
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

                                HorizontalDivider(color = OutlineVariant.copy(alpha = 0.18f))
                                SummaryLine(
                                    icon = Icons.Filled.VerifiedUser,
                                    label = "Permissions",
                                    value = "$grantedCount / 4 allowed",
                                    accent = AmberOwed
                                )
                            }
                        }

                        // Pure Black quick toggle
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = SurfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { pureBlackChoice = !pureBlackChoice }
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                                        Text("True #000000 for AMOLED", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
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
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // Sticky Bottom Action CTA
        val ctaInteraction = remember { MutableInteractionSource() }
        val ctaInk = if (outlineOnly) ctaColor else PureBlack
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(amoledCanvas())
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .navigationBarsPadding()
        ) {
            Button(
                onClick = { handlePrimaryAction() },
                shape = RoundedCornerShape(26.dp),
                border = amoledBorder(ctaColor),
                colors = ButtonDefaults.buttonColors(
                    containerColor = amoledSurface(ctaColor),
                    contentColor = ctaInk
                ),
                contentPadding = PaddingValues(horizontal = 26.dp),
                interactionSource = ctaInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .m3PressScale(ctaInteraction, scaleDown = 0.96f)
                    .testTag(if (pagerState.currentPage == 4) "setup_start_button" else "setup_next_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ctaLabel,
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp),
                        color = ctaInk,
                        fontWeight = FontWeight.Black
                    )
                    Icon(
                        imageVector = ctaIcon,
                        contentDescription = ctaLabel,
                        tint = ctaInk,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupDriveCard(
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
        shape = RoundedCornerShape(24.dp),
        color = amoledSurface(cardColor),
        border = amoledBorder(cardColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (!outlineOnly) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawSetupTopRightSwirl(Color.White.copy(alpha = 0.18f))
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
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
                        modifier = Modifier.weight(1f)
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
                                    isRestoreMode -> "Restore your private backup"
                                    connected -> "Connected • private backup"
                                    else -> "Optional hidden cloud backup"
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
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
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
                                        isBusy && isRestoreMode -> "Restoring"
                                        isBusy -> "Linking"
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
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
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
private fun SetupSlideHeader(step: String, title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = step.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
            color = PrimaryPurple,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = SurfaceWhite,
            fontWeight = FontWeight.Black
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = OnSurfaceVariant
        )
    }
}

@Composable
private fun WelcomeHighlightItem(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SurfaceContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 18.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = OnSurface,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AuthModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) SurfaceWhite else Color.Transparent,
        modifier = modifier.height(42.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = if (selected) PureBlack else Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) PureBlack else Color.White.copy(alpha = 0.72f),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SetupAppTile(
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
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.width(66.dp)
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
                        selected -> PrimaryPurple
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
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (selected) PrimaryPurple else OnSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 68.dp)
        )
    }
}

@Composable
private fun SummaryLine(icon: ImageVector, label: String, value: String, accent: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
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

@Composable
private fun SetupInputRow(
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
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = if (enabled) OnSurface else OnSurfaceVariant,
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
    buttonTextColor: Color,
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = !granted, onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = OnSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
            }
        }

        // Solid filled complementary color buttons (no hollow outline chips)
        Surface(
            shape = CircleShape,
            color = if (granted) GreenSettled else accent,
            onClick = onClick,
            enabled = !granted
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                if (granted) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = "Allowed",
                        tint = PureBlack,
                        modifier = Modifier.size(14.dp)
                    )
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

private fun DrawScope.drawSetupTopRightSwirl(color: Color) {
    val cx = size.width * 0.92f
    val cy = size.height * 0.12f
    val baseR = size.minDimension * 0.22f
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
