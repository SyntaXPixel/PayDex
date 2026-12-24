package com.example.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SecondaryBlue
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceWhite
import java.io.File

/**
 * Creates a persistent FileProvider URI under filesDir/receipts/ so captured receipt photos survive restarts.
 */
fun createReceiptPhotoUri(context: Context): Uri {
    val dir = File(context.filesDir, "receipts").apply { if (!exists()) mkdirs() }
    val file = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoSourceSheet(
    onDismiss: () -> Unit,
    onPickCamera: () -> Unit,
    onPickPhotos: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .navigationBarsPadding()
                .padding(bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = CircleShape,
                    color = OutlineVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(44.dp)
                        .height(5.dp)
                ) {}

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(36.dp)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = OnSurface)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val camInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = {
                        onDismiss()
                        onPickCamera()
                    },
                    shape = RoundedCornerShape(24.dp),
                    color = PrimaryPurple,
                    interactionSource = camInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .m3PressScale(camInteraction, scaleDown = 0.96f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .topographicTexture(Color.White.copy(alpha = 0.14f))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoCamera,
                            contentDescription = "Camera",
                            tint = SurfaceWhite,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "Camera",
                            style = MaterialTheme.typography.headlineSmall,
                            color = SurfaceWhite,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                val photosInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = {
                        onDismiss()
                        onPickPhotos()
                    },
                    shape = RoundedCornerShape(24.dp),
                    color = SecondaryBlue,
                    interactionSource = photosInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .m3PressScale(photosInteraction, scaleDown = 0.96f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .topographicTexture(Color.White.copy(alpha = 0.14f))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = "Photos",
                            tint = PureBlack,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "Photos",
                            style = MaterialTheme.typography.headlineSmall,
                            color = PureBlack,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}
