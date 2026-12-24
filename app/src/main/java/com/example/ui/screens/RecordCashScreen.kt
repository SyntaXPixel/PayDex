package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.components.PulsingDot
import com.example.ui.components.bentoClickable
import com.example.ui.components.staggeredEntrance
import com.example.ui.components.topographicTexture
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
import com.example.ui.theme.SurfaceWhite
import com.example.ui.viewmodel.PayDexViewModel
import com.example.ui.viewmodel.ScreenState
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
    var showAddAppDialog by remember { mutableStateOf(false) }
    var customAppName by remember { mutableStateOf("") }

    val dateFormatter = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
    val timeFormatter = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.attachReceipt(uri.toString())
        }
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

    // Date Picker Dialog
    fun showDatePicker() {
        val calendar = Calendar.getInstance().apply { timeInMillis = currentTimestamp }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                calendar.set(Calendar.YEAR, year)
                calendar.set(Calendar.MONTH, month)
                calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                viewModel.updateRecordCashTimestamp(calendar.timeInMillis)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    // Time Picker Dialog
    fun showTimePicker() {
        val calendar = Calendar.getInstance().apply { timeInMillis = currentTimestamp }
        TimePickerDialog(
            context,
            { _, hourOfDay, minute ->
                calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                calendar.set(Calendar.MINUTE, minute)
                viewModel.updateRecordCashTimestamp(calendar.timeInMillis)
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            false
        ).show()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 104.dp)
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        viewModel.clearEditingTransaction()
                        viewModel.navigateBack()
                    },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(SurfaceContainerHigh)
                        .testTag("record_cash_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = OnSurface
                    )
                }

                Text(
                    text = if (isEditMode) "Edit" else "Add",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OnSurface,
                    fontWeight = FontWeight.ExtraBold
                )

                Box(modifier = Modifier.size(42.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Payee Header: No fixed payee details! Add Payee header with Scan & Edit buttons
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(SurfaceContainerHigh)
                    .topographicTexture(Color.White.copy(alpha = 0.05f))
                    .padding(14.dp)
                    .testTag("record_cash_payee_header")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                            .clickable { viewModel.openSwitchPayeeSheet() }
                    ) {
                        Text(
                            text = if (draft.payeeName.isNotBlank() && draft.payeeName != "Expense") draft.payeeName else "Payee",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (draft.payeeName.isNotBlank() && draft.payeeName != "Expense") SurfaceWhite else OnSurfaceVariant,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = draft.payeeUpiId.ifBlank { "UPI ID" },
                            style = MaterialTheme.typography.bodySmall,
                            color = OnSurfaceVariant.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Scan QR button
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(PrimaryPurple)
                                .clickable { viewModel.navigateTo(ScreenState.SCANNER) }
                                .testTag("record_cash_scan_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCodeScanner,
                                contentDescription = "Scan QR",
                                tint = SurfaceWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Edit / Pick Contact button
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(AmberOwed)
                                .clickable { viewModel.openSwitchPayeeSheet() }
                                .testTag("record_cash_edit_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit Payee",
                                tint = PureBlack,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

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
                            .testTag("record_cash_amount_input"),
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

                Spacer(modifier = Modifier.height(10.dp))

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
                            .testTag("record_cash_split_trigger"),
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

                if (!draft.isSplit) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            Triple("PAID", "Paid", GreenSettled),
                            Triple("OWED_TO_YOU", "Owed", PrimaryPurple),
                            Triple("YOU_OWE", "Owe", AmberOwed)
                        ).forEach { (id, label, color) ->
                            val isSel = recordStatus == id
                            val fg = if (isSel && (id == "PAID" || id == "YOU_OWE")) PureBlack else if (isSel) SurfaceWhite else OnSurfaceVariant
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isSel) color else SurfaceContainer)
                                    .border(1.dp, if (isSel) color else OutlineVariant.copy(alpha = 0.35f), CircleShape)
                                    .clickable { viewModel.recordCashStatus.value = id }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .testTag("record_status_$id")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = fg,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 9 Category Selector Pills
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

            Spacer(modifier = Modifier.height(10.dp))

            // Context Capture Section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Note Input Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(CircleShape)
                        .background(SurfaceContainerHigh)
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = draft.note,
                        onValueChange = { viewModel.updateDraftNote(it) },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface),
                        cursorBrush = SolidColor(PrimaryPurple),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("record_cash_note_input"),
                        decorationBox = { innerTextField ->
                            if (draft.note.isEmpty()) {
                                Text(
                                    text = "Note",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = OnSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                            innerTextField()
                        }
                    )

                    IconButton(
                        onClick = { handleVoiceButtonClick() },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (draft.isRecordingVoice) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = "Voice Dictate",
                            tint = when {
                                draft.isRecordingVoice -> ErrorColor
                                draft.hasVoiceNote -> PrimaryPurple
                                else -> OnSurfaceVariant
                            }
                        )
                    }
                }

                // Bento Action Cards: Voice Note & Add Pic
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Voice Note Card
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (draft.isRecordingVoice) ErrorColor else PrimaryPurple)
                            .topographicTexture(Color.White.copy(alpha = 0.12f))
                            .clickable { handleVoiceButtonClick() }
                            .padding(14.dp)
                            .testTag("record_cash_voice_card"),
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
                                                else -> Icons.Filled.Mic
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
                                        contentDescription = "Delete Voice",
                                        tint = PureBlack,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Add Pic Card
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(72.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(SecondaryBlue)
                            .topographicTexture(Color.White.copy(alpha = 0.12f))
                            .clickable { photoPickerLauncher.launch("image/*") }
                            .padding(14.dp)
                            .testTag("record_cash_pic_card"),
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

                // Three Big Buttons: Date, Time, Location
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Big Date Button
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(SurfaceContainerHigh)
                            .border(1.dp, OutlineVariant.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                            .clickable { showDatePicker() }
                            .padding(12.dp)
                            .testTag("record_cash_date_button"),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarToday,
                                    contentDescription = "Date",
                                    tint = PrimaryPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Date",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = dateFormatter.format(Date(currentTimestamp)),
                                style = MaterialTheme.typography.labelLarge,
                                color = SurfaceWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 2. Big Time Button
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(SurfaceContainerHigh)
                            .border(1.dp, OutlineVariant.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                            .clickable { showTimePicker() }
                            .padding(12.dp)
                            .testTag("record_cash_time_button"),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = "Time",
                                    tint = SecondaryBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Time",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = timeFormatter.format(Date(currentTimestamp)),
                                style = MaterialTheme.typography.labelLarge,
                                color = SurfaceWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 3. Big Location Button
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(SurfaceContainerHigh)
                            .border(1.dp, OutlineVariant.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                            .clickable { showLocationDialog = true }
                            .padding(12.dp)
                            .testTag("record_cash_location_button"),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = "Location",
                                    tint = AmberOwed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Location",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            val locText = draft.location.ifBlank { "Add" }
                            Text(
                                text = locText,
                                style = MaterialTheme.typography.labelLarge,
                                color = SurfaceWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Payment App / Method Selector
                Text(
                    text = "Method",
                    style = MaterialTheme.typography.labelLarge,
                    color = OnSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. Cash (Default for Record Cash)
                    PaymentAppChip(
                        name = "Cash",
                        isSelected = draft.selectedApp == "Cash",
                        onClick = { viewModel.selectPaymentApp("Cash") },
                        icon = Icons.Filled.Payments
                    )

                    // 2. GPay (offline-safe native branding)
                    PaymentAppChip(
                        name = "GPay",
                        isSelected = draft.selectedApp == "GPay",
                        onClick = { viewModel.selectPaymentApp("GPay") },
                        customBg = SurfaceWhite,
                        customText = "GPay",
                        customTextColor = Color(0xFF1A73E8)
                    )

                    // 3. PhonePe
                    PaymentAppChip(
                        name = "PhonePe",
                        isSelected = draft.selectedApp == "PhonePe",
                        onClick = { viewModel.selectPaymentApp("PhonePe") },
                        customBg = Color(0xFF6739B7),
                        icon = Icons.Filled.AccountBalanceWallet
                    )

                    // 4. Paytm
                    PaymentAppChip(
                        name = "Paytm",
                        isSelected = draft.selectedApp == "Paytm",
                        onClick = { viewModel.selectPaymentApp("Paytm") },
                        customBg = Color(0xFF002970),
                        customText = "Paytm"
                    )

                    // 5. Amazon Pay
                    PaymentAppChip(
                        name = "Amazon",
                        isSelected = draft.selectedApp == "Amazon",
                        onClick = { viewModel.selectPaymentApp("Amazon") },
                        customBg = SurfaceWhite,
                        customText = "Amazon",
                        customTextColor = PureBlack
                    )

                    // Custom apps
                    customApps.forEach { appName ->
                        PaymentAppChip(
                            name = appName,
                            isSelected = draft.selectedApp == appName,
                            onClick = { viewModel.selectPaymentApp(appName) },
                            customBg = SurfaceContainerHigh,
                            customText = appName.take(6),
                            customTextColor = SurfaceWhite
                        )
                    }

                    // Add Custom Payment App Button
                    Box(
                        modifier = Modifier
                            .size(54.dp)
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

                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // Sticky Bottom Save Action CTA Button
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(PureBlack)
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(GreenSettled)
                    .bentoClickable(scaleDown = 0.96f) {
                        if (draft.isRecordingVoice) {
                            viewModel.stopRecordingVoiceNote(context)
                        }
                        val amt = draft.amountText.toDoubleOrNull() ?: 0.0
                        if (amt <= 0.0) {
                            viewModel.showToastMessage("Enter amount")
                        } else {
                            val loc = draft.location.trim()
                            if (isEditMode) {
                                viewModel.updateExistingTransaction(
                                    amount = amt,
                                    payeeName = draft.payeeName.trim().ifBlank { "Expense" },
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
                                    payeeName = draft.payeeName.trim().ifBlank { "Expense" },
                                    category = draft.category,
                                    note = draft.note,
                                    location = loc,
                                    timestamp = currentTimestamp,
                                    receiptUri = draft.receiptUri,
                                    paymentApp = draft.selectedApp
                                )
                            }
                        }
                    }
                    .padding(horizontal = 28.dp)
                    .testTag("save_cash_action_button"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Save",
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                    color = PureBlack,
                    fontWeight = FontWeight.Black
                )
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = if (isEditMode) "Save Changes" else "Save Cash",
                    tint = PureBlack,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }

    // Custom Location Dialog
    if (showLocationDialog) {
        var tempLoc by remember { mutableStateOf(draft.location) }
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            title = {
                Text(
                    text = "Edit Location",
                    style = MaterialTheme.typography.titleLarge,
                    color = OnSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter location or landmark:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceContainerHigh)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = tempLoc,
                            onValueChange = { tempLoc = it },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface),
                            cursorBrush = SolidColor(PrimaryPurple),
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = { inner ->
                                if (tempLoc.isEmpty()) {
                                    Text("Place", color = OnSurfaceVariant.copy(alpha = 0.5f))
                                }
                                inner()
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = tempLoc.trim()
                        if (trimmed.isNotBlank()) {
                            viewModel.updateDraftLocation(trimmed)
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
            shape = RoundedCornerShape(20.dp)
        )
    }

    if (showAddAppDialog) {
        AlertDialog(
            onDismissRequest = { showAddAppDialog = false },
            containerColor = SurfaceContainer,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text("Add Custom Payment App", color = OnSurface, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter the name of your payment app (e.g. CRED, BHIM, Card):", color = OnSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    BasicTextField(
                        value = customAppName,
                        onValueChange = { customAppName = it },
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface, fontWeight = FontWeight.Bold),
                        cursorBrush = SolidColor(PrimaryPurple),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SurfaceContainerHigh)
                            .padding(14.dp),
                        decorationBox = { inner ->
                            if (customAppName.isEmpty()) {
                                Text("e.g., CRED", color = OnSurfaceVariant.copy(alpha = 0.5f))
                            }
                            inner()
                        }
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

@Composable
private fun PaymentAppChip(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    logoUrl: String? = null,
    customBg: Color = SurfaceWhite,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    customText: String? = null,
    customTextColor: Color = SurfaceWhite
) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(customBg)
                .border(
                    width = if (isSelected) 2.5.dp else 0.dp,
                    color = if (isSelected) PrimaryPurple else Color.Transparent,
                    shape = RoundedCornerShape(18.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (logoUrl != null) {
                AsyncImage(
                    model = logoUrl,
                    contentDescription = name,
                    modifier = Modifier.size(44.dp)
                )
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = name,
                    tint = if (customBg == SurfaceWhite) PureBlack else SurfaceWhite,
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
}