package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.toArgb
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
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SecondaryBlue
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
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

private val WalletSwatchPalette = listOf(
    0xFF111114.toInt(), // Matte Black
    0xFF7B5CF5.toInt(), // Purple
    0xFF2B9BE8.toInt(), // Blue
    0xFF1E8E3E.toInt(), // Deep Green
    0xFFC27200.toInt(), // Rich Amber
    0xFFC93D0A.toInt()  // Deep Orange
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
 * Tactile wallet popup rising from the bottom.
 * Default view shows only the styled UPI QR with its borderless center app logo + Add amount button.
 * Tap Edit to customize Classic/Dot/Leaf/Ribbon/Prism, Solid/Linear/Radial colors, Rotation, Line Position,
 * Circle Radius, and manage saved QRs.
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
    val installedApps = remember(context) { UpiAppsHelper.getInstalledUpiApps(context) }
    val amoled = LocalAmoledMode.current
    val scope = rememberCoroutineScope()

    var isEditing by remember { mutableStateOf(false) }
    var showAmountInput by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var boostBrightness by remember { mutableStateOf(false) }
    var isDecoding by remember { mutableStateOf(false) }
    var decodeError by remember { mutableStateOf<String?>(null) }
    var itemToDelete by remember { mutableStateOf<SavedQrItem?>(null) }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { savedQrs.size.coerceAtLeast(1) }
    )

    // Keep brightness boost scoped to open wallet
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

    // Live editable draft state synced to the active card when entering Edit mode
    var editStyle by remember(currentItem?.id, isEditing) {
        mutableStateOf(
            QrModuleStyle.entries.find { it.name == currentItem?.qrStyle } ?: QrModuleStyle.CLASSIC
        )
    }
    var editColorMode by remember(currentItem?.id, isEditing) {
        mutableStateOf(
            QrColorMode.entries.find { it.name == currentItem?.qrColorMode } ?: QrColorMode.LINEAR
        )
    }
    var editPrimaryColor by remember(currentItem?.id, isEditing) {
        mutableStateOf(currentItem?.qrPrimaryColor)
    }
    var editSecondaryColor by remember(currentItem?.id, isEditing) {
        mutableStateOf(currentItem?.qrSecondaryColor)
    }
    var editRotation by remember(currentItem?.id, isEditing) {
        mutableFloatStateOf(currentItem?.qrRotationDeg ?: 45f)
    }
    var editLinePos by remember(currentItem?.id, isEditing) {
        mutableFloatStateOf(currentItem?.qrLinePosition ?: 0.5f)
    }
    var editCircleRadius by remember(currentItem?.id, isEditing) {
        mutableFloatStateOf(currentItem?.qrCircleRadius ?: 0.85f)
    }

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
                val newItem = SavedQrItem(
                    id = "qr_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}",
                    appName = detected.appName,
                    appPackage = detected.appPackage,
                    upiId = parsed.upiId,
                    label = detected.appName,
                    rawPayload = decoded,
                    qrStyle = QrModuleStyle.CLASSIC.name,
                    qrColorMode = QrColorMode.LINEAR.name,
                    qrPrimaryColor = null,
                    qrSecondaryColor = null,
                    qrRotationDeg = 45f,
                    qrLinePosition = 0.5f,
                    qrCircleRadius = 0.85f
                )
                viewModel.addSavedQr(newItem)
                pagerState.animateScrollToPage(0)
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
        // Tactile Wallet Leather Container with subtle stitch trim
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .background(if (amoled) Brush.verticalGradient(listOf(Color(0xFF0E0E11), TrueBlack)) else WalletLeatherBrush)
        ) {
            // Subtle stitched leather border along the wallet pocket edge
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
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 14.dp)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Handle pill
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                )

                // Compact header row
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
                            text = if (isEditing) "Edit wallet" else "Wallet",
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
                                    .background(if (isEditing) PrimaryPurple else Color.White.copy(alpha = 0.09f))
                                    .clickable { isEditing = !isEditing }
                                    .testTag("wallet_edit_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isEditing) Icons.Filled.Check else Icons.Filled.Edit,
                                    contentDescription = "Edit wallet",
                                    tint = SurfaceWhite,
                                    modifier = Modifier.size(17.dp)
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
                    // Clean empty wallet card slot
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .padding(vertical = 36.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(44.dp)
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
                } else {
                    // Swipeable QR deck — minimal crisp QR card showing ONLY UPI code + borderless app logo
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxWidth()
                    ) { page ->
                        val item = savedQrs[page]
                        val appIcon = remember(item.appPackage, item.appName, installedApps) {
                            resolveAppIcon(item, installedApps)
                        }
                        val isActivePage = page == pagerState.currentPage
                        val liveOptions = if (isEditing && isActivePage) {
                            QrRenderOptions(
                                style = editStyle,
                                colorMode = editColorMode,
                                primaryColor = editPrimaryColor,
                                secondaryColor = editSecondaryColor,
                                rotationDeg = editRotation,
                                linePosition = editLinePos,
                                circleRadius = editCircleRadius
                            )
                        } else {
                            QrRenderOptions(
                                style = QrModuleStyle.entries.find { it.name == item.qrStyle } ?: QrModuleStyle.CLASSIC,
                                colorMode = QrColorMode.entries.find { it.name == item.qrColorMode } ?: QrColorMode.LINEAR,
                                primaryColor = item.qrPrimaryColor,
                                secondaryColor = item.qrSecondaryColor,
                                rotationDeg = item.qrRotationDeg,
                                linePosition = item.qrLinePosition,
                                circleRadius = item.qrCircleRadius
                            )
                        }
                        val effectivePayload = remember(item.rawPayload, amountText, isActivePage) {
                            if (isActivePage && amountText.isNotBlank()) {
                                QrGenerator.appendAmountIfSafe(item.rawPayload, amountText)
                            } else {
                                item.rawPayload
                            }
                        }

                        var qrBitmap by remember(effectivePayload, liveOptions, appIcon) {
                            mutableStateOf<Bitmap?>(null)
                        }
                        LaunchedEffect(effectivePayload, liveOptions, appIcon) {
                            qrBitmap = withContext(Dispatchers.Default) {
                                QrGenerator.generateStyledQr(
                                    context = context,
                                    payload = effectivePayload,
                                    appIcon = appIcon,
                                    options = liveOptions,
                                    sizePx = 860
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = Color.White,
                                shadowElevation = 10.dp,
                                modifier = Modifier
                                    .fillMaxWidth(0.84f)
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
                        }
                    }

                    // Minimal page indicator dots only when multiple QRs exist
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

                    // Default minimal view: Add Amount button
                    if (!isEditing && currentItem != null) {
                        val isSigned = QrGenerator.isSignedUpiPayload(currentItem.rawPayload)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                onClick = {
                                    if (!isSigned) showAmountInput = !showAmountInput
                                },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier.testTag("wallet_add_amount_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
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
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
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

                    // Edit Wallet customization panel (all 5 styles + Solid/Linear/Radial + Rotation/LinePos/Radius)
                    AnimatedVisibility(
                        visible = isEditing && currentItem != null,
                        enter = fadeIn(tween(180)) + expandVertically(),
                        exit = fadeOut(tween(130)) + shrinkVertically()
                    ) {
                        val item = currentItem ?: return@AnimatedVisibility
                        val appIcon = remember(item.appPackage, item.appName, installedApps) {
                            resolveAppIcon(item, installedApps)
                        }
                        val autoAccent = remember(appIcon) { QrGenerator.extractLogoAccentColor(appIcon) }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Card switcher + Add/Copy/Share/Delete
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.appName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OnSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    WalletMiniAction(Icons.Filled.Add, "Add QR") { qrPickerLauncher.launch("image/*") }
                                    WalletMiniAction(Icons.Filled.ContentCopy, "Copy") {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("UPI ID", item.upiId))
                                    }
                                    WalletMiniAction(Icons.Filled.Share, "Share") {
                                        scope.launch {
                                            val bmp = withContext(Dispatchers.Default) {
                                                QrGenerator.generateStyledQr(
                                                    context = context,
                                                    payload = item.rawPayload,
                                                    appIcon = appIcon,
                                                    options = QrRenderOptions(
                                                        style = editStyle,
                                                        colorMode = editColorMode,
                                                        primaryColor = editPrimaryColor,
                                                        secondaryColor = editSecondaryColor,
                                                        rotationDeg = editRotation,
                                                        linePosition = editLinePos,
                                                        circleRadius = editCircleRadius
                                                    ),
                                                    sizePx = 900
                                                )
                                            }
                                            QrGenerator.shareQrBitmap(context, bmp, item.appName)
                                        }
                                    }
                                    WalletMiniAction(Icons.Filled.DeleteOutline, "Delete", tint = ErrorColor) {
                                        itemToDelete = item
                                    }
                                }
                            }

                            // 5 Module Styles: Classic, Dot, Leaf, Ribbon, Prism
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "STYLE",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp, fontSize = 10.sp),
                                    color = OnSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    QrModuleStyle.entries.forEach { st ->
                                        val sel = st == editStyle
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (sel) PrimaryPurple else Color.White.copy(alpha = 0.08f))
                                                .clickable { editStyle = st }
                                                .padding(horizontal = 13.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = st.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SurfaceWhite,
                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }

                            // 3 Color Modes: Solid, Linear gradient, Radial gradient
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "COLOR",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp, fontSize = 10.sp),
                                    color = OnSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    QrColorMode.entries.forEach { mode ->
                                        val sel = mode == editColorMode
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(CircleShape)
                                                .background(if (sel) SurfaceWhite else Color.White.copy(alpha = 0.08f))
                                                .clickable { editColorMode = mode }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (sel) PureBlack else SurfaceWhite,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            // Primary Color Swatches (Auto from logo accent + palette)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Auto logo accent dot
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(autoAccent))
                                        .border(
                                            width = if (editPrimaryColor == null) 2.5.dp else 1.dp,
                                            color = if (editPrimaryColor == null) SurfaceWhite else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { editPrimaryColor = null },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = "Auto", tint = SurfaceWhite, modifier = Modifier.size(14.dp))
                                }

                                WalletSwatchPalette.forEach { c ->
                                    val sel = editPrimaryColor == c
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(Color(c))
                                            .border(
                                                width = if (sel) 2.5.dp else 1.dp,
                                                color = if (sel) SurfaceWhite else Color.White.copy(alpha = 0.16f),
                                                shape = CircleShape
                                            )
                                            .clickable { editPrimaryColor = c }
                                    )
                                }
                            }

                            // Gradient sliders (Linear: Rotation + Line Position; Radial: Circle Radius)
                            if (editColorMode == QrColorMode.LINEAR) {
                                WalletSliderRow("Rotation", "${editRotation.toInt()}°", editRotation, 0f..360f) {
                                    editRotation = it
                                }
                                WalletSliderRow("Line position", "${(editLinePos * 100).toInt()}%", editLinePos, 0.08f..0.92f) {
                                    editLinePos = it
                                }
                            } else if (editColorMode == QrColorMode.RADIAL) {
                                WalletSliderRow("Circle radius", "${(editCircleRadius * 100).toInt()}%", editCircleRadius, 0.25f..1.4f) {
                                    editCircleRadius = it
                                }
                            }

                            // Secondary color swatch strip for Linear / Radial
                            if (editColorMode != QrColorMode.SOLID) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val autoSec = remember(editPrimaryColor, autoAccent) {
                                        QrGenerator.deriveSecondaryGradientColor(editPrimaryColor ?: autoAccent)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(Color(autoSec))
                                            .border(
                                                width = if (editSecondaryColor == null) 2.dp else 1.dp,
                                                color = if (editSecondaryColor == null) SurfaceWhite else Color.Transparent,
                                                shape = CircleShape
                                            )
                                            .clickable { editSecondaryColor = null },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = "Auto secondary", tint = SurfaceWhite, modifier = Modifier.size(12.dp))
                                    }
                                    WalletSwatchPalette.forEach { c ->
                                        val sel = editSecondaryColor == c
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(Color(c))
                                                .border(
                                                    width = if (sel) 2.dp else 1.dp,
                                                    color = if (sel) SurfaceWhite else Color.White.copy(alpha = 0.14f),
                                                    shape = CircleShape
                                                )
                                                .clickable { editSecondaryColor = c }
                                        )
                                    }
                                }
                            }

                            // Save button persists style to SavedQrItem + Drive backup
                            Button(
                                onClick = {
                                    viewModel.updateSavedQr(
                                        item.copy(
                                            qrStyle = editStyle.name,
                                            qrColorMode = editColorMode.name,
                                            qrPrimaryColor = editPrimaryColor,
                                            qrSecondaryColor = editSecondaryColor,
                                            qrRotationDeg = editRotation,
                                            qrLinePosition = editLinePos,
                                            qrCircleRadius = editCircleRadius
                                        )
                                    )
                                    isEditing = false
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrimaryPurple,
                                    contentColor = SurfaceWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("wallet_save_style_button")
                            ) {
                                Text("Save", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    decodeError?.let { err ->
                        Text(err, style = MaterialTheme.typography.labelSmall, color = ErrorColor)
                    }
                }
            }
        }
    }

    itemToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            containerColor = if (amoled) TrueBlack else SurfaceContainer,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Remove QR?", color = OnSurface, fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${target.appName}\" from your wallet?", color = OnSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteSavedQr(target.id)
                    itemToDelete = null
                    if (savedQrs.size <= 1) isEditing = false
                }) {
                    Text("Remove", color = ErrorColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Cancel", color = OnSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun WalletMiniAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color = SurfaceWhite,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.09f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun WalletSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = OnSurface, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = SurfaceWhite,
                activeTrackColor = PrimaryPurple,
                inactiveTrackColor = SurfaceContainerHigh
            ),
            modifier = Modifier.height(28.dp)
        )
    }
}
