package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.TransactionEntity
import com.example.ui.components.PayDexMotion
import com.example.ui.components.bentoClickable
import com.example.ui.components.getCategoryIcon
import com.example.ui.components.staggeredEntrance
import com.example.ui.components.topographicTexture
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.BrandRed
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.GreenSettled
import com.example.ui.theme.LocalOutlineMode
import com.example.ui.theme.OnSurface
import com.example.ui.theme.OnSurfaceVariant
import com.example.ui.theme.OrangePayment
import com.example.ui.theme.OutlineVariant
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.PrimaryPurpleContainer
import com.example.ui.theme.PrimaryPurpleLight
import com.example.ui.theme.PureBlack
import com.example.ui.theme.SecondaryBlue
import com.example.ui.theme.SurfaceContainer
import com.example.ui.theme.SurfaceContainerHigh
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.amoledCanvas
import com.example.ui.theme.amoledInk
import com.example.ui.theme.amoledSurface
import com.example.ui.theme.neutralSurface
import com.example.ui.viewmodel.PayDexViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.round
import kotlin.math.roundToInt

/** Soft sage green for comfortable readable text on black/dark AMOLED surfaces. */
internal val SoftSageText = Color(0xFF9ED48A)

/**
 * Formats Rupee amounts compactly for charts and insight badges:
 * - Under 1,000: "₹500"
 * - 1,000..99,999: "₹1K", "₹1.2K", "₹12.5K" (drops trailing ".0")
 * - 100,000+: "₹1L", "₹1.5L"
 */
fun formatCompactRupee(amount: Double): String {
    val absVal = abs(amount)
    val sign = if (amount < -0.5) "-" else ""
    val formatted = when {
        absVal >= 100_000.0 -> {
            val lakhs = absVal / 100_000.0
            val rounded = round(lakhs * 10.0) / 10.0
            val text = if (rounded >= 100.0) {
                rounded.roundToInt().toString()
            } else {
                String.format(Locale.US, "%.1f", rounded).removeSuffix(".0")
            }
            "${text}L"
        }
        absVal >= 1_000.0 -> {
            val thousands = absVal / 1_000.0
            val rounded = round(thousands * 10.0) / 10.0
            if (rounded >= 100.0) {
                "1L"
            } else {
                val text = String.format(Locale.US, "%.1f", rounded).removeSuffix(".0")
                "${text}K"
            }
        }
        else -> absVal.roundToInt().toString()
    }
    return "$sign₹$formatted"
}

private enum class AnalyticsPeriod(val label: String) {
    DAYS_7("7D"),
    DAYS_30("30D"),
    ALL("All")
}

private data class CategorySlice(
    val key: String,
    val label: String,
    val amount: Double,
    val percent: Int,
    val color: Color,
    val textColor: Color,
    val count: Int
)

private data class SpendBucket(
    val label: String,
    val rangeLabel: String,
    val amount: Double,
    val color: Color
)

private data class MethodBreakdown(
    val method: String,
    val amount: Double,
    val percent: Int,
    val count: Int,
    val color: Color
)

private data class PayeeRankItem(
    val payeeName: String,
    val totalAmount: Double,
    val txCount: Int,
    val latestTx: TransactionEntity
)

private val ChartAccentPalette = listOf(
    PrimaryPurple,
    SecondaryBlue,
    AmberOwed,
    GreenSettled,
    OrangePayment,
    BrandViolet
)

private fun readableTextColorFor(accent: Color): Color =
    if (accent == GreenSettled || accent == BrandGreen) SoftSageText else accent

