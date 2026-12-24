package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Replay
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.SplitShareEntity
import com.example.data.model.TransactionEntity
import com.example.ui.components.AnimatedRupeeText
import com.example.ui.components.bentoClickable
import com.example.ui.components.staggeredEntrance
import com.example.ui.components.topographicTexture
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PrimaryPurpleContainer
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SecondaryBlue
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceWhite
import com.example.ui.viewmodel.BentoLedgerType
import com.example.ui.viewmodel.PayDexViewModel
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BentoLedgerScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ledgerType by viewModel.activeBentoLedgerType.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val allSplitShares by viewModel.allSplitShares.collectAsStateWithLifecycle()
    val owedToYou by viewModel.owedToYou.collectAsStateWithLifecycle()
    val youOwe by viewModel.youOwe.collectAsStateWithLifecycle()
    val pendingCount by viewModel.pendingCount.collectAsStateWithLifecycle()
    val settledTotal by viewModel.settledTotal.collectAsStateWithLifecycle()

    val df = DecimalFormat("#,##0")
    val dateFormat = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

    val unsettledSharesOwed = allSplitShares.filter { !it.isCurrentUser && !it.isSettled }
    val unsettledTxsOwed = allTransactions.filter { it.isOwedToUser && !it.isSettled && it.transactionType != "SPLIT" }
    val youOweTxs = allTransactions.filter { !it.isOwedToUser && !it.isSettled && it.transactionType != "SPLIT" }
    val settledShares = allSplitShares.filter { !it.isCurrentUser && it.isSettled }
    val settledTxs = allTransactions.filter { it.isSettled && it.transactionType != "SPLIT" }

    val (heroTitle, heroSubtitle, heroStat, heroColor, heroIcon) = when (ledgerType) {
        BentoLedgerType.OWED_TO_YOU -> Quintuple(
            "Owed",
            "${unsettledSharesOwed.size + unsettledTxsOwed.size} pending",
            "₹${df.format(owedToYou)}",
            PrimaryPurpleContainer,
            Icons.Filled.CurrencyRupee
        )
        BentoLedgerType.YOU_OWE -> Quintuple(
            "Owe",
            "${youOweTxs.size} pending",
            "₹${df.format(youOwe)}",
            AmberOwed,
            Icons.Filled.LocalFireDepartment
        )
        BentoLedgerType.PENDING_DUES -> Quintuple(
            "Due",
            "${unsettledSharesOwed.size + unsettledTxsOwed.size + youOweTxs.size} items",
            "$pendingCount",
            SecondaryBlue,
            Icons.Filled.Nightlight
        )
        BentoLedgerType.SETTLED -> Quintuple(
            "Paid",
            "${settledShares.size + settledTxs.size} items",
            "₹${df.format(settledTotal)}",
            GreenSettled,
            Icons.Filled.CheckCircle
        )
    }

    val isDarkHeroText = ledgerType == BentoLedgerType.YOU_OWE || ledgerType == BentoLedgerType.SETTLED
    val heroTextColor = if (isDarkHeroText) PureBlack else SurfaceWhite

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(
                        onClick = { viewModel.navigateBack() },
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(SurfaceContainer)
                            .testTag("bento_ledger_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = OnSurface
                        )
                    }
                    Text(
                        text = heroTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Quick "+ Record Due" button
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(SurfaceContainerHigh)
                        .clickable {
                            viewModel.openRecordCashScreen()
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("ledger_add_entry_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add",
                            tint = PrimaryPurple,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Add",
                            style = MaterialTheme.typography.labelMedium,
                            color = OnSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Switcher Tabs between the 4 Bento Ledgers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LedgerTabChip(
                    label = "Owed",
                    selected = ledgerType == BentoLedgerType.OWED_TO_YOU,
                    activeColor = PrimaryPurple,
                    onClick = { viewModel.openBentoLedger(BentoLedgerType.OWED_TO_YOU) }
                )
                LedgerTabChip(
                    label = "Owe",
                    selected = ledgerType == BentoLedgerType.YOU_OWE,
                    activeColor = AmberOwed,
                    onClick = { viewModel.openBentoLedger(BentoLedgerType.YOU_OWE) }
                )
                LedgerTabChip(
                    label = "Due ($pendingCount)",
                    selected = ledgerType == BentoLedgerType.PENDING_DUES,
                    activeColor = SecondaryBlue,
                    onClick = { viewModel.openBentoLedger(BentoLedgerType.PENDING_DUES) }
                )
                LedgerTabChip(
                    label = "Paid",
                    selected = ledgerType == BentoLedgerType.SETTLED,
                    activeColor = GreenSettled,
                    onClick = { viewModel.openBentoLedger(BentoLedgerType.SETTLED) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Vibrant Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(heroColor)
                    .topographicTexture(heroTextColor.copy(alpha = 0.12f))
                    .padding(24.dp)
                    .testTag("bento_ledger_hero")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = heroTitle.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
                            color = heroTextColor.copy(alpha = 0.8f),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = heroStat,
                            style = MaterialTheme.typography.displayMedium,
                            color = heroTextColor,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = heroSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = heroTextColor.copy(alpha = 0.85f),
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(heroTextColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = heroIcon,
                            contentDescription = heroTitle,
                            tint = heroTextColor,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Ledger List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (ledgerType) {
                    BentoLedgerType.OWED_TO_YOU -> {
                        if (unsettledSharesOwed.isEmpty() && unsettledTxsOwed.isEmpty()) {
                            item {
                                EmptyLedgerState("Nothing pending")
                            }
                        }
                        if (unsettledSharesOwed.isNotEmpty()) {
                            item {
                                SectionLabel("UNSETTLED SPLIT SHARES (${unsettledSharesOwed.size})")
                            }
                            items(unsettledSharesOwed, key = { "share_${it.id}" }) { share ->
                                val parentTx = allTransactions.find { it.id == share.transactionId }
                                OwedSplitShareCard(
                                    share = share,
                                    parentTitle = parentTx?.title ?: "Split Bill",
                                    onSettle = { viewModel.toggleSplitSettlement(share) },
                                    onNudge = { viewModel.nudgeParticipant(context, share) },
                                    onOpenSplit = { viewModel.openSplitBreakdown(share.transactionId) }
                                )
                            }
                        }
                        if (unsettledTxsOwed.isNotEmpty()) {
                            item {
                                SectionLabel("DIRECT PENDING RECEIVABLES (${unsettledTxsOwed.size})")
                            }
                            items(unsettledTxsOwed, key = { "tx_${it.id}" }) { tx ->
                                ReceivableTransactionCard(
                                    tx = tx,
                                    dateStr = dateFormat.format(Date(tx.timestamp)),
                                    onSettle = { viewModel.toggleTransactionSettled(tx) },
                                    onNudge = {
                                        viewModel.nudgePayeeDirect(context, tx.payeeName, tx.amount)
                                    },
                                    onClick = { viewModel.selectTransactionForDetails(tx.id) }
                                )
                            }
                        }
                    }

                    BentoLedgerType.YOU_OWE -> {
                        if (youOweTxs.isEmpty()) {
                            item {
                                EmptyLedgerState("Nothing owed")
                            }
                        } else {
                            item {
                                SectionLabel("BILLS & SHARES YOU OWE (${youOweTxs.size})")
                            }
                            items(youOweTxs, key = { "owe_${it.id}" }) { tx ->
                                PayableTransactionCard(
                                    tx = tx,
                                    dateStr = dateFormat.format(Date(tx.timestamp)),
                                    onPayUpi = { viewModel.payAndSettleTransaction(context, tx) },
                                    onMarkSettled = { viewModel.toggleTransactionSettled(tx) },
                                    onClick = { viewModel.selectTransactionForDetails(tx.id) }
                                )
                            }
                        }
                    }

                    BentoLedgerType.PENDING_DUES -> {
                        if (unsettledSharesOwed.isEmpty() && unsettledTxsOwed.isEmpty() && youOweTxs.isEmpty()) {
                            item {
                                EmptyLedgerState("All clear")
                            }
                        }
                        if (youOweTxs.isNotEmpty()) {
                            item { SectionLabel("TO PAY (${youOweTxs.size})") }
                            items(youOweTxs, key = { "pend_owe_${it.id}" }) { tx ->
                                PayableTransactionCard(
                                    tx = tx,
                                    dateStr = dateFormat.format(Date(tx.timestamp)),
                                    onPayUpi = { viewModel.payAndSettleTransaction(context, tx) },
                                    onMarkSettled = { viewModel.toggleTransactionSettled(tx) },
                                    onClick = { viewModel.selectTransactionForDetails(tx.id) }
                                )
                            }
                        }
                        if (unsettledSharesOwed.isNotEmpty() || unsettledTxsOwed.isNotEmpty()) {
                            item { SectionLabel("TO COLLECT (${unsettledSharesOwed.size + unsettledTxsOwed.size})") }
                            items(unsettledSharesOwed, key = { "pend_share_${it.id}" }) { share ->
                                val parentTx = allTransactions.find { it.id == share.transactionId }
                                OwedSplitShareCard(
                                    share = share,
                                    parentTitle = parentTx?.title ?: "Split Bill",
                                    onSettle = { viewModel.toggleSplitSettlement(share) },
                                    onNudge = { viewModel.nudgeParticipant(context, share) },
                                    onOpenSplit = { viewModel.openSplitBreakdown(share.transactionId) }
                                )
                            }
                            items(unsettledTxsOwed, key = { "pend_tx_${it.id}" }) { tx ->
                                ReceivableTransactionCard(
                                    tx = tx,
                                    dateStr = dateFormat.format(Date(tx.timestamp)),
                                    onSettle = { viewModel.toggleTransactionSettled(tx) },
                                    onNudge = {
                                        viewModel.nudgePayeeDirect(context, tx.payeeName, tx.amount)
                                    },
                                    onClick = { viewModel.selectTransactionForDetails(tx.id) }
                                )
                            }
                        }
                    }

                    BentoLedgerType.SETTLED -> {
                        if (settledShares.isEmpty() && settledTxs.isEmpty()) {
                            item {
                                EmptyLedgerState("No settled entries")
                            }
                        }
                        if (settledShares.isNotEmpty()) {
                            item { SectionLabel("RECOVERED SPLIT SHARES (${settledShares.size})") }
                            items(settledShares, key = { "set_share_${it.id}" }) { share ->
                                val parentTx = allTransactions.find { it.id == share.transactionId }
                                SettledShareCard(
                                    share = share,
                                    parentTitle = parentTx?.title ?: "Split Bill",
                                    onReopen = { viewModel.toggleSplitSettlement(share) },
                                    onClick = { viewModel.openSplitBreakdown(share.transactionId) }
                                )
                            }
                        }
                        if (settledTxs.isNotEmpty()) {
                            item { SectionLabel("SETTLED TRANSACTIONS (${settledTxs.size})") }
                            items(settledTxs, key = { "set_tx_${it.id}" }) { tx ->
                                SettledTxCard(
                                    tx = tx,
                                    dateStr = dateFormat.format(Date(tx.timestamp)),
                                    onReopen = { viewModel.toggleTransactionSettled(tx) },
                                    onClick = { viewModel.selectTransactionForDetails(tx.id) }
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(60.dp)) }
            }
        }
    }
}

private data class Quintuple<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)

@Composable
private fun LedgerTabChip(
    label: String,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    val isDarkText = activeColor == AmberOwed || activeColor == GreenSettled
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) activeColor else SurfaceContainer)
            .border(
                1.dp,
                if (selected) activeColor else OutlineVariant.copy(alpha = 0.3f),
                CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) (if (isDarkText) PureBlack else SurfaceWhite) else OnSurfaceVariant,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
        color = OnSurfaceVariant,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp, start = 4.dp)
    )
}

