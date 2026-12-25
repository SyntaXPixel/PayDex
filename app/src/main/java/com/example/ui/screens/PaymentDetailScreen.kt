package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.example.ui.components.LocationPreviewCard
import com.example.ui.components.LocationViewerDialog
import com.example.ui.components.PayDexMotion
import com.example.ui.components.PhotoSourceSheet
import com.example.ui.components.bentoClickable
import com.example.ui.components.createReceiptPhotoUri
import com.example.ui.components.staggeredEntrance
import com.example.util.LocationHelper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.components.getCategoryIcon
import com.example.ui.components.topographicTexture
import com.example.util.AudioRecorderHelper
import java.io.File
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.ErrorColor
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.NavPillWhite
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OutlineColor
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SecondaryBlue
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.getJournalCardColor
import com.example.ui.viewmodel.PayDexViewModel
import kotlinx.coroutines.delay
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentDetailScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val transaction by viewModel.selectedTransaction.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val splitShares by viewModel.selectedSplitShares.collectAsStateWithLifecycle()
    val customGroups by viewModel.customGroups.collectAsStateWithLifecycle()
    val showDeleteConfirm by viewModel.showDeleteConfirm.collectAsStateWithLifecycle()

    var showIndividualsList by remember { mutableStateOf(false) }
    var showLocationViewer by remember { mutableStateOf(false) }
    var showPhotoSourceSheet by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val context = LocalContext.current

    val receiptPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.attachReceiptToSelectedTransaction(uri.toString())
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            viewModel.attachReceiptToSelectedTransaction(uri.toString())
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

    val df = DecimalFormat("#,##0")
    val dateFormat = SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault())
    val tx = transaction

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
                .padding(horizontal = 20.dp)
                .padding(bottom = 48.dp)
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
                        .background(SurfaceContainer)
                        .testTag("detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = OnSurface
                    )
                }

                Text(
                    text = "Details",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OnSurface,
                    fontWeight = FontWeight.ExtraBold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { tx?.let { viewModel.openEditInRecordCash(it) } },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(SurfaceContainer)
                            .testTag("detail_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit",
                            tint = BrandPurple
                        )
                    }

                    IconButton(
                        onClick = { viewModel.openDeleteConfirm() },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(SurfaceContainer)
                            .testTag("detail_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete",
                            tint = ErrorColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (tx == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(SurfaceContainer)
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Transaction not found",
                            style = MaterialTheme.typography.titleLarge,
                            color = OnSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "This entry may have been deleted.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariant
                        )
                    }
                }
            } else {
                val categoryIcon = getCategoryIcon(tx.category)

                val (freqCount, freqSum) = viewModel.getPayeeFrequencyStats(tx.payeeName, allTransactions)

                val settledPct = if (splitShares.isNotEmpty()) {
                    val total = splitShares.sumOf { it.shareAmount }
                    val settled = splitShares.filter { it.isSettled }.sumOf { it.shareAmount }
                    if (total > 0) ((settled / total) * 100).roundToInt() else 0
                } else 0

                val cardBg = getJournalCardColor(tx.id)
                val contentColor = if (cardBg == BrandGreen || cardBg == BrandYellow) PureBlack else SurfaceWhite
                val contentSubtle = if (cardBg == BrandGreen || cardBg == BrandYellow) PureBlack.copy(alpha = 0.82f) else SurfaceWhite.copy(alpha = 0.85f)
                val pillBg = if (cardBg == BrandGreen || cardBg == BrandYellow) PureBlack.copy(alpha = 0.14f) else SurfaceWhite.copy(alpha = 0.22f)
                val textureColor = if (cardBg == BrandGreen || cardBg == BrandYellow) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.14f)
                val dividerColor = if (cardBg == BrandGreen || cardBg == BrandYellow) PureBlack.copy(alpha = 0.15f) else SurfaceWhite.copy(alpha = 0.2f)

                val animatedSplitProgress by animateFloatAsState(
                    targetValue = (settledPct / 100f).coerceIn(0f, 1f),
                    animationSpec = tween(550, easing = PayDexMotion.EmphasizedDecel),
                    label = "detail_split_progress"
                )

                // Hero Card: Payment Focus (Sequential Card Color)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(0)
                        .animateContentSize()
                        .clip(RoundedCornerShape(24.dp))
                        .background(cardBg)
                        .topographicTexture(textureColor)
                        .padding(24.dp)
                        .testTag("detail_hero_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(pillBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIcon,
                                    contentDescription = tx.category,
                                    tint = contentColor,
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            // Payment App tag in top right
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(pillBg)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Payments,
                                    contentDescription = "App",
                                    tint = contentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = tx.paymentApp,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = contentColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Column {
                            Text(
                                text = "₹${df.format(tx.amount)}",
                                style = MaterialTheme.typography.displayMedium,
                                color = contentColor,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = tx.payeeName,
                                style = MaterialTheme.typography.headlineLarge,
                                color = contentColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 2.dp)
                            )

                            // Classification Tag under Payee Name: Self, Individuals, or Group - {groupname}
                            val isSplit = tx.transactionType == "SPLIT"
                            val isGroupSplit = isSplit && !tx.groupId.isNullOrBlank()

                            if (isGroupSplit) {
                                val matchedGroup = customGroups.find { it.id == tx.groupId }
                                val groupName = matchedGroup?.name ?: "Group"
                                Row(
                                    modifier = Modifier
                                        .padding(top = 8.dp)
                                        .clip(CircleShape)
                                        .background(pillBg)
                                        .clickable {
                                            if (matchedGroup != null) {
                                                viewModel.openGroupDetail(matchedGroup)
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Groups,
                                        contentDescription = "Group",
                                        tint = contentColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Group - $groupName",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = contentColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (matchedGroup != null) {
                                        Icon(
                                            imageVector = Icons.Filled.ChevronRight,
                                            contentDescription = "Open Group",
                                            tint = contentColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            } else if (isSplit) {
                                Column(modifier = Modifier.padding(top = 8.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(pillBg)
                                            .clickable { showIndividualsList = !showIndividualsList }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.CallSplit,
                                            contentDescription = "Individuals",
                                            tint = contentColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Individuals",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = contentColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Icon(
                                            imageVector = if (showIndividualsList) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            contentDescription = "Toggle Participants",
                                            tint = contentColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    if (showIndividualsList) {
                                        val participantNames = splitShares
                                            .filter { !it.isCurrentUser }
                                            .map { it.participantName }
                                        if (participantNames.isNotEmpty()) {
                                            Text(
                                                text = participantNames.joinToString(", "),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = contentColor,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .padding(top = 8.dp)
                                        .clip(CircleShape)
                                        .background(pillBg)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = "Self",
                                        tint = contentColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Self",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = contentColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (tx.note.isNotBlank()) {
                                Text(
                                    text = "\"${tx.note}\"",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = contentColor,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(dividerColor)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dateFormat.format(Date(tx.timestamp)),
                                style = MaterialTheme.typography.labelMedium,
                                color = contentSubtle
                            )
                        }

                        // Real Working Voice Note Player - ONLY renders if transaction actually has a voice note
                        if (tx.hasVoiceNote) {
                            val audioPath = remember(tx.voiceFilePath) {
                                tx.voiceFilePath?.takeIf { File(it).exists() }
                                    ?: AudioRecorderHelper.getOrCreateSampleAudioFile(context)
                            }
                            var totalVoiceDurationMs by remember(tx.voiceNoteDurationSec) {
                                mutableIntStateOf((if (tx.voiceNoteDurationSec > 0) tx.voiceNoteDurationSec else 6) * 1000)
                            }
                            var isPlayingVoice by remember { mutableStateOf(false) }
                            var isDraggingSlider by remember { mutableStateOf(false) }
                            var voicePositionMs by remember { mutableIntStateOf(0) }
                            val mediaPlayer = remember { MediaPlayer() }

                            DisposableEffect(audioPath) {
                                onDispose {
                                    try {
                                        if (mediaPlayer.isPlaying) mediaPlayer.stop()
                                        mediaPlayer.release()
                                    } catch (_: Exception) {}
                                }
                            }

                            LaunchedEffect(isPlayingVoice, isDraggingSlider) {
                                while (isPlayingVoice && !isDraggingSlider) {
                                    try {
                                        if (mediaPlayer.isPlaying) {
                                            voicePositionMs = mediaPlayer.currentPosition.coerceIn(0, totalVoiceDurationMs)
                                        }
                                    } catch (_: Exception) {}
                                    delay(32L)
                                }
                            }

                            val animatedPositionMs by animateFloatAsState(
                                targetValue = voicePositionMs.toFloat(),
                                animationSpec = tween(durationMillis = 60, easing = LinearEasing),
                                label = "voice_progress_ms"
                            )
                            val sliderValue = if (isDraggingSlider || !isPlayingVoice) {
                                voicePositionMs.toFloat()
                            } else {
                                animatedPositionMs
                            }

                            val displayMs = if (isPlayingVoice || isDraggingSlider || voicePositionMs > 0) {
                                voicePositionMs
                            } else {
                                totalVoiceDurationMs
                            }
                            val displaySec = (displayMs / 1000).coerceAtLeast(0)
                            val dispMin = displaySec / 60
                            val dispSec = displaySec % 60
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(pillBg)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(contentColor)
                                        .clickable {
                                            if (isPlayingVoice) {
                                                try {
                                                    voicePositionMs = mediaPlayer.currentPosition.coerceIn(0, totalVoiceDurationMs)
                                                    mediaPlayer.pause()
                                                } catch (_: Exception) {}
                                                isPlayingVoice = false
                                            } else {
                                                try {
                                                    mediaPlayer.reset()
                                                    mediaPlayer.setDataSource(audioPath)
                                                    mediaPlayer.prepare()
                                                    val actualDurMs = mediaPlayer.duration
                                                    if (actualDurMs > 0) {
                                                        totalVoiceDurationMs = actualDurMs
                                                    }
                                                    val seekMs = voicePositionMs.coerceIn(0, totalVoiceDurationMs)
                                                    mediaPlayer.seekTo(seekMs)
                                                    mediaPlayer.setOnCompletionListener {
                                                        isPlayingVoice = false
                                                        voicePositionMs = 0
                                                    }
                                                    mediaPlayer.setOnErrorListener { _, _, _ ->
                                                        isPlayingVoice = false
                                                        voicePositionMs = 0
                                                        viewModel.showToastMessage("Could not play voice note")
                                                        true
                                                    }
                                                    mediaPlayer.start()
                                                    isPlayingVoice = true
                                                } catch (_: Exception) {
                                                    isPlayingVoice = false
                                                    viewModel.showToastMessage("Could not play voice note")
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPlayingVoice) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (isPlayingVoice) "Pause" else "Play",
                                        tint = if (contentColor == PureBlack) cardBg else PureBlack,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Slider(
                                    value = sliderValue.coerceIn(0f, totalVoiceDurationMs.toFloat().coerceAtLeast(1f)),
                                    onValueChange = { newMs ->
                                        isDraggingSlider = true
                                        voicePositionMs = newMs.toInt().coerceIn(0, totalVoiceDurationMs)
                                    },
                                    onValueChangeFinished = {
                                        val targetMs = voicePositionMs.coerceIn(0, totalVoiceDurationMs)
                                        try {
                                            if (mediaPlayer.isPlaying) {
                                                mediaPlayer.seekTo(targetMs)
                                            }
                                        } catch (_: Exception) {}
                                        isDraggingSlider = false
                                    },
                                    valueRange = 0f..totalVoiceDurationMs.toFloat().coerceAtLeast(1f),
                                    colors = SliderDefaults.colors(
                                        thumbColor = contentColor,
                                        activeTrackColor = contentColor,
                                        inactiveTrackColor = contentColor.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(20.dp)
                                )

                                Text(
                                    text = "${dispMin}:${dispSec.toString().padStart(2, '0')}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = contentSubtle,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Quick Info Bento Row (Category & Location)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(1),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(92.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(SurfaceContainer)
                            .bentoClickable(scaleDown = 0.96f) { viewModel.openEditInRecordCash(tx) }
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon,
                                contentDescription = "Category",
                                tint = BrandPurple,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = tx.category,
                                style = MaterialTheme.typography.titleMedium,
                                color = OnSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val hasCoords = tx.latitude != null && tx.longitude != null
                    LocationPreviewCard(
                        placeName = tx.location,
                        latitude = tx.latitude,
                        longitude = tx.longitude,
                        onClick = {
                            if (tx.location.isNotBlank() || hasCoords) {
                                showLocationViewer = true
                            } else {
                                viewModel.openEditInRecordCash(tx)
                            }
                        },
                        modifier = Modifier.weight(1.3f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Live Frequency Card (Blue)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(2)
                        .clip(RoundedCornerShape(24.dp))
                        .background(BrandBlue)
                        .topographicTexture(Color.White.copy(alpha = 0.12f))
                        .padding(20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(SurfaceWhite.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Repeat,
                                contentDescription = "Month",
                                tint = SurfaceWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "${freqCount}x this month",
                                style = MaterialTheme.typography.titleLarge,
                                color = SurfaceWhite,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "₹${df.format(freqSum)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SurfaceWhite.copy(alpha = 0.88f),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Full-bleed Solid Yellow Split Insight Bento Card (matches blue & green bento cards)
                if (tx.transactionType == "SPLIT") {
                    Spacer(modifier = Modifier.height(14.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(AmberOwed)
                            .topographicTexture(Color.Black.copy(alpha = 0.08f))
                            .clickable { viewModel.openSplitBreakdown(tx.id) }
                            .padding(20.dp)
                            .testTag("split_insight_drilldown")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(PureBlack.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.CallSplit,
                                            contentDescription = "Split",
                                            tint = PureBlack,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Split Insight",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = PureBlack,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "$settledPct% settled",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = PureBlack.copy(alpha = 0.80f),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(PureBlack.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ChevronRight,
                                        contentDescription = "Open split",
                                        tint = PureBlack,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            // Recovery Progress Bar (high contrast dark fill on yellow)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(PureBlack.copy(alpha = 0.16f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedSplitProgress)
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(PureBlack)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Full-bleed Bento Settlement Status Card (matching the "1x this month" blue bento card style)
                if (tx.transactionType != "SPLIT") {
                    val statusBg = if (tx.isSettled) GreenSettled else AmberOwed
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(statusBg)
                            .topographicTexture(Color.Black.copy(alpha = 0.08f))
                            .padding(20.dp)
                            .testTag("detail_settlement_card")
                    ) {
                        if (tx.isSettled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(PureBlack.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Settled",
                                            tint = PureBlack,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Text(
                                        text = "Settled",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = PureBlack,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(PureBlack.copy(alpha = 0.14f))
                                        .clickable { viewModel.toggleTransactionSettled(tx) }
                                        .padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Replay,
                                        contentDescription = "Reopen",
                                        tint = PureBlack,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Mark Pending",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PureBlack,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else if (tx.isOwedToUser) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(PureBlack.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Payments,
                                            contentDescription = "Pending receivable",
                                            tint = PureBlack,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Pending",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = PureBlack,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "${tx.payeeName} owes you ₹${df.format(tx.amount)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = PureBlack.copy(alpha = 0.82f),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(CircleShape)
                                            .background(PureBlack)
                                            .clickable { viewModel.toggleTransactionSettled(tx) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(17.dp))
                                            Text("Mark Settled", style = MaterialTheme.typography.labelMedium, color = SurfaceWhite, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(PureBlack.copy(alpha = 0.14f))
                                            .clickable { viewModel.nudgePayeeDirect(context, tx.payeeName, tx.amount) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Nudge", tint = PureBlack, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(PureBlack.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Payment,
                                            contentDescription = "Pending payable",
                                            tint = PureBlack,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Pending",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = PureBlack,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = "You owe ${tx.payeeName} ₹${df.format(tx.amount)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = PureBlack.copy(alpha = 0.82f),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1.15f)
                                            .height(44.dp)
                                            .clip(CircleShape)
                                            .background(PureBlack)
                                            .clickable { viewModel.payAndSettleTransaction(context, tx) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Filled.Payment, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(17.dp))
                                            Text("Pay via UPI", style = MaterialTheme.typography.labelMedium, color = SurfaceWhite, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(0.85f)
                                            .height(44.dp)
                                            .clip(CircleShape)
                                            .background(PureBlack.copy(alpha = 0.14f))
                                            .clickable { viewModel.toggleTransactionSettled(tx) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = PureBlack, modifier = Modifier.size(16.dp))
                                            Text("Mark Paid", style = MaterialTheme.typography.labelMedium, color = PureBlack, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Add / View Receipt Card (Opens Camera / Photos chooser sheet or Full Receipt Viewer)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(SurfaceContainer)
                        .border(1.5.dp, OutlineColor.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                        .then(
                            if (tx.receiptUri == null) {
                                Modifier.clickable { showPhotoSourceSheet = true }
                            } else {
                                Modifier
                            }
                        )
                        .padding(20.dp)
                        .testTag("detail_receipt_card"),
                    contentAlignment = Alignment.Center
                ) {
                    if (tx.receiptUri != null) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                        contentDescription = "Receipt",
                                        tint = BrandPurple,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Attached Receipt",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = OnSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Replace",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrandPurple,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { showPhotoSourceSheet = true }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                    Text(
                                        text = "Remove",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ErrorColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { viewModel.attachReceiptToSelectedTransaction(null) }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // Full natural aspect photo display (no square crop)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(PureBlack)
                                    .clickable { viewModel.openReceiptViewerModal() }
                            ) {
                                AsyncImage(
                                    model = tx.receiptUri,
                                    contentDescription = "Receipt Image",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 160.dp, max = 360.dp)
                                        .clip(RoundedCornerShape(16.dp)),
                                    contentScale = ContentScale.Fit
                                )
                            }

                            Text(
                                text = "Tap photo to view full screen",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnSurfaceVariant,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(SurfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddAPhoto,
                                    contentDescription = "Receipt",
                                    tint = BrandPurple,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                text = "Receipt",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Delete Confirmation Modal Bottom Sheet
        if (showDeleteConfirm) {
            ModalBottomSheet(
                onDismissRequest = { viewModel.closeDeleteConfirm() },
                sheetState = rememberModalBottomSheetState(),
                containerColor = SurfaceDark,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Text(
                        text = "Delete this transaction?",
                        style = MaterialTheme.typography.headlineMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, OutlineVariant, RoundedCornerShape(16.dp))
                                .clickable { viewModel.closeDeleteConfirm() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Cancel",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(ErrorContainer)
                                .clickable { viewModel.deleteCurrentTransaction() }
                                .testTag("confirm_delete_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Delete",
                                style = MaterialTheme.typography.titleMedium,
                                color = SurfaceWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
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
                receiptPickerLauncher.launch("image/*")
            }
        )
    }

    if (showLocationViewer && tx != null) {
        LocationViewerDialog(
            placeName = tx.location.ifBlank { tx.payeeName },
            latitude = tx.latitude,
            longitude = tx.longitude,
            onDismiss = { showLocationViewer = false },
            onOpenExternalMap = {
                LocationHelper.openInExternalMap(
                    context = context,
                    lat = tx.latitude,
                    lng = tx.longitude,
                    label = tx.location.ifBlank { tx.payeeName }
                )
            }
        )
    }
}
