package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AnimatedCountText
import com.example.ui.components.AnimatedRupeeText
import com.example.ui.components.PulsingDot
import com.example.ui.components.ThemedProfileAvatar
import com.example.ui.components.bentoClickable
import com.example.ui.components.getCategoryIcon
import com.example.ui.components.m3PressScale
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.LocalOutlineMode
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SecondaryBlue
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceContainerLow
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TrueBlack
import com.example.ui.theme.amoledBorder
import com.example.ui.theme.amoledCanvas
import com.example.ui.theme.amoledSurface
import com.example.ui.theme.neutralSurface
import com.example.ui.viewmodel.BentoLedgerType
import com.example.ui.viewmodel.PayDexViewModel
import com.example.ui.viewmodel.ScreenState
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val BrandOrange = Color(0xFFF2541B)

private val OwedCardShape = RoundedCornerShape(
    topStart = 18.dp,
    topEnd = 36.dp,
    bottomStart = 36.dp,
    bottomEnd = 22.dp
)

private val OweCardShape = RoundedCornerShape(
    topStart = 24.dp,
    topEnd = 104.dp,
    bottomStart = 24.dp,
    bottomEnd = 24.dp
)

private val DueCardShape = RoundedCornerShape(32.dp)
private val LastCardShape = RoundedCornerShape(28.dp)

