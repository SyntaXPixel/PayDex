package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.QrColorMode
import com.example.data.model.QrModuleStyle
import com.example.data.model.QrStylePreset
import com.example.ui.theme.ErrorColor
import com.example.ui.theme.LocalAmoledMode
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SecondaryBlue
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TrueBlack
import com.example.ui.viewmodel.PayDexViewModel
import com.example.util.QrGenerator
import com.example.util.QrRenderOptions
import com.example.util.UpiAppsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SAMPLE_PREVIEW_PAYLOAD = "upi://pay?pa=paydex@okaxis&pn=PayDex%20Wallet&am=250"

private val EditorBgBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFF1A1820), Color(0xFF111015), Color(0xFF0A0A0D))
)

private val EditorSwatches = listOf(
    0xFF111114.toInt(), // Matte Black
    0xFF7B5CF5.toInt(), // Purple
    0xFF2B9BE8.toInt(), // Blue
    0xFF1E8E3E.toInt(), // Green
    0xFFC27200.toInt(), // Amber
    0xFFC93D0A.toInt()  // Orange
)

private enum class EditorTab(val label: String) {
    PATTERN("Pattern"),
    COLOR("Color"),
    CARD("Card")
}

/**
 * Dedicated full-screen QR style editor tab with pinned live preview (My QR or Sample pattern),
 * 5 visual module pattern tiles, Solid/Linear/Radial color controls, Rotation / Line Position /
 * Circle Radius sliders, and Save-as-Default-Preset management.
 */
