package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import com.example.ui.components.FloatingAddButton
import com.example.ui.components.FloatingNavPill
import com.example.ui.components.FloatingScanQrButton
import com.example.ui.components.FloatingWalletButton
import com.example.ui.components.NavDestination
import com.example.ui.components.PayDexMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.db.AppDatabase
import com.example.data.repository.PayDexRepository
import com.example.ui.screens.AddIndividualSheet
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AppLockOverlay
import com.example.ui.screens.BentoLedgerScreen
import com.example.ui.screens.CreateGroupSheet
import com.example.ui.screens.EnterAmountScreen
import com.example.ui.screens.GroupDetailScreen
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.MyQrsScreen
import com.example.ui.screens.NotificationsCenterSheet
import com.example.ui.screens.PaymentDetailScreen
import com.example.ui.screens.PaymentSuccessDialog
import com.example.ui.screens.PeopleScreen
import com.example.ui.screens.PersonDetailScreen
import com.example.ui.screens.ProfileSettingsSheet
import com.example.ui.screens.ReceiptViewerModal
import com.example.ui.screens.RecordCashScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SelectGroupScreen
import com.example.ui.screens.SelectIndividualsScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.SetupScreen
import com.example.ui.screens.SplitBreakdownScreen
import com.example.ui.screens.QrEditorScreen
import com.example.ui.screens.SplitPaymentScreen
import com.example.ui.screens.WalletSheet
import com.example.ui.screens.SplitSelectModal
import com.example.ui.screens.SwitchPayeeSheet
import com.example.ui.theme.MyApplicationTheme
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurpleLight
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SurfaceContainerHighest
import com.example.ui.theme.amoledBorder
import com.example.ui.theme.amoledCanvas
import com.example.ui.theme.amoledSurface
import com.example.ui.viewmodel.PayDexViewModel
import com.example.ui.viewmodel.ScreenState

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        val db = AppDatabase.getDatabase(applicationContext)
        val repository = PayDexRepository(db.transactionDao(), applicationContext)

        setContent {
            val viewModel: PayDexViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        return PayDexViewModel(repository) as T
                    }
                }
            )
            val settings by viewModel.appSettings.collectAsStateWithLifecycle()

            MyApplicationTheme(
                amoledMode = settings.amoledMode,
                outlineMode = settings.outlineMode,
                hapticsEnabled = settings.hapticsEnabled,
                glassStrength = settings.glassStrength
            ) {
                PayDexApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun PayDexApp(viewModel: PayDexViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val showSplitSelectModal by viewModel.showSplitSelectModal.collectAsStateWithLifecycle()
    val showPaymentSuccess by viewModel.showPaymentSuccess.collectAsStateWithLifecycle()
    val showAddIndividualSheet by viewModel.showAddIndividualSheet.collectAsStateWithLifecycle()
    val showCreateGroupSheet by viewModel.showCreateGroupSheet.collectAsStateWithLifecycle()
    val showProfileSheet by viewModel.showProfileSheet.collectAsStateWithLifecycle()
    val showWalletSheet by viewModel.showWalletSheet.collectAsStateWithLifecycle()
    val showSettingsSheet by viewModel.showSettingsSheet.collectAsStateWithLifecycle()
    val showSetupOverride by viewModel.showSetupOverride.collectAsStateWithLifecycle()
    val settings by viewModel.appSettings.collectAsStateWithLifecycle()
    val showSetup = !settings.setupCompleted || showSetupOverride
    val showNotificationsSheet by viewModel.showNotificationsSheet.collectAsStateWithLifecycle()
    val showSwitchPayeeSheet by viewModel.showSwitchPayeeSheet.collectAsStateWithLifecycle()
    val showReceiptViewerModal by viewModel.showReceiptViewerModal.collectAsStateWithLifecycle()
    val appLockState by viewModel.appLockState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val rootTabs = remember {
        setOf(ScreenState.HOME, ScreenState.JOURNAL, ScreenState.PEOPLE, ScreenState.GROUPS)
    }
    // Hoisted scroll states so switching tabs or visiting details NEVER resets scroll position
    val homeScrollState = rememberScrollState()
    val journalListState = rememberLazyListState()
    val peopleListState = rememberLazyListState()
    val groupsListState = rememberLazyListState()
    val canvasColor = amoledCanvas()
    val showAppLock = !showSetup && appLockState.enabled && !appLockState.isUnlocked

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short
            )
            viewModel.clearSnackbar()
        }
    }

    // Predictive back / custom navigation backstack handler
    BackHandler(enabled = !showSetup && !showAppLock && (currentScreen != ScreenState.HOME || showSplitSelectModal || showPaymentSuccess || showAddIndividualSheet || showCreateGroupSheet || showProfileSheet || showWalletSheet || showSettingsSheet || showNotificationsSheet || showSwitchPayeeSheet || showReceiptViewerModal)) {
        viewModel.navigateBack()
    }

    val targetSnackbarBottomOffset = when (currentScreen) {
        ScreenState.HOME, ScreenState.JOURNAL, ScreenState.PEOPLE, ScreenState.GROUPS -> 152.dp
        ScreenState.ENTER_AMOUNT, ScreenState.RECORD_CASH, ScreenState.SPLIT_PAYMENT -> 104.dp
        else -> 16.dp
    }
    val snackbarBottomOffset by animateDpAsState(
        targetValue = targetSnackbarBottomOffset,
        animationSpec = tween(220, easing = PayDexMotion.EmphasizedDecel),
        label = "snackbar_bottom_offset"
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = snackbarBottomOffset, start = 16.dp, end = 16.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(18.dp),
                    containerColor = amoledSurface(SurfaceContainerHighest),
                    contentColor = OnSurface,
                    actionColor = PrimaryPurpleLight,
                    modifier = Modifier
                        .animateContentSize(
                            animationSpec = tween(200, easing = PayDexMotion.EmphasizedDecel)
                        )
                        .border(
                            width = 1.dp,
                            color = OutlineVariant.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(18.dp)
                        )
                )
            }
        },
        modifier = Modifier
            .fillMaxSize()
            .background(canvasColor)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(canvasColor)
        ) {
            AnimatedContent(
                targetState = showSetup,
                transitionSpec = {
                    (fadeIn(tween(240, easing = PayDexMotion.EmphasizedDecel)) +
                        scaleIn(initialScale = 0.985f, animationSpec = tween(260, easing = PayDexMotion.EmphasizedDecel))) togetherWith
                        fadeOut(tween(160, easing = PayDexMotion.AccelerateExit)) using
                        SizeTransform(clip = false)
                },
                label = "setup_gate_transition"
            ) { isSetupVisible ->
                if (isSetupVisible) {
                    SetupScreen(viewModel = viewModel)
                } else {
                    val hazeState = rememberHazeState()
                    Box(modifier = Modifier.fillMaxSize()) {
                        AnimatedContent(
                            targetState = currentScreen,
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeSource(state = hazeState),
                            transitionSpec = {
                                val isTabSwitch = initialState in rootTabs && targetState in rootTabs
                                val isReturningHome = targetState == ScreenState.HOME && initialState !in rootTabs
                                val transition = when {
                                    isTabSwitch -> {
                                        (fadeIn(tween(210, easing = PayDexMotion.EmphasizedDecel)) +
                                            scaleIn(initialScale = 0.985f, animationSpec = tween(210, easing = PayDexMotion.EmphasizedDecel))) togetherWith
                                            fadeOut(tween(130, easing = PayDexMotion.AccelerateExit))
                                    }
                                    isReturningHome || targetState in rootTabs -> {
                                        (fadeIn(tween(240, easing = PayDexMotion.EmphasizedDecel)) +
                                            slideInHorizontally(tween(260, easing = PayDexMotion.EmphasizedDecel)) { -it / 10 }) togetherWith
                                            (fadeOut(tween(170, easing = PayDexMotion.AccelerateExit)) +
                                                slideOutHorizontally(tween(200, easing = PayDexMotion.AccelerateExit)) { it / 10 })
                                    }
                                    targetState == ScreenState.SCANNER || targetState == ScreenState.RECORD_CASH || targetState == ScreenState.ENTER_AMOUNT -> {
                                        (fadeIn(tween(250, easing = PayDexMotion.EmphasizedDecel)) +
                                            slideInVertically(tween(270, easing = PayDexMotion.EmphasizedDecel)) { it / 16 }) togetherWith
                                            (fadeOut(tween(160, easing = PayDexMotion.AccelerateExit)) +
                                                scaleOut(targetScale = 0.98f, animationSpec = tween(160, easing = PayDexMotion.AccelerateExit)))
                                    }
                                    else -> {
                                        (fadeIn(tween(240, easing = PayDexMotion.EmphasizedDecel)) +
                                            slideInHorizontally(tween(260, easing = PayDexMotion.EmphasizedDecel)) { it / 10 }) togetherWith
                                            (fadeOut(tween(160, easing = PayDexMotion.AccelerateExit)) +
                                                slideOutHorizontally(tween(190, easing = PayDexMotion.AccelerateExit)) { -it / 14 })
                                    }
                                }
                                transition using SizeTransform(clip = false)
                            },
                            label = "screen_transition"
                        ) { screen ->
                            when (screen) {
                                ScreenState.HOME -> HomeScreen(viewModel = viewModel, scrollState = homeScrollState)
                                ScreenState.SCANNER -> ScannerScreen(viewModel = viewModel)
                                ScreenState.MY_QRS -> MyQrsScreen(viewModel = viewModel)
                                ScreenState.EDIT_QR -> QrEditorScreen(viewModel = viewModel)
                                ScreenState.ENTER_AMOUNT -> EnterAmountScreen(viewModel = viewModel)
                                ScreenState.RECORD_CASH -> RecordCashScreen(viewModel = viewModel)
                                ScreenState.PEOPLE -> PeopleScreen(viewModel = viewModel, listState = peopleListState)
                                ScreenState.GROUPS -> GroupsScreen(viewModel = viewModel, listState = groupsListState)
                                ScreenState.SELECT_GROUP -> SelectGroupScreen(viewModel = viewModel)
                                ScreenState.SELECT_INDIVIDUALS -> SelectIndividualsScreen(viewModel = viewModel)
                                ScreenState.SPLIT_PAYMENT -> SplitPaymentScreen(viewModel = viewModel)
                                ScreenState.JOURNAL -> JournalScreen(viewModel = viewModel, listState = journalListState)
                                ScreenState.ANALYTICS -> AnalyticsScreen(viewModel = viewModel)
                                ScreenState.PAYMENT_DETAIL -> PaymentDetailScreen(viewModel = viewModel)
                                ScreenState.SPLIT_BREAKDOWN -> SplitBreakdownScreen(viewModel = viewModel)
                                ScreenState.BENTO_LEDGER -> BentoLedgerScreen(viewModel = viewModel)
                                ScreenState.PERSON_DETAIL -> PersonDetailScreen(viewModel = viewModel)
                                ScreenState.GROUP_DETAIL -> GroupDetailScreen(viewModel = viewModel)
                            }
                        }

                        // Persistent floating Scan QR button & bottom nav pill anchored across root tabs
                        AnimatedVisibility(
                            visible = currentScreen in rootTabs,
                            enter = fadeIn(tween(200, easing = PayDexMotion.EmphasizedDecel)) +
                                slideInVertically(tween(220, easing = PayDexMotion.EmphasizedDecel)) { it / 4 },
                            exit = fadeOut(tween(130, easing = PayDexMotion.AccelerateExit)) +
                                slideOutVertically(tween(150, easing = PayDexMotion.AccelerateExit)) { it / 4 },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            val activeDest = when (currentScreen) {
                                ScreenState.JOURNAL -> NavDestination.JOURNAL
                                ScreenState.PEOPLE -> NavDestination.PEOPLE
                                ScreenState.GROUPS -> NavDestination.GROUPS
                                else -> NavDestination.HOME
                            }
                            Box(modifier = Modifier.fillMaxSize()) {
                                if (currentScreen == ScreenState.HOME) {
                                    FloatingWalletButton(
                                        onClick = { viewModel.openWalletSheet() },
                                        hazeState = hazeState,
                                        modifier = Modifier.align(androidx.compose.ui.Alignment.BottomStart)
                                    )
                                } else {
                                    FloatingAddButton(
                                        onClick = {
                                            when (currentScreen) {
                                                ScreenState.PEOPLE -> viewModel.openAddIndividualSheet(null)
                                                ScreenState.GROUPS -> viewModel.openCreateGroupSheet()
                                                else -> viewModel.openRecordCashScreen()
                                            }
                                        },
                                        hazeState = hazeState,
                                        testTag = when (currentScreen) {
                                            ScreenState.PEOPLE -> "add_individual_fab"
                                            ScreenState.GROUPS -> "create_group_fab"
                                            ScreenState.JOURNAL -> "record_cash_fab"
                                            else -> "floating_add_fab"
                                        },
                                        modifier = Modifier.align(androidx.compose.ui.Alignment.BottomStart)
                                    )
                                }
                                FloatingScanQrButton(
                                    onClick = { viewModel.navigateTo(ScreenState.SCANNER) },
                                    hazeState = hazeState,
                                    modifier = Modifier.align(androidx.compose.ui.Alignment.BottomEnd)
                                )
                                FloatingNavPill(
                                    currentDestination = activeDest,
                                    hazeState = hazeState,
                                    onNavigate = { dest ->
                                        when (dest) {
                                            NavDestination.HOME -> viewModel.navigateToTab(ScreenState.HOME)
                                            NavDestination.JOURNAL -> viewModel.navigateToTab(ScreenState.JOURNAL)
                                            NavDestination.PEOPLE -> viewModel.navigateToTab(ScreenState.PEOPLE)
                                            NavDestination.GROUPS -> viewModel.navigateToTab(ScreenState.GROUPS)
                                        }
                                    },
                                    modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
                                )
                            }
                        }
                    }
                }
            }

            // Modal Overlays
            if (showSplitSelectModal) {
                SplitSelectModal(viewModel = viewModel)
            }

            AnimatedVisibility(
                visible = showPaymentSuccess,
                enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.9f, animationSpec = tween(260, easing = PayDexMotion.EmphasizedDecel)),
                exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.94f, animationSpec = tween(150))
            ) {
                PaymentSuccessDialog(viewModel = viewModel)
            }

            if (showAddIndividualSheet) {
                AddIndividualSheet(viewModel = viewModel)
            }

            if (showCreateGroupSheet) {
                CreateGroupSheet(viewModel = viewModel)
            }

            if (showProfileSheet) {
                ProfileSettingsSheet(viewModel = viewModel)
            }

            if (showWalletSheet) {
                WalletSheet(
                    viewModel = viewModel,
                    onDismiss = { viewModel.closeWalletSheet() }
                )
            }

            if (showSettingsSheet) {
                SettingsSheet(viewModel = viewModel)
            }

            if (showNotificationsSheet) {
                NotificationsCenterSheet(viewModel = viewModel)
            }

            if (showSwitchPayeeSheet) {
                SwitchPayeeSheet(viewModel = viewModel)
            }

            if (showReceiptViewerModal) {
                ReceiptViewerModal(viewModel = viewModel)
            }

            // App Lock Overlay (PIN + Fingerprint) above app content
            AnimatedVisibility(
                visible = showAppLock,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180))
            ) {
                AppLockOverlay(
                    biometricEnabled = appLockState.biometricEnabled,
                    hasPin = appLockState.hasPin,
                    onUnlockWithPin = { pin -> viewModel.unlockWithPin(pin) },
                    onBiometricUnlocked = { viewModel.unlockWithBiometric() }
                )
            }
        }
    }
}
