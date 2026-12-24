package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Transcribe
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.components.PayDexMotion
import com.example.ui.components.PaymentAppsSheet
import com.example.ui.components.PhotoSourceSheet
import com.example.ui.components.PulsingDot
import com.example.ui.components.createReceiptPhotoUri
import com.example.ui.components.m3PressScale
import com.example.ui.components.staggeredEntrance
import com.example.ui.components.topographicTexture
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.ErrorColor
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.HankenGrotesk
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
import com.example.ui.viewmodel.ScreenState
import com.example.util.LocationHelper
import com.example.util.SpeechToTextController
import com.example.util.UpiAppsHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun RecordCashScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val draft by viewModel.draftPayment.collectAsStateWithLifecycle()
    val customApps by viewModel.customPaymentApps.collectAsStateWithLifecycle()
    val editingTxId by viewModel.editingTransactionId.collectAsStateWithLifecycle()
    val isEditMode = editingTxId != null
    val currentTimestamp by viewModel.recordCashTimestamp.collectAsStateWithLifecycle()
    val recordStatus by viewModel.recordCashStatus.collectAsStateWithLifecycle()

    var showLocationDialog by remember { mutableStateOf(false) }
    var showPhotoSourceSheet by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var isLockingLocation by remember { mutableStateOf(false) }
    var showAddAppDialog by remember { mutableStateOf(false) }
    var showAllAppsSheet by remember { mutableStateOf(false) }
    var customAppName by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()

    var isTranscribing by remember { mutableStateOf(false) }
    var noteBeforeDictation by remember { mutableStateOf("") }

    val dateFormatter = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
    val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val installedUpiApps = remember(context) { UpiAppsHelper.getInstalledUpiApps(context) }

    val speechFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                val base = draft.note.trim()
                viewModel.updateDraftNote(if (base.isEmpty()) spoken else "$base $spoken")
            }
        }
    }

    val speechController = remember(context) {
        SpeechToTextController(
            context = context,
            onListeningChanged = { listening -> isTranscribing = listening },
            onResult = { spoken ->
                val base = noteBeforeDictation.trim()
                viewModel.updateDraftNote(if (base.isEmpty()) spoken else "$base $spoken")
            },
            onError = { msg -> viewModel.showToastMessage(msg) }
        )
    }

    DisposableEffect(speechController) {
        onDispose { speechController.destroy() }
    }

    fun startTranscribe() {
        if (draft.isRecordingVoice) viewModel.stopRecordingVoiceNote(context)
        noteBeforeDictation = draft.note
        if (speechController.isAvailable()) {
            speechController.start()
        } else {
            try {
                speechFallbackLauncher.launch(SpeechToTextController.buildFallbackIntent())
            } catch (_: Exception) {
                viewModel.showToastMessage("Speech recognition unavailable")
            }
        }
    }

    val transcribePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) startTranscribe()
        else viewModel.showToastMessage("Microphone permission required")
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) viewModel.startRecordingVoiceNote(context)
        else viewModel.showToastMessage("Microphone permission required")
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) viewModel.attachReceipt(uri.toString())
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.attachReceipt(uri.toString())
        }
        pendingCameraUri = null
    }

    fun launchCameraForReceipt() {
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
        if (granted) launchCameraForReceipt()
        else viewModel.showToastMessage("Camera permission required")
    }

    fun triggerLocationLock(onLocked: (String, Double, Double) -> Unit = { _, _, _ -> }) {
        isLockingLocation = true
        coroutineScope.launch {
            val captured = LocationHelper.lockCurrentLocation(context)
            isLockingLocation = false
            if (captured != null) {
                viewModel.updateDraftLocationWithCoords(
                    location = captured.placeName,
                    latitude = captured.latitude,
                    longitude = captured.longitude
                )
                onLocked(captured.placeName, captured.latitude, captured.longitude)
                viewModel.showToastMessage("Location locked")
            } else {
                viewModel.showToastMessage("Turn on GPS to lock location")
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) triggerLocationLock()
        else viewModel.showToastMessage("Location permission required")
    }

    fun handleTranscribeClick() {
        if (isTranscribing) {
            speechController.stop()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) startTranscribe()
        else transcribePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    fun handleVoiceNoteClick() {
        if (isTranscribing) speechController.stop()
        if (draft.isRecordingVoice) {
            viewModel.stopRecordingVoiceNote(context)
        } else if (!draft.hasVoiceNote) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) viewModel.startRecordingVoiceNote(context)
            else recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            viewModel.toggleVoicePlayback(context)
        }
    }

    fun showDatePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = currentTimestamp }
        DatePickerDialog(
            context,
            { _, y, m, d ->
                cal.set(y, m, d)
                viewModel.updateRecordCashTimestamp(cal.timeInMillis)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun showTimePicker() {
        val cal = Calendar.getInstance().apply { timeInMillis = currentTimestamp }
        TimePickerDialog(
            context,
            { _, h, min ->
                cal.set(Calendar.HOUR_OF_DAY, h)
                cal.set(Calendar.MINUTE, min)
                viewModel.updateRecordCashTimestamp(cal.timeInMillis)
            },
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            false
        ).show()
    }

    val outlineOnly = LocalOutlineMode.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(amoledCanvas())
            .statusBarsPadding()
            .imePadding()
    ) {
        // M3 Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = {
                    if (isTranscribing) speechController.stop()
                    viewModel.clearEditingTransaction()
                    viewModel.navigateBack()
                },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = SurfaceContainerHigh,
                    contentColor = OnSurface
                ),
                modifier = Modifier
                    .size(44.dp)
                    .testTag("record_cash_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back"
                )
            }

            Text(
                text = if (isEditMode) "Edit" else "Add",
                style = MaterialTheme.typography.headlineMedium,
                color = OnSurface,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.size(44.dp))
        }

        // Scrollable Body
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = 4.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Unified Hero Composer Card: Payee + Big Amount + Status/Split Row
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = neutralSurface(SurfaceContainer),
                border = amoledBorder(PrimaryPurple, normalWidth = 1.dp, normalColor = OutlineVariant.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .staggeredEntrance(0)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (!outlineOnly) Modifier.topographicTexture(Color.White.copy(alpha = 0.045f)) else Modifier)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Payee row with vibrant Scan & Edit M3 FilledIconButtons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("record_cash_payee_header"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val payeeInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = { viewModel.openSwitchPayeeSheet() },
                            shape = RoundedCornerShape(18.dp),
                            color = Color.Transparent,
                            interactionSource = payeeInteraction,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                                .m3PressScale(payeeInteraction, scaleDown = 0.97f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(SurfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = if (draft.payeeName.isNotBlank() && draft.payeeName != "Expense") PrimaryPurple else OnSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (draft.payeeName.isNotBlank() && draft.payeeName != "Expense") draft.payeeName else "Payee",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (draft.payeeName.isNotBlank() && draft.payeeName != "Expense") SurfaceWhite else OnSurfaceVariant,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = draft.payeeUpiId.ifBlank { "Tap to pick or enter" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnSurfaceVariant.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val scanInteraction = remember { MutableInteractionSource() }
                            FilledIconButton(
                                onClick = { viewModel.navigateTo(ScreenState.SCANNER) },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = if (outlineOnly) TrueBlack else PrimaryPurple,
                                    contentColor = if (outlineOnly) PrimaryPurple else SurfaceWhite
                                ),
                                interactionSource = scanInteraction,
                                modifier = Modifier
                                    .size(44.dp)
                                    .then(if (outlineOnly) Modifier.border(1.dp, PrimaryPurple, CircleShape) else Modifier)
                                    .m3PressScale(scanInteraction, scaleDown = 0.9f)
                                    .testTag("record_cash_scan_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.QrCodeScanner,
                                    contentDescription = "Scan QR",
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            val editInteraction = remember { MutableInteractionSource() }
                            FilledIconButton(
                                onClick = { viewModel.openSwitchPayeeSheet() },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = if (outlineOnly) TrueBlack else AmberOwed,
                                    contentColor = if (outlineOnly) AmberOwed else PureBlack
                                ),
                                interactionSource = editInteraction,
                                modifier = Modifier
                                    .size(44.dp)
                                    .then(if (outlineOnly) Modifier.border(1.dp, AmberOwed, CircleShape) else Modifier)
                                    .m3PressScale(editInteraction, scaleDown = 0.9f)
                                    .testTag("record_cash_edit_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit Payee",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = OutlineVariant.copy(alpha = 0.28f))

                    // Big Hero Amount
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "₹",
                            fontFamily = HankenGrotesk,
                            fontWeight = FontWeight.Black,
                            fontSize = 46.sp,
                            color = OnSurface.copy(alpha = 0.72f),
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        BasicTextField(
                            value = draft.amountText,
                            onValueChange = { viewModel.updateDraftAmount(it) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            textStyle = TextStyle(
                                fontFamily = HankenGrotesk,
                                fontWeight = FontWeight.Black,
                                fontSize = 54.sp,
                                color = SurfaceWhite,
                                textAlign = TextAlign.Start
                            ),
                            cursorBrush = SolidColor(PrimaryPurple),
                            singleLine = true,
                            modifier = Modifier
                                .width(IntrinsicSize.Min)
                                .defaultMinSize(minWidth = 38.dp)
                                .widthIn(max = 260.dp)
                                .testTag("record_cash_amount_input"),
                            decorationBox = { innerTextField ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (draft.amountText.isEmpty()) {
                                        Text(
                                            text = "0",
                                            fontFamily = HankenGrotesk,
                                            fontSize = 54.sp,
                                            fontWeight = FontWeight.Black,
                                            color = OnSurface.copy(alpha = 0.28f)
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                    }

                    // Single clean unified status + split row (keeps bold colorful pills!)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AddStatusChip(
                            label = "Paid",
                            selected = !draft.isSplit && recordStatus == "PAID",
                            activeColor = GreenSettled,
                            activeTextColor = PureBlack,
                            modifier = Modifier.weight(1f).testTag("record_status_PAID"),
                            onClick = {
                                if (draft.isSplit) viewModel.clearSplitFromDraft()
                                viewModel.recordCashStatus.value = "PAID"
                            }
                        )
                        AddStatusChip(
                            label = "Owed",
                            selected = !draft.isSplit && recordStatus == "OWED_TO_YOU",
                            activeColor = PrimaryPurple,
                            activeTextColor = SurfaceWhite,
                            modifier = Modifier.weight(1f).testTag("record_status_OWED_TO_YOU"),
                            onClick = {
                                if (draft.isSplit) viewModel.clearSplitFromDraft()
                                viewModel.recordCashStatus.value = "OWED_TO_YOU"
                            }
                        )
                        AddStatusChip(
                            label = "Owe",
                            selected = !draft.isSplit && recordStatus == "YOU_OWE",
                            activeColor = AmberOwed,
                            activeTextColor = PureBlack,
                            modifier = Modifier.weight(1f).testTag("record_status_YOU_OWE"),
                            onClick = {
                                if (draft.isSplit) viewModel.clearSplitFromDraft()
                                viewModel.recordCashStatus.value = "YOU_OWE"
                            }
                        )
                        AddStatusChip(
                            label = if (draft.isSplit) "${draft.participants.size}" else "Split",
                            icon = Icons.AutoMirrored.Filled.CallSplit,
                            selected = draft.isSplit,
                            activeColor = SecondaryBlue,
                            activeTextColor = PureBlack,
                            modifier = Modifier.weight(1.1f).testTag("record_cash_split_trigger"),
                            onClick = { viewModel.openSplitSelectModal() }
                        )
                        AnimatedVisibility(
                            visible = draft.isSplit,
                            enter = fadeIn() + scaleIn(initialScale = 0.8f),
                            exit = fadeOut() + scaleOut(targetScale = 0.8f)
                        ) {
                            Surface(
                                onClick = { viewModel.clearSplitFromDraft() },
                                shape = CircleShape,
                                color = SurfaceContainerHigh,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove Split",
                                        tint = OnSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Category Carousel (bold purple active circle + spring scale)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .staggeredEntrance(1),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val categoryOptions = remember {
                    listOf(
                        Triple("Food & Drink", Icons.Filled.Restaurant, "Food"),
                        Triple("Coffee", Icons.Filled.LocalCafe, "Coffee"),
                        Triple("Transport", Icons.Filled.DirectionsCar, "Cab"),
                        Triple("Shopping", Icons.Filled.ShoppingBag, "Shop"),
                        Triple("Groceries", Icons.Filled.ShoppingCart, "Grocery"),
                        Triple("Utilities", Icons.Filled.Bolt, "Bills"),
                        Triple("Rent", Icons.Filled.Home, "Rent"),
                        Triple("Entertainment", Icons.Filled.ConfirmationNumber, "Movies"),
                        Triple("Others", Icons.Filled.MoreHoriz, "Others")
                    )
                }

                categoryOptions.forEach { (catId, icon, label) ->
                    val isSel = draft.category.equals(catId, ignoreCase = true)
                    val bg by animateColorAsState(
                        targetValue = when {
                            outlineOnly -> TrueBlack
                            isSel -> PrimaryPurple
                            else -> SurfaceContainer
                        },
                        animationSpec = tween(PayDexMotion.DURATION_QUICK),
                        label = "cat_bg"
                    )
                    val fg by animateColorAsState(
                        targetValue = when {
                            isSel && outlineOnly -> PrimaryPurple
                            isSel -> SurfaceWhite
                            else -> OnSurfaceVariant
                        },
                        animationSpec = tween(PayDexMotion.DURATION_QUICK),
                        label = "cat_fg"
                    )
                    val circleScale by animateFloatAsState(
                        targetValue = if (isSel) 1.06f else 1f,
                        animationSpec = PayDexMotion.SpatialSpring,
                        label = "cat_scale"
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = { viewModel.updateDraftCategory(catId) },
                            shape = CircleShape,
                            color = bg,
                            border = BorderStroke(
                                width = if (isSel) 2.dp else 1.dp,
                                color = if (isSel) SurfaceWhite.copy(alpha = 0.85f) else OutlineVariant.copy(alpha = 0.3f)
                            ),
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .size(50.dp)
                                .scale(circleScale)
                                .m3PressScale(interactionSource, scaleDown = 0.9f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = catId,
                                    tint = fg,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSel) PrimaryPurple else OnSurfaceVariant.copy(alpha = 0.78f),
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            // 3. Note Pill with Dedicated Voice-to-Text Transcribe Icon (distinct from Voice Record!)
            Surface(
                shape = CircleShape,
                color = SurfaceContainerHigh,
                border = BorderStroke(
                    width = if (isTranscribing) 1.5.dp else 1.dp,
                    color = if (isTranscribing) ErrorColor.copy(alpha = 0.8f) else OutlineVariant.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(52.dp)
                    .staggeredEntrance(2)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 20.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = draft.note,
                        onValueChange = { viewModel.updateDraftNote(it) },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface),
                        cursorBrush = SolidColor(PrimaryPurple),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("record_cash_note_input"),
                        decorationBox = { innerTextField ->
                            if (draft.note.isEmpty()) {
                                Text(
                                    text = if (isTranscribing) "Listening..." else "Note",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (isTranscribing) ErrorColor else OnSurfaceVariant.copy(alpha = 0.65f)
                                )
                            }
                            innerTextField()
                        }
                    )

                    val transcribeBg by animateColorAsState(
                        targetValue = if (isTranscribing) ErrorColor else PrimaryPurple.copy(alpha = 0.16f),
                        animationSpec = tween(PayDexMotion.DURATION_QUICK),
                        label = "transcribe_bg"
                    )
                    FilledTonalIconButton(
                        onClick = { handleTranscribeClick() },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = transcribeBg,
                            contentColor = if (isTranscribing) PureBlack else PrimaryPurple
                        ),
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("record_cash_transcribe_button")
                    ) {
                        if (isTranscribing) {
                            Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = "Stop Transcribing",
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Transcribe,
                                contentDescription = "Transcribe voice to text",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 4. Big Colorful Bento Media Pair: Voice Recording & Receipt Photo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .staggeredEntrance(3),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val voiceBg by animateColorAsState(
                    targetValue = when {
                        outlineOnly -> TrueBlack
                        draft.isRecordingVoice -> ErrorColor
                        else -> PrimaryPurple
                    },
                    animationSpec = tween(PayDexMotion.DURATION_QUICK),
                    label = "voice_card_bg"
                )
                val voiceAccent = if (draft.isRecordingVoice) ErrorColor else PrimaryPurple
                val voiceFg = when {
                    outlineOnly -> voiceAccent
                    draft.isRecordingVoice -> SurfaceWhite
                    else -> PureBlack
                }
                val voiceInteraction = remember { MutableInteractionSource() }

                Surface(
                    onClick = { handleVoiceNoteClick() },
                    shape = RoundedCornerShape(24.dp),
                    color = voiceBg,
                    border = amoledBorder(voiceAccent),
                    interactionSource = voiceInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .height(74.dp)
                        .m3PressScale(voiceInteraction, scaleDown = 0.95f)
                        .testTag("record_cash_voice_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (!outlineOnly) Modifier.topographicTexture(Color.White.copy(alpha = 0.14f)) else Modifier)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (draft.isRecordingVoice) {
                                PulsingDot(color = SurfaceWhite, size = 14.dp)
                            } else {
                                Icon(
                                    imageVector = when {
                                        draft.isPlayingVoice -> Icons.Filled.Stop
                                        draft.hasVoiceNote -> Icons.Filled.PlayArrow
                                        else -> Icons.Filled.Mic
                                    },
                                    contentDescription = "Record Voice",
                                    tint = voiceFg,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (draft.isRecordingVoice || draft.hasVoiceNote) {
                                        "0:${draft.voiceDurationSec.toString().padStart(2, '0')}"
                                    } else {
                                        "Voice"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = voiceFg,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1
                                )
                                Text(
                                    text = when {
                                        draft.isRecordingVoice -> "Stop"
                                        draft.isPlayingVoice -> "Playing"
                                        draft.hasVoiceNote -> "Play"
                                        else -> "Record"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = voiceFg.copy(alpha = 0.8f),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        if (draft.hasVoiceNote && !draft.isRecordingVoice) {
                            IconButton(
                                onClick = { viewModel.deleteDraftVoiceNote() },
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(PureBlack.copy(alpha = 0.2f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Delete Voice",
                                    tint = PureBlack,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                val picInteraction = remember { MutableInteractionSource() }
                val picFg = if (outlineOnly) SecondaryBlue else PureBlack
                Surface(
                    onClick = { showPhotoSourceSheet = true },
                    shape = RoundedCornerShape(24.dp),
                    color = amoledSurface(SecondaryBlue),
                    border = amoledBorder(SecondaryBlue),
                    interactionSource = picInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .height(74.dp)
                        .m3PressScale(picInteraction, scaleDown = 0.95f)
                        .testTag("record_cash_pic_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (!outlineOnly) Modifier.topographicTexture(Color.White.copy(alpha = 0.14f)) else Modifier)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (draft.receiptUri != null) {
                                AsyncImage(
                                    model = draft.receiptUri,
                                    contentDescription = "Receipt Thumbnail",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.PhotoCamera,
                                    contentDescription = "Photo",
                                    tint = picFg,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (draft.receiptUri != null) "Added" else "Photo",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = picFg,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (draft.receiptUri != null) "Change" else "Receipt",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = picFg.copy(alpha = 0.8f),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        if (draft.receiptUri != null) {
                            IconButton(
                                onClick = { viewModel.removeDraftReceipt() },
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(PureBlack.copy(alpha = 0.2f))
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove Receipt",
                                    tint = PureBlack,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 5. Three Balanced M3 Surface Metadata Tiles (Date, Time, Place)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .staggeredEntrance(4),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AddMetaTile(
                    icon = Icons.Filled.CalendarToday,
                    iconTint = PrimaryPurple,
                    label = "Date",
                    value = dateFormatter.format(Date(currentTimestamp)),
                    onClick = { showDatePicker() },
                    modifier = Modifier.weight(1f).testTag("record_cash_date_button")
                )
                AddMetaTile(
                    icon = Icons.Filled.Schedule,
                    iconTint = SecondaryBlue,
                    label = "Time",
                    value = timeFormatter.format(Date(currentTimestamp)),
                    onClick = { showTimePicker() },
                    modifier = Modifier.weight(1f).testTag("record_cash_time_button")
                )
                AddMetaTile(
                    icon = Icons.Filled.LocationOn,
                    iconTint = if (draft.latitude != null) GreenSettled else AmberOwed,
                    label = if (draft.latitude != null) "GPS" else "Place",
                    value = draft.location.ifBlank { "Add" },
                    onClick = { showLocationDialog = true },
                    modifier = Modifier.weight(1f).testTag("record_cash_location_button")
                )
            }

            // 6. Payment Method Carousel (shows count + All sheet so every detected app is reachable!)
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.staggeredEntrance(5)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Method",
                        style = MaterialTheme.typography.labelLarge,
                        color = OnSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        onClick = { showAllAppsSheet = true },
                        shape = CircleShape,
                        color = neutralSurface(SurfaceContainerHigh),
                        border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "${installedUpiApps.size} apps • All",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryPurple,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PaymentAppChip(
                        name = "Cash",
                        isSelected = draft.selectedApp == "Cash",
                        onClick = { viewModel.selectPaymentApp("Cash", null) },
                        icon = Icons.Filled.Payments
                    )

                    installedUpiApps.forEach { app ->
                        PaymentAppChip(
                            name = app.shortName,
                            isSelected = draft.selectedAppPackage == app.packageName ||
                                draft.selectedApp.equals(app.shortName, ignoreCase = true) ||
                                draft.selectedApp.equals(app.label, ignoreCase = true),
                            onClick = { viewModel.selectPaymentApp(app.shortName, app.packageName) },
                            appIconBitmap = app.icon,
                            customBg = SurfaceContainerHigh,
                            customText = app.shortName.take(6),
                            customTextColor = SurfaceWhite
                        )
                    }

                    customApps.filter { custom ->
                        installedUpiApps.none {
                            it.shortName.equals(custom, ignoreCase = true) || it.label.equals(custom, ignoreCase = true)
                        }
                    }.forEach { appName ->
                        PaymentAppChip(
                            name = appName,
                            isSelected = draft.selectedApp == appName,
                            onClick = { viewModel.selectPaymentApp(appName, null) },
                            customBg = SurfaceContainerHigh,
                            customText = appName.take(6),
                            customTextColor = SurfaceWhite
                        )
                    }

                    val addAppInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = {
                            customAppName = ""
                            showAddAppDialog = true
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceContainerHigh,
                        border = BorderStroke(1.5.dp, OutlineVariant),
                        interactionSource = addAppInteraction,
                        modifier = Modifier
                            .size(58.dp)
                            .m3PressScale(addAppInteraction, scaleDown = 0.92f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add Custom App",
                                tint = OnSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        // Sticky Big Bold Green M3 Button CTA (AMOLED: pure black + green outline + green text)
        val saveInteraction = remember { MutableInteractionSource() }
        val saveInk = if (outlineOnly) GreenSettled else PureBlack
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(amoledCanvas())
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .navigationBarsPadding()
        ) {
            Button(
                onClick = {
                    if (isTranscribing) speechController.stop()
                    if (draft.isRecordingVoice) viewModel.stopRecordingVoiceNote(context)
                    val amt = draft.amountText.toDoubleOrNull() ?: 0.0
                    if (amt <= 0.0) {
                        viewModel.showToastMessage("Enter amount")
                    } else {
                        val loc = draft.location.trim()
                        val payee = draft.payeeName.trim().ifBlank { "Expense" }
                        if (isEditMode) {
                            viewModel.updateExistingTransaction(
                                amount = amt,
                                payeeName = payee,
                                category = draft.category,
                                note = draft.note,
                                location = loc,
                                timestamp = currentTimestamp,
                                receiptUri = draft.receiptUri,
                                paymentApp = draft.selectedApp
                            )
                        } else {
                            viewModel.saveCashTransaction(
                                amount = amt,
                                payeeName = payee,
                                category = draft.category,
                                note = draft.note,
                                location = loc,
                                timestamp = currentTimestamp,
                                receiptUri = draft.receiptUri,
                                paymentApp = draft.selectedApp
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(24.dp),
                border = amoledBorder(GreenSettled),
                colors = ButtonDefaults.buttonColors(
                    containerColor = amoledSurface(GreenSettled),
                    contentColor = saveInk
                ),
                contentPadding = PaddingValues(horizontal = 28.dp),
                interactionSource = saveInteraction,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .m3PressScale(saveInteraction, scaleDown = 0.96f)
                    .testTag("save_cash_action_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEditMode) "Save changes" else "Save",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                        color = saveInk,
                        fontWeight = FontWeight.Black
                    )
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = if (isEditMode) "Save Changes" else "Save Cash",
                        tint = saveInk,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }

    if (showAllAppsSheet) {
        PaymentAppsSheet(
            apps = installedUpiApps,
            customApps = customApps,
            selectedApp = draft.selectedApp,
            selectedAppPackage = draft.selectedAppPackage,
            onSelectApp = { name, pkg -> viewModel.selectPaymentApp(name, pkg) },
            onAddCustomApp = {
                customAppName = ""
                showAddAppDialog = true
            },
            onDismiss = { showAllAppsSheet = false }
        )
    }

    if (showPhotoSourceSheet) {
        PhotoSourceSheet(
            onDismiss = { showPhotoSourceSheet = false },
            onPickCamera = {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) launchCameraForReceipt()
                else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onPickPhotos = {
                photoPickerLauncher.launch("image/*")
            }
        )
    }

    if (showLocationDialog) {
        var tempLoc by remember(draft.location) { mutableStateOf(draft.location) }
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            title = {
                Text(
                    text = "Location",
                    style = MaterialTheme.typography.titleLarge,
                    color = OnSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceContainerHigh)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = tempLoc,
                            onValueChange = { tempLoc = it },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface),
                            cursorBrush = SolidColor(PrimaryPurple),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = { inner ->
                                if (tempLoc.isEmpty()) Text("Place or landmark", color = OnSurfaceVariant.copy(alpha = 0.55f))
                                inner()
                            }
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            if (LocationHelper.hasPermission(context)) {
                                triggerLocationLock { place, _, _ ->
                                    tempLoc = place
                                }
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        },
                        enabled = !isLockingLocation,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = PrimaryPurple.copy(alpha = 0.18f),
                            contentColor = PrimaryPurple
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isLockingLocation) {
                            CircularProgressIndicator(
                                color = PrimaryPurple,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Locking GPS...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(
                                imageVector = Icons.Filled.MyLocation,
                                contentDescription = "Lock GPS",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Lock Current Location", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (draft.latitude != null && draft.longitude != null) {
                        Text(
                            text = String.format(Locale.US, "GPS: %.5f, %.5f", draft.latitude, draft.longitude),
                            style = MaterialTheme.typography.labelMedium,
                            color = GreenSettled,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = tempLoc.trim()
                        if (trimmed.isNotBlank()) {
                            viewModel.updateDraftLocationWithCoords(
                                location = trimmed,
                                latitude = draft.latitude,
                                longitude = draft.longitude
                            )
                        } else {
                            viewModel.updateDraftLocationWithCoords("", null, null)
                        }
                        showLocationDialog = false
                    }
                ) {
                    Text("Set", color = PrimaryPurple, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationDialog = false }) {
                    Text("Cancel", color = OnSurfaceVariant)
                }
            },
            containerColor = SurfaceContainer,
            shape = RoundedCornerShape(24.dp)
        )
    }

    if (showAddAppDialog) {
        AlertDialog(
            onDismissRequest = { showAddAppDialog = false },
            containerColor = SurfaceContainer,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Add App", color = OnSurface, fontWeight = FontWeight.Bold) },
            text = {
                BasicTextField(
                    value = customAppName,
                    onValueChange = { customAppName = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface, fontWeight = FontWeight.Bold),
                    cursorBrush = SolidColor(PrimaryPurple),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SurfaceContainerHigh)
                        .padding(14.dp),
                    decorationBox = { inner ->
                        if (customAppName.isEmpty()) Text("CRED, BHIM, Card...", color = OnSurfaceVariant.copy(alpha = 0.55f))
                        inner()
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (customAppName.isBlank()) viewModel.showToastMessage("Enter app name")
                        else {
                            viewModel.addCustomPaymentApp(customAppName)
                            showAddAppDialog = false
                        }
                    }
                ) {
                    Text("Add", color = PrimaryPurple, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddAppDialog = false }) {
                    Text("Cancel", color = OnSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun AddStatusChip(
    label: String,
    selected: Boolean,
    activeColor: Color,
    activeTextColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val outlineOnly = LocalOutlineMode.current
    val bg by animateColorAsState(
        targetValue = when {
            outlineOnly -> TrueBlack
            selected -> activeColor
            else -> SurfaceContainerHigh
        },
        animationSpec = tween(PayDexMotion.DURATION_QUICK),
        label = "status_bg"
    )
    val fg by animateColorAsState(
        targetValue = when {
            selected && outlineOnly -> activeColor
            selected -> activeTextColor
            else -> OnSurfaceVariant
        },
        animationSpec = tween(PayDexMotion.DURATION_QUICK),
        label = "status_fg"
    )
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(
            1.dp,
            if (selected) activeColor else OutlineVariant.copy(alpha = 0.3f)
        ),
        interactionSource = interactionSource,
        modifier = modifier
            .height(38.dp)
            .m3PressScale(interactionSource, scaleDown = 0.94f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = fg,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AddMetaTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = neutralSurface(SurfaceContainer),
        border = amoledBorder(iconTint, normalWidth = 1.dp, normalColor = OutlineVariant.copy(alpha = 0.32f)),
        interactionSource = interactionSource,
        modifier = modifier
            .height(64.dp)
            .m3PressScale(interactionSource, scaleDown = 0.95f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = SurfaceWhite,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PaymentAppChip(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    appIconBitmap: androidx.compose.ui.graphics.ImageBitmap? = null,
    customBg: Color = SurfaceWhite,
    icon: ImageVector? = null,
    customText: String? = null,
    customTextColor: Color = SurfaceWhite
) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.04f else 1f,
        animationSpec = PayDexMotion.SpatialSpring,
        label = "app_scale"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .scale(scale)
        ) {
            Surface(
                onClick = onClick,
                shape = RoundedCornerShape(16.dp),
                color = customBg,
                border = BorderStroke(
                    width = if (isSelected) 2.5.dp else 0.dp,
                    color = if (isSelected) PrimaryPurple else Color.Transparent
                ),
                interactionSource = interactionSource,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(56.dp)
                    .m3PressScale(interactionSource, scaleDown = 0.92f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (appIconBitmap != null) {
                        Image(
                            bitmap = appIconBitmap,
                            contentDescription = name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = name,
                            tint = if (customBg == SurfaceWhite) PureBlack else SurfaceWhite,
                            modifier = Modifier.size(28.dp)
                        )
                    } else if (customText != null) {
                        Text(
                            text = customText,
                            fontWeight = FontWeight.Black,
                            color = customTextColor,
                            fontSize = 13.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = isSelected,
                enter = scaleIn(PayDexMotion.SpatialSpring) + fadeIn(),
                exit = scaleOut(tween(120)) + fadeOut(tween(120)),
                modifier = Modifier.align(Alignment.TopEnd)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(GreenSettled)
                        .border(2.dp, PureBlack, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Selected",
                        tint = PureBlack,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (isSelected) PrimaryPurple else OnSurfaceVariant.copy(alpha = 0.8f),
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 62.dp)
        )
    }
}
