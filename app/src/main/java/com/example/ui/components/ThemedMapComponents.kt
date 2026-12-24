package com.example.ui.components

import android.Manifest
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.LocalAmoledMode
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
import com.example.util.LocationHelper
import com.example.util.MapTileCache
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.ceil

/**
 * Lightweight dark-themed slippy map canvas using CartoDB Dark Matter tiles
 * cached strictly in RAM (16 tiles) + disk (64 tiles) with an instant dark grid fallback.
 */
@Composable
fun ThemedMapCanvas(
    latitude: Double,
    longitude: Double,
    zoom: Int,
    modifier: Modifier = Modifier,
    interactive: Boolean = false,
    onCenterChanged: ((Double, Double) -> Unit)? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    // Render 256px tiles scaled (~2x on high-DPI phones) so labels stay crisp, RAM stays tiny,
    // and a 3x3 patch always covers the full map box edge-to-edge.
    val tilePx = remember(density) { (192f * density.density).toInt().coerceIn(320, 640) }
    val tiles = remember { mutableStateMapOf<String, Bitmap>() }
    val (baseX, baseY, exact) = MapTileCache.tileIndicesAround(latitude, longitude, zoom)

    // PayDex dark-mode ColorMatrix: inverts bright OSM tiles into sleek dark charcoal/indigo
    val darkTileFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -0.78f, 0f, 0f, 0f, 208f,
                    0f, -0.78f, 0f, 0f, 208f,
                    0f, 0f, -0.72f, 0f, 222f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    LaunchedEffect(baseX, baseY, zoom) {
        val offsets = (-2..2).flatMap { dx -> (-1..1).map { dy -> dx to dy } }
        offsets.forEach { (dx, dy) ->
            val tx = baseX + dx
            val ty = baseY + dy
            val key = "$zoom/$tx/$ty"
            if (!tiles.containsKey(key)) {
                MapTileCache.peekRam(zoom, tx, ty)?.let { tiles[key] = it }
                launch {
                    val bmp = MapTileCache.getTile(context, zoom, tx, ty)
                    if (bmp != null) tiles[key] = bmp
                }
            }
        }
        // Keep composable map reference bounded
        if (tiles.size > 24) {
            tiles.keys.take(tiles.size - 16).forEach { tiles.remove(it) }
        }
    }

    var currentLat by remember { mutableDoubleStateOf(latitude) }
    var currentLng by remember { mutableDoubleStateOf(longitude) }
    LaunchedEffect(latitude, longitude) {
        currentLat = latitude
        currentLng = longitude
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .background(Color(0xFF0D0D12))
            .then(
                if (interactive && onCenterChanged != null) {
                    Modifier.pointerInput(zoom, tilePx) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val (cx, cy) = MapTileCache.latLngToTileXY(currentLat, currentLng, zoom)
                            val newTx = cx - (dragAmount.x / tilePx.toDouble())
                            val newTy = cy - (dragAmount.y / tilePx.toDouble())
                            val (nLat, nLng) = MapTileCache.tileXYToLatLng(newTx, newTy, zoom)
                            currentLat = nLat
                            currentLng = nLng
                            onCenterChanged(nLat, nLng)
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val centerX = w / 2f
            val centerY = h / 2f

            // Subtle dark fallback grid
            val step = 42f
            val gridColor = Color.White.copy(alpha = 0.045f)
            var gx = centerX % step
            while (gx < w) {
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                gx += step
            }
            var gy = centerY % step
            while (gy < h) {
                drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
                gy += step
            }

            // Render loaded dark-tinted tiles around exact center
            val fracX = exact.first - baseX
            val fracY = exact.second - baseY
            val halfTilesX = ceil((w / 2f) / tilePx).toInt() + 1
            val halfTilesY = ceil((h / 2f) / tilePx).toInt() + 1
            for (dx in -halfTilesX..halfTilesX) {
                for (dy in -halfTilesY..halfTilesY) {
                    val key = "$zoom/${baseX + dx}/${baseY + dy}"
                    val bmp = tiles[key] ?: continue
                    if (bmp.isRecycled) continue
                    val drawLeft = (centerX + (dx - fracX).toFloat() * tilePx).toInt()
                    val drawTop = (centerY + (dy - fracY).toFloat() * tilePx).toInt()
                    drawImage(
                        image = bmp.asImageBitmap(),
                        dstOffset = IntOffset(drawLeft, drawTop),
                        dstSize = IntSize(tilePx + 1, tilePx + 1),
                        colorFilter = darkTileFilter
                    )
                }
            }
        }

        // Fixed PayDex center pin
        Icon(
            imageVector = Icons.Filled.LocationOn,
            contentDescription = "Pin",
            tint = PrimaryPurple,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 18.dp)
                .size(38.dp)
        )
    }
}

/**
 * Compact location preview card shown on payment cards (NO raw coordinates displayed).
 * Tapping opens [LocationViewerDialog] showing place name + Close & Open-in-Map icon buttons.
 */