@Composable
private fun EmptyLedgerState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SurfaceContainer)
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = OnSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun OwedSplitShareCard(
    share: SplitShareEntity,
    parentTitle: String,
    onSettle: () -> Unit,
    onNudge: () -> Unit,
    onOpenSplit: () -> Unit
) {
    val df = DecimalFormat("#,##0")
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SurfaceContainer)
            .border(1.dp, PrimaryPurple.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenSplit)
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = share.participantName,
                        style = MaterialTheme.typography.titleMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Split: $parentTitle",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnSurfaceVariant
                    )
                }
                Text(
                    text = "+₹${df.format(share.shareAmount)}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PrimaryPurple,
                    fontWeight = FontWeight.Black
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(GreenSettled.copy(alpha = 0.16f))
                        .clickable(onClick = onSettle),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = GreenSettled, modifier = Modifier.size(16.dp))
                        Text("Mark Settled", style = MaterialTheme.typography.labelMedium, color = GreenSettled, fontWeight = FontWeight.Bold)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AmberOwed.copy(alpha = 0.16f))
                        .clickable(onClick = onNudge),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = AmberOwed, modifier = Modifier.size(14.dp))
                        Text("Nudge", style = MaterialTheme.typography.labelMedium, color = AmberOwed, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceivableTransactionCard(
    tx: TransactionEntity,
    dateStr: String,
    onSettle: () -> Unit,
    onNudge: () -> Unit,
    onClick: () -> Unit
) {
    val df = DecimalFormat("#,##0")
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SurfaceContainer)
            .border(1.dp, PrimaryPurple.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tx.payeeName,
                        style = MaterialTheme.typography.titleMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${tx.category} • ${tx.note.ifBlank { dateStr }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnSurfaceVariant
                    )
                }
                Text(
                    text = "+₹${df.format(tx.amount)}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = PrimaryPurple,
                    fontWeight = FontWeight.Black
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(GreenSettled.copy(alpha = 0.16f))
                        .clickable(onClick = onSettle),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = GreenSettled, modifier = Modifier.size(16.dp))
                        Text("Mark Settled", style = MaterialTheme.typography.labelMedium, color = GreenSettled, fontWeight = FontWeight.Bold)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AmberOwed.copy(alpha = 0.16f))
                        .clickable(onClick = onNudge),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = AmberOwed, modifier = Modifier.size(14.dp))
                        Text("Send Reminder", style = MaterialTheme.typography.labelMedium, color = AmberOwed, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PayableTransactionCard(
    tx: TransactionEntity,
    dateStr: String,
    onPayUpi: () -> Unit,
    onMarkSettled: () -> Unit,
    onClick: () -> Unit
) {
    val df = DecimalFormat("#,##0")
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SurfaceContainer)
            .border(1.dp, AmberOwed.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tx.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "To ${tx.payeeName} (${tx.payeeUpiId}) • $dateStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnSurfaceVariant
                    )
                }
                Text(
                    text = "-₹${df.format(tx.amount)}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = AmberOwed,
                    fontWeight = FontWeight.Black
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AmberOwed)
                        .clickable(onClick = onPayUpi),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Payment, contentDescription = null, tint = PureBlack, modifier = Modifier.size(16.dp))
                        Text("Pay via UPI & Settle", style = MaterialTheme.typography.labelMedium, color = PureBlack, fontWeight = FontWeight.Black)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(0.8f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(SurfaceContainerHigh)
                        .clickable(onClick = onMarkSettled),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Mark Paid", style = MaterialTheme.typography.labelMedium, color = OnSurface, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SettledShareCard(
    share: SplitShareEntity,
    parentTitle: String,
    onReopen: () -> Unit,
    onClick: () -> Unit
) {
    val df = DecimalFormat("#,##0")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceContainer)
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(share.participantName, style = MaterialTheme.typography.titleMedium, color = OnSurface, fontWeight = FontWeight.Bold)
            Text("Recovered from $parentTitle", style = MaterialTheme.typography.labelSmall, color = GreenSettled)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("₹${df.format(share.shareAmount)}", style = MaterialTheme.typography.titleLarge, color = GreenSettled, fontWeight = FontWeight.Black)
            IconButton(
                onClick = onReopen,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(SurfaceContainerHigh)
            ) {
                Icon(Icons.Filled.Replay, contentDescription = "Reopen", tint = OnSurfaceVariant, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun SettledTxCard(
    tx: TransactionEntity,
    dateStr: String,
    onReopen: () -> Unit,
    onClick: () -> Unit
) {
    val df = DecimalFormat("#,##0")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SurfaceContainer)
            .clickable(onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(tx.title, style = MaterialTheme.typography.titleMedium, color = OnSurface, fontWeight = FontWeight.Bold)
            Text("${tx.payeeName} • ${tx.paymentApp} • $dateStr", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("₹${df.format(tx.amount)}", style = MaterialTheme.typography.titleLarge, color = GreenSettled, fontWeight = FontWeight.Black)
            IconButton(
                onClick = onReopen,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(SurfaceContainerHigh)
            ) {
                Icon(Icons.Filled.Replay, contentDescription = "Reopen as Pending", tint = OnSurfaceVariant, modifier = Modifier.size(16.dp))
            }
        }
    }
}
