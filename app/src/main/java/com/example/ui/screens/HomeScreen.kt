package com.example.ui.screens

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
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AnimatedCountText
import com.example.ui.components.AnimatedRupeeText
import com.example.ui.components.FloatingNavPill
import com.example.ui.components.FloatingScanQrButton
import com.example.ui.components.NavDestination
import com.example.ui.components.PulsingDot
import com.example.ui.components.ThemedProfileAvatar
import com.example.ui.components.bentoClickable
import com.example.ui.components.getCategoryIcon
import com.example.ui.components.m3PressScale
import com.example.ui.components.staggeredEntrance
import com.example.ui.components.topographicTexture
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.LocalAmoledMinimal
import com.example.ui.theme.LocalAmoledMode
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OrangePayment
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PrimaryPurpleContainer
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
import com.example.ui.viewmodel.BentoLedgerType
import com.example.ui.viewmodel.PayDexViewModel
import com.example.ui.viewmodel.ScreenState
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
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
    val amoled = LocalAmoledMode.current
    val minimal = LocalAmoledMinimal.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(amoledCanvas())
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 148.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp)
                    .staggeredEntrance(0),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.bentoClickable(scaleDown = 0.96f) { viewModel.openProfileSheet() }
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(PrimaryPurple.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = "PayDex",
                            tint = PrimaryPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = if (userProfile.name.isNotBlank()) userProfile.name else "PayDex",
                        style = MaterialTheme.typography.headlineMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
                            .background(amoledSurface(SurfaceContainer))
                            .then(if (amoled) Modifier.border(if (minimal) 1.dp else 1.25.dp, OutlineVariant.copy(alpha = if (minimal) 0.55f else 0.9f), CircleShape) else Modifier)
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

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(amoledSurface(SurfaceContainer))
                            .then(if (amoled) Modifier.border(if (minimal) 1.dp else 1.25.dp, OutlineVariant.copy(alpha = if (minimal) 0.55f else 0.9f), CircleShape) else Modifier)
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

                    ThemedProfileAvatar(
                        onClick = { viewModel.openProfileSheet() },
                        testTag = "home_profile_avatar"
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Bento Summary Grid
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoAmountCard(
                        modifier = Modifier
                            .weight(1f)
                            .height(152.dp)
                            .staggeredEntrance(1)
                            .testTag("card_owed_to_you"),
                        backgroundColor = PrimaryPurpleContainer,
                        contentColor = SurfaceWhite,
                        icon = Icons.Filled.ArrowDownward,
                        amount = owedToYou,
                        labelText = "Owed",
                        onClick = { viewModel.openBentoLedger(BentoLedgerType.OWED_TO_YOU) }
                    )

                    BentoAmountCard(
                        modifier = Modifier
                            .weight(1f)
                            .height(152.dp)
                            .staggeredEntrance(2)
                            .testTag("card_you_owe"),
                        backgroundColor = AmberOwed,
                        contentColor = PureBlack,
                        icon = Icons.Filled.ArrowUpward,
                        amount = youOwe,
                        labelText = "Owe",
                        onClick = { viewModel.openBentoLedger(BentoLedgerType.YOU_OWE) }
                    )
                }

                // Pending Full-Width Card (M3 Surface with native ripple + spring press + AMOLED outline)
                val pendingInteraction = remember { MutableInteractionSource() }
                val pendingInk = if (amoled) SecondaryBlue else SurfaceWhite
                Surface(
                    onClick = { viewModel.openBentoLedger(BentoLedgerType.PENDING_DUES) },
                    shape = RoundedCornerShape(24.dp),
                    color = amoledSurface(SecondaryBlue),
                    border = amoledBorder(SecondaryBlue),
                    interactionSource = pendingInteraction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .staggeredEntrance(3)
                        .m3PressScale(pendingInteraction, scaleDown = 0.97f)
                        .testTag("card_pending_dues")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (!amoled) Modifier.topographicTexture(Color.White.copy(alpha = 0.14f)) else Modifier)
                            .padding(22.dp),
                        contentAlignment = Alignment.TopStart
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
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
                                        .background(if (amoled) TrueBlack else SurfaceWhite.copy(alpha = 0.22f))
                                        .then(if (amoled) Modifier.border(1.dp, SecondaryBlue.copy(alpha = if (minimal) 0.5f else 0.85f), CircleShape) else Modifier),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = "Pending",
                                        tint = pendingInk,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Open",
                                    tint = pendingInk.copy(alpha = 0.85f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AnimatedCountText(
                                    count = pendingCount,
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 44.sp),
                                    color = if (amoled) SurfaceWhite else SurfaceWhite
                                )
                                Text(
                                    text = "Due",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = pendingInk.copy(alpha = 0.88f),
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BentoAmountCard(
                        modifier = Modifier
                            .weight(1f)
                            .height(136.dp)
                            .staggeredEntrance(4)
                            .testTag("card_settled"),
                        backgroundColor = GreenSettled,
                        contentColor = PureBlack,
                        icon = Icons.Filled.CheckCircle,
                        amount = settledTotal,
                        labelText = "Paid",
                        onClick = { viewModel.openBentoLedger(BentoLedgerType.SETTLED) }
                    )

                    BentoAmountCard(
                        modifier = Modifier
                            .weight(1f)
                            .height(136.dp)
                            .staggeredEntrance(5)
                            .testTag("card_last_payment"),
                        backgroundColor = OrangePayment,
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
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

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
                    style = MaterialTheme.typography.headlineMedium,
                    color = OnSurface,
                    fontWeight = FontWeight.Bold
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
                            color = PrimaryPurple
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

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier.staggeredEntrance(7),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val recentList = transactions.take(3)
                if (recentList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(amoledSurface(SurfaceContainer))
                            .border(1.dp, OutlineVariant.copy(alpha = if (amoled) 0.55f else 0.28f), RoundedCornerShape(22.dp))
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
                                        .background(if (amoled) TrueBlack else PrimaryPurple)
                                        .then(if (amoled) Modifier.border(if (minimal) 1.dp else 1.5.dp, PrimaryPurple, CircleShape) else Modifier)
                                        .bentoClickable { viewModel.openRecordCashScreen() }
                                        .padding(horizontal = 18.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Add", tint = if (amoled) PrimaryPurple else SurfaceWhite, modifier = Modifier.size(18.dp))
                                    Text("Add", style = MaterialTheme.typography.labelLarge, color = if (amoled) PrimaryPurple else SurfaceWhite)
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(amoledSurface(SurfaceContainerHigh))
                                        .then(if (amoled) Modifier.border(1.dp, AmberOwed.copy(alpha = if (minimal) 0.55f else 0.9f), CircleShape) else Modifier)
                                        .bentoClickable { viewModel.navigateTo(ScreenState.SCANNER) }
                                        .padding(horizontal = 18.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.QrCodeScanner, contentDescription = "Scan", tint = AmberOwed, modifier = Modifier.size(18.dp))
                                    Text("Scan", style = MaterialTheme.typography.labelLarge, color = if (amoled) AmberOwed else OnSurface)
                                }
                            }
                        }
                    }
                } else {
                    recentList.forEachIndexed { idx, tx ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(SurfaceContainerLow)
                                .bentoClickable(scaleDown = 0.98f) { viewModel.selectTransactionForDetails(tx.id) }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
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
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(SurfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = getCategoryIcon(tx.category),
                                        contentDescription = tx.category,
                                        tint = PrimaryPurple,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.payeeName.ifBlank { tx.title },
                                        style = MaterialTheme.typography.titleMedium,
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
                                style = MaterialTheme.typography.titleLarge,
                                color = when {
                                    tx.transactionType == "SPLIT" -> SecondaryBlue
                                    !tx.isSettled -> AmberOwed
                                    else -> GreenSettled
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

        FloatingScanQrButton(
            onClick = { viewModel.navigateTo(ScreenState.SCANNER) },
            modifier = Modifier.align(Alignment.BottomEnd)
        )

        FloatingNavPill(
            currentDestination = NavDestination.HOME,
            onNavigate = { dest ->
                when (dest) {
                    NavDestination.HOME -> viewModel.navigateToTab(ScreenState.HOME)
                    NavDestination.JOURNAL -> viewModel.navigateToTab(ScreenState.JOURNAL)
                    NavDestination.PEOPLE -> viewModel.navigateToTab(ScreenState.PEOPLE)
                    NavDestination.GROUPS -> viewModel.navigateToTab(ScreenState.GROUPS)
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun BentoAmountCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color,
    contentColor: Color,
    icon: ImageVector,
    amount: Double,
    labelText: String,
    onClick: () -> Unit
) {
    val formattedLen = DecimalFormat("#,##0").format(amount).length + 1
    val statFontSize = when {
        formattedLen >= 9 -> 24.sp
        formattedLen >= 7 -> 28.sp
        else -> 32.sp
    }

    val interactionSource = remember { MutableInteractionSource() }
    val amoled = LocalAmoledMode.current
    val minimal = LocalAmoledMinimal.current
    val displayInk = if (amoled) backgroundColor else contentColor
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = amoledSurface(backgroundColor),
        border = amoledBorder(backgroundColor),
        interactionSource = interactionSource,
        modifier = modifier.m3PressScale(interactionSource, scaleDown = 0.96f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (!amoled) Modifier.topographicTexture(contentColor.copy(alpha = 0.12f)) else Modifier)
                .padding(20.dp),
            contentAlignment = Alignment.TopStart
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (amoled) TrueBlack else contentColor.copy(alpha = 0.16f))
                        .then(if (amoled) Modifier.border(1.dp, backgroundColor.copy(alpha = if (minimal) 0.5f else 0.85f), CircleShape) else Modifier),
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
                        color = if (amoled) SurfaceWhite else contentColor
                    )
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = displayInk.copy(alpha = if (amoled) 0.92f else 0.86f),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
