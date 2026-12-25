package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.TransactionEntity
import com.example.ui.components.AnimatedRupeeText
import com.example.ui.components.FloatingNavPill
import com.example.ui.components.FloatingScanQrButton
import com.example.ui.components.NavDestination
import com.example.ui.components.PayDexMotion
import com.example.ui.components.PulsingDot
import com.example.ui.components.ThemedProfileAvatar
import com.example.ui.components.bentoClickable
import com.example.ui.components.getCategoryIcon
import com.example.ui.components.staggeredEntrance
import com.example.ui.components.topographicTexture
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.NavPillWhite
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OrangePayment
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PrimaryPurpleLight
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerLow
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TrueBlack
import com.example.ui.theme.amoledCanvas
import com.example.ui.theme.neutralSurface
import com.example.ui.theme.LocalOutlineMode
import com.example.ui.theme.getJournalCardColor
import com.example.ui.viewmodel.JournalFilter
import com.example.ui.viewmodel.PayDexViewModel
import com.example.ui.viewmodel.ScreenState
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun JournalScreen(
    viewModel: PayDexViewModel,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val transactions by viewModel.filteredTransactions.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeFilter by viewModel.activeFilter.collectAsStateWithLifecycle()
    val activeCategory by viewModel.activeCategoryFilter.collectAsStateWithLifecycle()
    val spendInsight by viewModel.spendInsight.collectAsStateWithLifecycle()
    val pendingCount by viewModel.pendingCount.collectAsStateWithLifecycle()
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()

    val rSweep by animateFloatAsState(
        targetValue = 360f * (spendInsight.rentPercent / 100f),
        animationSpec = tween(600, easing = PayDexMotion.EmphasizedDecel),
        label = "arc_rent"
    )
    val dSweep by animateFloatAsState(
        targetValue = 360f * (spendInsight.dinnerPercent / 100f),
        animationSpec = tween(600, easing = PayDexMotion.EmphasizedDecel),
        label = "arc_food"
    )
    val sSweep by animateFloatAsState(
        targetValue = 360f * (spendInsight.shoppingPercent / 100f),
        animationSpec = tween(600, easing = PayDexMotion.EmphasizedDecel),
        label = "arc_shop"
    )
    val uSweep = (360f - rSweep - dSweep - sSweep).coerceAtLeast(0f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(amoledCanvas())
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 152.dp)
        ) {
            item(key = "journal_top_bar") {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp)
                        .staggeredEntrance(0),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                Text(
                    text = "Journal",
                    style = MaterialTheme.typography.headlineLarge,
                    color = OnSurface,
                    fontWeight = FontWeight.ExtraBold
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val outlineOnly = LocalOutlineMode.current
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(neutralSurface(SurfaceContainer))
                            .then(if (outlineOnly) Modifier.border(1.dp, OutlineVariant.copy(alpha = 0.7f), CircleShape) else Modifier)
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
                            .background(neutralSurface(SurfaceContainer))
                            .then(if (outlineOnly) Modifier.border(1.dp, OutlineVariant.copy(alpha = 0.7f), CircleShape) else Modifier)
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

                    ThemedProfileAvatar(
                        onClick = { viewModel.openProfileSheet() },
                        testTag = "journal_profile_avatar"
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Search Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .staggeredEntrance(1)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceContainerLow)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search",
                    tint = OnSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.searchQuery.value = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = OnSurface),
                    cursorBrush = SolidColor(PrimaryPurple),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("journal_search_input"),
                    decorationBox = { innerTextField ->
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search",
                                style = MaterialTheme.typography.bodyLarge,
                                color = OnSurfaceVariant.copy(alpha = 0.55f)
                            )
                        }
                        innerTextField()
                    }
                )
                AnimatedVisibility(
                    visible = searchQuery.isNotEmpty(),
                    enter = fadeIn() + expandHorizontally(),
                    exit = fadeOut() + shrinkHorizontally()
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(SurfaceContainer)
                            .bentoClickable(scaleDown = 0.88f) { viewModel.searchQuery.value = "" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear", tint = OnSurfaceVariant, modifier = Modifier.size(14.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Filter Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(2),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterPill("All", activeFilter == JournalFilter.ALL) { viewModel.activeFilter.value = JournalFilter.ALL }
                FilterPill("Solo", activeFilter == JournalFilter.SOLO) { viewModel.activeFilter.value = JournalFilter.SOLO }
                FilterPill("Split", activeFilter == JournalFilter.SPLIT) { viewModel.activeFilter.value = JournalFilter.SPLIT }
                FilterPill("Due", activeFilter == JournalFilter.PENDING) { viewModel.activeFilter.value = JournalFilter.PENDING }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Spend Doughnut Card (tapping opens full Analytics screen)
            val outlineOnlyCard = LocalOutlineMode.current
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(3)
                    .clip(RoundedCornerShape(24.dp))
                    .background(neutralSurface(SurfaceContainer))
                    .border(
                        1.dp,
                        if (outlineOnlyCard) OutlineVariant.copy(alpha = 0.6f) else OutlineVariant.copy(alpha = 0.22f),
                        RoundedCornerShape(24.dp)
                    )
                    .topographicTexture(Color.White.copy(alpha = 0.04f))
                    .bentoClickable(scaleDown = 0.98f) { viewModel.openAnalytics() }
                    .padding(20.dp)
                    .testTag("spend_insight_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PieChart,
                                contentDescription = "Spend",
                                tint = PrimaryPurpleLight,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Spend",
                                style = MaterialTheme.typography.titleLarge,
                                color = OnSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(PrimaryPurple.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Analytics",
                                style = MaterialTheme.typography.labelSmall,
                                color = PrimaryPurpleLight,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open Analytics",
                                tint = PrimaryPurpleLight,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val slices = listOf(
                                OrangePayment to rSweep,
                                GreenSettled to dSweep,
                                PrimaryPurple to sSweep,
                                AmberOwed to uSweep
                            ).filter { it.second > 0.5f }
                            val gapDeg = if (slices.size > 1) 2.5f else 0f

                            Canvas(modifier = Modifier.size(120.dp)) {
                                val strokeWidth = 14.dp.toPx()
                                val diameter = size.minDimension - strokeWidth
                                val topLeft = Offset(
                                    (size.width - diameter) / 2f,
                                    (size.height - diameter) / 2f
                                )
                                val arcSize = Size(diameter, diameter)
                                if (spendInsight.totalSpend <= 0.0) {
                                    drawArc(
                                        color = OutlineVariant.copy(alpha = 0.35f),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth)
                                    )
                                } else {
                                    var angle = -90f
                                    slices.forEach { (sliceColor, sweep) ->
                                        val drawn = (sweep - gapDeg).coerceAtLeast(1.5f)
                                        drawArc(
                                            color = sliceColor,
                                            startAngle = angle + gapDeg / 2f,
                                            sweepAngle = drawn,
                                            useCenter = false,
                                            topLeft = topLeft,
                                            size = arcSize,
                                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                        )
                                        angle += sweep
                                    }
                                }
                            }

                            val displayedCenterAmount = if (activeCategory != null) {
                                spendInsight.categories
                                    .find { it.category.equals(activeCategory, ignoreCase = true) }
                                    ?.amount ?: transactions.sumOf { it.amount }
                            } else {
                                spendInsight.totalSpend
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = formatCompactRupee(displayedCenterAmount),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Black,
                                        fontSize = 18.sp
                                    ),
                                    color = SurfaceWhite,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = when (activeCategory) {
                                        "Dinner" -> "Food"
                                        "Shopping" -> "Shop"
                                        "Utilities" -> "Other"
                                        null -> "Total"
                                        else -> activeCategory!!
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (activeCategory != null) PrimaryPurpleLight else OnSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }

                        val rentAmt = spendInsight.categories.find { it.category.equals("Rent", true) }?.amount ?: 0.0
                        val foodAmt = spendInsight.categories.find { it.category.equals("Dinner", true) }?.amount ?: 0.0
                        val shopAmt = spendInsight.categories.find { it.category.equals("Shopping", true) }?.amount ?: 0.0
                        val otherAmt = spendInsight.categories.find { it.category.equals("Utilities", true) }?.amount ?: 0.0

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LegendRow(
                                label = "Rent",
                                dotColor = OrangePayment,
                                amountText = formatCompactRupee(rentAmt),
                                percentText = "${spendInsight.rentPercent}%",
                                isSelected = activeCategory.equals("Rent", true)
                            ) { viewModel.toggleCategoryFilter("Rent") }
                            LegendRow(
                                label = "Food",
                                dotColor = GreenSettled,
                                amountText = formatCompactRupee(foodAmt),
                                percentText = "${spendInsight.dinnerPercent}%",
                                isSelected = activeCategory.equals("Dinner", true)
                            ) { viewModel.toggleCategoryFilter("Dinner") }
                            LegendRow(
                                label = "Shop",
                                dotColor = PrimaryPurple,
                                amountText = formatCompactRupee(shopAmt),
                                percentText = "${spendInsight.shoppingPercent}%",
                                isSelected = activeCategory.equals("Shopping", true)
                            ) { viewModel.toggleCategoryFilter("Shopping") }
                            LegendRow(
                                label = "Other",
                                dotColor = AmberOwed,
                                amountText = formatCompactRupee(otherAmt),
                                percentText = "${spendInsight.utilitiesPercent}%",
                                isSelected = activeCategory.equals("Utilities", true)
                            ) { viewModel.toggleCategoryFilter("Utilities") }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Activity Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Activity",
                    style = MaterialTheme.typography.titleLarge,
                    color = OnSurface,
                    fontWeight = FontWeight.Bold
                )

                if (activeCategory != null) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(PrimaryPurple.copy(alpha = 0.2f))
                            .bentoClickable(scaleDown = 0.92f) { viewModel.toggleCategoryFilter(null) }
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = when (activeCategory) {
                                "Dinner" -> "Food"
                                "Shopping" -> "Shop"
                                "Utilities" -> "Other"
                                else -> activeCategory!!
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryPurpleLight,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(Icons.Filled.Close, contentDescription = "Clear", tint = PrimaryPurpleLight, modifier = Modifier.size(12.dp))
                    }
                }
            }
            } // end journal_top_bar item

            if (transactions.isEmpty()) {
                item(key = "journal_empty_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggeredEntrance(4)
                            .clip(RoundedCornerShape(22.dp))
                            .background(SurfaceContainer)
                            .border(1.dp, OutlineVariant.copy(alpha = 0.25f), RoundedCornerShape(22.dp))
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (allTransactions.isEmpty()) "No entries yet" else "No matches",
                                style = MaterialTheme.typography.titleMedium,
                                color = OnSurfaceVariant
                            )
                            if (searchQuery.isNotBlank() || activeFilter != JournalFilter.ALL || activeCategory != null) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(PrimaryPurple)
                                        .bentoClickable {
                                            viewModel.searchQuery.value = ""
                                            viewModel.activeFilter.value = JournalFilter.ALL
                                            viewModel.activeCategoryFilter.value = null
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
                                        .bentoClickable { viewModel.openRecordCashScreen() }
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
                itemsIndexed(transactions, key = { _, tx -> tx.id }) { index, tx ->
                    Box(modifier = Modifier.padding(bottom = 12.dp)) {
                        JournalActivityCard(
                            transaction = tx,
                            index = index,
                            onClick = { viewModel.selectTransactionForDetails(tx.id) }
                        )
                    }
                }
            }
        }

        // Add FAB matching Scan QR & PayDex bold colorful floating pill style
        if (allTransactions.isNotEmpty() || searchQuery.isNotBlank() || activeFilter != JournalFilter.ALL || activeCategory != null) {
            val outlineOnlyFab = LocalOutlineMode.current
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(bottom = 86.dp, start = 22.dp)
                    .height(58.dp)
                    .then(
                        if (!outlineOnlyFab) Modifier.shadow(
                            elevation = 12.dp,
                            shape = CircleShape,
                            spotColor = PrimaryPurple.copy(alpha = 0.55f)
                        ) else Modifier
                    )
                    .clip(CircleShape)
                    .background(if (outlineOnlyFab) TrueBlack else PrimaryPurple)
                    .then(
                        if (outlineOnlyFab) Modifier.border(1.dp, PrimaryPurple.copy(alpha = 0.85f), CircleShape)
                        else Modifier
                    )
                    .bentoClickable(scaleDown = 0.92f) { viewModel.openRecordCashScreen() }
                    .padding(horizontal = 20.dp)
                    .testTag("record_cash_fab"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add",
                        tint = SurfaceWhite,
                        modifier = Modifier.size(22.dp)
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
}

@Composable
private fun LegendRow(
    label: String,
    dotColor: Color,
    amountText: String,
    percentText: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (isSelected) dotColor.copy(alpha = 0.2f) else Color.Transparent,
        animationSpec = tween(PayDexMotion.DURATION_QUICK),
        label = "legend_bg"
    )
    val readableAccent = if (dotColor == GreenSettled) SoftSageText else dotColor
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .bentoClickable(scaleDown = 0.96f, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isSelected) readableAccent else OnSurface,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = amountText,
                style = MaterialTheme.typography.bodySmall,
                color = if (isSelected) SurfaceWhite else OnSurface,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = percentText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (isSelected) readableAccent else OnSurfaceVariant,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (isSelected) PrimaryPurple else Color.White.copy(alpha = 0.06f),
        animationSpec = tween(PayDexMotion.DURATION_QUICK),
        label = "filter_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (isSelected) PureBlack else OnSurface,
        animationSpec = tween(PayDexMotion.DURATION_QUICK),
        label = "filter_fg"
    )
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, if (isSelected) PrimaryPurple else Color.White.copy(alpha = 0.12f), CircleShape)
            .bentoClickable(scaleDown = 0.94f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun JournalActivityCard(
    transaction: TransactionEntity,
    index: Int = 0,
    onClick: () -> Unit
) {
    val df = DecimalFormat("#,##0")
    val dateFormat = SimpleDateFormat("MMM d", Locale.getDefault())

    val cardBg = getJournalCardColor(transaction.id, index)
    val contentColor = if (cardBg == BrandGreen || cardBg == BrandYellow) PureBlack else SurfaceWhite
    val contentSubtle = if (cardBg == BrandGreen || cardBg == BrandYellow) PureBlack.copy(alpha = 0.8f) else SurfaceWhite.copy(alpha = 0.85f)
    val pillBg = if (cardBg == BrandGreen || cardBg == BrandYellow) PureBlack.copy(alpha = 0.14f) else SurfaceWhite.copy(alpha = 0.2f)
    val textureColor = if (cardBg == BrandGreen || cardBg == BrandYellow) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.12f)

    val categoryIcon = getCategoryIcon(transaction.category)

    val isSplit = transaction.transactionType == "SPLIT"
    val isGroupSplit = isSplit && !transaction.groupId.isNullOrBlank()

    val (badgeLabel, badgeIcon) = when {
        isGroupSplit -> "Group" to Icons.Filled.Groups
        isSplit -> "Split" to Icons.AutoMirrored.Filled.CallSplit
        else -> "Self" to Icons.Filled.Person
    }

    val statusPillText = when {
        !transaction.isSettled && !isSplit && transaction.isOwedToUser -> "Owed"
        !transaction.isSettled && !isSplit && !transaction.isOwedToUser -> "Owe"
        !transaction.isSettled && isSplit -> "Due"
        else -> null
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .staggeredEntrance(index + 4, stepDelayMs = 35L)
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .topographicTexture(textureColor)
            .bentoClickable(scaleDown = 0.97f, onClick = onClick)
            .padding(20.dp)
            .testTag("journal_card_${transaction.id}"),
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
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(pillBg)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(badgeIcon, contentDescription = badgeLabel, tint = contentColor, modifier = Modifier.size(12.dp))
                            Text(badgeLabel, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = contentColor, fontWeight = FontWeight.Bold)
                        }
                        if (statusPillText != null) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(pillBg)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(statusPillText, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = contentColor, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = transaction.payeeName.ifBlank { transaction.title },
                        style = MaterialTheme.typography.headlineMedium,
                        color = contentColor,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = transaction.note.ifBlank { transaction.category }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentSubtle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(pillBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(categoryIcon, contentDescription = transaction.category, tint = contentColor, modifier = Modifier.size(22.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "₹${df.format(transaction.amount)}",
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Black),
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "${transaction.paymentApp} · ${dateFormat.format(Date(transaction.timestamp))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = contentSubtle
                )
            }
        }
    }
}
