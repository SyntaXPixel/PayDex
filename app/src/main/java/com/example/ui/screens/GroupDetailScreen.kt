package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.History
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.getCategoryIcon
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
fun GroupDetailScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val group by viewModel.selectedGroup.collectAsStateWithLifecycle()
    val allContacts by viewModel.customContacts.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val allShares by viewModel.allSplitShares.collectAsStateWithLifecycle()

    val g = group
    if (g == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(PureBlack)
                .statusBarsPadding()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Group not found",
                    style = MaterialTheme.typography.titleLarge,
                    color = OnSurface,
                    fontWeight = FontWeight.Bold
                )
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

    val df = remember { DecimalFormat("#,##0") }
    val dateFormat = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }

    var showManageMembersSheet by remember { mutableStateOf(false) }
    var showDeleteGroupConfirm by remember { mutableStateOf(false) }
    var showAllActivity by rememberSaveable(g.id) { mutableStateOf(false) }

    val groupTransactions = remember(allTransactions, g.id, g.name) {
        allTransactions
            .filter { tx ->
                tx.groupId == g.id ||
                    (tx.groupId == null && tx.title.contains(g.name, ignoreCase = true))
            }
            .sortedByDescending { it.timestamp }
    }
    val groupTxIds = remember(groupTransactions) { groupTransactions.map { it.id }.toSet() }
    val groupSpendTotal = remember(groupTransactions) { groupTransactions.sumOf { it.amount } }

    val unsettledMemberShares = remember(allShares, groupTxIds) {
        allShares.filter { s ->
            !s.isCurrentUser && !s.isSettled && groupTxIds.contains(s.transactionId)
        }
    }
    val totalOwedToYou = remember(unsettledMemberShares) {
        unsettledMemberShares.sumOf { it.shareAmount }
    }
    val totalYouOwe = remember(groupTransactions) {
        groupTransactions
            .filter { !it.isSettled && !it.isOwedToUser && it.transactionType != "SPLIT" }
            .sumOf { it.amount }
    }

    val visibleTransactions = if (showAllActivity) groupTransactions else groupTransactions.take(4)

    val bgColor = remember(g.colorHex) {
        try {
            Color(android.graphics.Color.parseColor(g.colorHex))
        } catch (_: Exception) {
            PrimaryPurple
        }
    }
    val isLightBg = remember(g.colorHex) {
        g.colorHex.equals("#6DD400", ignoreCase = true) ||
            g.colorHex.equals("#6CD404", ignoreCase = true) ||
            g.colorHex.equals("#F5A623", ignoreCase = true)
    }
    val heroTextColor = if (isLightBg) PureBlack else SurfaceWhite
    val heroSubtleColor = heroTextColor.copy(alpha = 0.78f)
    val heroPillBg = heroTextColor.copy(alpha = 0.16f)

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
            // Top Bar (48dp tonal Back, Group Name, Edit & Delete icon buttons)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(SurfaceContainer)
                        .testTag("group_detail_back")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = OnSurface
                    )
                }

                Text(
                    text = g.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = OnSurface,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = { showManageMembersSheet = true },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(SurfaceContainer)
                        .testTag("manage_group_members_btn")
                ) {
                    Icon(
                        Icons.Filled.GroupAdd,
                        contentDescription = "Manage Members",
                        tint = PrimaryPurple,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = { showDeleteGroupConfirm = true },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(SurfaceContainer)
                ) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete Group",
                        tint = ErrorColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 56.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Compact Group Balance Summary Hero Card
                item(key = "group_hero") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(bgColor)
                            .topographicTexture(heroTextColor.copy(alpha = 0.10f))
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "₹${df.format(groupSpendTotal)}",
                                        style = MaterialTheme.typography.displaySmall,
                                        color = heroTextColor,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = "Total spent",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = heroSubtleColor,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(heroPillBg)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Group,
                                        contentDescription = null,
                                        tint = heroTextColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${g.members.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = heroTextColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Compact balance breakdown strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(heroPillBg)
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Owed to you",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = heroSubtleColor,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "₹${df.format(totalOwedToYou)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = heroTextColor,
                                        fontWeight = FontWeight.Black
                                    )
                                }

                                if (totalYouOwe > 0.01) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(heroPillBg)
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "You owe",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = heroSubtleColor,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "₹${df.format(totalYouOwe)}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = heroTextColor,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }

                            // Icon-first Quick Split & Settle Pills
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(CircleShape)
                                        .background(PureBlack)
                                        .clickable { viewModel.selectGroupForSplit(g) }
                                        .testTag("group_detail_start_split"),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.CallSplit,
                                        contentDescription = null,
                                        tint = SurfaceWhite,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = "Split",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SurfaceWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                val canSettle = unsettledMemberShares.isNotEmpty()
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(CircleShape)
                                        .background(heroPillBg)
                                        .then(
                                            if (canSettle) {
                                                Modifier.clickable {
                                                    unsettledMemberShares.forEach { share ->
                                                        viewModel.toggleSplitSettlement(share)
                                                    }
                                                }
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (canSettle) Icons.Filled.DoneAll else Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = heroTextColor,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = if (canSettle) "Settle" else "Settled",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = heroTextColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Activity Section (last 4 by default + View all / Show less toggle)
                item(key = "activity_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.History,
                                contentDescription = null,
                                tint = OnSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Activity",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnSurface,
                                fontWeight = FontWeight.Bold
                            )
                            if (groupTransactions.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(SurfaceContainerHigh)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${groupTransactions.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OnSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (groupTransactions.size > 4) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(SurfaceContainer)
                                    .clickable { showAllActivity = !showAllActivity }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (showAllActivity) "Show less" else "View all",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PrimaryPurple,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = if (showAllActivity) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null,
                                    tint = PrimaryPurple,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (groupTransactions.isEmpty()) {
                    item(key = "activity_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(SurfaceContainer)
                                .padding(22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No activity yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OnSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(visibleTransactions, key = { "gtx_${it.id}" }) { tx ->
                        val catIcon = getCategoryIcon(tx.category)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(SurfaceContainer)
                                .clickable { viewModel.selectTransactionForDetails(tx.id) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(SurfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = catIcon,
                                        contentDescription = tx.category,
                                        tint = PrimaryPurple,
                                        modifier = Modifier.size(20.dp)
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
                                        text = "${tx.category} • ${dateFormat.format(Date(tx.timestamp))}",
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
                                color = SurfaceWhite,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                // Members Section (directly under Activity)
                item(key = "members_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.Group,
                                contentDescription = null,
                                tint = OnSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Members",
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
                                    text = "${g.members.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SurfaceContainer)
                                .clickable { showManageMembersSheet = true }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Filled.GroupAdd,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelMedium,
                                color = PrimaryPurple,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (g.members.isEmpty()) {
                    item(key = "members_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(SurfaceContainer)
                                .padding(22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No members yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OnSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(g.members, key = { "gm_${it.id}" }) { member ->
                        val memberAccent = try {
                            Color(android.graphics.Color.parseColor(member.colorHex))
                        } catch (_: Exception) {
                            PrimaryPurple
                        }
                        val memberUnsettledShares = unsettledMemberShares.filter {
                            it.participantId == member.id ||
                                it.participantName.equals(member.name, ignoreCase = true)
                        }
                        val memberOwedToYou = memberUnsettledShares.sumOf { it.shareAmount }
                        val memberYouOwe = groupTransactions
                            .filter {
                                !it.isSettled &&
                                    !it.isOwedToUser &&
                                    it.transactionType != "SPLIT" &&
                                    it.payeeName.equals(member.name, ignoreCase = true)
                            }
                            .sumOf { it.amount }
                        val netMemberBalance = memberOwedToYou - memberYouOwe

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(SurfaceContainer)
                                .clickable { viewModel.openPersonDetail(member) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(memberAccent.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = member.name,
                                        tint = memberAccent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = OnSurface,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = when {
                                            netMemberBalance > 0.01 -> "+₹${df.format(netMemberBalance)}"
                                            netMemberBalance < -0.01 -> "-₹${df.format(abs(netMemberBalance))}"
                                            else -> "Settled"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = when {
                                            netMemberBalance > 0.01 -> SoftSageText
                                            netMemberBalance < -0.01 -> AmberOwed
                                            else -> OnSurfaceVariant
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (memberOwedToYou > 0.01) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(AmberOwed)
                                            .clickable {
                                                viewModel.nudgeContact(context, member, memberOwedToYou)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Nudge ${member.name}",
                                            tint = PureBlack,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(GreenSettled)
                                            .clickable {
                                                memberUnsettledShares.forEach { share ->
                                                    viewModel.toggleSplitSettlement(share)
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = "Settle ${member.name}",
                                            tint = PureBlack,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else if (netMemberBalance < -0.01) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(AmberOwed)
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "You owe",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureBlack,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(SurfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "Settled",
                                        tint = SoftSageText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Manage Members Modal Sheet (Name-first, no raw UPI IDs)
        if (showManageMembersSheet) {
            var selectedIds by remember(g.members) {
                mutableStateOf(g.members.map { it.id }.toSet())
            }

            ModalBottomSheet(
                onDismissRequest = { showManageMembersSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = SurfaceDark,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                        .navigationBarsPadding()
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Members",
                        style = MaterialTheme.typography.headlineSmall,
                        color = OnSurface,
                        fontWeight = FontWeight.Bold
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(allContacts, key = { it.id }) { contact ->
                            val isSelected = selectedIds.contains(contact.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) PrimaryPurple.copy(alpha = 0.16f) else SurfaceContainer)
                                    .border(
                                        1.dp,
                                        if (isSelected) PrimaryPurple else OutlineVariant.copy(alpha = 0.2f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        selectedIds = if (isSelected) selectedIds - contact.id else selectedIds + contact.id
                                    }
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(SurfaceContainerHigh),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.Person,
                                            contentDescription = null,
                                            tint = if (isSelected) PrimaryPurple else OnSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        contact.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = OnSurface,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                if (isSelected) {
                                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = PrimaryPurple)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(CircleShape)
                            .background(if (selectedIds.isNotEmpty()) PrimaryPurple else OutlineVariant)
                            .clickable(enabled = selectedIds.isNotEmpty()) {
                                viewModel.updateGroupMembers(g.id, selectedIds.toList())
                                showManageMembersSheet = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (selectedIds.isEmpty()) "Select a member" else "Save (${selectedIds.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = SurfaceWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (showDeleteGroupConfirm) {
            ModalBottomSheet(
                onDismissRequest = { showDeleteGroupConfirm = false },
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
                        text = "Delete ${g.name}?",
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
                                .clickable { showDeleteGroupConfirm = false },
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
                                    showDeleteGroupConfirm = false
                                    viewModel.deleteGroup(g.id)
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