@Composable
fun LocationPreviewCard(
    placeName: String,
    latitude: Double?,
    longitude: Double?,
    onClick: () -> Unit,
    onOpenMapIconClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasCoords = latitude != null && longitude != null
    val outlineOnly = LocalOutlineMode.current

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (outlineOnly) TrueBlack else SurfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (outlineOnly) PrimaryPurple.copy(alpha = 0.7f) else OutlineVariant.copy(alpha = 0.25f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(98.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasCoords) {
                ThemedMapCanvas(
                    latitude = latitude!!,
                    longitude = longitude!!,
                    zoom = 15,
                    interactive = false,
                    modifier = Modifier.fillMaxSize()
                )
                // Dark bottom scrim so place name stays ultra-readable
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.12f),
                                    Color.Black.copy(alpha = 0.78f)
                                )
                            )
                        )
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = "Place",
                        tint = if (hasCoords) GreenSettled else PrimaryPurple,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = placeName.ifBlank { "Add location" },
                        style = MaterialTheme.typography.titleSmall,
                        color = if (placeName.isBlank()) OnSurfaceVariant else SurfaceWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (hasCoords || placeName.isNotBlank()) {
                    Surface(
                        onClick = onOpenMapIconClick,
                        shape = CircleShape,
                        color = if (outlineOnly) TrueBlack else PrimaryPurple,
                        border = if (outlineOnly) BorderStroke(1.dp, PrimaryPurple) else null,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Map,
                                contentDescription = "Open in map",
                                tint = if (outlineOnly) PrimaryPurple else SurfaceWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean Location Viewer popup: shows place name, themed map preview,
 * icon Close button, and icon Open-in-Map button (zero raw coordinates).
 */
@Composable
fun LocationViewerDialog(
    placeName: String,
    latitude: Double?,
    longitude: Double?,
    onDismiss: () -> Unit,
    onOpenExternalMap: () -> Unit
) {
    val amoled = LocalAmoledMode.current
    val hasCoords = latitude != null && longitude != null

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = if (amoled) TrueBlack else SurfaceContainer,
            border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (hasCoords) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    ) {
                        ThemedMapCanvas(
                            latitude = latitude!!,
                            longitude = longitude!!,
                            zoom = 16,
                            interactive = false,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 20.dp,
                            end = 16.dp,
                            top = if (hasCoords) 0.dp else 18.dp,
                            bottom = 18.dp
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = "Place",
                            tint = if (hasCoords) GreenSettled else PrimaryPurple,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = placeName.ifBlank { "Location" },
                            style = MaterialTheme.typography.titleMedium,
                            color = OnSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = onOpenExternalMap,
                            shape = CircleShape,
                            color = PrimaryPurple,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Map,
                                    contentDescription = "Open in map",
                                    tint = SurfaceWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = onDismiss,
                            shape = CircleShape,
                            color = SurfaceContainerHigh,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close",
                                    tint = OnSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * PayDex-themed In-App Map Picker:
 * - Drag map under center pin to adjust position
 * - Auto-detect button (fast lock) fills name & snaps pin
 * - Editable place name
 * - Collapsible coordinate tweak row (hidden by default for clean minimal UI)
 */
@Composable
fun LocationPickerDialog(
    initialPlaceName: String,
    initialLatitude: Double?,
    initialLongitude: Double?,
    onDismiss: () -> Unit,
    onSave: (placeName: String, latitude: Double, longitude: Double) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val amoled = LocalAmoledMode.current

    val fallbackCoords = remember { LocationHelper.peekLastKnownCoords(context) ?: (18.5204 to 73.8567) }
    var lat by remember { mutableDoubleStateOf(initialLatitude ?: fallbackCoords.first) }
    var lng by remember { mutableDoubleStateOf(initialLongitude ?: fallbackCoords.second) }
    var zoom by remember { mutableIntStateOf(if (initialLatitude != null) 16 else 14) }
    var placeName by remember { mutableStateOf(initialPlaceName) }
    var userEditedName by remember { mutableStateOf(initialPlaceName.isNotBlank()) }
    var isDetecting by remember { mutableStateOf(false) }
    var showAdjustCoords by remember { mutableStateOf(false) }
    var latInput by remember { mutableStateOf(String.format(Locale.US, "%.5f", lat)) }
    var lngInput by remember { mutableStateOf(String.format(Locale.US, "%.5f", lng)) }
    var mapMoveTick by remember { mutableIntStateOf(0) }

    fun triggerAutoDetect() {
        isDetecting = true
        scope.launch {
            val captured = LocationHelper.lockCurrentLocation(context)
            isDetecting = false
            if (captured != null) {
                lat = captured.latitude
                lng = captured.longitude
                latInput = String.format(Locale.US, "%.5f", lat)
                lngInput = String.format(Locale.US, "%.5f", lng)
                zoom = 16
                placeName = captured.placeName
                userEditedName = false
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        if (result.values.any { it }) triggerAutoDetect()
    }

    // Auto-detect on first open if no coordinates set yet and permission already granted
    LaunchedEffect(Unit) {
        if (initialLatitude == null && LocationHelper.hasPermission(context)) {
            triggerAutoDetect()
        }
    }

    // Debounced reverse geocode when dragging pin (only if user hasn't typed custom name)
    LaunchedEffect(mapMoveTick) {
        if (mapMoveTick == 0 || userEditedName) return@LaunchedEffect
        delay(550)
        val resolved = LocationHelper.reverseGeocodeName(context, lat, lng)
        if (!resolved.isNullOrBlank()) {
            placeName = resolved
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = if (amoled) TrueBlack else SurfaceContainer,
            border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Interactive Dark Map Area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                ) {
                    ThemedMapCanvas(
                        latitude = lat,
                        longitude = lng,
                        zoom = zoom,
                        interactive = true,
                        onCenterChanged = { nLat, nLng ->
                            lat = nLat
                            lng = nLng
                            latInput = String.format(Locale.US, "%.5f", nLat)
                            lngInput = String.format(Locale.US, "%.5f", nLng)
                            mapMoveTick++
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Top right close button
                    Surface(
                        onClick = onDismiss,
                        shape = CircleShape,
                        color = TrueBlack.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Close, contentDescription = "Close", tint = SurfaceWhite, modifier = Modifier.size(18.dp))
                        }
                    }

                    // Bottom right zoom & auto-detect controls
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { if (zoom < 18) zoom++ },
                            shape = CircleShape,
                            color = TrueBlack.copy(alpha = 0.8f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Add, contentDescription = "Zoom in", tint = SurfaceWhite, modifier = Modifier.size(18.dp))
                            }
                        }
                        Surface(
                            onClick = { if (zoom > 12) zoom-- },
                            shape = CircleShape,
                            color = TrueBlack.copy(alpha = 0.8f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Remove, contentDescription = "Zoom out", tint = SurfaceWhite, modifier = Modifier.size(18.dp))
                            }
                        }
                        Surface(
                            onClick = {
                                if (LocationHelper.hasPermission(context)) {
                                    triggerAutoDetect()
                                } else {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            shape = CircleShape,
                            color = PrimaryPurple,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isDetecting) {
                                    CircularProgressIndicator(color = SurfaceWhite, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                } else {
                                    Icon(Icons.Filled.MyLocation, contentDescription = "Auto detect", tint = SurfaceWhite, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }

                    // Subtle drag hint pill
                    Surface(
                        shape = CircleShape,
                        color = TrueBlack.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = if (isDetecting) "Detecting..." else "Drag map to adjust",
                            style = MaterialTheme.typography.labelSmall,
                            color = SurfaceWhite,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Editable place name + optional coordinate adjust toggle
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceContainerHigh)
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = PrimaryPurple, modifier = Modifier.size(18.dp))
                            BasicTextField(
                                value = placeName,
                                onValueChange = {
                                    placeName = it
                                    userEditedName = true
                                },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = OnSurface,
                                    fontWeight = FontWeight.Bold
                                ),
                                cursorBrush = SolidColor(PrimaryPurple),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (placeName.isEmpty()) Text("Place name", color = OnSurfaceVariant.copy(alpha = 0.55f))
                                    inner()
                                }
                            )
                        }

                        Surface(
                            onClick = { showAdjustCoords = !showAdjustCoords },
                            shape = RoundedCornerShape(14.dp),
                            color = if (showAdjustCoords) PrimaryPurple.copy(alpha = 0.2f) else SurfaceContainerHigh,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.Tune,
                                    contentDescription = "Adjust coordinates",
                                    tint = if (showAdjustCoords) PrimaryPurple else OnSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showAdjustCoords) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CoordMiniField("Lat", latInput, Modifier.weight(1f)) { raw ->
                                latInput = raw
                                raw.toDoubleOrNull()?.let { if (it in -85.0..85.0) lat = it }
                            }
                            CoordMiniField("Lng", lngInput, Modifier.weight(1f)) { raw ->
                                lngInput = raw
                                raw.toDoubleOrNull()?.let { if (it in -180.0..180.0) lng = it }
                            }
                        }
                    }

                    // Bottom Save CTA
                    Surface(
                        onClick = {
                            onSave(placeName.trim().ifBlank { "Pinned place" }, lat, lng)
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = GreenSettled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = "Save location", tint = PureBlack, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Use location",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureBlack,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun CoordMiniField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit
) {
    Row(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceContainerHigh)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant, fontWeight = FontWeight.Bold)
        BasicTextField(
            value = value,
            onValueChange = { s -> onValueChange(s.filter { it.isDigit() || it == '.' || it == '-' }) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = MaterialTheme.typography.labelMedium.copy(color = OnSurface, fontWeight = FontWeight.Bold),
            cursorBrush = SolidColor(PrimaryPurple),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }
}