private fun normalizeCategoryLabel(raw: String): String {
    return when (raw.trim().lowercase(Locale.US)) {
        "food & drink", "food", "dinner", "lunch", "restaurant", "cafe & food", "meal", "food & dining" -> "Food"
        "coffee", "cafe", "tea", "chai" -> "Coffee"
        "transport", "cab", "travel", "taxi", "ride", "auto", "metro", "bus" -> "Travel"
        "shopping", "shop", "clothes", "store", "fashion" -> "Shopping"
        "groceries", "grocery", "market", "vegetables", "supermarket", "mart" -> "Groceries"
        "utilities", "bills", "utility", "electricity", "recharge", "wifi", "water" -> "Bills"
        "rent", "home", "house", "flat", "maintenance" -> "Rent"
        "entertainment", "movies", "movie", "cinema", "ott", "tickets", "show" -> "Fun"
        "" -> "Other"
        else -> raw.trim().replaceFirstChar { it.uppercase() }
    }
}

private fun categoryColor(label: String): Color = when (label.lowercase(Locale.US)) {
    "food" -> GreenSettled
    "rent" -> OrangePayment
    "shopping" -> PrimaryPurple
    "bills" -> AmberOwed
    "travel" -> SecondaryBlue
    "coffee" -> BrandYellow
    "groceries" -> BrandGreen
    "fun" -> BrandViolet
    else -> PrimaryPurpleContainer
}

private fun startOfDay(cal: Calendar): Calendar {
    return (cal.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}

private fun buildSpendBuckets(
    transactions: List<TransactionEntity>,
    period: AnalyticsPeriod
): List<SpendBucket> {
    val now = Calendar.getInstance()
    val todayStart = startOfDay(now)
    val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
    val shortDateFmt = SimpleDateFormat("d MMM", Locale.getDefault())
    val monthFmt = SimpleDateFormat("MMM", Locale.getDefault())
    val monthYearFmt = SimpleDateFormat("MMM yy", Locale.getDefault())

    return when (period) {
        AnalyticsPeriod.DAYS_7 -> {
            (6 downTo 0).mapIndexed { idx, daysAgo ->
                val bucketStart = (todayStart.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, -daysAgo)
                }
                val bucketEnd = (bucketStart.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
                val sum = transactions
                    .filter { it.timestamp >= bucketStart.timeInMillis && it.timestamp < bucketEnd.timeInMillis }
                    .sumOf { it.amount }
                val label = if (daysAgo == 0) "Today" else dayFmt.format(bucketStart.time).take(3)
                SpendBucket(
                    label = label,
                    rangeLabel = shortDateFmt.format(bucketStart.time),
                    amount = sum,
                    color = ChartAccentPalette[idx % ChartAccentPalette.size]
                )
            }
        }

        AnalyticsPeriod.DAYS_30 -> {
            // 6 clean 5-day buckets covering the last 30 days
            (5 downTo 0).mapIndexed { idx, bucketIdx ->
                val startOffset = -((bucketIdx + 1) * 5 - 1)
                val endOffset = startOffset + 5
                val bucketStart = (todayStart.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, startOffset)
                }
                val bucketEnd = (todayStart.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, endOffset)
                }
                val lastIncluded = (bucketEnd.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, -1)
                }
                val sum = transactions
                    .filter { it.timestamp >= bucketStart.timeInMillis && it.timestamp < bucketEnd.timeInMillis }
                    .sumOf { it.amount }
                val label = shortDateFmt.format(bucketStart.time).substringBefore(" ")
                val rangeLabel = "${shortDateFmt.format(bucketStart.time)} - ${shortDateFmt.format(lastIncluded.time)}"
                SpendBucket(
                    label = label,
                    rangeLabel = rangeLabel,
                    amount = sum,
                    color = ChartAccentPalette[idx % ChartAccentPalette.size]
                )
            }
        }

        AnalyticsPeriod.ALL -> {
            val currentMonthStart = startOfDay(now).apply { set(Calendar.DAY_OF_MONTH, 1) }
            val spansMultipleYears = if (transactions.isEmpty()) false else {
                val minYear = Calendar.getInstance().apply { timeInMillis = transactions.minOf { it.timestamp } }.get(Calendar.YEAR)
                val maxYear = Calendar.getInstance().apply { timeInMillis = transactions.maxOf { it.timestamp } }.get(Calendar.YEAR)
                minYear != maxYear
            }
            (5 downTo 0).mapIndexed { idx, monthsAgo ->
                val bucketStart = (currentMonthStart.clone() as Calendar).apply {
                    add(Calendar.MONTH, -monthsAgo)
                }
                val bucketEnd = (bucketStart.clone() as Calendar).apply {
                    add(Calendar.MONTH, 1)
                }
                val sum = transactions
                    .filter { it.timestamp >= bucketStart.timeInMillis && it.timestamp < bucketEnd.timeInMillis }
                    .sumOf { it.amount }
                val label = monthFmt.format(bucketStart.time).take(3)
                val rangeLabel = (if (spansMultipleYears) monthYearFmt else SimpleDateFormat("MMMM yyyy", Locale.getDefault()))
                    .format(bucketStart.time)
                SpendBucket(
                    label = label,
                    rangeLabel = rangeLabel,
                    amount = sum,
                    color = ChartAccentPalette[idx % ChartAccentPalette.size]
                )
            }
        }
    }
}

