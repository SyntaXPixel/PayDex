package com.example.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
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
import com.example.ui.theme.AmberOwed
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
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow

private const val MAP_MIN_ZOOM = 12f
private const val MAP_MAX_ZOOM = 18.5f
private const val MAP_MIN_TILE_ZOOM = 12
private const val MAP_MAX_TILE_ZOOM = 18

@Stable
class MapCameraState(
    initialLatitude: Double,
    initialLongitude: Double,
    initialZoom: Float
) {
    var latitude by mutableDoubleStateOf(initialLatitude.coerceIn(-85.0511, 85.0511))
    var longitude by mutableDoubleStateOf(initialLongitude)
    var zoom by mutableFloatStateOf(initialZoom.coerceIn(MAP_MIN_ZOOM, MAP_MAX_ZOOM))

    fun moveTo(lat: Double, lng: Double, newZoom: Float = zoom) {
        latitude = lat.coerceIn(-85.0511, 85.0511)
        longitude = ((lng + 540.0) % 360.0 - 180.0)
        zoom = newZoom.coerceIn(MAP_MIN_ZOOM, MAP_MAX_ZOOM)
    }
}

@Composable
fun rememberMapCameraState(
    latitude: Double,
    longitude: Double,
    zoom: Float
): MapCameraState = remember { MapCameraState(latitude, longitude, zoom) }

/**
 * Lightweight dark-themed slippy map canvas using OpenStreetMap tiles
 * cached strictly in RAM (20 pre-converted ImageBitmaps) + disk (64 tiles).
 * Supports buttery smooth fractional pinch-to-zoom and drag panning via [detectTransformGestures].
 */
