package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import com.example.ui.components.PayDexMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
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
import com.example.ui.screens.BentoLedgerScreen
import com.example.ui.screens.CreateGroupSheet
import com.example.ui.screens.EnterAmountScreen
import com.example.ui.screens.GroupDetailScreen
import com.example.ui.screens.GroupsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.JournalScreen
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
import com.example.ui.screens.SplitBreakdownScreen
import com.example.ui.screens.SplitPaymentScreen
import com.example.ui.screens.SplitSelectModal
import com.example.ui.screens.SwitchPayeeSheet
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.PureBlack
import com.example.ui.theme.amoledBorder
import com.example.ui.theme.amoledCanvas
import com.example.ui.theme.amoledSurface
import com.example.ui.viewmodel.PayDexViewModel
import com.example.ui.viewmodel.ScreenState

class MainActivity : ComponentActivity() {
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
                amoledMinimalOutlines = settings.amoledMinimalOutlines,
                hapticsEnabled = settings.hapticsEnabled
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
    val showSettingsSheet by viewModel.showSettingsSheet.collectAsStateWithLifecycle()
    val showNotificationsSheet by viewModel.showNotificationsSheet.collectAsStateWithLifecycle()
    val showSwitchPayeeSheet by viewModel.showSwitchPayeeSheet.collectAsStateWithLifecycle()
    val showReceiptViewerModal by viewModel.showReceiptViewerModal.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val rootTabOrder = remember {
        mapOf(
            ScreenState.HOME to 0,
            ScreenState.JOURNAL to 1,
            ScreenState.PEOPLE to 2,
            ScreenState.GROUPS to 3
        )
    }
    val rootTabs = rootTabOrder.keys
    val canvasColor = amoledCanvas()

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Predictive back / custom navigation backstack handler
    BackHandler(enabled = currentScreen != ScreenState.HOME || showSplitSelectModal || showPaymentSuccess || showAddIndividualSheet || showCreateGroupSheet || showProfileSheet || showSettingsSheet || showNotificationsSheet || showSwitchPayeeSheet || showReceiptViewerModal) {
        viewModel.navigateBack()
    }

    val snackbarBottomOffset = when (currentScreen) {
        ScreenState.HOME, ScreenState.JOURNAL, ScreenState.PEOPLE, ScreenState.GROUPS -> 152.dp
        ScreenState.ENTER_AMOUNT, ScreenState.RECORD_CASH, ScreenState.SPLIT_PAYMENT -> 104.dp
        else -> 16.dp
    }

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
                    shape = RoundedCornerShape(16.dp),
                    containerColor = amoledSurface(com.example.ui.theme.SurfaceContainerHighest),
                    contentColor = com.example.ui.theme.OnSurface,
                    actionColor = com.example.ui.theme.PrimaryPurpleLight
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
                targetState = currentScreen,
                transitionSpec = {
                    val isTabSwitch = initialState in rootTabs && targetState in rootTabs
                    val isReturningHome = targetState == ScreenState.HOME && initialState !in rootTabs
                    when {
                        isTabSwitch -> {
                            val fromIdx = rootTabOrder[initialState] ?: 0
                            val toIdx = rootTabOrder[targetState] ?: 0
                            val dir = if (toIdx >= fromIdx) 1 else -1
                            (slideInHorizontally(tween(260, easing = PayDexMotion.EmphasizedDecel)) { dir * it / 4 } +
                                fadeIn(tween(220, easing = PayDexMotion.EmphasizedDecel)) +
                                scaleIn(initialScale = 0.96f, animationSpec = tween(260, easing = PayDexMotion.EmphasizedDecel))) togetherWith
                                (slideOutHorizontally(tween(200, easing = PayDexMotion.AccelerateExit)) { -dir * it / 5 } +
                                    fadeOut(tween(140, easing = PayDexMotion.AccelerateExit)) +
                                    scaleOut(targetScale = 0.96f, animationSpec = tween(180)))
                        }
                        isReturningHome || targetState in rootTabs -> {
                            (fadeIn(tween(240, easing = PayDexMotion.EmphasizedDecel)) +
                                slideInHorizontally(tween(260, easing = PayDexMotion.EmphasizedDecel)) { -it / 10 }) togetherWith
                                (fadeOut(tween(180, easing = PayDexMotion.AccelerateExit)) +
                                    slideOutHorizontally(tween(200, easing = PayDexMotion.AccelerateExit)) { it / 8 })
                        }
                        targetState == ScreenState.SCANNER || targetState == ScreenState.RECORD_CASH || targetState == ScreenState.ENTER_AMOUNT -> {
                            (fadeIn(tween(260, easing = PayDexMotion.EmphasizedDecel)) +
                                slideInVertically(tween(280, easing = PayDexMotion.EmphasizedDecel)) { it / 14 }) togetherWith
                                (fadeOut(tween(170, easing = PayDexMotion.AccelerateExit)) +
                                    scaleOut(targetScale = 0.97f, animationSpec = tween(170)))
                        }
                        else -> {
                            (fadeIn(tween(240, easing = PayDexMotion.EmphasizedDecel)) +
                                slideInHorizontally(tween(280, easing = PayDexMotion.EmphasizedDecel)) { it / 9 }) togetherWith
                                (fadeOut(tween(160, easing = PayDexMotion.AccelerateExit)) +
                                    slideOutHorizontally(tween(180, easing = PayDexMotion.AccelerateExit)) { -it / 12 })
                        }
                    }
                },
                label = "screen_transition"
            ) { screen ->
                when (screen) {
                    ScreenState.HOME -> HomeScreen(viewModel = viewModel)
                    ScreenState.SCANNER -> ScannerScreen(viewModel = viewModel)
                    ScreenState.ENTER_AMOUNT -> EnterAmountScreen(viewModel = viewModel)
                    ScreenState.RECORD_CASH -> RecordCashScreen(viewModel = viewModel)
                    ScreenState.PEOPLE -> PeopleScreen(viewModel = viewModel)
                    ScreenState.GROUPS -> GroupsScreen(viewModel = viewModel)
                    ScreenState.SELECT_GROUP -> SelectGroupScreen(viewModel = viewModel)
                    ScreenState.SELECT_INDIVIDUALS -> SelectIndividualsScreen(viewModel = viewModel)
                    ScreenState.SPLIT_PAYMENT -> SplitPaymentScreen(viewModel = viewModel)
                    ScreenState.JOURNAL -> JournalScreen(viewModel = viewModel)
                    ScreenState.PAYMENT_DETAIL -> PaymentDetailScreen(viewModel = viewModel)
                    ScreenState.SPLIT_BREAKDOWN -> SplitBreakdownScreen(viewModel = viewModel)
                    ScreenState.BENTO_LEDGER -> BentoLedgerScreen(viewModel = viewModel)
                    ScreenState.PERSON_DETAIL -> PersonDetailScreen(viewModel = viewModel)
                    ScreenState.GROUP_DETAIL -> GroupDetailScreen(viewModel = viewModel)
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
        }
    }
}
