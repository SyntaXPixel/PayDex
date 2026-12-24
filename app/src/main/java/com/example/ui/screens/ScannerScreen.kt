package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.bentoClickable
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PrimaryPurpleContainer
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceWhite
import com.example.ui.viewmodel.PayDexViewModel
import com.example.ui.viewmodel.ScreenState

@Composable
fun ScannerScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var isTorchOn by remember { mutableStateOf(false) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(isTorchOn, activeCamera) {
        val cam = activeCamera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit()) {
            cam.cameraControl.enableTorch(isTorchOn)
        } else if (isTorchOn) {
            isTorchOn = false
            viewModel.showToastMessage("No flash")
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                activeCamera?.cameraControl?.enableTorch(false)
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            } catch (_: Exception) {}
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "scanner_motion")
    val laserOffset by infiniteTransition.animateFloat(
        initialValue = 8f,
        targetValue = 242f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_y"
    )
    val bracketAlpha by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bracket_alpha"
    )

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.showToastMessage("Enter UPI ID or pick a contact")
            viewModel.openSwitchPayeeSheet()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
    ) {
        if (hasCameraPermission) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        try {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            cameraProvider.unbindAll()
                            val camera = cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview
                            )
                            activeCamera = camera
                        } catch (_: Exception) {}
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (hasCameraPermission) 0.35f else 0.88f))
        )

        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.navigateBack() },
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(SurfaceContainerHigh)
                    .testTag("scanner_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = OnSurface)
            }

            Text(
                text = "Scan",
                style = MaterialTheme.typography.headlineMedium,
                color = OnSurface,
                fontWeight = FontWeight.ExtraBold
            )

            Box(modifier = Modifier.size(44.dp))
        }

        // Viewfinder
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-28).dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(250.dp)
                    .testTag("qr_viewfinder"),
                contentAlignment = Alignment.TopCenter
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 5.dp.toPx()
                    val bracketLen = 34.dp.toPx()
                    val color = PrimaryPurpleContainer.copy(alpha = bracketAlpha)

                    drawLine(color, Offset(0f, 0f), Offset(bracketLen, 0f), stroke, StrokeCap.Round)
                    drawLine(color, Offset(0f, 0f), Offset(0f, bracketLen), stroke, StrokeCap.Round)

                    drawLine(color, Offset(size.width, 0f), Offset(size.width - bracketLen, 0f), stroke, StrokeCap.Round)
                    drawLine(color, Offset(size.width, 0f), Offset(size.width, bracketLen), stroke, StrokeCap.Round)

                    drawLine(color, Offset(0f, size.height), Offset(bracketLen, size.height), stroke, StrokeCap.Round)
                    drawLine(color, Offset(0f, size.height), Offset(0f, size.height - bracketLen), stroke, StrokeCap.Round)

                    drawLine(color, Offset(size.width, size.height), Offset(size.width - bracketLen, size.height), stroke, StrokeCap.Round)
                    drawLine(color, Offset(size.width, size.height), Offset(size.width, size.height - bracketLen), stroke, StrokeCap.Round)
                }

                Box(
                    modifier = Modifier
                        .offset(y = laserOffset.dp)
                        .fillMaxWidth(0.88f)
                        .height(3.dp)
                        .shadow(elevation = 10.dp, shape = CircleShape, spotColor = PrimaryPurple)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    PrimaryPurpleContainer,
                                    Color.White,
                                    PrimaryPurpleContainer,
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Torch & Gallery icon controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(if (isTorchOn) AmberOwed else SurfaceContainerHigh)
                        .bentoClickable(scaleDown = 0.9f) {
                            if (!hasCameraPermission) {
                                viewModel.showToastMessage("Allow camera access")
                            } else {
                                isTorchOn = !isTorchOn
                            }
                        }
                        .testTag("scanner_btn_torch"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isTorchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                        contentDescription = "Torch",
                        tint = if (isTorchOn) PureBlack else OnSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(SurfaceContainerHigh)
                        .bentoClickable(scaleDown = 0.9f) { photoPickerLauncher.launch("image/*") }
                        .testTag("scanner_btn_gallery"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Image, contentDescription = "Gallery", tint = OnSurface, modifier = Modifier.size(24.dp))
                }
            }
        }

        // Clean Bottom Actions (Zero Mock Presets)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 28.dp, start = 20.dp, end = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(CircleShape)
                    .background(PrimaryPurple)
                    .bentoClickable(scaleDown = 0.96f) { viewModel.openSwitchPayeeSheet() }
                    .testTag("scanner_manual_upi_button"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.AlternateEmail, contentDescription = "UPI", tint = SurfaceWhite, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text("UPI ID", style = MaterialTheme.typography.titleSmall, color = SurfaceWhite, fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(CircleShape)
                    .background(SurfaceContainerHigh)
                    .border(1.dp, OutlineVariant.copy(alpha = 0.35f), CircleShape)
                    .bentoClickable(scaleDown = 0.96f) { viewModel.navigateToTab(ScreenState.PEOPLE) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.People, contentDescription = "People", tint = OnSurface, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text("People", style = MaterialTheme.typography.titleSmall, color = OnSurface, fontWeight = FontWeight.Bold)
            }
        }
    }
}