@Composable
fun QrEditorScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val savedQrs by viewModel.savedQrs.collectAsStateWithLifecycle()
    val editingQrId by viewModel.editingQrId.collectAsStateWithLifecycle()
    val defaultPreset by viewModel.defaultQrPreset.collectAsStateWithLifecycle()
    val installedApps = remember(context) { UpiAppsHelper.getInstalledUpiApps(context) }
    val amoled = LocalAmoledMode.current
    val scope = rememberCoroutineScope()

    val item = remember(savedQrs, editingQrId) {
        savedQrs.find { it.id == editingQrId } ?: savedQrs.firstOrNull()
    }

    if (item == null) {
        LaunchedEffect(Unit) { viewModel.closeQrEditorAndShowWallet() }
        return
    }

    val appIcon = remember(item.appPackage, item.appName, installedApps) {
        installedApps.firstOrNull { app ->
            (!item.appPackage.isNullOrBlank() && app.packageName == item.appPackage) ||
                app.shortName.equals(item.appName, ignoreCase = true) ||
                app.label.equals(item.appName, ignoreCase = true)
        }?.icon
    }
    val autoAccent = remember(appIcon) { QrGenerator.extractLogoAccentColor(appIcon) }

    var activeTab by remember { mutableStateOf(EditorTab.COLOR) }
    var useSamplePreview by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var style by remember(item.id) {
        mutableStateOf(QrModuleStyle.entries.find { it.name == item.qrStyle } ?: QrModuleStyle.CLASSIC)
    }
    var colorMode by remember(item.id) {
        mutableStateOf(QrColorMode.entries.find { it.name == item.qrColorMode } ?: QrColorMode.LINEAR)
    }
    var primaryColor by remember(item.id) { mutableStateOf(item.qrPrimaryColor) }
    var secondaryColor by remember(item.id) { mutableStateOf(item.qrSecondaryColor) }
    var rotation by remember(item.id) { mutableFloatStateOf(item.qrRotationDeg) }
    var linePos by remember(item.id) { mutableFloatStateOf(item.qrLinePosition) }
    var circleRadius by remember(item.id) { mutableFloatStateOf(item.qrCircleRadius) }
    var presetSavedFeedback by remember { mutableIntStateOf(0) }

    val currentDraftPreset = QrStylePreset(
        style = style.name,
        colorMode = colorMode.name,
        primaryColor = primaryColor,
        secondaryColor = secondaryColor,
        rotationDeg = rotation,
        linePosition = linePos,
        circleRadius = circleRadius
    )

    val liveOptions = QrRenderOptions(
        style = style,
        colorMode = colorMode,
        primaryColor = primaryColor,
        secondaryColor = secondaryColor,
        rotationDeg = rotation,
        linePosition = linePos,
        circleRadius = circleRadius
    )
    val previewPayload = if (useSamplePreview) SAMPLE_PREVIEW_PAYLOAD else item.rawPayload

    var previewBitmap by remember(previewPayload, liveOptions, appIcon) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(previewPayload, liveOptions, appIcon) {
        previewBitmap = withContext(Dispatchers.Default) {
            QrGenerator.generateStyledQr(
                context = context,
                payload = previewPayload,
                appIcon = appIcon,
                options = liveOptions,
                sizePx = 760
            )
        }
    }

    val isPresetMatch = defaultPreset == currentDraftPreset

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (amoled) Brush.verticalGradient(listOf(Color(0xFF0A0A0D), TrueBlack)) else EditorBgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable { viewModel.closeQrEditorAndShowWallet() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = SurfaceWhite,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Edit QR",
                    style = MaterialTheme.typography.titleMedium,
                    color = OnSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = item.appName,
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = {
                    viewModel.updateSavedQr(item.withStylePreset(currentDraftPreset))
                    viewModel.closeQrEditorAndShowWallet()
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple, contentColor = SurfaceWhite),
                modifier = Modifier
                    .height(38.dp)
                    .testTag("qr_editor_save_button")
            ) {
                Text("Save", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }

        // Pinned Large Live QR Preview + Sample/My QR switcher
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.White,
                shadowElevation = 14.dp,
                modifier = Modifier.size(240.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = previewBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "QR live preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                            color = PrimaryPurple
                        )
                    }
                }
            }

            // Sample Pattern vs My QR live preview toggle
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(false to "My QR", true to "Sample").forEach { (isSample, label) ->
                    val sel = useSamplePreview == isSample
                    val bg by animateColorAsState(
                        if (sel) SurfaceWhite else Color.Transparent,
                        tween(160),
                        label = "preview_toggle_bg"
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(bg)
                            .clickable { useSamplePreview = isSample }
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (sel) PureBlack else OnSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Refined 3-Tab Editor Tray (Pattern / Color / Card)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            EditorTab.entries.forEach { tab ->
                val sel = tab == activeTab
                val bg by animateColorAsState(
                    if (sel) PrimaryPurple else Color.Transparent,
                    tween(160),
                    label = "editor_tab_bg"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .clickable { activeTab = tab }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (sel) SurfaceWhite else OnSurfaceVariant,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Scrollable controls pane
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (activeTab) {
                EditorTab.PATTERN -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QrModuleStyle.entries.take(3).forEach { st ->
                            PatternGlyphCard(
                                style = st,
                                selected = st == style,
                                accent = Color(primaryColor ?: autoAccent),
                                onClick = { style = st },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QrModuleStyle.entries.drop(3).forEach { st ->
                            PatternGlyphCard(
                                style = st,
                                selected = st == style,
                                accent = Color(primaryColor ?: autoAccent),
                                onClick = { style = st },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                EditorTab.COLOR -> {
                    // Solid / Linear / Radial segmented pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        QrColorMode.entries.forEach { mode ->
                            val sel = mode == colorMode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) SurfaceWhite else Color.Transparent)
                                    .clickable { colorMode = mode }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (sel) PureBlack else OnSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Primary swatch card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (colorMode == QrColorMode.SOLID) "COLOR" else "START COLOR",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp, fontSize = 10.sp),
                            color = OnSurfaceVariant
                        )
                        EditorSwatchRow(
                            selectedColor = primaryColor,
                            autoColor = autoAccent,
                            onPick = { primaryColor = it }
                        )
                    }

                    // Secondary swatch + live sliders for Linear / Radial
                    if (colorMode != QrColorMode.SOLID) {
                        val autoSec = remember(primaryColor, autoAccent) {
                            QrGenerator.deriveSecondaryGradientColor(primaryColor ?: autoAccent)
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "END COLOR",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp, fontSize = 10.sp),
                                color = OnSurfaceVariant
                            )
                            EditorSwatchRow(
                                selectedColor = secondaryColor,
                                autoColor = autoSec,
                                onPick = { secondaryColor = it }
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.05f))
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (colorMode == QrColorMode.LINEAR) {
                                EditorSlider("Rotation", "${rotation.toInt()}°", rotation, 0f..360f) { rotation = it }
                                EditorSlider("Line position", "${(linePos * 100).toInt()}%", linePos, 0.08f..0.92f) { linePos = it }
                            } else {
                                EditorSlider("Circle radius", "${(circleRadius * 100).toInt()}%", circleRadius, 0.25f..1.4f) { circleRadius = it }
                            }
                        }
                    }
                }

                EditorTab.CARD -> {
                    // Preset save card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                    imageVector = if (defaultPreset != null) Icons.Filled.BookmarkAdded else Icons.Filled.BookmarkBorder,
                                    contentDescription = null,
                                    tint = if (defaultPreset != null) SoftSageText else OnSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (defaultPreset != null) "Default preset saved" else "No default preset",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OnSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (defaultPreset != null) {
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ErrorColor,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clickable { viewModel.clearDefaultQrPreset() }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                viewModel.saveDefaultQrPreset(currentDraftPreset)
                                presetSavedFeedback++
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPresetMatch) Color.White.copy(alpha = 0.14f) else PrimaryPurple,
                                contentColor = SurfaceWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .testTag("qr_editor_save_preset_button")
                        ) {
                            Text(
                                text = if (isPresetMatch && defaultPreset != null) "Saved as default preset" else "Save as default preset",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Quick card actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EditorCardAction(
                            icon = Icons.Filled.ContentCopy,
                            label = "Copy UPI",
                            tint = SecondaryBlue,
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("UPI ID", item.upiId))
                            },
                            modifier = Modifier.weight(1f)
                        )
                        EditorCardAction(
                            icon = Icons.Filled.Share,
                            label = "Share",
                            tint = PrimaryPurple,
                            onClick = {
                                scope.launch {
                                    val bmp = withContext(Dispatchers.Default) {
                                        QrGenerator.generateStyledQr(
                                            context = context,
                                            payload = item.rawPayload,
                                            appIcon = appIcon,
                                            options = liveOptions,
                                            sizePx = 900
                                        )
                                    }
                                    QrGenerator.shareQrBitmap(context, bmp, item.appName)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        EditorCardAction(
                            icon = Icons.Filled.DeleteOutline,
                            label = "Delete",
                            tint = ErrorColor,
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = if (amoled) TrueBlack else SurfaceContainer,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Remove QR?", color = OnSurface, fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${item.appName}\" from your wallet?", color = OnSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.deleteSavedQr(item.id)
                    viewModel.closeQrEditorAndShowWallet()
                }) {
                    Text("Remove", color = ErrorColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = OnSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun PatternGlyphCard(
    style: QrModuleStyle,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) PrimaryPurple.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) PrimaryPurple else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(modifier = Modifier.size(34.dp)) {
            val cell = size.width / 3f
            val dots = listOf(0 to 0, 1 to 0, 2 to 0, 0 to 1, 2 to 1, 1 to 2, 2 to 2)
            dots.forEach { (gx, gy) ->
                val left = gx * cell + cell * 0.1f
                val top = gy * cell + cell * 0.1f
                val sz = cell * 0.8f
                val cx = gx * cell + cell / 2f
                val cy = gy * cell + cell / 2f
                when (style) {
                    QrModuleStyle.CLASSIC -> drawRect(Color.White, Offset(left, top), Size(sz, sz))
                    QrModuleStyle.DOT -> drawCircle(Color.White, sz * 0.48f, Offset(cx, cy))
                    QrModuleStyle.LEAF -> drawRoundRect(Color.White, Offset(left, top), Size(sz, sz), CornerRadius(sz * 0.46f, sz * 0.1f))
                    QrModuleStyle.RIBBON -> drawRoundRect(accent, Offset(left - 1f, top + sz * 0.12f), Size(sz + 2f, sz * 0.76f), CornerRadius(sz * 0.35f, sz * 0.35f))
                    QrModuleStyle.PRISM -> {
                        val p = Path().apply {
                            val h = sz * 0.52f
                            moveTo(cx, cy - h)
                            lineTo(cx + h, cy)
                            lineTo(cx, cy + h)
                            lineTo(cx - h, cy)
                            close()
                        }
                        drawPath(p, Color.White)
                    }
                }
            }
        }
        Text(
            text = style.label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) SurfaceWhite else OnSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun EditorSwatchRow(
    selectedColor: Int?,
    autoColor: Int,
    onPick: (Int?) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(autoColor))
                .border(
                    width = if (selectedColor == null) 2.5.dp else 1.dp,
                    color = if (selectedColor == null) SurfaceWhite else Color.Transparent,
                    shape = CircleShape
                )
                .clickable { onPick(null) },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = "Auto", tint = SurfaceWhite, modifier = Modifier.size(16.dp))
        }

        EditorSwatches.forEach { c ->
            val sel = selectedColor == c
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(c))
                    .border(
                        width = if (sel) 2.5.dp else 1.dp,
                        color = if (sel) SurfaceWhite else Color.White.copy(alpha = 0.16f),
                        shape = CircleShape
                    )
                    .clickable { onPick(c) }
            )
        }
    }
}

@Composable
private fun EditorSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = OnSurface, fontWeight = FontWeight.Bold)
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
            modifier = Modifier.height(30.dp)
        )
    }
}

@Composable
private fun EditorCardAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = OnSurface, fontWeight = FontWeight.Medium)
    }
}
