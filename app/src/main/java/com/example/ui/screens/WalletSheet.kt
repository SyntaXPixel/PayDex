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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.QrColorMode
import com.example.data.model.QrModuleStyle
import com.example.data.model.SavedQrItem
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.ErrorColor
import com.example.ui.theme.HankenGrotesk
import com.example.ui.theme.LocalAmoledMode
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TrueBlack
import com.example.ui.viewmodel.PayDexViewModel
import com.example.util.InstalledUpiApp
import com.example.util.QrDecoder
import com.example.util.QrGenerator
import com.example.util.QrRenderOptions
import com.example.util.UpiAppsHelper
import com.example.util.UpiQrParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private val WalletLeatherBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF1F1D24),
        Color(0xFF141318),
        Color(0xFF0E0D11)
    )
)

private tailrec fun Context.findWalletActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findWalletActivity()
    else -> null
}

private fun resolveAppIcon(item: SavedQrItem, apps: List<InstalledUpiApp>): ImageBitmap? {
    return apps.firstOrNull { app ->
        (!item.appPackage.isNullOrBlank() && app.packageName == item.appPackage) ||
            app.shortName.equals(item.appName, ignoreCase = true) ||
            app.label.equals(item.appName, ignoreCase = true)
    }?.icon
}

/**
 * Roomy tactile wallet popup rising from the bottom.
 * Shows only the crisp styled UPI QR (borderless center app logo), its UPI ID below,
 * and an Add Amount pill. Tapping Edit opens the dedicated full-screen QrEditorScreen tab.
 * Adding a new QR auto-applies the saved default preset if one exists, or asks once if not.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletSheet(
    viewModel: PayDexViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findWalletActivity() }
    val savedQrs by viewModel.savedQrs.collectAsStateWithLifecycle()
    val defaultPreset by viewModel.defaultQrPreset.collectAsStateWithLifecycle()
    val installedApps = remember(context) { UpiAppsHelper.getInstalledUpiApps(context) }
    val amoled = LocalAmoledMode.current
    val scope = rememberCoroutineScope()

    var showAmountInput by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var boostBrightness by remember { mutableStateOf(false) }
    var isDecoding by remember { mutableStateOf(false) }
    var decodeError by remember { mutableStateOf<String?>(null) }
    var newlyAddedQrIdToAskEdit by remember { mutableStateOf<String?>(null) }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { savedQrs.size.coerceAtLeast(1) }
    )

    DisposableEffect(activity) {
        val window = activity?.window
        val orig = window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        onDispose {
            window?.let {
                val attrs = it.attributes
                attrs.screenBrightness = orig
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

    val currentItem: SavedQrItem? = savedQrs.getOrNull(pagerState.currentPage.coerceIn(0, (savedQrs.size - 1).coerceAtLeast(0)))

    val qrPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isDecoding = true
        decodeError = null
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
                val detected = QrGenerator.detectAppFromUpiHandle(parsed.upiId, installedApps)
                val baseItem = SavedQrItem(
                    id = "qr_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
                    appName = detected.appName,
                    appPackage = detected.appPackage,
                    upiId = parsed.upiId,
                    label = detected.appName,
                    rawPayload = decoded
                )
                val savedPreset = defaultPreset
                val finalItem = if (savedPreset != null) {
                    baseItem.withStylePreset(savedPreset)
                } else {
                    baseItem
                }
                viewModel.addSavedQr(finalItem)
                pagerState.animateScrollToPage(0)
                // Only prompt to edit if user has NOT saved a default preset yet
                if (savedPreset == null) {
                    newlyAddedQrIdToAskEdit = finalItem.id
                }
            } else {
                decodeError = "No valid UPI QR found in image"
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.76f)
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(if (amoled) Brush.verticalGradient(listOf(Color(0xFF0E0E11), TrueBlack)) else WalletLeatherBrush)
        ) {
            // Subtle stitched wallet leather trim
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.08f),
                    topLeft = Offset.Zero,
                    size = Size(size.width, size.height + 60f),
                    cornerRadius = CornerRadius(26.dp.toPx(), 26.dp.toPx()),
                    style = Stroke(
                        width = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 14.dp)
                    .navigationBarsPadding()
                    .imePadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                )

                // Clean Header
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
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = "Wallet",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Wallet",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (savedQrs.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (boostBrightness) AmberOwed else Color.White.copy(alpha = 0.09f))
                                    .clickable { boostBrightness = !boostBrightness },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (boostBrightness) Icons.Filled.BrightnessHigh else Icons.Filled.BrightnessMedium,
                                    contentDescription = "Brightness",
                                    tint = if (boostBrightness) PureBlack else OnSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.09f))
                                    .clickable { qrPickerLauncher.launch("image/*") }
                                    .testTag("wallet_add_qr_top"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Add QR",
                                    tint = SurfaceWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(PrimaryPurple)
                                    .clickable {
                                        currentItem?.let { viewModel.openQrEditor(it.id) }
                                    }
                                    .testTag("wallet_edit_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit QR",
                                    tint = SurfaceWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.09f))
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close",
                                tint = OnSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                if (savedQrs.isEmpty()) {
                    Spacer(modifier = Modifier.weight(1f))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .padding(vertical = 44.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(50.dp)
                        )
                        if (isDecoding) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = PrimaryPurple
                            )
                        } else {
                            Button(
                                onClick = { qrPickerLauncher.launch("image/*") },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryPurple,
                                    contentColor = SurfaceWhite
                                ),
                                modifier = Modifier.testTag("wallet_add_qr_empty")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add QR", fontWeight = FontWeight.Bold)
                            }
                        }
                        decodeError?.let { err ->
                            Text(err, style = MaterialTheme.typography.labelSmall, color = ErrorColor)
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                } else {
                    Spacer(modifier = Modifier.height(6.dp))

                    // Swipeable crisp QR deck
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxWidth()
                    ) { page ->
                        val item = savedQrs[page]
                        val appIcon = remember(item.appPackage, item.appName, installedApps) {
                            resolveAppIcon(item, installedApps)
                        }
                        val isActivePage = page == pagerState.currentPage
                        val options = QrRenderOptions(
                            style = QrModuleStyle.entries.find { it.name == item.qrStyle } ?: QrModuleStyle.CLASSIC,
                            colorMode = QrColorMode.entries.find { it.name == item.qrColorMode } ?: QrColorMode.LINEAR,
                            primaryColor = item.qrPrimaryColor,
                            secondaryColor = item.qrSecondaryColor,
                            rotationDeg = item.qrRotationDeg,
                            linePosition = item.qrLinePosition,
                            circleRadius = item.qrCircleRadius
                        )
                        val effectivePayload = remember(item.rawPayload, amountText, isActivePage) {
                            if (isActivePage && amountText.isNotBlank()) {
                                QrGenerator.appendAmountIfSafe(item.rawPayload, amountText)
                            } else {
                                item.rawPayload
                            }
                        }

                        var qrBitmap by remember(effectivePayload, options, appIcon) {
                            mutableStateOf<Bitmap?>(null)
                        }
                        LaunchedEffect(effectivePayload, options, appIcon) {
                            qrBitmap = withContext(Dispatchers.Default) {
                                QrGenerator.generateStyledQr(
                                    context = context,
                                    payload = effectivePayload,
                                    appIcon = appIcon,
                                    options = options,
                                    sizePx = 920
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = Color.White,
                                shadowElevation = 14.dp,
                                modifier = Modifier
                                    .fillMaxWidth(0.86f)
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
                                            contentDescription = item.appName,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(26.dp),
                                            strokeWidth = 2.dp,
                                            color = PrimaryPurple
                                        )
                                    }
                                }
                            }

                            // Crisp UPI ID shown directly below QR (tap to copy)
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("UPI ID", item.upiId))
                                    }
                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = item.upiId,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnSurface.copy(alpha = 0.9f),
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy UPI ID",
                                    tint = OnSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }

                    if (savedQrs.size > 1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(savedQrs.size) { idx ->
                                val active = idx == pagerState.currentPage
                                Box(
                                    modifier = Modifier
                                        .height(6.dp)
                                        .width(if (active) 18.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(if (active) Color.White else Color.White.copy(alpha = 0.28f))
                                )
                            }
                        }
                    }

                    // Add amount pill & inline input
                    currentItem?.let { item ->
                        val isSigned = QrGenerator.isSignedUpiPayload(item.rawPayload)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                onClick = { if (!isSigned) showAmountInput = !showAmountInput },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier.testTag("wallet_add_amount_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSigned) Icons.Filled.Lock else Icons.Filled.Add,
                                        contentDescription = null,
                                        tint = if (isSigned) AmberOwed else SurfaceWhite,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = when {
                                            isSigned -> "Fixed QR"
                                            amountText.isNotBlank() -> "₹$amountText"
                                            else -> "Add amount"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SurfaceWhite,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = showAmountInput && !isSigned,
                                enter = fadeIn(tween(150)) + expandVertically(),
                                exit = fadeOut(tween(120)) + shrinkVertically()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth(0.72f)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.1f))
                                        .padding(horizontal = 16.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "₹",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SurfaceWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    BasicTextField(
                                        value = amountText,
                                        onValueChange = { raw ->
                                            val clean = raw.filter { it.isDigit() || it == '.' }
                                            if (clean.count { it == '.' } <= 1 && clean.length <= 9) {
                                                amountText = clean
                                            }
                                        },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontFamily = HankenGrotesk,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SurfaceWhite
                                        ),
                                        cursorBrush = SolidColor(PrimaryPurple),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        decorationBox = { inner ->
                                            if (amountText.isEmpty()) {
                                                Text("0", color = Color.White.copy(alpha = 0.4f), fontSize = 18.sp)
                                            }
                                            inner()
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (amountText.isNotBlank()) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Clear",
                                            tint = OnSurfaceVariant,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clickable { amountText = "" }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    decodeError?.let { err ->
                        Text(err, style = MaterialTheme.typography.labelSmall, color = ErrorColor)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
    }

    // Prompt shown ONLY when user adds a new QR and has NO saved default preset yet
    newlyAddedQrIdToAskEdit?.let { newId ->
        AlertDialog(
            onDismissRequest = { newlyAddedQrIdToAskEdit = null },
            containerColor = if (amoled) TrueBlack else SurfaceContainer,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Style this QR?", color = OnSurface, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Customize the pattern & colors now, or keep it as is.",
                    color = OnSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        newlyAddedQrIdToAskEdit = null
                        viewModel.openQrEditor(newId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple, contentColor = SurfaceWhite)
                ) {
                    Text("Edit style", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { newlyAddedQrIdToAskEdit = null }) {
                    Text("Keep as is", color = OnSurfaceVariant)
                }
            }
        )
    }
}
