package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.SplitShareEntity
import com.example.ui.components.topographicTexture
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OutlineColor
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SecondaryBlue
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceWhite
import com.example.ui.viewmodel.PayDexViewModel
import java.text.DecimalFormat

@Composable
fun SplitBreakdownScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shares by viewModel.selectedSplitShares.collectAsStateWithLifecycle()
    val selectedTx by viewModel.selectedTransaction.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val df = DecimalFormat("#,##0")

    val parentTxId = shares.firstOrNull()?.transactionId ?: selectedTx?.id
    val parentTx = allTransactions.find { it.id == parentTxId }
    val totalAmount = shares.sumOf { it.shareAmount }
    val recoveredAmount = shares.filter { it.isSettled }.sumOf { it.shareAmount }
    val pendingAmount = (totalAmount - recoveredAmount).coerceAtLeast(0.0)

    val progress = if (totalAmount > 0) (recoveredAmount / totalAmount).toFloat().coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "recovery_progress")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 48.dp)
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = { viewModel.navigateBack() },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(SurfaceContainer)
                            .testTag("split_breakdown_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = PrimaryPurple
                        )
                    }

                    Text(
                        text = "Split",
                        style = MaterialTheme.typography.headlineMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                IconButton(
                    onClick = { viewModel.openNotificationsSheet() },
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Notifications,
                        contentDescription = "Notifications",
                        tint = OnSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hero Card: Split Summary in Amber `#F5A623`
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(AmberOwed)
                    .topographicTexture(Color.Black.copy(alpha = 0.08f))
                    .padding(24.dp)
                    .testTag("split_summary_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column {
                        Text(
                            text = if (parentTx != null) parentTx.payeeName else "Total",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureBlack.copy(alpha = 0.78f),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "₹${df.format(totalAmount)}",
                            style = MaterialTheme.typography.displayMedium,
                            color = PureBlack,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Recovered",
                                tint = PureBlack,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Recovered: ₹${df.format(recoveredAmount)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureBlack,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.HourglassTop,
                                contentDescription = "Pending",
                                tint = PureBlack.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Pending: ₹${df.format(pendingAmount)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureBlack.copy(alpha = 0.85f),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Progress Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(CircleShape)
                            .background(PureBlack.copy(alpha = 0.18f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress)
                                .height(12.dp)
                                .clip(CircleShape)
                                .background(PureBlack)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Participant Breakdown List
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (shares.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(SurfaceContainer)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No shares yet",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnSurfaceVariant
                        )
                    }
                } else {
                    shares.forEach { share ->
                        ParticipantBreakdownItem(
                            share = share,
                            onToggleSettled = { viewModel.toggleSplitSettlement(share) },
                            onNudge = { viewModel.nudgeParticipant(context, share) }
                        )
                    }
                }
            }

            // Settle All Remaining Button if any non-user share is unsettled
            if (parentTxId != null && shares.any { !it.isCurrentUser && !it.isSettled }) {
                Spacer(modifier = Modifier.height(20.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(CircleShape)
                        .background(GreenSettled)
                        .clickable {
                            viewModel.settleAllSharesForTransaction(parentTxId)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.DoneAll, contentDescription = null, tint = PureBlack, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Settle All",
                            style = MaterialTheme.typography.titleSmall,
                            color = PureBlack,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ParticipantBreakdownItem(
    share: SplitShareEntity,
    onToggleSettled: () -> Unit,
    onNudge: () -> Unit
) {
    val df = DecimalFormat("#,##0")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SurfaceContainer)
            .then(
                if (!share.isCurrentUser) Modifier.clickable(onClick = onToggleSettled) else Modifier
            )
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(SurfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                if (share.isCurrentUser) {
                    Icon(
                        imageVector = Icons.Filled.PersonPin,
                        contentDescription = "You",
                        tint = PrimaryPurple,
                        modifier = Modifier.size(28.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = share.participantName,
                        tint = if (share.id % 2L == 0L) PrimaryPurple else SecondaryBlue,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Column {
                Text(
                    text = share.participantName,
                    style = MaterialTheme.typography.titleMedium,
                    color = SurfaceWhite,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when {
                        share.isCurrentUser -> "₹${df.format(share.shareAmount)} • Your share"
                        share.isSettled -> "₹${df.format(share.shareAmount)} • Settled"
                        else -> "₹${df.format(share.shareAmount)} • Tap to settle"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (share.isSettled) GreenSettled else OnSurfaceVariant,
                    fontWeight = if (share.isSettled) FontWeight.Bold else FontWeight.Medium
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Nudge Button for pending participants
            if (!share.isSettled && !share.isCurrentUser) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(AmberOwed.copy(alpha = 0.15f))
                        .clickable(onClick = onNudge)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Nudge",
                            tint = AmberOwed,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Nudge",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberOwed,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Settlement Status Indicator
            if (share.isSettled) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(GreenSettled),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Settled",
                        tint = SurfaceWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .border(2.dp, OutlineColor.copy(alpha = 0.5f), CircleShape)
                )
            }
        }
    }
}
