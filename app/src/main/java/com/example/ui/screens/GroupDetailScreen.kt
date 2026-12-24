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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GroupAdd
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.ui.components.topographicTexture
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupDetailScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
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
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Group not found", style = MaterialTheme.typography.titleLarge, color = OnSurface, fontWeight = FontWeight.Bold)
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
    val df = DecimalFormat("#,##0")
    val dateFormat = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

    var showManageMembersSheet by remember { mutableStateOf(false) }
    var showDeleteGroupConfirm by remember { mutableStateOf(false) }

    val groupTransactions = allTransactions.filter { tx ->
        tx.groupId == g.id ||
            (tx.groupId == null && tx.title.contains(g.name, ignoreCase = true))
    }
    val groupTxIds = groupTransactions.map { it.id }.toSet()

    val groupSpendTotal = groupTransactions.sumOf { it.amount }
    val unsettledMemberShares = allShares.filter { s ->
        !s.isCurrentUser && !s.isSettled && groupTxIds.contains(s.transactionId)
    }

    val bgColor = try {
        Color(android.graphics.Color.parseColor(g.colorHex))
    } catch (_: Exception) {
        PrimaryPurple
    }
    val isGreen = g.colorHex.equals("#6DD400", ignoreCase = true)
    val heroTextColor = if (isGreen) PureBlack else SurfaceWhite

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
                        .testTag("group_detail_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = OnSurface)
                }

                Text(
                    text = g.name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = OnSurface,
                    fontWeight = FontWeight.Bold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = { showManageMembersSheet = true },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SurfaceContainer)
                            .testTag("manage_group_members_btn")
                    ) {
                        Icon(Icons.Filled.GroupAdd, contentDescription = "Manage Members", tint = PrimaryPurple, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = { showDeleteGroupConfirm = true },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SurfaceContainer)
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete Group", tint = ErrorColor, modifier = Modifier.size(20.dp))
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Group Card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(bgColor)
                            .topographicTexture(heroTextColor.copy(alpha = 0.12f))
                            .padding(24.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column {
                                    Text(
                                        text = "GROUP LEDGER • ${g.members.size} MEMBERS",
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
                                        color = heroTextColor.copy(alpha = 0.8f),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "₹${df.format(groupSpendTotal)}",
                                        style = MaterialTheme.typography.displayMedium,
                                        color = heroTextColor,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = "${unsettledMemberShares.size} pending member recoveries",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = heroTextColor.copy(alpha = 0.85f)
                                    )
                                }
                            }

                            // Primary CTA: Start Split with Group
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(CircleShape)
                                    .background(PureBlack)
                                    .clickable { viewModel.selectGroupForSplit(g) }
                                    .testTag("group_detail_start_split"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.CallSplit, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Split",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SurfaceWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Group Members Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MEMBERS (${g.members.size})",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
                            color = OnSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "+ Add / Remove",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimaryPurple,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { showManageMembersSheet = true }
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        g.members.forEach { member ->
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(SurfaceContainer)
                                    .clickable { viewModel.openPersonDetail(member) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(SurfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = member.name,
                                        tint = PrimaryPurple,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Text(
                                    text = member.name.substringBefore(" "),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OnSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Unsettled Group Member Shares
                if (unsettledMemberShares.isNotEmpty()) {
                    item {
                        Text(
                            text = "PENDING RECOVERIES (${unsettledMemberShares.size})",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
                            color = OnSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    items(unsettledMemberShares, key = { "gs_${it.id}" }) { share ->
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
                            Column {
                                Text(share.participantName, style = MaterialTheme.typography.titleMedium, color = OnSurface, fontWeight = FontWeight.Bold)
                                Text("Owes ₹${df.format(share.shareAmount)}", style = MaterialTheme.typography.labelSmall, color = PrimaryPurple)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(GreenSettled)
                                    .clickable { viewModel.toggleSplitSettlement(share) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Mark Settled", style = MaterialTheme.typography.labelSmall, color = PureBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Group Expenses History
                item {
                    Text(
                        text = "Activity",
                        style = MaterialTheme.typography.titleMedium,
                        color = OnSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                if (groupTransactions.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(SurfaceContainer)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No entries yet", style = MaterialTheme.typography.bodyMedium, color = OnSurfaceVariant)
                        }
                    }
                } else {
                    items(groupTransactions, key = { "gtx_${it.id}" }) { tx ->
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
                            Text(tx.title, style = MaterialTheme.typography.titleMedium, color = OnSurface, fontWeight = FontWeight.Bold)
                            Text("${tx.payeeName} • ${dateFormat.format(Date(tx.timestamp))}", style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
                        }
                        Text(
                            text = "₹${df.format(tx.amount)}",
                            style = MaterialTheme.typography.titleLarge,
                            color = SurfaceWhite,
                            fontWeight = FontWeight.Black
                        )
                    }
                    }
                }

                item { Spacer(modifier = Modifier.height(60.dp)) }
            }
        }

        // Manage Members Modal Sheet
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
                        text = "Manage ${g.name} Members",
                        style = MaterialTheme.typography.headlineMedium,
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
                                    .border(1.dp, if (isSelected) PrimaryPurple else OutlineVariant.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedIds = if (isSelected) selectedIds - contact.id else selectedIds + contact.id
                                    }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(contact.name, style = MaterialTheme.typography.bodyLarge, color = OnSurface, fontWeight = FontWeight.Bold)
                                    Text(contact.upiId, style = MaterialTheme.typography.labelSmall, color = OnSurfaceVariant)
                                }
                                if (isSelected) {
                                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = PrimaryPurple)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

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
                            text = if (selectedIds.isEmpty()) "Select at least 1 member" else "Save Group Members (${selectedIds.size})",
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
