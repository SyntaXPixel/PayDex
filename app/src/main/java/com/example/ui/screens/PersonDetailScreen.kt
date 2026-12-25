package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.components.topographicTexture
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.ErrorColor
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SecondaryBlue
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceWhite
import com.example.ui.viewmodel.PayDexViewModel
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonDetailScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val contact by viewModel.selectedContact.collectAsStateWithLifecycle()
    val balances by viewModel.contactBalances.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val allShares by viewModel.allSplitShares.collectAsStateWithLifecycle()
    var showDeleteContactConfirm by remember { mutableStateOf(false) }

    val df = DecimalFormat("#,##0")
    val dateFormat = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

    val c = contact
    if (c == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(PureBlack)
                .statusBarsPadding()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Contact not found", style = MaterialTheme.typography.titleLarge, color = OnSurface, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(PrimaryPurple)
                        .clickable { viewModel.navigateBack() }
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Text("Go Back", color = SurfaceWhite, fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }
    val summary = balances[c.id]
    val netBalance = summary?.netBalance ?: 0.0

    val personShares = allShares.filter {
        !it.isCurrentUser &&
            (it.participantId == c.id || it.participantName.equals(c.name, ignoreCase = true))
    }

    val personTransactions = allTransactions.filter { tx ->
        tx.payeeName.equals(c.name, ignoreCase = true) ||
            tx.payeeUpiId.equals(c.upiId, ignoreCase = true) ||
            tx.payeeName.split(",").any { it.trim().equals(c.name, ignoreCase = true) }
    }

    val accentColor = try {
        Color(android.graphics.Color.parseColor(c.colorHex))
    } catch (_: Exception) {
        PrimaryPurple
    }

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
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(SurfaceContainer)
                        .testTag("person_detail_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = OnSurface)
                }

                Text(
                    text = c.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = OnSurface,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = { viewModel.openAddIndividualSheet(c) },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SurfaceContainer)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit Contact", tint = PrimaryPurple, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = { showDeleteContactConfirm = true },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SurfaceContainer)
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete Contact", tint = ErrorColor, modifier = Modifier.size(20.dp))
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Profile & Net Balance Card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(SurfaceContainer)
                            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                            .topographicTexture(Color.White.copy(alpha = 0.04f))
                            .padding(22.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(58.dp)
                                            .clip(CircleShape)
                                            .background(accentColor.copy(alpha = 0.25f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Person,
                                            contentDescription = c.name,
                                            tint = accentColor,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }

                                    Column {
                                        Text(
                                            text = c.name,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = OnSurface,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (c.phone.isNotBlank()) {
                                            Text(
                                                text = c.phone,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = OnSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                // Net Balance Pill
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = when {
                                            netBalance > 0.01 -> "Owes you"
                                            netBalance < -0.01 -> "You owe"
                                            else -> "Balance"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OnSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (abs(netBalance) < 0.01) "Settled" else "₹${df.format(abs(netBalance))}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = when {
                                            netBalance > 0.01 -> SoftSageText
                                            netBalance < -0.01 -> AmberOwed
                                            else -> OnSurfaceVariant
                                        },
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }

                            // Action Buttons: Pay, Split, Settle, Nudge
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ActionPillButton(
                                    label = "Pay",
                                    icon = Icons.Filled.Payment,
                                    bgColor = PrimaryPurple,
                                    contentColor = SurfaceWhite,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        val suggested = if (netBalance < -0.01) abs(netBalance).toInt().toString() else ""
                                        viewModel.initiatePayToContact(c, suggested)
                                    }
                                )
                                ActionPillButton(
                                    label = "Split",
                                    icon = Icons.AutoMirrored.Filled.CallSplit,
                                    bgColor = SecondaryBlue,
                                    contentColor = SurfaceWhite,
                                    modifier = Modifier.weight(1f),
                                    onClick = { viewModel.initiateSplitWithContact(c) }
                                )
                                if (abs(netBalance) >= 0.01) {
                                    ActionPillButton(
                                        label = "Settle",
                                        icon = Icons.Filled.DoneAll,
                                        bgColor = GreenSettled,
                                        contentColor = PureBlack,
                                        modifier = Modifier.weight(1f),
                                        onClick = { viewModel.settleAllWithContact(c) }
                                    )
                                }
                                if (netBalance > 0.01) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(AmberOwed)
                                            .clickable { viewModel.nudgeContact(context, c, netBalance) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Nudge",
                                            tint = PureBlack,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Split Shares Section
                if (personShares.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, start = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.CallSplit,
                                contentDescription = null,
                                tint = OnSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Splits",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(SurfaceContainerHigh)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${personShares.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    items(personShares, key = { "ps_${it.id}" }) { share ->
                        val parentTx = allTransactions.find { it.id == share.transactionId }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(SurfaceContainer)
                                .clickable { viewModel.openSplitBreakdown(share.transactionId) }
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = parentTx?.title ?: "Split",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OnSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (share.isSettled) "Settled" else "Pending",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (share.isSettled) SoftSageText else AmberOwed
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "₹${df.format(share.shareAmount)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (share.isSettled) SoftSageText else PrimaryPurple,
                                    fontWeight = FontWeight.Black
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (share.isSettled) SurfaceContainerHigh else GreenSettled)
                                        .clickable { viewModel.toggleSplitSettlement(share) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (share.isSettled) "Undo" else "Settle",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (share.isSettled) OnSurfaceVariant else PureBlack,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Direct Transactions Section
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, start = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.History,
                            contentDescription = null,
                            tint = OnSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Activity",
                            style = MaterialTheme.typography.titleMedium,
                            color = OnSurface,
                            fontWeight = FontWeight.Bold
                        )
                        if (personTransactions.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(SurfaceContainerHigh)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${personTransactions.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (personTransactions.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(SurfaceContainer)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No entries yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OnSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(personTransactions, key = { "ptx_${it.id}" }) { tx ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(SurfaceContainer)
                                .clickable { viewModel.selectTransactionForDetails(tx.id) }
                                .padding(16.dp),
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
                                    text = "${tx.category} • ${tx.paymentApp} • ${dateFormat.format(Date(tx.timestamp))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnSurfaceVariant
                                )
                                if (tx.note.isNotBlank()) {
                                    Text(
                                        text = "\"${tx.note}\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OnSurfaceVariant.copy(alpha = 0.8f),
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "₹${df.format(tx.amount)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = when {
                                        tx.isSettled -> SoftSageText
                                        tx.isOwedToUser -> PrimaryPurple
                                        else -> AmberOwed
                                    },
                                    fontWeight = FontWeight.Black
                                )
                                if (!tx.isSettled) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .clip(CircleShape)
                                            .background(GreenSettled)
                                            .clickable { viewModel.toggleTransactionSettled(tx) }
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, tint = PureBlack, modifier = Modifier.size(12.dp))
                                            Text("Settle", style = MaterialTheme.typography.labelSmall, color = PureBlack, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(60.dp)) }
            }
        }

        if (showDeleteContactConfirm) {
            ModalBottomSheet(
                onDismissRequest = { showDeleteContactConfirm = false },
                sheetState = rememberModalBottomSheetState(),
                containerColor = SurfaceDark,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Text(
                        text = "Remove ${c.name}?",
                        style = MaterialTheme.typography.headlineMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, OutlineVariant, RoundedCornerShape(16.dp))
                                .clickable { showDeleteContactConfirm = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Cancel", style = MaterialTheme.typography.titleMedium, color = OnSurface, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(ErrorContainer)
                                .clickable {
                                    showDeleteContactConfirm = false
                                    viewModel.deleteContact(c.id)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Delete", style = MaterialTheme.typography.titleMedium, color = SurfaceWhite, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionPillButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bgColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(14.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