@Composable
fun ThemedMapCanvas(
    cameraState: MapCameraState,
    modifier: Modifier = Modifier,
    interactive: Boolean = false,
    pinnedLatitude: Double? = null,
    pinnedLongitude: Double? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val baseTilePx = remember(density) { (200f * density.density).toInt().coerceIn(360, 680) }
    val tiles = remember { mutableStateMapOf<String, ImageBitmap>() }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    // Derived integer tile key prevents micro-drags from cancelling or restarting fetches
    val tileFetchKey by remember(cameraState) {
        derivedStateOf {
            val z = floor(cameraState.zoom).toInt().coerceIn(MAP_MIN_TILE_ZOOM, MAP_MAX_TILE_ZOOM)
            val (bx, by, _) = MapTileCache.tileIndicesAround(cameraState.latitude, cameraState.longitude, z)
            Triple(bx, by, z)
        }
    }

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

    LaunchedEffect(tileFetchKey, canvasSize) {
        val (baseX, baseY, tileZoom) = tileFetchKey
        val halfSpanX = if (canvasSize.width > 0) {
            (ceil((canvasSize.width / 2f) / baseTilePx).toInt() + 1).coerceIn(1, 2)
        } else 1
        val halfSpanY = if (canvasSize.height > 0) {
            (ceil((canvasSize.height / 2f) / baseTilePx).toInt() + 1).coerceIn(1, 2)
        } else 1

        // Fetch center tiles first, then surrounding ring
        val coords = buildList {
            for (dx in -halfSpanX..halfSpanX) {
                for (dy in -halfSpanY..halfSpanY) {
                    add(dx to dy)
                }
            }
        }.sortedBy { (dx, dy) -> dx * dx + dy * dy }

        // Instant RAM cache pass so already-cached tiles appear with zero delay
        val toFetch = mutableListOf<Triple<Int, Int, String>>()
        for ((dx, dy) in coords) {
            val tx = baseX + dx
            val ty = baseY + dy
            val key = "$tileZoom/$tx/$ty"
            if (!tiles.containsKey(key)) {
                val cached = MapTileCache.peekRamImageBitmap(tileZoom, tx, ty)
                if (cached != null) {
                    tiles[key] = cached
                } else {
                    toFetch.add(Triple(tx, ty, key))
                }
            }
        }

        // Launch bounded background tile loads (MapTileCache enforces Semaphore(4))
        for ((tx, ty, key) in toFetch) {
            launch {
                val img = MapTileCache.getTileImageBitmap(context, tileZoom, tx, ty)
                if (img != null) {
                    tiles[key] = img
                }
            }
        }

        // Keep local composable references bounded & prefer current zoom tiles closest to center
        if (tiles.size > 20) {
            val keysToRemove = tiles.keys
                .sortedByDescending { k ->
                    val parts = k.split('/')
                    if (parts.size != 3) return@sortedByDescending Int.MAX_VALUE
                    val kz = parts[0].toIntOrNull() ?: return@sortedByDescending Int.MAX_VALUE
                    val kx = parts[1].toIntOrNull() ?: return@sortedByDescending Int.MAX_VALUE
                    val ky = parts[2].toIntOrNull() ?: return@sortedByDescending Int.MAX_VALUE
                    val zoomPenalty = if (kz != tileZoom) 10_000 else 0
                    val dist = abs(kx - baseX) + abs(ky - baseY)
                    zoomPenalty + dist
                }
                .take(tiles.size - 16)
            keysToRemove.forEach { tiles.remove(it) }
        }
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .background(Color(0xFF0D0D12))
            .onSizeChanged { canvasSize = it }
            .then(
                if (interactive) {
                    Modifier.pointerInput(cameraState, baseTilePx) {
                        detectTransformGestures { centroid, pan, zoomChange, _ ->
                            val safeZoomChange = if (zoomChange.isFinite() && zoomChange > 0f) zoomChange else 1f
                            val oldZoom = cameraState.zoom
                            val newZoom = (oldZoom + (ln(safeZoomChange) / ln(2f)))
                                .coerceIn(MAP_MIN_ZOOM, MAP_MAX_ZOOM)

                            val refZoom = floor(oldZoom).toInt().coerceIn(MAP_MIN_TILE_ZOOM, MAP_MAX_TILE_ZOOM)
                            val oldScale = 2.0.pow((oldZoom - refZoom).toDouble())
                            val actualZoomRatio = 2.0.pow((newZoom - oldZoom).toDouble())
                            val oldTilePx = baseTilePx * oldScale
                            val newTilePx = oldTilePx * actualZoomRatio

                            val (cx, cy) = MapTileCache.latLngToTileXY(
                                cameraState.latitude,
                                cameraState.longitude,
                                refZoom
                            )

                            val dxFromCenter = centroid.x - canvasSize.width / 2f
                            val dyFromCenter = centroid.y - canvasSize.height / 2f

                            val anchorTileX = cx + dxFromCenter / oldTilePx
                            val anchorTileY = cy + dyFromCenter / oldTilePx

                            val newCx = anchorTileX - (dxFromCenter + pan.x) / newTilePx
                            val newCy = anchorTileY - (dyFromCenter + pan.y) / newTilePx

                            val (nLat, nLng) = MapTileCache.tileXYToLatLng(newCx, newCy, refZoom)
                            cameraState.moveTo(nLat, nLng, newZoom)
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

            // Compute fractional zoom scale inside draw lambda (no recomposition during gestures)
            val drawZoom = cameraState.zoom
            val tileZoom = floor(drawZoom).toInt().coerceIn(MAP_MIN_TILE_ZOOM, MAP_MAX_TILE_ZOOM)
            val scale = 2.0.pow((drawZoom - tileZoom).toDouble()).toFloat()
            val scaledTilePx = baseTilePx * scale
            val drawTileSize = IntSize(ceil(scaledTilePx).toInt() + 1, ceil(scaledTilePx).toInt() + 1)

            val (baseX, baseY, exact) = MapTileCache.tileIndicesAround(
                cameraState.latitude,
                cameraState.longitude,
                tileZoom
            )
            val fracX = (exact.first - baseX).toFloat()
            val fracY = (exact.second - baseY).toFloat()
            val halfTilesX = ceil((w / 2f) / scaledTilePx).toInt() + 1
            val halfTilesY = ceil((h / 2f) / scaledTilePx).toInt() + 1

            for (dx in -halfTilesX..halfTilesX) {
                for (dy in -halfTilesY..halfTilesY) {
                    val key = "$tileZoom/${baseX + dx}/${baseY + dy}"
                    val img = tiles[key] ?: continue
                    val drawLeft = (centerX + (dx - fracX) * scaledTilePx).toInt()
                    val drawTop = (centerY + (dy - fracY) * scaledTilePx).toInt()
                    drawImage(
                        image = img,
                        dstOffset = IntOffset(drawLeft, drawTop),
                        dstSize = drawTileSize,
                        colorFilter = darkTileFilter
                    )
                }
            }
        }

        // Yellow location pin: anchored to saved coordinates when provided (viewer mode),
        // or fixed at viewport center when picking/previewing.
        if (pinnedLatitude != null && pinnedLongitude != null) {
            val pinSize = 40.dp
            val pinSizePx = with(density) { pinSize.roundToPx() }
            Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = "Saved location pin",
                tint = AmberOwed,
                modifier = Modifier
                    .size(pinSize)
                    .offset {
                        if (canvasSize.width == 0 || canvasSize.height == 0) {
                            return@offset IntOffset(-pinSizePx * 2, -pinSizePx * 2)
                        }
                        val drawZoom = cameraState.zoom
                        val tileZoom = floor(drawZoom).toInt().coerceIn(MAP_MIN_TILE_ZOOM, MAP_MAX_TILE_ZOOM)
                        val scale = 2.0.pow((drawZoom - tileZoom).toDouble())
                        val scaledTilePx = baseTilePx * scale

                        val (cx, cy) = MapTileCache.latLngToTileXY(
                            cameraState.latitude,
                            cameraState.longitude,
                            tileZoom
                        )
                        val (px, py) = MapTileCache.latLngToTileXY(
                            pinnedLatitude,
                            pinnedLongitude,
                            tileZoom
                        )
                        val worldTiles = (1 shl tileZoom).toDouble()
                        var dxTiles = px - cx
                        if (dxTiles > worldTiles / 2.0) dxTiles -= worldTiles
                        if (dxTiles < -worldTiles / 2.0) dxTiles += worldTiles
                        val dyTiles = py - cy

                        val screenX = canvasSize.width / 2.0 + dxTiles * scaledTilePx
                        val screenY = canvasSize.height / 2.0 + dyTiles * scaledTilePx
                        IntOffset(
                            x = (screenX - pinSizePx / 2.0).toInt(),
                            y = (screenY - pinSizePx * 0.92).toInt()
                        )
                    }
            )
        } else {
            Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = "Pin",
                tint = AmberOwed,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 20.dp)
                    .size(40.dp)
            )
        }
    }
}