@Composable
fun HomeScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState()
) {
    val owedToYou by viewModel.owedToYou.collectAsStateWithLifecycle()
    val youOwe by viewModel.youOwe.collectAsStateWithLifecycle()
    val pendingCount by viewModel.pendingCount.collectAsStateWithLifecycle()
    val settledTotal by viewModel.settledTotal.collectAsStateWithLifecycle()
    val lastPayment by viewModel.lastPayment.collectAsStateWithLifecycle()
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()

    val df = DecimalFormat("#,##0")
    val timeFormatter = SimpleDateFormat("MMM d", Locale.getDefault())
    val outlineOnly = LocalOutlineMode.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(amoledCanvas())
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 152.dp)
        ) {
            // Clean Top Bar (icon-only brand badge left; Notifications, Settings, Avatar right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp)
                    .staggeredEntrance(0),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (outlineOnly) TrueBlack else PrimaryPurple.copy(alpha = 0.18f))
                        .then(
                            if (outlineOnly) Modifier.border(
                                1.dp,
                                PrimaryPurple.copy(alpha = 0.8f),
                                RoundedCornerShape(13.dp)
                            ) else Modifier
                        )
                        .bentoClickable(scaleDown = 0.94f) { viewModel.openProfileSheet() }
                        .testTag("home_brand_badge"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountBalanceWallet,
                        contentDescription = "PayDex",
                        tint = PrimaryPurple,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(neutralSurface(Color(0xFF1A1A1F)))
                            .then(
                                if (outlineOnly) Modifier.border(
                                    1.dp,
                                    OutlineVariant.copy(alpha = 0.7f),
                                    CircleShape
                                ) else Modifier
                            )
                            .bentoClickable(scaleDown = 0.92f) { viewModel.openMyQrs() }
                            .testTag("home_my_qrs_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCode2,
                            contentDescription = "My QRs",
                            tint = OnSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(neutralSurface(Color(0xFF1A1A1F)))
                            .then(
                                if (outlineOnly) Modifier.border(
                                    1.dp,
                                    OutlineVariant.copy(alpha = 0.7f),
                                    CircleShape
                                ) else Modifier
                            )
                            .bentoClickable(scaleDown = 0.92f) { viewModel.openNotificationsSheet() }
                            .testTag("home_notifications_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = "Alerts",
                            tint = OnSurface,
                            modifier = Modifier.size(20.dp)
                        )
                        if (pendingCount > 0) {
                            PulsingDot(
                                color = AmberOwed,
                                size = 8.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 8.dp, end = 8.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(neutralSurface(Color(0xFF1A1A1F)))
                            .then(
                                if (outlineOnly) Modifier.border(
                                    1.dp,
                                    OutlineVariant.copy(alpha = 0.7f),
                                    CircleShape
                                ) else Modifier
                            )
                            .bentoClickable(scaleDown = 0.92f) { viewModel.openSettingsSheet() }
                            .testTag("home_settings_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings",
                            tint = OnSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    ThemedProfileAvatar(
                        onClick = { viewModel.openProfileSheet() },
                        avatarUrl = userProfile.avatarUrl,
                        testTag = "home_profile_avatar"
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Asymmetric Sculptural Bento Grid
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Row 1: Owed (asymmetric rounded) + Owe (sweeping quarter-circle top-right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SculpturalAmountCard(
                        modifier = Modifier
                            .weight(1f)
                            .height(166.dp)
                            .staggeredEntrance(1)
                            .testTag("card_owed_to_you"),
                        shape = OwedCardShape,
                        backgroundColor = PrimaryPurple,
                        contentColor = SurfaceWhite,
                        icon = Icons.Filled.ArrowDownward,
                        amount = owedToYou,
                        labelText = "Owed",
                        onClick = { viewModel.openBentoLedger(BentoLedgerType.OWED_TO_YOU) },
                        drawDecor = { drawTopRightSwirl(Color.White.copy(alpha = 0.22f)) }
                    )

                    SculpturalAmountCard(
                        modifier = Modifier
                            .weight(1f)
                            .height(166.dp)
                            .staggeredEntrance(2)
                            .testTag("card_you_owe"),
                        shape = OweCardShape,
                        backgroundColor = AmberOwed,
                        contentColor = PureBlack,
                        icon = Icons.Filled.ArrowUpward,
                        amount = youOwe,
                        labelText = "Owe",
                        onClick = { viewModel.openBentoLedger(BentoLedgerType.YOU_OWE) },
                        drawDecor = { drawBottomRightSwirl(PureBlack.copy(alpha = 0.14f)) }
                    )
                }

                // Row 2: Due / Pending (wide rounded pill card with sweeping right-side horizontal contour waves)
                val pendingInteraction = remember { MutableInteractionSource() }
                val pendingInk = if (outlineOnly) SecondaryBlue else SurfaceWhite
                Surface(
                    onClick = { viewModel.openBentoLedger(BentoLedgerType.PENDING_DUES) },
                    shape = DueCardShape,
                    color = amoledSurface(SecondaryBlue),
                    border = amoledBorder(SecondaryBlue),
                    interactionSource = pendingInteraction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(136.dp)
                        .staggeredEntrance(3)
                        .m3PressScale(pendingInteraction, scaleDown = 0.97f)
                        .testTag("card_pending_dues")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (!outlineOnly) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawRightContourWaves(Color.White.copy(alpha = 0.22f))
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (outlineOnly) TrueBlack
                                            else SurfaceWhite.copy(alpha = 0.22f)
                                        )
                                        .then(
                                            if (outlineOnly) Modifier.border(
                                                1.dp,
                                                SecondaryBlue.copy(alpha = 0.7f),
                                                CircleShape
                                            ) else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = "Pending",
                                        tint = pendingInk,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (outlineOnly) TrueBlack
                                            else SurfaceWhite.copy(alpha = 0.16f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Open",
                                        tint = pendingInk.copy(alpha = 0.9f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AnimatedCountText(
                                    count = pendingCount,
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 46.sp,
                                        fontWeight = FontWeight.Black
                                    ),
                                    color = SurfaceWhite
                                )
                                Text(
                                    text = "Due",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = pendingInk.copy(alpha = 0.9f),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                        }
                    }
                }

                // Row 3: Paid (FULL CIRCLE) + Last (rounded orange squircle matching height)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SculpturalAmountCard(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .staggeredEntrance(4)
                            .testTag("card_settled"),
                        shape = CircleShape,
                        backgroundColor = GreenSettled,
                        contentColor = PureBlack,
                        icon = Icons.Filled.CheckCircle,
                        amount = settledTotal,
                        labelText = "Paid",
                        centered = true,
                        onClick = { viewModel.openBentoLedger(BentoLedgerType.SETTLED) },
                        drawDecor = { drawLeftContourArcs(PureBlack.copy(alpha = 0.12f)) }
                    )

                    SculpturalAmountCard(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .staggeredEntrance(5)
                            .testTag("card_last_payment"),
                        shape = LastCardShape,
                        backgroundColor = BrandOrange,
                        contentColor = SurfaceWhite,
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        amount = lastPayment?.amount ?: 0.0,
                        labelText = "Last",
                        onClick = {
                            val id = lastPayment?.id
                            if (id != null) {
                                viewModel.selectTransactionForDetails(id)
                            } else {
                                viewModel.openRecordCashScreen()
                            }
                        },
                        drawDecor = { drawTopRightSwirl(Color.White.copy(alpha = 0.22f)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Recent Section Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(6),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent",
                    style = MaterialTheme.typography.titleLarge,
                    color = OnSurface,
                    fontWeight = FontWeight.ExtraBold
                )
                if (transactions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .bentoClickable(scaleDown = 0.94f) { viewModel.navigateToTab(ScreenState.JOURNAL) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "All",
                            style = MaterialTheme.typography.labelLarge,
                            color = PrimaryPurple,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "All",
                            tint = PrimaryPurple,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier.staggeredEntrance(7),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val recentList = transactions.take(3)
                if (recentList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(neutralSurface(SurfaceContainer))
                            .then(
                                if (outlineOnly) Modifier.border(
                                    1.dp,
                                    OutlineVariant.copy(alpha = 0.65f),
                                    RoundedCornerShape(24.dp)
                                ) else Modifier
                            )
                            .padding(22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "No entries yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnSurfaceVariant
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (outlineOnly) TrueBlack else PrimaryPurple)
                                        .then(
                                            if (outlineOnly) Modifier.border(
                                                1.dp,
                                                PrimaryPurple,
                                                CircleShape
                                            ) else Modifier
                                        )
                                        .bentoClickable { viewModel.openRecordCashScreen() }
                                        .padding(horizontal = 18.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Add,
                                        contentDescription = "Add",
                                        tint = if (outlineOnly) PrimaryPurple else SurfaceWhite,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        "Add",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (outlineOnly) PrimaryPurple else SurfaceWhite
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(neutralSurface(SurfaceContainerHigh))
                                        .then(
                                            if (outlineOnly) Modifier.border(
                                                1.dp,
                                                AmberOwed.copy(alpha = 0.8f),
                                                CircleShape
                                            ) else Modifier
                                        )
                                        .bentoClickable { viewModel.navigateTo(ScreenState.SCANNER) }
                                        .padding(horizontal = 18.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.QrCodeScanner,
                                        contentDescription = "Scan",
                                        tint = AmberOwed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        "Scan",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (outlineOnly) AmberOwed else OnSurface
                                    )
                                }
                            }
                        }
                    }
                } else {
                    recentList.forEachIndexed { idx, tx ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(SurfaceContainerLow)
                                .bentoClickable(scaleDown = 0.98f) {
                                    viewModel.selectTransactionForDetails(tx.id)
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .then(if (idx == 0) Modifier.testTag("recent_journal_preview_item") else Modifier),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(SurfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = getCategoryIcon(tx.category),
                                        contentDescription = tx.category,
                                        tint = PrimaryPurple,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.payeeName.ifBlank { tx.title },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = OnSurface,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${tx.paymentApp} · ${timeFormatter.format(Date(tx.timestamp))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OnSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Text(
                                text = "₹${df.format(tx.amount)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = when {
                                    tx.transactionType == "SPLIT" -> SecondaryBlue
                                    !tx.isSettled -> AmberOwed
                                    else -> SoftSageText
                                },
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SculpturalAmountCard(
    modifier: Modifier = Modifier,
    shape: Shape,
    backgroundColor: Color,
    contentColor: Color,
    icon: ImageVector,
    amount: Double,
    labelText: String,
    centered: Boolean = false,
    onClick: () -> Unit,
    drawDecor: DrawScope.() -> Unit
) {
    val formattedLen = DecimalFormat("#,##0").format(amount).length + 1
    val statFontSize = when {
        centered && formattedLen >= 8 -> 22.sp
        centered && formattedLen >= 6 -> 26.sp
        formattedLen >= 9 -> 22.sp
        formattedLen >= 7 -> 26.sp
        else -> 32.sp
    }

    val interactionSource = remember { MutableInteractionSource() }
    val outlineOnly = LocalOutlineMode.current
    val outlineAccent = if (backgroundColor == GreenSettled) SoftSageText else backgroundColor
    val displayInk = if (outlineOnly) outlineAccent else contentColor

    Surface(
        onClick = onClick,
        shape = shape,
        color = amoledSurface(backgroundColor),
        border = amoledBorder(outlineAccent),
        interactionSource = interactionSource,
        modifier = modifier.m3PressScale(interactionSource, scaleDown = 0.96f)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!outlineOnly) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawDecor()
                }
            }

            if (centered) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (outlineOnly) TrueBlack else contentColor.copy(alpha = 0.14f))
                            .then(
                                if (outlineOnly) Modifier.border(
                                    1.dp,
                                    outlineAccent.copy(alpha = 0.7f),
                                    CircleShape
                                ) else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = labelText,
                            tint = displayInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    AnimatedRupeeText(
                        amount = amount,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = statFontSize,
                            fontWeight = FontWeight.Black
                        ),
                        color = if (outlineOnly) SurfaceWhite else contentColor
                    )
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelLarge,
                        color = displayInk.copy(alpha = if (outlineOnly) 0.92f else 0.85f),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (outlineOnly) TrueBlack else contentColor.copy(alpha = 0.18f))
                            .then(
                                if (outlineOnly) Modifier.border(
                                    1.dp,
                                    outlineAccent.copy(alpha = 0.7f),
                                    CircleShape
                                ) else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = labelText,
                            tint = displayInk,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        AnimatedRupeeText(
                            amount = amount,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = statFontSize,
                                fontWeight = FontWeight.Black
                            ),
                            color = if (outlineOnly) SurfaceWhite else contentColor
                        )
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = displayInk.copy(alpha = if (outlineOnly) 0.92f else 0.86f),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawTopRightSwirl(color: Color) {
    val cx = size.width * 0.92f
    val cy = size.height * 0.08f
    val baseR = size.minDimension * 0.22f
    val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
    for (i in 0..4) {
        val r = baseR + i * 11.dp.toPx()
        drawCircle(
            color = color.copy(alpha = (color.alpha * (1f - i * 0.16f)).coerceAtLeast(0.04f)),
            radius = r,
            center = Offset(cx, cy),
            style = stroke
        )
    }
}

private fun DrawScope.drawBottomRightSwirl(color: Color) {
    val cx = size.width * 0.95f
    val cy = size.height * 0.92f
    val baseR = size.minDimension * 0.16f
    val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
    for (i in 0..4) {
        val r = baseR + i * 10.dp.toPx()
        drawCircle(
            color = color.copy(alpha = (color.alpha * (1f - i * 0.15f)).coerceAtLeast(0.03f)),
            radius = r,
            center = Offset(cx, cy),
            style = stroke
        )
    }
}

private fun DrawScope.drawRightContourWaves(color: Color) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
    for (i in 0..4) {
        val yBase = h * (0.20f + i * 0.15f)
        val amp = 10.dp.toPx() + i * 1.5.dp.toPx()
        val path = Path().apply {
            moveTo(w * 0.36f, yBase + amp * 0.4f)
            cubicTo(
                w * 0.56f, yBase - amp,
                w * 0.74f, yBase + amp,
                w * 1.04f, yBase - amp * 0.5f
            )
        }
        drawPath(
            path = path,
            color = color.copy(alpha = (color.alpha * (1f - i * 0.13f)).coerceAtLeast(0.05f)),
            style = stroke
        )
    }
}

private fun DrawScope.drawLeftContourArcs(color: Color) {
    val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
    val anchorX = -size.width * 0.18f
    val anchorY = size.height * 0.52f
    for (i in 0..3) {
        val r = size.minDimension * (0.36f + i * 0.14f)
        drawArc(
            color = color.copy(alpha = (color.alpha * (1f - i * 0.18f)).coerceAtLeast(0.03f)),
            startAngle = -75f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(anchorX - r, anchorY - r),
            size = Size(r * 2f, r * 2f),
            style = stroke
        )
    }
}