@Composable
fun AnalyticsScreen(
    viewModel: PayDexViewModel,
    modifier: Modifier = Modifier
) {
    val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val outlineOnly = LocalOutlineMode.current

    var selectedPeriod by remember { mutableStateOf(AnalyticsPeriod.DAYS_30) }
    var selectedCategoryKey by remember { mutableStateOf<String?>(null) }
    var selectedBucketIndex by remember { mutableStateOf<Int?>(null) }

    val filteredTransactions = remember(allTransactions, selectedPeriod) {
        if (selectedPeriod == AnalyticsPeriod.ALL) {
            allTransactions
        } else {
            val cutoff = startOfDay(Calendar.getInstance()).apply {
                add(Calendar.DAY_OF_YEAR, if (selectedPeriod == AnalyticsPeriod.DAYS_7) -6 else -29)
            }.timeInMillis
            allTransactions.filter { it.timestamp >= cutoff }
        }
    }

    val totalSpend = remember(filteredTransactions) { filteredTransactions.sumOf { it.amount } }
    val activeDaySpan = remember(filteredTransactions, selectedPeriod) {
        when (selectedPeriod) {
            AnalyticsPeriod.DAYS_7 -> 7
            AnalyticsPeriod.DAYS_30 -> 30
            AnalyticsPeriod.ALL -> {
                if (filteredTransactions.isEmpty()) 1
                else {
                    val minTs = filteredTransactions.minOf { it.timestamp }
                    val diffDays = ((System.currentTimeMillis() - minTs) / 86_400_000L).toInt() + 1
                    diffDays.coerceAtLeast(1)
                }
            }
        }
    }
    val avgPerDay = if (filteredTransactions.isEmpty()) 0.0 else totalSpend / activeDaySpan

    val categorySlices = remember(filteredTransactions, totalSpend) {
        if (filteredTransactions.isEmpty() || totalSpend <= 0.0) emptyList()
        else {
            val grouped = filteredTransactions.groupBy { normalizeCategoryLabel(it.category) }
            val raw = grouped.entries
                .map { (label, list) ->
                    val sum = list.sumOf { it.amount }
                    val pct = ((sum / totalSpend) * 100.0).roundToInt()
                    val color = categoryColor(label)
                    CategorySlice(
                        key = label,
                        label = label,
                        amount = sum,
                        percent = pct,
                        color = color,
                        textColor = readableTextColorFor(color),
                        count = list.size
                    )
                }
                .sortedByDescending { it.amount }
            raw
        }
    }

    val topCategory = categorySlices.firstOrNull()

    val spendBuckets = remember(filteredTransactions, selectedPeriod) {
        buildSpendBuckets(filteredTransactions, selectedPeriod)
    }

    val methodBreakdown = remember(filteredTransactions, totalSpend) {
        if (filteredTransactions.isEmpty() || totalSpend <= 0.0) emptyList()
        else {
            filteredTransactions
                .groupBy { it.paymentApp.trim().ifBlank { "Other" } }
                .entries
                .sortedByDescending { it.value.sumOf { tx -> tx.amount } }
                .mapIndexed { idx, (method, list) ->
                    val sum = list.sumOf { it.amount }
                    MethodBreakdown(
                        method = method,
                        amount = sum,
                        percent = ((sum / totalSpend) * 100.0).roundToInt(),
                        count = list.size,
                        color = ChartAccentPalette[idx % ChartAccentPalette.size]
                    )
                }
        }
    }

    val topPayees = remember(filteredTransactions) {
        filteredTransactions
            .groupBy { it.payeeName.trim().ifBlank { it.title.trim().ifBlank { "Unknown" } } }
            .entries
            .map { (name, list) ->
                PayeeRankItem(
                    payeeName = name,
                    totalAmount = list.sumOf { it.amount },
                    txCount = list.size,
                    latestTx = list.maxByOrNull { it.timestamp } ?: list.first()
                )
            }
            .sortedByDescending { it.totalAmount }
            .take(6)
    }

    // Clear stale category selection when period changes
    val activeCategorySlice = categorySlices.find { it.key == selectedCategoryKey }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(amoledCanvas())
            .testTag("analytics_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 2.dp)
                    .staggeredEntrance(0),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(neutralSurface(SurfaceContainer))
                            .then(
                                if (outlineOnly) Modifier.border(1.dp, OutlineVariant.copy(alpha = 0.7f), CircleShape)
                                else Modifier
                            )
                            .bentoClickable(scaleDown = 0.92f) { viewModel.navigateBack() }
                            .testTag("analytics_back"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = OnSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = "Analytics",
                        style = MaterialTheme.typography.headlineLarge,
                        color = OnSurface,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (outlineOnly) Color.Black else PrimaryPurple.copy(alpha = 0.18f))
                        .then(
                            if (outlineOnly) Modifier.border(1.dp, PrimaryPurple.copy(alpha = 0.75f), CircleShape)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PieChart,
                        contentDescription = null,
                        tint = PrimaryPurpleLight,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Period filter pills: 7D, 30D, All
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(1),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnalyticsPeriod.entries.forEach { period ->
                    val selected = selectedPeriod == period
                    val bg by animateColorAsState(
                        targetValue = when {
                            selected && outlineOnly -> Color.Black
                            selected -> PrimaryPurple
                            else -> Color.White.copy(alpha = 0.06f)
                        },
                        animationSpec = tween(PayDexMotion.DURATION_QUICK),
                        label = "analytics_period_bg"
                    )
                    val fg by animateColorAsState(
                        targetValue = when {
                            selected && outlineOnly -> PrimaryPurpleLight
                            selected -> PureBlack
                            else -> OnSurface
                        },
                        animationSpec = tween(PayDexMotion.DURATION_QUICK),
                        label = "analytics_period_fg"
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(bg)
                            .border(
                                width = 1.dp,
                                color = if (selected) PrimaryPurple else Color.White.copy(alpha = 0.12f),
                                shape = CircleShape
                            )
                            .bentoClickable(scaleDown = 0.94f) {
                                selectedPeriod = period
                                selectedCategoryKey = null
                                selectedBucketIndex = null
                            }
                            .padding(horizontal = 20.dp, vertical = 9.dp)
                            .testTag("analytics_period_${period.label.lowercase(Locale.US)}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = period.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = fg,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (allTransactions.isEmpty()) {
                AnalyticsEmptyState(
                    title = "No spend data yet",
                    subtitle = "Add or scan a payment to unlock your spending charts.",
                    ctaLabel = "Add Entry",
                    onCtaClick = { viewModel.openRecordCashScreen() }
                )
            } else if (filteredTransactions.isEmpty()) {
                AnalyticsEmptyState(
                    title = "Nothing in ${selectedPeriod.label}",
                    subtitle = "Try viewing all recorded payments instead.",
                    ctaLabel = "Show All",
                    onCtaClick = { selectedPeriod = AnalyticsPeriod.ALL }
                )
            } else {
                // 2x2 Bento KPI Grid
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(2),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AnalyticsKpiCard(
                            label = "Total Spend",
                            value = formatCompactRupee(totalSpend),
                            sublabel = "${selectedPeriod.label} window",
                            accentColor = BrandPurple,
                            normalTextColor = SurfaceWhite,
                            icon = Icons.Filled.AccountBalanceWallet,
                            modifier = Modifier.weight(1f)
                        )
                        AnalyticsKpiCard(
                            label = "Avg / Day",
                            value = formatCompactRupee(avgPerDay),
                            sublabel = "$activeDaySpan day avg",
                            accentColor = BrandBlue,
                            normalTextColor = SurfaceWhite,
                            icon = Icons.Filled.TrendingUp,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AnalyticsKpiCard(
                            label = "Entries",
                            value = "${filteredTransactions.size}",
                            sublabel = if (filteredTransactions.size == 1) "transaction" else "transactions",
                            accentColor = BrandYellow,
                            normalTextColor = PureBlack,
                            icon = Icons.Filled.ReceiptLong,
                            modifier = Modifier.weight(1f)
                        )
                        AnalyticsKpiCard(
                            label = "Top Category",
                            value = topCategory?.label ?: "—",
                            sublabel = topCategory?.let { "${formatCompactRupee(it.amount)} · ${it.percent}%" } ?: "No data",
                            accentColor = BrandGreen,
                            normalTextColor = PureBlack,
                            icon = Icons.Filled.Category,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Interactive Category Donut Card
                AnalyticsSectionCard(
                    title = "Categories",
                    icon = Icons.Filled.PieChart,
                    iconTint = PrimaryPurpleLight,
                    trailingLabel = if (activeCategorySlice != null) "Tap to reset" else "Tap slice",
                    onTrailingClick = if (activeCategorySlice != null) {
                        { selectedCategoryKey = null }
                    } else null,
                    modifier = Modifier.staggeredEntrance(3)
                ) {
                    val centerAmount = activeCategorySlice?.amount ?: totalSpend
                    val centerLabel = activeCategorySlice?.label ?: "Total"
                    val centerLabelColor = activeCategorySlice?.textColor ?: OnSurfaceVariant

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier.size(176.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            InteractiveDonutCanvas(
                                slices = categorySlices,
                                selectedKey = selectedCategoryKey,
                                onSelectKey = { key ->
                                    selectedCategoryKey = if (key == selectedCategoryKey) null else key
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = formatCompactRupee(centerAmount),
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                                    color = SurfaceWhite,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = centerLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = centerLabelColor,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        categorySlices.forEach { slice ->
                            val isSelected = selectedCategoryKey == slice.key
                            val barTarget = if (totalSpend > 0.0) (slice.amount / totalSpend).toFloat().coerceIn(0f, 1f) else 0f
                            val barFraction by animateFloatAsState(
                                targetValue = barTarget,
                                animationSpec = tween(550, easing = PayDexMotion.EmphasizedDecel),
                                label = "cat_bar_${slice.key}"
                            )
                            val rowBg by animateColorAsState(
                                targetValue = if (isSelected) slice.color.copy(alpha = 0.16f) else Color.Transparent,
                                animationSpec = tween(PayDexMotion.DURATION_QUICK),
                                label = "cat_row_bg_${slice.key}"
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(rowBg)
                                    .bentoClickable(scaleDown = 0.98f) {
                                        selectedCategoryKey = if (isSelected) null else slice.key
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(slice.color.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = getCategoryIcon(slice.label),
                                                contentDescription = slice.label,
                                                tint = slice.textColor,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Text(
                                            text = slice.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isSelected) slice.textColor else OnSurface,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${slice.percent}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OnSurfaceVariant,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        text = formatCompactRupee(slice.amount),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SurfaceWhite,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.08f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(barFraction)
                                            .fillMaxHeight()
                                            .clip(CircleShape)
                                            .background(slice.color)
                                    )
                                }
                            }
                        }
                    }
                }

                // Spending Bar Chart Card
                AnalyticsSectionCard(
                    title = when (selectedPeriod) {
                        AnalyticsPeriod.DAYS_7 -> "Daily Spend"
                        AnalyticsPeriod.DAYS_30 -> "30-Day Trend"
                        AnalyticsPeriod.ALL -> "Monthly Spend"
                    },
                    icon = Icons.Filled.BarChart,
                    iconTint = BrandBlue,
                    trailingLabel = selectedBucketIndex?.let { idx ->
                        spendBuckets.getOrNull(idx)?.let { "${it.rangeLabel} · ${formatCompactRupee(it.amount)}" }
                    },
                    modifier = Modifier.staggeredEntrance(4)
                ) {
                    SpendingBarChart(
                        buckets = spendBuckets,
                        selectedIndex = selectedBucketIndex,
                        onSelectBucket = { idx ->
                            selectedBucketIndex = if (selectedBucketIndex == idx) null else idx
                        }
                    )
                }

                // Payment Method Breakdown Card
                if (methodBreakdown.isNotEmpty()) {
                    AnalyticsSectionCard(
                        title = "Payment Methods",
                        icon = Icons.Filled.AccountBalanceWallet,
                        iconTint = AmberOwed,
                        modifier = Modifier.staggeredEntrance(5)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            methodBreakdown.forEach { item ->
                                val barFraction by animateFloatAsState(
                                    targetValue = (item.amount / totalSpend).toFloat().coerceIn(0f, 1f),
                                    animationSpec = tween(550, easing = PayDexMotion.EmphasizedDecel),
                                    label = "method_bar_${item.method}"
                                )
                                val labelTint = readableTextColorFor(item.color)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(item.color)
                                            )
                                            Text(
                                                text = item.method,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = OnSurface,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${item.count} tx",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = OnSurfaceVariant
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "${item.percent}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = labelTint,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = formatCompactRupee(item.amount),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = SurfaceWhite,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.08f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(barFraction)
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(item.color)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Top Payees Ranked List Card
                if (topPayees.isNotEmpty()) {
                    val dateFmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
                    AnalyticsSectionCard(
                        title = "Top Payees",
                        icon = Icons.Filled.TrendingUp,
                        iconTint = SoftSageText,
                        modifier = Modifier.staggeredEntrance(6)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            topPayees.forEachIndexed { idx, payee ->
                                val rankAccent = ChartAccentPalette[idx % ChartAccentPalette.size]
                                val rankTextColor = if (rankAccent == GreenSettled || rankAccent == AmberOwed) PureBlack else SurfaceWhite
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (outlineOnly) Color.Black else SurfaceContainerHigh.copy(alpha = 0.7f))
                                        .then(
                                            if (outlineOnly) Modifier.border(1.dp, OutlineVariant.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                            else Modifier
                                        )
                                        .bentoClickable(scaleDown = 0.97f) {
                                            viewModel.selectTransactionForDetails(payee.latestTx.id)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(rankAccent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${idx + 1}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = rankTextColor,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = payee.payeeName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = OnSurface,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${payee.txCount} ${if (payee.txCount == 1) "entry" else "entries"} · ${dateFmt.format(Date(payee.latestTx.timestamp))}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = OnSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = formatCompactRupee(payee.totalAmount),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = SurfaceWhite,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = "Open latest",
                                            tint = OnSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsKpiCard(
    label: String,
    value: String,
    sublabel: String,
    accentColor: Color,
    normalTextColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val outlineOnly = LocalOutlineMode.current
    val bgColor = amoledSurface(accentColor)
    val inkColor = amoledInk(
        accent = readableTextColorFor(accentColor),
        normalContent = normalTextColor
    )
    val subtleColor = if (outlineOnly) OnSurfaceVariant else normalTextColor.copy(alpha = 0.78f)
    val iconBg = if (outlineOnly) accentColor.copy(alpha = 0.16f) else normalTextColor.copy(alpha = 0.16f)
    val textureTint = if (outlineOnly) Color.White.copy(alpha = 0.04f)
    else if (normalTextColor == PureBlack) Color.Black.copy(alpha = 0.08f)
    else Color.White.copy(alpha = 0.12f)

    Box(
        modifier = modifier
            .height(126.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(bgColor)
            .then(
                if (outlineOnly) Modifier.border(1.dp, accentColor.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
                else Modifier
            )
            .topographicTexture(textureTint)
            .padding(16.dp)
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
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = subtleColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = inkColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                    color = inkColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = sublabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = subtleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AnalyticsSectionCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    trailingLabel: String? = null,
    onTrailingClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val outlineOnly = LocalOutlineMode.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(neutralSurface(SurfaceContainer))
            .border(
                width = 1.dp,
                color = if (outlineOnly) OutlineVariant.copy(alpha = 0.6f) else OutlineVariant.copy(alpha = 0.22f),
                shape = RoundedCornerShape(24.dp)
            )
            .topographicTexture(Color.White.copy(alpha = 0.03f))
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = OnSurface,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (!trailingLabel.isNullOrBlank()) {
                    val chipModifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .then(
                            if (onTrailingClick != null) Modifier.bentoClickable(scaleDown = 0.94f, onClick = onTrailingClick)
                            else Modifier
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                    Box(modifier = chipModifier) {
                        Text(
                            text = trailingLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = OnSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            content()
        }
    }
}

@Composable
private fun InteractiveDonutCanvas(
    slices: List<CategorySlice>,
    selectedKey: String?,
    onSelectKey: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val sweepProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(700, easing = PayDexMotion.EmphasizedDecel),
        label = "donut_progress"
    )
    val total = slices.sumOf { it.amount }.coerceAtLeast(1.0)
    val gapDegrees = if (slices.size > 1) 3f else 0f

    Canvas(
        modifier = modifier
            .padding(8.dp)
            .pointerInput(slices, total) {
                detectTapGestures { offset ->
                    if (slices.isEmpty()) return@detectTapGestures
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val dx = offset.x - cx
                    val dy = offset.y - cy
                    val radius = hypot(dx, dy)
                    val outerRadius = minOf(size.width, size.height) / 2f
                    val innerRadius = outerRadius - 36.dp.toPx()
                    if (radius < innerRadius) {
                        onSelectKey(null)
                        return@detectTapGestures
                    }
                    val angle = ((Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 90.0 + 360.0) % 360.0).toFloat()
                    var acc = 0f
                    val hit = slices.firstOrNull { slice ->
                        val span = ((slice.amount / total) * 360.0).toFloat()
                        val matches = angle >= acc && angle <= acc + span
                        acc += span
                        matches
                    }
                    onSelectKey(hit?.key)
                }
            }
    ) {
        val baseStroke = 20.dp.toPx()
        val selectedStroke = 25.dp.toPx()
        val diameter = size.minDimension - selectedStroke
        val topLeft = Offset(
            (size.width - diameter) / 2f,
            (size.height - diameter) / 2f
        )
        val arcSize = Size(diameter, diameter)

        if (slices.isEmpty()) {
            drawArc(
                color = OutlineVariant.copy(alpha = 0.3f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = baseStroke)
            )
            return@Canvas
        }

        // Background ring
        drawArc(
            color = Color.White.copy(alpha = 0.06f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = baseStroke)
        )

        var startAngle = -90f
        slices.forEach { slice ->
            val rawSweep = ((slice.amount / total) * 360.0).toFloat() * sweepProgress
            val drawnSweep = (rawSweep - gapDegrees).coerceAtLeast(if (rawSweep > 1f) 1.5f else 0f)
            val isSelected = selectedKey == slice.key
            val alpha = when {
                selectedKey == null -> 1f
                isSelected -> 1f
                else -> 0.28f
            }
            drawArc(
                color = slice.color.copy(alpha = alpha),
                startAngle = startAngle + gapDegrees / 2f,
                sweepAngle = drawnSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(
                    width = if (isSelected) selectedStroke else baseStroke,
                    cap = StrokeCap.Butt
                )
            )
            startAngle += rawSweep
        }
    }
}

@Composable
private fun SpendingBarChart(
    buckets: List<SpendBucket>,
    selectedIndex: Int?,
    onSelectBucket: (Int) -> Unit
) {
    val maxAmount = (buckets.maxOfOrNull { it.amount } ?: 0.0).coerceAtLeast(1.0)
    val chartHeight = 148.dp

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeight + 48.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            buckets.forEachIndexed { idx, bucket ->
                val targetFraction = (bucket.amount / maxAmount).toFloat().coerceIn(0f, 1f)
                val animatedFraction by animateFloatAsState(
                    targetValue = targetFraction,
                    animationSpec = tween(550, easing = PayDexMotion.EmphasizedDecel),
                    label = "spend_bar_$idx"
                )
                val isSelected = selectedIndex == idx
                val isPeak = bucket.amount > 0.0 && bucket.amount == maxAmount
                val barColor = when {
                    bucket.amount <= 0.0 -> Color.White.copy(alpha = 0.07f)
                    isSelected -> SurfaceWhite
                    isPeak -> BrandPurple
                    else -> bucket.color.copy(alpha = if (selectedIndex != null) 0.35f else 0.9f)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(12.dp))
                        .bentoClickable(scaleDown = 0.94f) { onSelectBucket(idx) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    // Compact Rupee label above bar
                    Text(
                        text = if (bucket.amount > 0.0) formatCompactRupee(bucket.amount) else "",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (isSelected || isPeak) SurfaceWhite else OnSurfaceVariant,
                        fontWeight = if (isSelected || isPeak) FontWeight.ExtraBold else FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.height(16.dp)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Bar track + animated rounded fill
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height(chartHeight)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.04f)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        val minVisibleHeight = if (bucket.amount > 0.0) 8.dp else 4.dp
                        val dynamicHeight = (chartHeight * animatedFraction).coerceAtLeast(minVisibleHeight)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(dynamicHeight)
                                .clip(RoundedCornerShape(10.dp))
                                .background(barColor)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = bucket.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (isSelected) SurfaceWhite else OnSurfaceVariant,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalyticsEmptyState(
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCtaClick: () -> Unit
) {
    val outlineOnly = LocalOutlineMode.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .staggeredEntrance(2)
            .clip(RoundedCornerShape(24.dp))
            .background(neutralSurface(SurfaceContainer))
            .border(1.dp, OutlineVariant.copy(alpha = if (outlineOnly) 0.6f else 0.25f), RoundedCornerShape(24.dp))
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(PrimaryPurple.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PieChart,
                    contentDescription = null,
                    tint = PrimaryPurpleLight,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = OnSurface,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = OnSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(PrimaryPurple)
                    .bentoClickable(scaleDown = 0.94f, onClick = onCtaClick)
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(18.dp))
                Text(ctaLabel, style = MaterialTheme.typography.labelLarge, color = SurfaceWhite, fontWeight = FontWeight.Bold)
            }
        }
    }
}