/**
 * Convenience overload for static/non-interactive previews using raw coordinates.
 */
@Composable
fun ThemedMapCanvas(
    latitude: Double,
    longitude: Double,
    zoom: Int,
    modifier: Modifier = Modifier
) {
    val cameraState = rememberMapCameraState(latitude, longitude, zoom.toFloat())
    LaunchedEffect(latitude, longitude, zoom) {
        cameraState.moveTo(latitude, longitude, zoom.toFloat())
    }
    ThemedMapCanvas(
        cameraState = cameraState,
        interactive = false,
        modifier = modifier
    )
}

/**
 * Compact location preview card shown on PaymentDetailScreen (NO raw coordinates, NO icon, NO open-in-map button).
 * Shows a locked mini-map with the yellow pin and only the place name over a smooth dark gradient scrim.
 * Tapping opens [LocationViewerDialog].
 */
@Composable
fun LocationPreviewCard(
    placeName: String,
    latitude: Double?,
    longitude: Double?,
    onClick: () -> Unit,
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
            .height(92.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasCoords) {
                ThemedMapCanvas(
                    latitude = latitude!!,
                    longitude = longitude!!,
                    zoom = 15,
                    modifier = Modifier.fillMaxSize()
                )
                // Smooth dark bottom scrim so place name stays ultra-readable
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.85f)
                                )
                            )
                        )
                )
            }

            Text(
                text = placeName.ifBlank { "Add location" },
                style = MaterialTheme.typography.titleSmall,
                color = if (placeName.isBlank()) OnSurfaceVariant else SurfaceWhite,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            )
        }
    }
}

/**
 * Full-bleed interactive Location Viewer popup:
 * - ~440dp interactive pan & pinch-to-zoom dark map with yellow pin anchored to saved coordinates
 * - Only 2 icon-only circle buttons: blue Re-center (left) and green Open-in-Maps (right)
 * - Smooth bottom gradient scrim displaying ONLY the place name text (no footer bar, no Close button)
 * - Dismiss by tapping outside or using system Back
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
    val cameraState = rememberMapCameraState(
        latitude = latitude ?: 18.5204,
        longitude = longitude ?: 73.8567,
        zoom = 16f
    )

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
                .padding(horizontal = 14.dp)
                .navigationBarsPadding()
        ) {
            if (hasCoords) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(440.dp)
                        .clip(RoundedCornerShape(28.dp))
                ) {
                    ThemedMapCanvas(
                        cameraState = cameraState,
                        interactive = true,
                        pinnedLatitude = latitude,
                        pinnedLongitude = longitude,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Smooth bottom gradient scrim fading to dark black
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(170.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.55f),
                                        Color.Black.copy(alpha = 0.90f)
                                    )
                                )
                            )
                    )

                    // Bottom overlay: Left blue Re-center & Right green Open-in-Maps icon buttons + place name only
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    cameraState.moveTo(latitude!!, longitude!!, 16f)
                                },
                                shape = CircleShape,
                                color = SecondaryBlue,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.MyLocation,
                                        contentDescription = "Re-center",
                                        tint = SurfaceWhite,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = onOpenExternalMap,
                                shape = CircleShape,
                                color = GreenSettled,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Map,
                                        contentDescription = "Open in Maps",
                                        tint = PureBlack,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = placeName.ifBlank { "Location" },
                            style = MaterialTheme.typography.titleLarge,
                            color = SurfaceWhite,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = placeName.ifBlank { "Location" },
                        style = MaterialTheme.typography.titleMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    )
                    Surface(
                        onClick = onOpenExternalMap,
                        shape = CircleShape,
                        color = GreenSettled,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Map,
                                contentDescription = "Open in Maps",
                                tint = PureBlack,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * PayDex-themed In-App Map Picker:
 * - Pinch to zoom & drag map under yellow center pin (no +/- buttons)
 * - Yellow auto-detect button (fast lock) fills name & snaps pin
 * - Editable place name with yellow location icon
 * - Collapsible coordinate tweak row (hidden by default for clean minimal UI)
 */
