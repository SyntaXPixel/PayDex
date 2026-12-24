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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.ContactItem
import com.example.ui.components.FloatingNavPill
import com.example.ui.components.FloatingScanQrButton
import com.example.ui.components.NavDestination
import com.example.ui.components.PulsingDot
import com.example.ui.components.ThemedProfileAvatar
import com.example.ui.components.bentoClickable
import com.example.ui.components.staggeredEntrance
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceContainerLow
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.LocalAmoledMode
import com.example.ui.theme.amoledCanvas
import com.example.ui.theme.amoledSurface
import com.example.ui.viewmodel.PayDexViewModel
import com.example.ui.viewmodel.PeopleBalanceFilter
import com.example.ui.viewmodel.ScreenState
import java.text.DecimalFormat
import kotlin.math.abs

@Composable
fun PeopleScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val people by viewModel.filteredPeople.collectAsStateWithLifecycle()
    val searchQuery by viewModel.peopleSearchQuery.collectAsStateWithLifecycle()
    val balanceFilter by viewModel.peopleBalanceFilter.collectAsStateWithLifecycle()
    val contactBalances by viewModel.contactBalances.collectAsStateWithLifecycle()
    val pendingCount by viewModel.pendingCount.collectAsStateWithLifecycle()

    val df = DecimalFormat("#,##0")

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
                        text = "People",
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
                            text = "${people.size}",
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

            Spacer(modifier = Modifier.height(4.dp))

            // Search Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceContainerLow)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search",
                    tint = OnSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.peopleSearchQuery.value = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface),
                    cursorBrush = SolidColor(PrimaryPurple),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("people_search_input"),
                    decorationBox = { innerTextField ->
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OnSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                        innerTextField()
                    }
                )
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { viewModel.peopleSearchQuery.value = "" },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear", tint = OnSurfaceVariant, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Clean Balance Filter Pills: All, Owes You (+), You Owe (-)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BalanceFilterChip(
                    label = "All",
                    isSelected = balanceFilter == PeopleBalanceFilter.ALL,
                    activeColor = PrimaryPurple,
                    onClick = { viewModel.peopleBalanceFilter.value = PeopleBalanceFilter.ALL },
                    testTag = "filter_people_all"
                )

                BalanceFilterChip(
                    label = "Owed +",
                    isSelected = balanceFilter == PeopleBalanceFilter.OWES_YOU,
                    activeColor = GreenSettled,
                    onClick = { viewModel.peopleBalanceFilter.value = PeopleBalanceFilter.OWES_YOU },
                    testTag = "filter_people_owes_you"
                )

                BalanceFilterChip(
                    label = "Owe -",
                    isSelected = balanceFilter == PeopleBalanceFilter.YOU_OWE,
                    activeColor = Color(0xFFFF5252),
                    onClick = { viewModel.peopleBalanceFilter.value = PeopleBalanceFilter.YOU_OWE },
                    testTag = "filter_people_you_owe"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Minimalist People List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (people.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(SurfaceContainer)
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (searchQuery.isNotBlank() || balanceFilter != PeopleBalanceFilter.ALL) "No matches" else "No contacts yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OnSurfaceVariant
                                )
                                if (searchQuery.isNotBlank() || balanceFilter != PeopleBalanceFilter.ALL) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(PrimaryPurple)
                                            .bentoClickable {
                                                viewModel.peopleSearchQuery.value = ""
                                                viewModel.peopleBalanceFilter.value = PeopleBalanceFilter.ALL
                                            }
                                            .padding(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        Text("Reset", style = MaterialTheme.typography.labelLarge, color = SurfaceWhite)
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(PrimaryPurple)
                                            .bentoClickable { viewModel.openAddIndividualSheet(null) }
                                            .padding(horizontal = 18.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "Add", tint = SurfaceWhite, modifier = Modifier.size(18.dp))
                                        Text("Add", style = MaterialTheme.typography.labelLarge, color = SurfaceWhite)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(people, key = { it.id }) { contact ->
                        val netBalance = contactBalances[contact.id]?.netBalance ?: 0.0
                        MinimalContactCard(
                            contact = contact,
                            netBalance = netBalance,
                            formattedAmount = df.format(abs(netBalance)),
                            onClick = { viewModel.openPersonDetail(contact) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(140.dp))
                }
            }
        }

        // Add FAB (only when list already has items; empty card has centered CTA)
        if (people.isNotEmpty() || searchQuery.isNotBlank() || balanceFilter != PeopleBalanceFilter.ALL) {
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
                        .bentoClickable(scaleDown = 0.93f) { viewModel.openAddIndividualSheet(null) }
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                        .testTag("add_individual_fab"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add",
                            tint = SurfaceWhite,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Add",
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

        // Floating Nav Pill (People Active)
        FloatingNavPill(
            currentDestination = NavDestination.PEOPLE,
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
private fun BalanceFilterChip(
    label: String,
    isSelected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isSelected) activeColor.copy(alpha = 0.2f) else SurfaceContainer)
            .border(
                1.dp,
                if (isSelected) activeColor else OutlineVariant.copy(alpha = 0.3f),
                CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) activeColor else OnSurfaceVariant,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

/**
 * Super Clean & Minimalist Contact Card
 * Displays ONLY:
 * - Avatar / Initials
 * - Contact Name & UPI ID
 * - + ₹750 in green (if owes you) or - ₹750 in red (if you owe them)
 * Clicking the card opens all other options in PersonDetailScreen
 */
@Composable
private fun MinimalContactCard(
    contact: ContactItem,
    netBalance: Double,
    formattedAmount: String,
    onClick: () -> Unit
) {
    val avatarBg = try {
        Color(android.graphics.Color.parseColor(contact.colorHex))
    } catch (_: Exception) {
        PrimaryPurple
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .staggeredEntrance(0, stepDelayMs = 25L, distanceDp = 12.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(SurfaceContainerHigh)
            .bentoClickable(scaleDown = 0.97f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag("person_card_${contact.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Avatar + Name & UPI ID
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(SurfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = contact.name,
                        tint = PrimaryPurple,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = contact.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = OnSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = contact.upiId,
                        style = MaterialTheme.typography.bodySmall,
                        color = OnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Right: Clean + / - Balance Badge
            when {
                netBalance > 0.01 -> {
                    // They owe you -> Green +
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(GreenSettled.copy(alpha = 0.16f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "+ ₹$formattedAmount",
                            style = MaterialTheme.typography.titleMedium,
                            color = GreenSettled,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                netBalance < -0.01 -> {
                    // You owe them -> Red -
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFF5252).copy(alpha = 0.16f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "- ₹$formattedAmount",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFFFF5252),
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                else -> {
                    // Settled / 0: do not show ₹0
                }
            }
        }
    }
}
