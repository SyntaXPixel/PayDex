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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.GroupItem
import com.example.ui.components.FloatingNavPill
import com.example.ui.components.FloatingScanQrButton
import com.example.ui.components.NavDestination
import com.example.ui.components.PulsingDot
import com.example.ui.components.ThemedProfileAvatar
import com.example.ui.components.bentoClickable
import com.example.ui.components.staggeredEntrance
import com.example.ui.components.topographicTexture
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SecondaryBlue
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceContainerLow
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.LocalAmoledMode
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.amoledCanvas
import com.example.ui.theme.amoledSurface
import com.example.ui.viewmodel.PayDexViewModel
import com.example.ui.viewmodel.ScreenState

@Composable
fun GroupsScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val groups by viewModel.filteredGroups.collectAsStateWithLifecycle()
    val searchQuery by viewModel.groupSearchQuery.collectAsStateWithLifecycle()
    val pendingCount by viewModel.pendingCount.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(amoledCanvas())
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Groups",
                        style = MaterialTheme.typography.headlineLarge,
                        color = OnSurface,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(PrimaryPurple.copy(alpha = 0.2f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${groups.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryPurple,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val amoled = LocalAmoledMode.current
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(amoledSurface(SurfaceContainer))
                            .then(if (amoled) Modifier.border(1.dp, OutlineVariant.copy(alpha = 0.7f), CircleShape) else Modifier)
                            .bentoClickable(scaleDown = 0.92f) { viewModel.openSettingsSheet() },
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
                            .then(if (amoled) Modifier.border(1.dp, OutlineVariant.copy(alpha = 0.7f), CircleShape) else Modifier)
                            .bentoClickable(scaleDown = 0.92f) { viewModel.openNotificationsSheet() },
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

                    ThemedProfileAvatar(onClick = { viewModel.openProfileSheet() })
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Search Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(SurfaceContainerLow)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search",
                    tint = OnSurfaceVariant
                )
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.groupSearchQuery.value = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface),
                    cursorBrush = SolidColor(PrimaryPurple),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("groups_search_input"),
                    decorationBox = { innerTextField ->
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search",
                                style = MaterialTheme.typography.bodyLarge,
                                color = OnSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                        innerTextField()
                    }
                )
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { viewModel.groupSearchQuery.value = "" },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear", tint = OnSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Summary Bento Card (only shown when groups exist)
            if (groups.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(1)
                        .clip(RoundedCornerShape(20.dp))
                        .background(SecondaryBlue)
                        .topographicTexture(Color.White.copy(alpha = 0.12f))
                        .bentoClickable(scaleDown = 0.97f) { viewModel.openSplitBreakdown() }
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${groups.size} Active",
                                style = MaterialTheme.typography.titleLarge,
                                color = SurfaceWhite,
                                fontWeight = FontWeight.Black
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SurfaceWhite)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Splits",
                                style = MaterialTheme.typography.labelMedium,
                                color = PureBlack,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Group Cards List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (groups.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(SurfaceContainerLow)
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (searchQuery.isNotBlank()) "No matches" else "No groups yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OnSurfaceVariant
                                )
                                if (searchQuery.isBlank()) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(PrimaryPurple)
                                            .bentoClickable { viewModel.openCreateGroupSheet() }
                                            .padding(horizontal = 18.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "New", tint = SurfaceWhite, modifier = Modifier.size(18.dp))
                                        Text("New", style = MaterialTheme.typography.labelLarge, color = SurfaceWhite)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(groups, key = { it.id }) { group ->
                        GroupManagementCard(
                            group = group,
                            onOpenDetail = { viewModel.openGroupDetail(group) },
                            onStartSplit = { viewModel.selectGroupForSplit(group) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(140.dp))
                }
            }
        }

        // New Group FAB (only when groups exist or searching; empty card has centered CTA)
        if (groups.isNotEmpty() || searchQuery.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(bottom = 86.dp, start = 20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .shadow(elevation = 12.dp, shape = CircleShape, spotColor = PrimaryPurple)
                        .clip(CircleShape)
                        .background(PrimaryPurple)
                        .bentoClickable(scaleDown = 0.93f) { viewModel.openCreateGroupSheet() }
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                        .testTag("create_group_fab"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "New",
                            tint = SurfaceWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "New",
                            style = MaterialTheme.typography.titleSmall,
                            color = SurfaceWhite,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Floating Scan QR Button (Above nav on right side)
        FloatingScanQrButton(
            onClick = { viewModel.navigateTo(ScreenState.SCANNER) },
            modifier = Modifier.align(Alignment.BottomEnd)
        )

        // Floating Nav Pill (Groups Active)
        FloatingNavPill(
            currentDestination = NavDestination.GROUPS,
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
private fun GroupManagementCard(
    group: GroupItem,
    onOpenDetail: () -> Unit,
    onStartSplit: () -> Unit
) {
    val bgColor = try {
        Color(android.graphics.Color.parseColor(group.colorHex))
    } catch (_: Exception) {
        PrimaryPurple
    }

    val isGreen = group.colorHex.equals("#6DD400", ignoreCase = true)
    val contentTextColor = if (isGreen) PureBlack else SurfaceWhite

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .staggeredEntrance(0, stepDelayMs = 30L, distanceDp = 14.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(bgColor)
            .topographicTexture(contentTextColor.copy(alpha = 0.12f))
            .bentoClickable(scaleDown = 0.97f, onClick = onOpenDetail)
            .padding(22.dp)
            .testTag("group_card_${group.id}"),
        contentAlignment = Alignment.TopStart
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.displayMedium,
                        color = contentTextColor,
                        fontWeight = FontWeight.Black
                    )
                }

                // Direct quick split icon button
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(contentTextColor.copy(alpha = 0.22f))
                        .clickable(onClick = onStartSplit),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.CallSplit,
                        contentDescription = "Quick Split",
                        tint = contentTextColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Stacked member avatars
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
                    if (group.members.size > 4) {
                        Box(
                            modifier = Modifier
                                .offset(x = (-12 * 4).dp)
                                .size(40.dp)
                                .clip(CircleShape)
                                .border(2.dp, bgColor, CircleShape)
                                .background(PureBlack.copy(alpha = 0.7f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+${group.members.size - 4}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SurfaceWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Member count badge
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(contentTextColor.copy(alpha = 0.18f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = group.extraCountText,
                        style = MaterialTheme.typography.labelMedium,
                        color = contentTextColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