@OptIn(FlowPreview::class)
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
    val cameraState = rememberMapCameraState(
        latitude = initialLatitude ?: fallbackCoords.first,
        longitude = initialLongitude ?: fallbackCoords.second,
        zoom = if (initialLatitude != null) 16f else 14f
    )
    var placeName by remember { mutableStateOf(initialPlaceName) }
    var userEditedName by remember { mutableStateOf(initialPlaceName.isNotBlank()) }
    var isDetecting by remember { mutableStateOf(false) }
    var showAdjustCoords by remember { mutableStateOf(false) }
    var latInput by remember { mutableStateOf(String.format(Locale.US, "%.5f", cameraState.latitude)) }
    var lngInput by remember { mutableStateOf(String.format(Locale.US, "%.5f", cameraState.longitude)) }

    fun triggerAutoDetect() {
        isDetecting = true
        scope.launch {
            val captured = LocationHelper.lockCurrentLocation(context)
            isDetecting = false
            if (captured != null) {
                cameraState.moveTo(captured.latitude, captured.longitude, 16f)
                latInput = String.format(Locale.US, "%.5f", captured.latitude)
                lngInput = String.format(Locale.US, "%.5f", captured.longitude)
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

    // Debounced reverse geocode & coordinate text sync (does not recompose dialog during active gestures)
    LaunchedEffect(cameraState) {
        snapshotFlow { cameraState.latitude to cameraState.longitude }
            .drop(1)
            .distinctUntilChanged { old, new ->
                abs(old.first - new.first) < 1e-5 && abs(old.second - new.second) < 1e-5
            }
            .debounce(550)
            .collect { (lat, lng) ->
                if (showAdjustCoords) {
                    latInput = String.format(Locale.US, "%.5f", lat)
                    lngInput = String.format(Locale.US, "%.5f", lng)
                }
                if (!userEditedName) {
                    val resolved = LocationHelper.reverseGeocodeName(context, lat, lng)
                    if (!resolved.isNullOrBlank()) {
                        placeName = resolved
                    }
                }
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
                .padding(horizontal = 14.dp)
                .navigationBarsPadding()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Interactive Dark Map Area (Pinch to zoom & drag to pan)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                ) {
                    ThemedMapCanvas(
                        cameraState = cameraState,
                        interactive = true,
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
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Close",
                                tint = SurfaceWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Bottom right auto-detect control (restored theme PrimaryPurple, zero +/- buttons)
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
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isDetecting) {
                                CircularProgressIndicator(
                                    color = SurfaceWhite,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    Icons.Filled.MyLocation,
                                    contentDescription = "Auto detect",
                                    tint = SurfaceWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Subtle pinch/drag hint pill
                    Surface(
                        shape = CircleShape,
                        color = TrueBlack.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = if (isDetecting) "Detecting..." else "Pinch to zoom • Drag to adjust",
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
                            Icon(
                                Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = AmberOwed,
                                modifier = Modifier.size(18.dp)
                            )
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
                            onClick = {
                                showAdjustCoords = !showAdjustCoords
                                if (showAdjustCoords) {
                                    latInput = String.format(Locale.US, "%.5f", cameraState.latitude)
                                    lngInput = String.format(Locale.US, "%.5f", cameraState.longitude)
                                }
                            },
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
                                raw.toDoubleOrNull()?.let {
                                    if (it in -85.0..85.0) cameraState.latitude = it
                                }
                            }
                            CoordMiniField("Lng", lngInput, Modifier.weight(1f)) { raw ->
                                lngInput = raw
                                raw.toDoubleOrNull()?.let {
                                    if (it in -180.0..180.0) cameraState.longitude = it
                                }
                            }
                        }
                    }

                    // Bottom Save CTA
                    Surface(
                        onClick = {
                            onSave(
                                placeName.trim().ifBlank { "Pinned place" },
                                cameraState.latitude,
                                cameraState.longitude
                            )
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
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = "Save location",
                                tint = PureBlack,
                                modifier = Modifier.size(20.dp)
                            )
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
