package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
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
import com.example.data.model.SavedQrItem
import com.example.ui.components.PayDexMotion
import com.example.ui.components.m3PressScale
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
import com.example.util.InstalledUpiApp
import com.example.util.QrDecoder
import com.example.util.QrGenerator
import com.example.util.UpiAppsHelper
import com.example.util.UpiQrParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyQrsScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findOwnerActivity() }
    val savedQrs by viewModel.savedQrs.collectAsStateWithLifecycle()
    val installedUpiApps = remember(context) { UpiAppsHelper.getInstalledUpiApps(context) }
    val outlineOnly = LocalOutlineMode.current
    val scope = rememberCoroutineScope()

    var boostBrightness by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var pendingDeleteItem by remember { mutableStateOf<SavedQrItem?>(null) }
    var pendingScrollToId by remember { mutableStateOf<String?>(null) }
    val amountDrafts = remember { mutableStateMapOf<String, String>() }

    // Temporarily boost screen brightness for easy scanning and restore cleanly on dispose
    DisposableEffect(activity) {
        val window = activity?.window
        val originalBrightness = window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        onDispose {
            window?.let {
                val attrs = it.attributes
                attrs.screenBrightness = originalBrightness
                it.attributes = attrs
            }
        }
    }

    LaunchedEffect(boostBrightness, activity) {
        val window = activity?.window ?: return@LaunchedEffect
        val attrs = window.attributes
        attrs.screenBrightness = if (boostBrightness) 1.0f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        window.attributes = attrs
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { savedQrs.size.coerceAtLeast(1) }
    )

    LaunchedEffect(savedQrs) {
        val targetId = pendingScrollToId
        if (targetId != null) {
            val idx = savedQrs.indexOfFirst { it.id == targetId }
            if (idx >= 0) {
                pagerState.animateScrollToPage(idx)
                pendingScrollToId = null
            }
        } else if (savedQrs.isNotEmpty() && pagerState.currentPage >= savedQrs.size) {
            pagerState.scrollToPage(savedQrs.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(amoledCanvas())
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Clean PayDex Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = { viewModel.navigateBack() },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = SurfaceContainerHigh,
                    contentColor = OnSurface
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("my_qrs_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back"
                )
            }

            Text(
                text = "My QRs",
                style = MaterialTheme.typography.headlineMedium,
                color = OnSurface,
                fontWeight = FontWeight.ExtraBold
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val brightBg by animateColorAsState(
                    targetValue = when {
                        outlineOnly && boostBrightness -> TrueBlack
                        boostBrightness -> AmberOwed
                        else -> SurfaceContainerHigh
                    },
                    animationSpec = tween(PayDexMotion.DURATION_QUICK),
                    label = "qr_bright_bg"
                )
                val brightFg = when {
                    boostBrightness && outlineOnly -> AmberOwed
                    boostBrightness -> PureBlack
                    else -> OnSurface
                }
                FilledTonalIconButton(
                    onClick = { boostBrightness = !boostBrightness },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = brightBg,
                        contentColor = brightFg
                    ),
                    modifier = Modifier
                        .size(44.dp)
                        .then(
                            if (outlineOnly && boostBrightness) Modifier.border(1.dp, AmberOwed, CircleShape)
                            else Modifier
                        )
                        .testTag("my_qrs_brightness_button")
                ) {
                    Icon(
                        imageVector = if (boostBrightness) Icons.Filled.BrightnessHigh else Icons.Filled.BrightnessMedium,
                        contentDescription = "Boost brightness",
                        modifier = Modifier.size(20.dp)
                    )
                }

                FilledIconButton(
                    onClick = { showAddSheet = true },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = if (outlineOnly) TrueBlack else PrimaryPurple,
                        contentColor = if (outlineOnly) PrimaryPurple else SurfaceWhite
                    ),
                    modifier = Modifier
                        .size(44.dp)
                        .then(
                            if (outlineOnly) Modifier.border(1.dp, PrimaryPurple, CircleShape)
                            else Modifier
                        )
                        .testTag("my_qrs_add_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add QR",
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        if (savedQrs.isEmpty()) {
            // Clean empty state
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = neutralSurface(SurfaceContainer),
                    border = amoledBorder(PrimaryPurple, 1.dp, OutlineVariant.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (!outlineOnly) Modifier.topographicTexture(Color.White.copy(alpha = 0.04f)) else Modifier)
                            .padding(horizontal = 24.dp, vertical = 34.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(if (outlineOnly) TrueBlack else PrimaryPurple.copy(alpha = 0.18f))
                                .border(1.dp, PrimaryPurple.copy(alpha = 0.55f), RoundedCornerShape(24.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(40.dp)
                            )
                        }

                        Text(
                            text = "No QRs saved",
                            style = MaterialTheme.typography.headlineSmall,
                            color = OnSurface,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Text(
                            text = "Add your GPay, PhonePe, or Paytm QR screenshot to keep all your receive QRs offline.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariant,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        val addInk = if (outlineOnly) SoftSageText else PureBlack
                        Button(
                            onClick = { showAddSheet = true },
                            shape = RoundedCornerShape(22.dp),
                            border = amoledBorder(GreenSettled),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = amoledSurface(GreenSettled),
                                contentColor = addInk
                            ),
                            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("my_qrs_empty_add_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = addInk,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Add QR",
                                style = MaterialTheme.typography.titleMedium,
                                color = addInk,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        } else {
            // App-icon selector chips row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                savedQrs.forEachIndexed { idx, qrItem ->
                    val isActive = pagerState.currentPage == idx
                    val matchedApp = installedUpiApps.firstOrNull { app ->
                        (qrItem.appPackage != null && app.packageName == qrItem.appPackage) ||
                            app.shortName.equals(qrItem.appName, ignoreCase = true) ||
                            app.label.equals(qrItem.appName, ignoreCase = true)
                    }
                    Surface(
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(idx) }
                        },
                        shape = CircleShape,
                        color = when {
                            outlineOnly -> TrueBlack
                            isActive -> PrimaryPurple
                            else -> SurfaceContainerHigh
                        },
                        border = BorderStroke(
                            width = if (isActive) 1.5.dp else 1.dp,
                            color = if (isActive) PrimaryPurple else OutlineVariant.copy(alpha = 0.28f)
                        ),
                        modifier = Modifier.height(42.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 6.dp, end = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppMiniBadge(
                                icon = matchedApp?.icon,
                                label = qrItem.appName,
                                sizeDp = 28
                            )
                            Text(
                                text = qrItem.label.ifBlank { qrItem.appName },
                                style = MaterialTheme.typography.labelLarge,
                                color = when {
                                    isActive && outlineOnly -> PrimaryPurple
                                    isActive -> SurfaceWhite
                                    else -> OnSurface
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 120.dp)
                            )
                        }
                    }
                }
            }

            // Swipeable HorizontalPager deck
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 22.dp),
                pageSpacing = 14.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val item = savedQrs[page]
                val matchedApp = installedUpiApps.firstOrNull { app ->
                    (item.appPackage != null && app.packageName == item.appPackage) ||
                        app.shortName.equals(item.appName, ignoreCase = true) ||
                        app.label.equals(item.appName, ignoreCase = true)
                }
                SavedQrCard(
                    item = item,
                    appIcon = matchedApp?.icon,
                    amountText = amountDrafts[item.id].orEmpty(),
                    onAmountChange = { raw ->
                        val filtered = raw.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) {
                            amountDrafts[item.id] = filtered
                        }
                    },
                    onCopyUpi = {
                        copyToClipboard(context, "UPI ID", item.upiId)
                        viewModel.showToastMessage("UPI ID copied")
                    },
                    onShareQr = { bitmap ->
                        val title = listOf(item.label, item.appName).filter { it.isNotBlank() }.joinToString(" · ")
                        scope.launch {
                            val chooser = withContext(Dispatchers.IO) {
                                QrGenerator.buildShareQrIntent(context, bitmap, title)
                            }
                            if (chooser == null) {
                                viewModel.showToastMessage("Could not share QR")
                            } else {
                                try {
                                    context.startActivity(chooser)
                                } catch (_: Exception) {
                                    viewModel.showToastMessage("Could not share QR")
                                }
                            }
                        }
                    },
                    onDeleteClick = { pendingDeleteItem = item },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Page indicator dots
            if (savedQrs.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(savedQrs.size) { index ->
                        val active = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(7.dp)
                                .width(if (active) 22.dp else 7.dp)
                                .clip(CircleShape)
                                .background(if (active) PrimaryPurple else OutlineVariant.copy(alpha = 0.45f))
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showAddSheet) {
        AddSavedQrSheet(
            installedApps = installedUpiApps,
            onDismiss = { showAddSheet = false },
            onSave = { newItem ->
                pendingScrollToId = newItem.id
                viewModel.addSavedQr(newItem)
                showAddSheet = false
            },
            onMessage = { msg -> viewModel.showToastMessage(msg) }
        )
    }

    pendingDeleteItem?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            containerColor = SurfaceContainer,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Delete QR?",
                    color = OnSurface,
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Text(
                    text = "Remove \"${item.label.ifBlank { item.appName }}\" (${item.appName}) from My QRs?",
                    color = OnSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteSavedQr(item.id)
                        amountDrafts.remove(item.id)
                        pendingDeleteItem = null
                    }
                ) {
                    Text("Delete", color = ErrorColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteItem = null }) {
                    Text("Cancel", color = OnSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun SavedQrCard(
    item: SavedQrItem,
    appIcon: ImageBitmap?,
    amountText: String,
    onAmountChange: (String) -> Unit,
    onCopyUpi: () -> Unit,
    onShareQr: (Bitmap) -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val outlineOnly = LocalOutlineMode.current
    val isSigned = remember(item.rawPayload) { QrGenerator.isSignedUpiPayload(item.rawPayload) }
    val effectivePayload = remember(item.rawPayload, amountText) {
        if (isSigned) item.rawPayload else QrGenerator.appendAmountIfSafe(item.rawPayload, amountText)
    }

    var qrBitmap by remember(item.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(effectivePayload, appIcon) {
        val generated = withContext(Dispatchers.Default) {
            QrGenerator.generateBrandedQr(
                context = context,
                payload = effectivePayload,
                appIcon = appIcon,
                sizePx = 900
            )
        }
        qrBitmap = generated
    }

    Box(
        modifier = modifier.verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = neutralSurface(SurfaceContainer),
            border = amoledBorder(PrimaryPurple, 1.dp, OutlineVariant.copy(alpha = 0.28f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (!outlineOnly) Modifier.topographicTexture(Color.White.copy(alpha = 0.04f)) else Modifier)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header: real app icon + app name + label pill + delete icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        AppMiniBadge(
                            icon = appIcon,
                            label = item.appName,
                            sizeDp = 42
                        )
                        Column {
                            Text(
                                text = item.appName,
                                style = MaterialTheme.typography.titleLarge,
                                color = SurfaceWhite,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                shape = CircleShape,
                                color = SurfaceContainerHigh
                            ) {
                                Text(
                                    text = item.label.ifBlank { "Personal" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberOwed,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SurfaceContainerHigh)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete QR",
                            tint = OnSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Crisp white rounded QR card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        .aspectRatio(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = qrBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "${item.appName} QR",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            CircularProgressIndicator(
                                color = PrimaryPurple,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                // UPI ID + Copy pill
                Surface(
                    onClick = onCopyUpi,
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceContainerHigh,
                    border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.upiId,
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp)
                        )
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy UPI ID",
                            tint = SecondaryBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Optional quick Amount pill + Share QR image button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (isSigned) OutlineVariant.copy(alpha = 0.2f) else AmberOwed.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isSigned) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Signed QR",
                                    tint = OnSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Signed QR",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = OnSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            } else {
                                Text(
                                    text = "₹",
                                    fontFamily = HankenGrotesk,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                    color = AmberOwed
                                )
                                BasicTextField(
                                    value = amountText,
                                    onValueChange = onAmountChange,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    textStyle = TextStyle(
                                        fontFamily = HankenGrotesk,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = SurfaceWhite
                                    ),
                                    cursorBrush = SolidColor(AmberOwed),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    decorationBox = { inner ->
                                        if (amountText.isEmpty()) {
                                            Text(
                                                text = "Amount (opt)",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = OnSurfaceVariant.copy(alpha = 0.65f),
                                                maxLines = 1
                                            )
                                        }
                                        inner()
                                    }
                                )
                            }
                        }
                    }

                    val shareInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { qrBitmap?.let(onShareQr) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (outlineOnly) TrueBlack else SecondaryBlue,
                        border = if (outlineOnly) BorderStroke(1.dp, SecondaryBlue) else null,
                        interactionSource = shareInteraction,
                        modifier = Modifier
                            .height(48.dp)
                            .m3PressScale(shareInteraction, scaleDown = 0.94f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share QR",
                                tint = if (outlineOnly) SecondaryBlue else PureBlack,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Share",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (outlineOnly) SecondaryBlue else PureBlack,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSavedQrSheet(
    installedApps: List<InstalledUpiApp>,
    onDismiss: () -> Unit,
    onSave: (SavedQrItem) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val outlineOnly = LocalOutlineMode.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isDecoding by remember { mutableStateOf(false) }
    var rawPayload by remember { mutableStateOf<String?>(null) }
    var decodedUpiId by remember { mutableStateOf("") }
    var selectedAppName by remember { mutableStateOf("") }
    var selectedAppPackage by remember { mutableStateOf<String?>(null) }
    var labelText by remember { mutableStateOf("Personal") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isDecoding = true
        errorMsg = null
        scope.launch {
            val decoded = withContext(Dispatchers.IO) {
                try {
                    QrDecoder.decodeUri(context, uri)
                } catch (_: Exception) {
                    null
                }
            }
            isDecoding = false
            val parsed = UpiQrParser.parse(decoded)
            if (decoded != null && parsed != null) {
                rawPayload = decoded
                decodedUpiId = parsed.upiId
                val detected = QrGenerator.detectAppFromUpiHandle(parsed.upiId, installedApps)
                selectedAppName = detected.appName
                selectedAppPackage = detected.appPackage
            } else {
                rawPayload = null
                decodedUpiId = ""
                errorMsg = "No valid UPI QR found in image"
                onMessage("No valid UPI QR found")
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Add QR",
                style = MaterialTheme.typography.headlineSmall,
                color = OnSurface,
                fontWeight = FontWeight.ExtraBold
            )

            // Upload QR screenshot card
            Surface(
                onClick = { if (!isDecoding) imagePicker.launch("image/*") },
                shape = RoundedCornerShape(22.dp),
                color = SurfaceContainerHigh,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (rawPayload != null) SoftSageText.copy(alpha = 0.6f) else PrimaryPurple.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (rawPayload != null) GreenSettled else PrimaryPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isDecoding) {
                            CircularProgressIndicator(
                                color = SurfaceWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (rawPayload != null) Icons.Filled.Check else Icons.Filled.Upload,
                                contentDescription = null,
                                tint = if (rawPayload != null) PureBlack else SurfaceWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (rawPayload != null) "QR screenshot loaded" else "Upload QR screenshot",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (rawPayload != null) {
                                decodedUpiId
                            } else {
                                "Exact payload preserved offline"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (rawPayload != null) SoftSageText else OnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (rawPayload != null && QrGenerator.isSignedUpiPayload(rawPayload!!)) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "Signed QR",
                            tint = AmberOwed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            errorMsg?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelMedium,
                    color = ErrorColor,
                    fontWeight = FontWeight.Bold
                )
            }

            if (rawPayload != null) {
                // App picker row
                Text(
                    text = "App",
                    style = MaterialTheme.typography.labelLarge,
                    color = OnSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    installedApps.forEach { app ->
                        val isSel = selectedAppPackage == app.packageName ||
                            (selectedAppPackage == null && selectedAppName.equals(app.shortName, ignoreCase = true))
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.clickable {
                                selectedAppName = app.shortName
                                selectedAppPackage = app.packageName
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(SurfaceContainerHigh)
                                    .border(
                                        width = if (isSel) 2.dp else 0.dp,
                                        color = if (isSel) PrimaryPurple else Color.Transparent,
                                        shape = RoundedCornerShape(16.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (app.icon != null) {
                                    Image(
                                        bitmap = app.icon,
                                        contentDescription = app.shortName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = app.shortName.take(2).uppercase(),
                                        color = SurfaceWhite,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                            Text(
                                text = app.shortName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (isSel) PrimaryPurple else OnSurfaceVariant,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 58.dp)
                            )
                        }
                    }
                }

                // Short label field + quick presets
                Text(
                    text = "Label",
                    style = MaterialTheme.typography.labelLarge,
                    color = OnSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )

                BasicTextField(
                    value = labelText,
                    onValueChange = { if (it.length <= 24) labelText = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = OnSurface,
                        fontWeight = FontWeight.Bold
                    ),
                    cursorBrush = SolidColor(PrimaryPurple),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceContainerHigh)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    decorationBox = { inner ->
                        if (labelText.isEmpty()) {
                            Text(
                                text = "Personal, Rent, Shop...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = OnSurfaceVariant.copy(alpha = 0.55f)
                            )
                        }
                        inner()
                    }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Personal", "Rent", "Shop", "Business").forEach { preset ->
                        val active = labelText.equals(preset, ignoreCase = true)
                        Surface(
                            onClick = { labelText = preset },
                            shape = CircleShape,
                            color = if (active) PrimaryPurple.copy(alpha = 0.22f) else SurfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (active) PrimaryPurple else OutlineVariant.copy(alpha = 0.28f)
                            )
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) PrimaryPurple else OnSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                val saveInk = if (outlineOnly) SoftSageText else PureBlack
                Button(
                    onClick = {
                        val payload = rawPayload ?: return@Button
                        val finalApp = selectedAppName.trim().ifBlank { "UPI" }
                        val finalLabel = labelText.trim().ifBlank { "Personal" }
                        onSave(
                            SavedQrItem(
                                id = "qr_${UUID.randomUUID().toString().take(8)}",
                                appName = finalApp,
                                appPackage = selectedAppPackage,
                                upiId = decodedUpiId,
                                label = finalLabel,
                                rawPayload = payload,
                                createdAt = System.currentTimeMillis()
                            )
                        )
                    },
                    shape = RoundedCornerShape(22.dp),
                    border = amoledBorder(GreenSettled),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = amoledSurface(GreenSettled),
                        contentColor = saveInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = saveInk,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Save QR",
                        style = MaterialTheme.typography.titleMedium,
                        color = saveInk,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun AppMiniBadge(
    icon: ImageBitmap?,
    label: String,
    sizeDp: Int
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape((sizeDp * 0.28f).dp))
            .background(SurfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = label.take(2).uppercase(),
                color = SurfaceWhite,
                fontWeight = FontWeight.Black,
                fontSize = (sizeDp * 0.34f).sp
            )
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

private tailrec fun Context.findOwnerActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findOwnerActivity()
    else -> null
}
