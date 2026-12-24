package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TrueBlack
import com.example.util.InstalledUpiApp
import com.example.util.UpiAppStatus

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PaymentAppsSheet(
    apps: List<InstalledUpiApp>,
    customApps: List<String>,
    selectedApp: String,
    selectedAppPackage: String? = null,
    onSelectApp: (name: String, packageName: String?) -> Unit,
    onAddCustomApp: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val amoled = LocalAmoledMode.current
    val outlineOnly = LocalOutlineMode.current
    val activeCount = apps.count { it.status == UpiAppStatus.UPI_READY }
    val disabledCount = apps.count { it.status == UpiAppStatus.UPI_DISABLED }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (amoled) TrueBlack else SurfaceDark,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Payment Apps",
                        style = MaterialTheme.typography.headlineSmall,
                        color = OnSurface,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (disabledCount > 0) {
                            "$activeCount UPI ready, $disabledCount off in app"
                        } else {
                            "${apps.size} detected on device"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = OnSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = OnSurfaceVariant)
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                maxItemsInEachRow = 4,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Cash tile
                AppGridTile(
                    label = "Cash",
                    badgeText = null,
                    badgeColor = GreenSettled,
                    selected = selectedApp.equals("Cash", ignoreCase = true),
                    icon = null,
                    isCash = true,
                    outlineOnly = outlineOnly,
                    onClick = {
                        onSelectApp("Cash", null)
                        onDismiss()
                    },
                    modifier = Modifier.width(70.dp)
                )

                apps.forEach { app ->
                    val badge = when (app.status) {
                        UpiAppStatus.UPI_READY -> null
                        UpiAppStatus.UPI_DISABLED -> "Off" to AmberOwed
                        UpiAppStatus.WALLET_ONLY -> "Tap" to SecondaryBlue
                    }
                    val isSel = (selectedAppPackage != null && selectedAppPackage == app.packageName) ||
                        selectedApp.equals(app.shortName, ignoreCase = true) ||
                        selectedApp.equals(app.label, ignoreCase = true)
                    AppGridTile(
                        label = app.shortName,
                        badgeText = badge?.first,
                        badgeColor = badge?.second ?: GreenSettled,
                        selected = isSel,
                        icon = app.icon,
                        isCash = false,
                        outlineOnly = outlineOnly,
                        onClick = {
                            onSelectApp(app.shortName, app.packageName)
                            onDismiss()
                        },
                        modifier = Modifier.width(70.dp)
                    )
                }

                customApps.filter { custom ->
                    apps.none {
                        it.shortName.equals(custom, ignoreCase = true) || it.label.equals(custom, ignoreCase = true)
                    }
                }.forEach { custom ->
                    AppGridTile(
                        label = custom,
                        badgeText = null,
                        badgeColor = PrimaryPurple,
                        selected = selectedApp.equals(custom, ignoreCase = true),
                        icon = null,
                        isCash = false,
                        outlineOnly = outlineOnly,
                        onClick = {
                            onSelectApp(custom, null)
                            onDismiss()
                        },
                        modifier = Modifier.width(70.dp)
                    )
                }

                if (onAddCustomApp != null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.width(70.dp)
                    ) {
                        Surface(
                            onClick = {
                                onDismiss()
                                onAddCustomApp()
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceContainerHigh,
                            border = BorderStroke(1.dp, OutlineVariant),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Add, contentDescription = "Add Custom", tint = OnSurface)
                            }
                        }
                        Text(
                            text = "Custom",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = OnSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            if (disabledCount > 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (outlineOnly) TrueBlack else AmberOwed.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, AmberOwed.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "\"Off\" means the app's UPI intent link is disabled in that app (you can still track it or pay via chooser).",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberOwed,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun AppGridTile(
    label: String,
    badgeText: String?,
    badgeColor: Color,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.ImageBitmap?,
    isCash: Boolean,
    outlineOnly: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
    ) {
        Box(modifier = Modifier.size(62.dp)) {
            Surface(
                onClick = onClick,
                shape = RoundedCornerShape(16.dp),
                color = when {
                    isCash && outlineOnly -> TrueBlack
                    isCash -> SurfaceWhite
                    else -> SurfaceContainerHigh
                },
                border = BorderStroke(
                    width = if (selected) 2.5.dp else if (isCash && outlineOnly) 1.dp else 0.dp,
                    color = when {
                        selected -> PrimaryPurple
                        isCash && outlineOnly -> GreenSettled
                        else -> Color.Transparent
                    }
                ),
                modifier = Modifier
                    .size(56.dp)
                    .align(Alignment.BottomCenter)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    when {
                        icon != null -> Image(
                            bitmap = icon,
                            contentDescription = label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        isCash -> Icon(
                            imageVector = Icons.Filled.Payments,
                            contentDescription = "Cash",
                            tint = if (outlineOnly) GreenSettled else PureBlack,
                            modifier = Modifier.size(26.dp)
                        )
                        else -> Text(
                            text = label.take(4),
                            style = MaterialTheme.typography.labelSmall,
                            color = OnSurface,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                }
            }

            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(GreenSettled)
                        .border(2.dp, TrueBlack, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Selected",
                        tint = PureBlack,
                        modifier = Modifier.size(12.dp)
                    )
                }
            } else if (badgeText != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(badgeColor)
                        .border(1.5.dp, TrueBlack, CircleShape)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 9.sp),
                        color = PureBlack,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (selected) PrimaryPurple else OnSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 72.dp)
        )
    }
}
