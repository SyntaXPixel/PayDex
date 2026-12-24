package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Transcribe
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.components.LocationPickerDialog
import com.example.ui.components.PayDexMotion
import com.example.ui.components.PaymentAppsSheet
import com.example.ui.components.PhotoSourceSheet
import com.example.ui.components.PulsingDot
import com.example.ui.components.bentoClickable
import com.example.ui.components.createReceiptPhotoUri
import com.example.ui.components.staggeredEntrance
import com.example.ui.components.topographicTexture
import com.example.util.LocationHelper
import kotlinx.coroutines.launch
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.ErrorColor
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.HankenGrotesk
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
import com.example.ui.theme.LocalOutlineMode
import com.example.ui.theme.amoledBorder
import com.example.ui.theme.amoledCanvas
import com.example.ui.theme.amoledSurface
import com.example.ui.viewmodel.PayDexViewModel
import com.example.util.SpeechToTextController
import com.example.util.UpiAppsHelper

@Composable
fun EnterAmountScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val draft by viewModel.draftPayment.collectAsStateWithLifecycle()
    val customApps by viewModel.customPaymentApps.collectAsStateWithLifecycle()
    val installedUpiApps = remember(context) { UpiAppsHelper.getInstalledUpiApps(context) }

    var showAddAppDialog by remember { mutableStateOf(false) }
    var showAllAppsSheet by remember { mutableStateOf(false) }
    var showLocationPicker by remember { mutableStateOf(false) }
    var showPhotoSourceSheet by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    var pendingCameraUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var customAppName by remember { mutableStateOf("") }
    var isTranscribing by remember { mutableStateOf(false) }
    var noteBeforeDictation by remember { mutableStateOf("") }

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

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.attachReceipt(uri.toString())
        }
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

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.startRecordingVoiceNote(context)
        } else {
            viewModel.showToastMessage("Microphone permission required to record audio note")
        }
    }

    fun handleVoiceButtonClick() {
        if (draft.isRecordingVoice) {
            viewModel.stopRecordingVoiceNote(context)
        } else if (!draft.hasVoiceNote) {
            val isGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (isGranted) {
                viewModel.startRecordingVoiceNote(context)
            } else {
                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        } else {
            viewModel.toggleVoicePlayback(context)
        }
    }

    val outlineOnly = LocalOutlineMode.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(amoledCanvas())
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 120.dp)
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(SurfaceContainerHigh)
                        .testTag("pay_screen_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = OnSurface
                    )
                }

                Text(
                    text = "Pay",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OnSurface,
                    fontWeight = FontWeight.ExtraBold
                )

                Box(modifier = Modifier.size(42.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Receiver Info Header Card (Matches Add layout: Scan QR + Edit/Switch icon buttons)
            val payeeInk = if (outlineOnly) AmberOwed else PureBlack
            Surface(
                onClick = { viewModel.openSwitchPayeeSheet() },
                shape = RoundedCornerShape(24.dp),
                color = com.example.ui.theme.neutralSurface(SurfaceContainer),
                border = amoledBorder(AmberOwed, 1.dp, OutlineVariant.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(0)
                    .testTag("payee_header_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    ) {
                        Text(
                            text = draft.payeeName.ifBlank { "Payee" },
                            style = MaterialTheme.typography.titleLarge,
                            color = OnSurface,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = draft.payeeUpiId.ifBlank { "UPI ID" },
                            style = MaterialTheme.typography.labelMedium,
                            color = OnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = { viewModel.navigateTo(com.example.ui.viewmodel.ScreenState.SCANNER) },
                            shape = CircleShape,
                            color = if (outlineOnly) TrueBlack else PrimaryPurple,
                            border = if (outlineOnly) BorderStroke(1.dp, PrimaryPurple) else null,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.QrCodeScanner,
                                    contentDescription = "Scan QR",
                                    tint = if (outlineOnly) PrimaryPurple else SurfaceWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = { viewModel.openSwitchPayeeSheet() },
                            shape = CircleShape,
                            color = if (outlineOnly) TrueBlack else AmberOwed,
                            border = if (outlineOnly) BorderStroke(1.dp, AmberOwed) else null,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Switch Payee",
                                    tint = payeeInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Amount Input Section - Prominently Centered with Big Typography
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "₹",
                        fontFamily = HankenGrotesk,
                        fontWeight = FontWeight.Black,
                        fontSize = 58.sp,
                        color = OnSurface.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    BasicTextField(
                        value = draft.amountText,
                        onValueChange = { viewModel.updateDraftAmount(it) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = TextStyle(
                            fontFamily = HankenGrotesk,
                            fontWeight = FontWeight.Black,
                            fontSize = 58.sp,
                            color = OnSurface,
                            textAlign = TextAlign.Start
                        ),
                        cursorBrush = SolidColor(PrimaryPurple),
                        singleLine = true,
                        modifier = Modifier
                            .width(IntrinsicSize.Min)
                            .defaultMinSize(minWidth = 36.dp)
                            .widthIn(max = 280.dp)
                            .testTag("amount_input_field"),
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (draft.amountText.isEmpty()) {
                                    Text(
                                        text = "0",
                                        fontFamily = HankenGrotesk,
                                        fontSize = 58.sp,
                                        fontWeight = FontWeight.Black,
                                        color = OnSurface.copy(alpha = 0.3f)
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Split Trigger Button
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(if (draft.isSplit) PrimaryPurple else SurfaceContainerHigh)
                            .border(1.dp, OutlineVariant.copy(alpha = 0.4f), RoundedCornerShape(100.dp))
                            .clickable { viewModel.openSplitSelectModal() }
                            .padding(horizontal = 20.dp, vertical = 8.dp)
                            .testTag("split_trigger_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CallSplit,
                            contentDescription = "Split",
                            tint = if (draft.isSplit) SurfaceWhite else OnSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (draft.isSplit) "Split (${draft.participants.size})" else "Split",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (draft.isSplit) SurfaceWhite else OnSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (draft.isSplit) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(SurfaceContainerHigh)
                                .border(1.dp, OutlineVariant.copy(alpha = 0.4f), CircleShape)
                                .clickable { viewModel.clearSplitFromDraft() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove Split",
                                tint = OnSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Category Icon Selector (Food, Coffee, Transport, Shopping, Groceries, Utilities, Rent, Movies, Others)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val categoryOptions = listOf(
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

                        categoryOptions.forEach { (catId, icon, label) ->
                            val isSel = draft.category.equals(catId, ignoreCase = true)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .clickable { viewModel.updateDraftCategory(catId) }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(if (isSel) PrimaryPurple else SurfaceContainer)
                                        .border(
                                            width = if (isSel) 2.dp else 1.dp,
                                            color = if (isSel) SurfaceWhite.copy(alpha = 0.8f) else OutlineVariant.copy(alpha = 0.3f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = catId,
                                        tint = if (isSel) SurfaceWhite else OnSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSel) PrimaryPurple else OnSurfaceVariant.copy(alpha = 0.7f),
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Context Capture Section
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Note Input Pill with dedicated voice-to-text transcribe icon
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(CircleShape)
                        .background(SurfaceContainerHigh)
                        .border(
                            width = if (isTranscribing) 1.5.dp else 1.dp,
                            color = if (isTranscribing) ErrorColor.copy(alpha = 0.8f) else OutlineVariant.copy(alpha = 0.25f),
                            shape = CircleShape
                        )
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
                            .testTag("add_note_input"),
                        decorationBox = { innerTextField ->
                            if (draft.note.isEmpty()) {
                                Text(
                                    text = if (isTranscribing) "Listening..." else "Note",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (isTranscribing) ErrorColor else OnSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                            innerTextField()
                        }
                    )

                    val transcribeBg by animateColorAsState(
                        targetValue = if (isTranscribing) ErrorColor else PrimaryPurple.copy(alpha = 0.16f),
                        animationSpec = tween(PayDexMotion.DURATION_QUICK),
                        label = "pay_transcribe_bg"
                    )
                    FilledTonalIconButton(
                        onClick = { handleTranscribeClick() },
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = transcribeBg,
                            contentColor = if (isTranscribing) PureBlack else PrimaryPurple
                        ),
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("pay_note_transcribe_button")
                    ) {
                        Icon(
                            imageVector = if (isTranscribing) Icons.Filled.Stop else Icons.Filled.Transcribe,
                            contentDescription = "Transcribe voice to text",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Bento Action Cards: Voice Note & Add Pic
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Voice Note Card with Live Recording Timer & Playback (74dp matching Add)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(74.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (draft.isRecordingVoice) ErrorColor else PrimaryPurple)
                            .topographicTexture(Color.White.copy(alpha = 0.12f))
                            .clickable { handleVoiceButtonClick() }
                            .padding(14.dp)
                            .testTag("voice_note_card"),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                    if (draft.isRecordingVoice) {
                                        PulsingDot(color = SurfaceWhite, size = 14.dp)
                                    } else {
                                        Icon(
                                            imageVector = when {
                                                draft.isPlayingVoice -> Icons.Filled.Stop
                                                draft.hasVoiceNote -> Icons.Filled.PlayArrow
                                                else -> Icons.Filled.GraphicEq
                                            },
                                            contentDescription = "Voice",
                                            tint = PureBlack,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                Column {
                                    Text(
                                        text = when {
                                            draft.isRecordingVoice -> "0:${draft.voiceDurationSec.toString().padStart(2, '0')}"
                                            draft.hasVoiceNote -> "0:${draft.voiceDurationSec.toString().padStart(2, '0')}"
                                            else -> "Voice"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (draft.isRecordingVoice) SurfaceWhite else PureBlack,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = when {
                                            draft.isRecordingVoice -> "Stop"
                                            draft.isPlayingVoice -> "Playing"
                                            draft.hasVoiceNote -> "Play"
                                            else -> "Record"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = (if (draft.isRecordingVoice) SurfaceWhite else PureBlack).copy(alpha = 0.78f),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (draft.hasVoiceNote && !draft.isRecordingVoice) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(PureBlack.copy(alpha = 0.2f))
                                        .clickable { viewModel.deleteDraftVoiceNote() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Delete Voice Note",
                                        tint = PureBlack,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Add Pic Card (74dp matching Add)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(74.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(SecondaryBlue)
                            .topographicTexture(Color.White.copy(alpha = 0.12f))
                            .clickable { showPhotoSourceSheet = true }
                            .padding(14.dp)
                            .testTag("add_pic_card"),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (draft.receiptUri != null) {
                                    AsyncImage(
                                        model = draft.receiptUri,
                                        contentDescription = "Receipt Thumbnail",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.PhotoCamera,
                                        contentDescription = "Add Pic",
                                        tint = PureBlack,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (draft.receiptUri != null) "Added" else "Photo",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PureBlack,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = if (draft.receiptUri != null) "Change" else "Receipt",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureBlack.copy(alpha = 0.78f),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (draft.receiptUri != null) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(PureBlack.copy(alpha = 0.2f))
                                        .clickable { viewModel.removeDraftReceipt() },
                                    contentAlignment = Alignment.Center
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
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Place Picker Tile (opens PayDex themed in-app map picker)
            Surface(
                onClick = { showLocationPicker = true },
                shape = RoundedCornerShape(20.dp),
                color = com.example.ui.theme.neutralSurface(SurfaceContainer),
                border = amoledBorder(if (draft.latitude != null) GreenSettled else AmberOwed, 1.dp, OutlineVariant.copy(alpha = 0.32f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = "Place",
                            tint = if (draft.latitude != null) GreenSettled else AmberOwed,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = draft.location.ifBlank { "Pick place on map" },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (draft.location.isBlank()) OnSurfaceVariant else OnSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (draft.latitude != null) "Edit" else "Map",
                        style = MaterialTheme.typography.labelSmall,
                        color = PrimaryPurple,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Select Payment App Carousel
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "App",
                    style = MaterialTheme.typography.labelLarge,
                    color = OnSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 4.dp)
                )
                Surface(
                    onClick = { showAllAppsSheet = true },
                    shape = CircleShape,
                    color = SurfaceContainerHigh,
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
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                installedUpiApps.forEach { app ->
                    PaymentAppPill(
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

                // Cash
                PaymentAppPill(
                    name = "Cash",
                    isSelected = draft.selectedApp == "Cash",
                    onClick = { viewModel.selectPaymentApp("Cash", null) },
                    customBg = Color(0xFF1F2B16),
                    customText = "Cash",
                    customTextColor = GreenSettled
                )

                // Custom added apps
                customApps.filter { custom ->
                    installedUpiApps.none {
                        it.shortName.equals(custom, ignoreCase = true) || it.label.equals(custom, ignoreCase = true)
                    }
                }.forEach { appName ->
                    PaymentAppPill(
                        name = appName,
                        isSelected = draft.selectedApp == appName,
                        onClick = { viewModel.selectPaymentApp(appName, null) },
                        customBg = SurfaceContainerHigh,
                        customText = appName.take(6),
                        customTextColor = SurfaceWhite
                    )
                }

                // Add Custom App Button
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(SurfaceContainerHigh)
                        .border(1.5.dp, OutlineVariant, CircleShape)
                        .clickable {
                            customAppName = ""
                            showAddAppDialog = true
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add Custom App",
                        tint = OnSurface
                    )
                }
            }
        }

        // Sticky Bottom Pay CTA Button
        val payInk = if (outlineOnly) GreenSettled else PureBlack
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(amoledCanvas())
                .padding(20.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(amoledSurface(GreenSettled))
                    .then(if (outlineOnly) Modifier.border(1.dp, GreenSettled, RoundedCornerShape(24.dp)) else Modifier)
                    .bentoClickable(scaleDown = 0.96f) {
                        if (draft.isRecordingVoice) {
                            viewModel.stopRecordingVoiceNote(context)
                        }
                        coroutineScope.launch {
                            if (draft.location.isBlank() && draft.latitude == null && LocationHelper.hasPermission(context)) {
                                val fast = LocationHelper.getFastLocationForSave(context)
                                if (fast != null) {
                                    viewModel.updateDraftLocationWithCoords(fast.placeName, fast.latitude, fast.longitude)
                                }
                            }
                            viewModel.executePayment(context)
                        }
                    }
                    .padding(horizontal = 28.dp)
                    .testTag("pay_action_button"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (draft.selectedApp == "Cash") "Save" else "Pay · ${draft.selectedApp}",
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 21.sp),
                    color = payInk,
                    fontWeight = FontWeight.Black
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Proceed to Pay",
                    tint = payInk,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        if (showLocationPicker) {
            LocationPickerDialog(
                initialPlaceName = draft.location,
                initialLatitude = draft.latitude,
                initialLongitude = draft.longitude,
                onDismiss = { showLocationPicker = false },
                onSave = { place, lat, lng ->
                    viewModel.updateDraftLocationWithCoords(place, lat, lng)
                    showLocationPicker = false
                }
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

        if (showAddAppDialog) {
            AlertDialog(
                onDismissRequest = { showAddAppDialog = false },
                containerColor = SurfaceDark,
                title = {
                    Text("Add Custom Payment App", color = OnSurface, fontWeight = FontWeight.Bold)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Enter the name of your UPI or payment app (e.g. CRED, BHIM, WhatsApp):", color = OnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        BasicTextField(
                            value = customAppName,
                            onValueChange = { customAppName = it },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface, fontWeight = FontWeight.Bold),
                            cursorBrush = SolidColor(PrimaryPurple),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(SurfaceContainerHigh)
                                .padding(14.dp)
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            if (customAppName.isBlank()) {
                                viewModel.showToastMessage("Please enter an app name")
                            } else {
                                viewModel.addCustomPaymentApp(customAppName)
                                showAddAppDialog = false
                            }
                        }
                    ) {
                        Text("Add & Select", color = PrimaryPurple, fontWeight = FontWeight.Bold)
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
}

@Composable
private fun PaymentAppPill(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    appIconBitmap: androidx.compose.ui.graphics.ImageBitmap? = null,
    logoUrl: String? = null,
    customBg: Color = SurfaceWhite,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    customText: String? = null,
    customTextColor: Color = SurfaceWhite
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .clickable(onClick = onClick)
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .align(Alignment.BottomStart)
                    .clip(RoundedCornerShape(18.dp))
                    .background(customBg)
                    .border(
                        width = if (isSelected) 2.5.dp else 0.dp,
                        color = if (isSelected) PrimaryPurple else Color.Transparent,
                        shape = RoundedCornerShape(18.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (appIconBitmap != null) {
                    Image(
                        bitmap = appIconBitmap,
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (logoUrl != null) {
                    AsyncImage(
                        model = logoUrl,
                        contentDescription = name,
                        modifier = Modifier.size(44.dp)
                    )
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = name,
                        tint = SurfaceWhite,
                        modifier = Modifier.size(32.dp)
                    )
                } else if (customText != null) {
                    Text(
                        text = customText,
                        fontWeight = FontWeight.Black,
                        color = customTextColor,
                        fontSize = 14.sp
                    )
                }
            }

            // Selected checkmark badge
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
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
                        modifier = Modifier.size(14.dp)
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
            modifier = Modifier.widthIn(max = 64.dp)
        )
    }
}