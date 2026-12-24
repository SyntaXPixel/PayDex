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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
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
import com.example.data.model.GroupItem
import com.example.ui.components.topographicTexture
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OutlineColor
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceContainerHighest
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceWhite
import com.example.ui.viewmodel.PayDexViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectGroupScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val groups by viewModel.customGroups.collectAsStateWithLifecycle()
    var selectedGroupForMembers by remember { mutableStateOf<GroupItem?>(null) }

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
                .padding(bottom = 36.dp)
        ) {
            // Top App Bar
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
                        .background(SurfaceContainerHigh)
                        .testTag("select_group_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = OnSurface
                    )
                }

                Text(
                    text = "Groups",
                    style = MaterialTheme.typography.headlineMedium,
                    color = OnSurface,
                    fontWeight = FontWeight.ExtraBold
                )

                Box(modifier = Modifier.size(42.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Group Cards Stack
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (groups.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(SurfaceContainerHigh)
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "No groups yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(PrimaryPurple)
                                    .clickable { viewModel.openCreateGroupSheet() }
                                    .padding(horizontal = 20.dp, vertical = 10.dp)
                            ) {
                                Text("New Group", color = SurfaceWhite, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    groups.forEachIndexed { index, group ->
                        GroupCardItem(
                            group = group,
                            onClick = { selectedGroupForMembers = group },
                            testTag = "group_card_$index"
                        )
                    }
                }
            }
        }

        // Member Selection Bottom Sheet (Allows checking / unchecking specific group members!)
        selectedGroupForMembers?.let { group ->
            GroupMemberChecklistSheet(
                group = group,
                onDismiss = { selectedGroupForMembers = null },
                onConfirmSplit = { includedMemberIds ->
                    selectedGroupForMembers = null
                    viewModel.selectGroupForSplit(group, includedMemberIds)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupMemberChecklistSheet(
    group: GroupItem,
    onDismiss: () -> Unit,
    onConfirmSplit: (Set<String>) -> Unit
) {
    var selectedIds by remember(group) {
        mutableStateOf(group.members.map { it.id }.toSet())
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Drag handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(44.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(OutlineVariant.copy(alpha = 0.6f))
            )

            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Split with ${group.name}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Uncheck anyone who was not part of this bill",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant
                    )
                }

                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = OnSurfaceVariant)
                }
            }

            // Quick select all / deselect all
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${selectedIds.size} of ${group.members.size} members selected",
                    style = MaterialTheme.typography.labelMedium,
                    color = PrimaryPurple,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = if (selectedIds.size == group.members.size) "Deselect All" else "Select All",
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable {
                        selectedIds = if (selectedIds.size == group.members.size) {
                            emptySet()
                        } else {
                            group.members.map { it.id }.toSet()
                        }
                    }
                )
            }

            // Member list with checkboxes
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(group.members, key = { it.id }) { member ->
                    val isChecked = selectedIds.contains(member.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceContainerHighest)
                            .clickable {
                                val current = selectedIds.toMutableSet()
                                if (isChecked) current.remove(member.id)
                                else current.add(member.id)
                                selectedIds = current
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(PrimaryPurple.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = member.name,
                                    tint = PrimaryPurple,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Column {
                                Text(
                                    text = member.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = OnSurface,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = member.upiId,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnSurfaceVariant
                                )
                            }
                        }

                        // Checkbox
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (isChecked) PrimaryPurple else Color.Transparent)
                                .border(
                                    2.dp,
                                    if (isChecked) PrimaryPurple else OutlineColor.copy(alpha = 0.5f),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isChecked) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Checked",
                                    tint = SurfaceWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Action Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(CircleShape)
                    .background(if (selectedIds.isNotEmpty()) PrimaryPurple else OutlineVariant)
                    .clickable(enabled = selectedIds.isNotEmpty()) {
                        onConfirmSplit(selectedIds)
                    }
                    .testTag("confirm_group_members_split"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (selectedIds.isEmpty()) "Select at least 1 member" else "Split with ${selectedIds.size} Members (+ You)",
                    style = MaterialTheme.typography.titleMedium,
                    color = SurfaceWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun GroupCardItem(
    group: GroupItem,
    onClick: () -> Unit,
    testTag: String
) {
    val bgColor = try {
        Color(android.graphics.Color.parseColor(group.colorHex))
    } catch (_: Exception) {
        Color(0xFF7B5CF5)
    }

    val isGreen = group.colorHex.equals("#6DD400", ignoreCase = true)
    val contentTextColor = if (isGreen) PureBlack else SurfaceWhite

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(165.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(bgColor)
            .topographicTexture(contentTextColor.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(24.dp)
            .testTag(testTag),
        contentAlignment = Alignment.TopStart
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = group.name,
                    style = MaterialTheme.typography.displayMedium,
                    color = contentTextColor,
                    fontWeight = FontWeight.Black
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Stacked Avatars
                Row(verticalAlignment = Alignment.CenterVertically) {
                    group.members.take(4).forEachIndexed { i, member ->
                        Box(
                            modifier = Modifier
                                .offset(x = (-12 * i).dp)
                                .size(40.dp)
                                .clip(CircleShape)
                                .border(2.dp, bgColor, CircleShape)
                                .background(SurfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = member.name,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Member count pill badge
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(contentTextColor.copy(alpha = 0.18f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${group.members.size} Members",
                        style = MaterialTheme.typography.labelMedium,
                        color = contentTextColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
