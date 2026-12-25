package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.PieChart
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import com.example.ui.theme.AmberOwed
import com.example.ui.theme.BrandGreen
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
import com.example.ui.theme.TrueBlack
import com.example.ui.theme.amoledCanvas
import com.example.ui.theme.neutralSurface
import com.example.ui.viewmodel.PayDexViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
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
                val label = if (daysAgo == 0) "Now" else dayFmt.format(bucketStart.time).take(3)
                val rangeLabel = if (daysAgo == 0) "Today" else shortDateFmt.format(bucketStart.time)
                SpendBucket(
                    label = label,
                    rangeLabel = rangeLabel,
                    amount = sum,
                    color = ChartAccentPalette[idx % ChartAccentPalette.size]
                )
            }
        }

        AnalyticsPeriod.DAYS_30 -> {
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
                val rangeLabel = "${shortDateFmt.format(bucketStart.time)}-${shortDateFmt.format(lastIncluded.time)}"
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
                val rangeLabel = (if (spansMultipleYears) monthYearFmt else SimpleDateFormat("MMM yyyy", Locale.getDefault()))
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
    var showAllHighlights by remember { mutableStateOf(false) }

    val allTotalSpend = remember(allTransactions) { allTransactions.sumOf { it.amount } }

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
    val shareOfAllPct = remember(totalSpend, allTotalSpend, selectedPeriod) {
        when {
            allTotalSpend <= 0.0 -> 0
            selectedPeriod == AnalyticsPeriod.ALL -> 100
            else -> ((totalSpend / allTotalSpend) * 100.0).roundToInt().coerceIn(0, 100)
        }
    }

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
            filteredTransactions
                .groupBy { normalizeCategoryLabel(it.category) }
                .entries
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
        }
    }

    val topCategory = categorySlices.firstOrNull()
    val spendBuckets = remember(filteredTransactions, selectedPeriod) {
        buildSpendBuckets(filteredTransactions, selectedPeriod)
    }

    // Default highlighted column to peak non-zero bucket so tooltip feels alive immediately
    val activeBucketIdx = remember(spendBuckets, selectedBucketIndex) {
        selectedBucketIndex?.takeIf { it in spendBuckets.indices }
            ?: spendBuckets.indices.maxByOrNull { spendBuckets[it].amount }
                ?.takeIf { spendBuckets[it].amount > 0.0 }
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
                .padding(horizontal = 18.dp)
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Bar: comfortable clearance below status bar, 48dp tonal Back & + Add buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, bottom = 12.dp)
                    .staggeredEntrance(0),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(neutralSurface(SurfaceContainerHigh))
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
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = "Analytics",
                    style = MaterialTheme.typography.headlineSmall,
                    color = OnSurface,
                    fontWeight = FontWeight.ExtraBold
                )

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(neutralSurface(SurfaceContainerHigh))
                        .then(
                            if (outlineOnly) Modifier.border(1.dp, OutlineVariant.copy(alpha = 0.7f), CircleShape)
                            else Modifier
                        )
                        .bentoClickable(scaleDown = 0.92f) { viewModel.openRecordCashScreen() }
                        .testTag("analytics_add_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add entry",
                        tint = OnSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (allTransactions.isEmpty()) {
                AnalyticsEmptyState(
                    title = "No spend data yet",
                    subtitle = "Add or scan a payment to unlock your spending charts.",
                    ctaLabel = "Add Entry",
                    onCtaClick = { viewModel.openRecordCashScreen() }
                )
            } else {
                // 1. Giant Vibrant Purple Hero Card (Period Pills + Progress + Stacked Block Bar Chart)
                val heroBg = if (outlineOnly) TrueBlack else PrimaryPurple
                val heroBorder = if (outlineOnly) OutlineVariant.copy(alpha = 0.0f) else Color.Transparent
                val progressAnim by animateFloatAsState(
                    targetValue = (shareOfAllPct / 100f).coerceIn(0f, 1f),
                    animationSpec = tween(600, easing = PayDexMotion.EmphasizedDecel),
                    label = "hero_progress"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredEntrance(1)
                        .clip(RoundedCornerShape(36.dp))
                        .background(heroBg)
                        .then(
                            if (outlineOnly) Modifier.border(1.5.dp, PrimaryPurple.copy(alpha = 0.85f), RoundedCornerShape(36.dp))
                            else Modifier.border(0.dp, heroBorder, RoundedCornerShape(36.dp))
                        )
                ) {
                    // Localized subtle top-right topographic contour swirl
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val center = Offset(size.width * 0.94f, size.height * 0.10f)
                        listOf(64f, 96f, 128f, 162f).forEachIndexed { i, r ->
                            drawCircle(
                                color = Color.White.copy(alpha = if (outlineOnly) 0.06f else (0.11f - i * 0.018f)),
                                radius = r.dp.toPx(),
                                center = center,
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Top centered pill selector: 7D | 30D | All
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (outlineOnly) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.16f))
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AnalyticsPeriod.entries.forEach { period ->
                                    val selected = selectedPeriod == period
                                    val pillBg by animateColorAsState(
                                        targetValue = when {
                                            selected && outlineOnly -> PrimaryPurple
                                            selected -> SurfaceWhite
                                            else -> Color.Transparent
                                        },
                                        animationSpec = tween(PayDexMotion.DURATION_QUICK),
                                        label = "hero_period_bg"
                                    )
                                    val pillFg by animateColorAsState(
                                        targetValue = when {
                                            selected -> PureBlack
                                            else -> SurfaceWhite.copy(alpha = 0.88f)
                                        },
                                        animationSpec = tween(PayDexMotion.DURATION_QUICK),
                                        label = "hero_period_fg"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .height(40.dp)
                                            .clip(CircleShape)
                                            .background(pillBg)
                                            .bentoClickable(scaleDown = 0.94f) {
                                                selectedPeriod = period
                                                selectedCategoryKey = null
                                                selectedBucketIndex = null
                                            }
                                            .padding(horizontal = 24.dp)
                                            .testTag("analytics_period_${period.label.lowercase(Locale.US)}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = period.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = pillFg,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }

                        // Progress summary row
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = formatCompactRupee(totalSpend),
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontWeight = FontWeight.Black,
                                            fontSize = 34.sp
                                        ),
                                        color = SurfaceWhite,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = if (selectedPeriod == AnalyticsPeriod.ALL) {
                                            "${filteredTransactions.size} ${if (filteredTransactions.size == 1) "entry" else "entries"}"
                                        } else {
                                            "of ${formatCompactRupee(allTotalSpend)}"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SurfaceWhite.copy(alpha = 0.78f),
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(bottom = 5.dp)
                                    )
                                }

                                Text(
                                    text = "$shareOfAllPct%",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                    color = SurfaceWhite,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progressAnim)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(if (outlineOnly) PrimaryPurpleLight else SurfaceWhite)
                                )
                            }
                        }

                        // Signature Stacked Rounded-Square Block Bar Chart
                        StackedBlockBarChart(
                            buckets = spendBuckets,
                            activeIndex = activeBucketIdx,
                            outlineOnly = outlineOnly,
                            onSelectBucket = { idx -> selectedBucketIndex = idx }
                        )

                        if (filteredTransactions.isEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(SurfaceWhite)
                                        .bentoClickable(scaleDown = 0.94f) { selectedPeriod = AnalyticsPeriod.ALL }
                                        .padding(horizontal = 18.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "No entries in ${selectedPeriod.label} · Show All",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PureBlack,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                if (filteredTransactions.isNotEmpty()) {
                    // 2. Signature Crisp WHITE Highlights Card with Dual-Line Sparkline
                    val highlightsBg = if (outlineOnly) TrueBlack else SurfaceWhite
                    val highlightsInk = if (outlineOnly) SurfaceWhite else PureBlack
                    val highlightsSubtle = if (outlineOnly) OnSurfaceVariant else PureBlack.copy(alpha = 0.58f)
                    val peakBucket = spendBuckets.maxByOrNull { it.amount }
                    val largestTx = filteredTransactions.maxByOrNull { it.amount }
                    val topMethod = methodBreakdown.firstOrNull()

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggeredEntrance(2)
                            .clip(RoundedCornerShape(32.dp))
                            .background(highlightsBg)
                            .then(
                                if (outlineOnly) Modifier.border(1.2.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(32.dp))
                                else Modifier
                            )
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
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(PrimaryPurple.copy(alpha = if (outlineOnly) 0.24f else 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = PrimaryPurple,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = "Highlights",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = highlightsInk,
                                        fontWeight = FontWeight.Black
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(PrimaryPurple.copy(alpha = if (outlineOnly) 0.22f else 0.12f))
                                        .bentoClickable(scaleDown = 0.94f) { showAllHighlights = !showAllHighlights }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (showAllHighlights) "Hide" else "Show all",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (outlineOnly) PrimaryPurpleLight else PrimaryPurple,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            // Smooth dual-line sparkline chart
                            DualLineSparkline(
                                buckets = spendBuckets,
                                avgPerBucket = if (spendBuckets.isEmpty()) 0.0 else totalSpend / spendBuckets.size,
                                darkMode = outlineOnly,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp)
                            )

                            // Compact summary KPI chips
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HighlightStatChip(
                                    label = "Avg/Day",
                                    value = formatCompactRupee(avgPerDay),
                                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                                    tint = PrimaryPurple,
                                    darkMode = outlineOnly,
                                    modifier = Modifier.weight(1f)
                                )
                                HighlightStatChip(
                                    label = "Top",
                                    value = topCategory?.label ?: "—",
                                    icon = Icons.Filled.Category,
                                    tint = OrangePayment,
                                    darkMode = outlineOnly,
                                    modifier = Modifier.weight(1f)
                                )
                                HighlightStatChip(
                                    label = "Entries",
                                    value = "${filteredTransactions.size}",
                                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                    tint = if (outlineOnly) SoftSageText else Color(0xFF2E7D32),
                                    darkMode = outlineOnly,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            AnimatedVisibility(
                                visible = showAllHighlights,
                                enter = fadeIn(tween(180)) + expandVertically(),
                                exit = fadeOut(tween(140)) + shrinkVertically()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(if (outlineOnly) Color.White.copy(alpha = 0.06f) else Color(0xFFF3F1F8))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HighlightDetailRow(
                                        label = "Peak window",
                                        value = peakBucket?.let { "${it.rangeLabel} (${formatCompactRupee(it.amount)})" } ?: "—",
                                        ink = highlightsInk,
                                        subtle = highlightsSubtle
                                    )
                                    HighlightDetailRow(
                                        label = "Largest payment",
                                        value = largestTx?.let { "${it.payeeName.ifBlank { it.title }} (${formatCompactRupee(it.amount)})" } ?: "—",
                                        ink = highlightsInk,
                                        subtle = highlightsSubtle
                                    )
                                    HighlightDetailRow(
                                        label = "Top method",
                                        value = topMethod?.let { "${it.method} (${it.percent}%)" } ?: "—",
                                        ink = highlightsInk,
                                        subtle = highlightsSubtle
                                    )
                                }
                            }
                        }
                    }

                    // Multi-color 2-up Bento Accent Row (breaks up purple/white monotony)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggeredEntrance(3),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(104.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .background(if (outlineOnly) TrueBlack else SecondaryBlue)
                                .then(
                                    if (outlineOnly) Modifier.border(1.2.dp, SecondaryBlue.copy(alpha = 0.85f), RoundedCornerShape(28.dp))
                                    else Modifier
                                )
                                .padding(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Peak Window",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (outlineOnly) SecondaryBlue else SurfaceWhite.copy(alpha = 0.82f),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Column {
                                    Text(
                                        text = peakBucket?.let { formatCompactRupee(it.amount) } ?: "₹0",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                                        color = SurfaceWhite,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = peakBucket?.rangeLabel ?: "—",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (outlineOnly) OnSurfaceVariant else SurfaceWhite.copy(alpha = 0.82f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(104.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .background(if (outlineOnly) TrueBlack else GreenSettled)
                                .then(
                                    if (outlineOnly) Modifier.border(1.2.dp, GreenSettled.copy(alpha = 0.85f), RoundedCornerShape(28.dp))
                                    else Modifier
                                )
                                .padding(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Top Method",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (outlineOnly) SoftSageText else PureBlack.copy(alpha = 0.72f),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Column {
                                    Text(
                                        text = topMethod?.method ?: "—",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                                        color = if (outlineOnly) SoftSageText else PureBlack,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = topMethod?.let { "${formatCompactRupee(it.amount)} · ${it.percent}%" } ?: "No data",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (outlineOnly) OnSurfaceVariant else PureBlack.copy(alpha = 0.78f),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // 3. Interactive Category Donut Card
                    AnalyticsSectionCard(
                        title = "Categories",
                        icon = Icons.Filled.PieChart,
                        iconTint = AmberOwed,
                        trailingLabel = if (activeCategorySlice != null) "Reset" else "Tap slice",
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

                        Spacer(modifier = Modifier.height(4.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                        .clip(RoundedCornerShape(16.dp))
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

                    // 4. Payment Method Breakdown Card
                    if (methodBreakdown.isNotEmpty()) {
                        AnalyticsSectionCard(
                            title = "Methods",
                            icon = Icons.Filled.AccountBalanceWallet,
                            iconTint = AmberOwed,
                            modifier = Modifier.staggeredEntrance(4)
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

                    // 5. Top Payees Ranked List Card
                    if (topPayees.isNotEmpty()) {
                        val dateFmt = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
                        AnalyticsSectionCard(
                            title = "Top Payees",
                            icon = Icons.AutoMirrored.Filled.TrendingUp,
                            iconTint = SoftSageText,
                            modifier = Modifier.staggeredEntrance(5)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                topPayees.forEachIndexed { idx, payee ->
                                    val rankAccent = ChartAccentPalette[idx % ChartAccentPalette.size]
                                    val rankTextColor = if (rankAccent == GreenSettled || rankAccent == AmberOwed) PureBlack else SurfaceWhite
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(if (outlineOnly) TrueBlack else SurfaceContainerHigh.copy(alpha = 0.72f))
                                            .then(
                                                if (outlineOnly) Modifier.border(1.dp, OutlineVariant.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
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
}

@Composable
private fun StackedBlockBarChart(
    buckets: List<SpendBucket>,
    activeIndex: Int?,
    outlineOnly: Boolean,
    onSelectBucket: (Int) -> Unit
) {
    val maxAmount = (buckets.maxOfOrNull { it.amount } ?: 0.0).coerceAtLeast(1.0)
    val maxBlocks = 7
    val blockHeight = 14.dp
    val blockGap = 4.dp
    val stackHeight = blockHeight * maxBlocks + blockGap * (maxBlocks - 1)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Floating tooltip pill with downward triangle pointer aligned over active column
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            if (activeIndex != null && activeIndex in buckets.indices) {
                val activeBucket = buckets[activeIndex]
                val colCount = buckets.size.coerceAtLeast(1)
                Box(modifier = Modifier.fillMaxWidth()) {
                    val pointerFrac = (activeIndex + 0.5f) / colCount.toFloat()
                    // Keep pill inside bounds while pointer aims accurately at column center
                    val align = when {
                        activeIndex == 0 -> Alignment.CenterStart
                        activeIndex == colCount - 1 -> Alignment.CenterEnd
                        else -> Alignment.Center
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = when (align) {
                            Alignment.CenterStart -> Alignment.Start
                            Alignment.CenterEnd -> Alignment.End
                            else -> Alignment.CenterHorizontally
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SurfaceWhite)
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${formatCompactRupee(activeBucket.amount)} · ${activeBucket.rangeLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureBlack,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    // Tiny downward triangle pointer centered over the active column
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .align(Alignment.BottomCenter)
                    ) {
                        val px = size.width * pointerFrac
                        val tri = Path().apply {
                            moveTo(px - 5.dp.toPx(), 0f)
                            lineTo(px + 5.dp.toPx(), 0f)
                            lineTo(px, size.height)
                            close()
                        }
                        drawPath(path = tri, color = SurfaceWhite)
                    }
                }
            }
        }

        // Stacked rounded-square block columns
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            buckets.forEachIndexed { idx, bucket ->
                val isSelected = activeIndex == idx
                val ratio = (bucket.amount / maxAmount).toFloat().coerceIn(0f, 1f)
                val litBlocks = if (bucket.amount <= 0.0) 0 else ceil(ratio * maxBlocks).toInt().coerceIn(1, maxBlocks)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .bentoClickable(scaleDown = 0.94f) { onSelectBucket(idx) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp)
                            .height(stackHeight)
                    ) {
                        val bh = blockHeight.toPx()
                        val gap = blockGap.toPx()
                        val corner = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                        for (b in 0 until maxBlocks) {
                            val y = size.height - (b + 1) * bh - b * gap
                            val isLit = b < litBlocks
                            val isTopLit = isLit && b == litBlocks - 1
                            val color = when {
                                !isLit -> Color.White.copy(alpha = if (outlineOnly) 0.07f else 0.12f)
                                isSelected && isTopLit -> SurfaceWhite
                                isSelected -> {
                                    val t = (b + 1f) / litBlocks.coerceAtLeast(1)
                                    if (outlineOnly) PrimaryPurpleLight.copy(alpha = 0.38f + 0.52f * t)
                                    else Color.White.copy(alpha = 0.38f + 0.44f * t)
                                }
                                else -> {
                                    val t = (b + 1f) / litBlocks.coerceAtLeast(1)
                                    if (outlineOnly) PrimaryPurple.copy(alpha = 0.28f + 0.44f * t)
                                    else Color.White.copy(alpha = 0.24f + 0.38f * t)
                                }
                            }
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(0f, y),
                                size = Size(size.width, bh),
                                cornerRadius = corner
                            )
                        }
                    }

                    Text(
                        text = bucket.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = if (isSelected) SurfaceWhite else SurfaceWhite.copy(alpha = 0.68f),
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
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
private fun DualLineSparkline(
    buckets: List<SpendBucket>,
    avgPerBucket: Double,
    darkMode: Boolean,
    modifier: Modifier = Modifier
) {
    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(700, easing = PayDexMotion.EmphasizedDecel),
        label = "sparkline_progress"
    )
    val guideColor = if (darkMode) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)

    Canvas(modifier = modifier) {
        if (buckets.isEmpty()) return@Canvas
        val padTop = 12.dp.toPx()
        val padBottom = 10.dp.toPx()
        val padH = 6.dp.toPx()
        val chartW = (size.width - padH * 2f).coerceAtLeast(1f)
        val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)
        val maxVal = maxOf(buckets.maxOf { it.amount }, avgPerBucket, 1.0) * 1.15

        // Subtle dashed horizontal guide lines
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
        listOf(0f, 0.5f, 1f).forEach { frac ->
            val y = padTop + chartH * frac
            drawLine(
                color = guideColor,
                start = Offset(padH, y),
                end = Offset(size.width - padH, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = if (frac < 1f) dashEffect else null
            )
        }

        val count = buckets.size
        val stepX = if (count <= 1) chartW else chartW / (count - 1).toFloat()

        // Current period spend points
        val spendPoints = buckets.mapIndexed { idx, bucket ->
            val x = padH + idx * stepX
            val norm = (bucket.amount / maxVal).toFloat().coerceIn(0f, 1f) * progress
            val y = padTop + chartH * (1f - norm)
            Offset(x, y)
        }

        // Smooth rolling/average comparison curve
        val avgPoints = buckets.mapIndexed { idx, _ ->
            val x = padH + idx * stepX
            val sliceStart = (idx - 1).coerceAtLeast(0)
            val sliceEnd = (idx + 1).coerceAtMost(count - 1)
            val localAvg = (sliceStart..sliceEnd).map { buckets[it].amount }.average()
            val blended = localAvg * 0.55 + avgPerBucket * 0.45
            val norm = (blended / maxVal).toFloat().coerceIn(0f, 1f) * progress
            val y = padTop + chartH * (1f - norm)
            Offset(x, y)
        }

        fun buildSmoothPath(pts: List<Offset>): Path {
            val path = Path()
            if (pts.isEmpty()) return path
            path.moveTo(pts.first().x, pts.first().y)
            for (i in 1 until pts.size) {
                val prev = pts[i - 1]
                val curr = pts[i]
                val cx = (prev.x + curr.x) / 2f
                path.cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
            }
            return path
        }

        val spendPath = buildSmoothPath(spendPoints)
        val avgPath = buildSmoothPath(avgPoints)

        // Subtle vertical gradient fill under spend curve
        val fillPath = Path().apply {
            addPath(spendPath)
            lineTo(spendPoints.last().x, padTop + chartH)
            lineTo(spendPoints.first().x, padTop + chartH)
            close()
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    OrangePayment.copy(alpha = if (darkMode) 0.28f else 0.22f),
                    OrangePayment.copy(alpha = 0.0f)
                ),
                startY = padTop,
                endY = padTop + chartH
            )
        )

        // Secondary purple average baseline curve
        drawPath(
            path = avgPath,
            color = if (darkMode) PrimaryPurpleLight.copy(alpha = 0.85f) else PrimaryPurple,
            style = Stroke(
                width = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Primary orange/coral spend curve
        drawPath(
            path = spendPath,
            color = OrangePayment,
            style = Stroke(
                width = 3.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Peak dot marker
        val peakIdx = buckets.indices.maxByOrNull { buckets[it].amount } ?: 0
        if (buckets[peakIdx].amount > 0.0) {
            val pt = spendPoints[peakIdx]
            drawCircle(color = OrangePayment.copy(alpha = 0.25f), radius = 8.dp.toPx(), center = pt)
            drawCircle(color = OrangePayment, radius = 4.5.dp.toPx(), center = pt)
            drawCircle(color = if (darkMode) TrueBlack else SurfaceWhite, radius = 2.dp.toPx(), center = pt)
        }
    }
}

@Composable
private fun HighlightStatChip(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    darkMode: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (darkMode) tint.copy(alpha = 0.14f) else tint.copy(alpha = 0.11f))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (darkMode) OnSurfaceVariant else PureBlack.copy(alpha = 0.65f),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
            color = if (darkMode) SurfaceWhite else PureBlack,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HighlightDetailRow(
    label: String,
    value: String,
    ink: Color,
    subtle: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = subtle,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = ink,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp)
        )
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
            .clip(RoundedCornerShape(32.dp))
            .background(neutralSurface(SurfaceContainer))
            .border(
                width = 1.dp,
                color = if (outlineOnly) OutlineVariant.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.05f),
                shape = RoundedCornerShape(32.dp)
            )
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
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                if (!trailingLabel.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .then(
                                if (onTrailingClick != null) Modifier.bentoClickable(scaleDown = 0.94f, onClick = onTrailingClick)
                                else Modifier
                            )
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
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
            .staggeredEntrance(1)
            .clip(RoundedCornerShape(32.dp))
            .background(if (outlineOnly) TrueBlack else PrimaryPurple)
            .then(
                if (outlineOnly) Modifier.border(1.5.dp, PrimaryPurple.copy(alpha = 0.85f), RoundedCornerShape(32.dp))
                else Modifier
            )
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
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PieChart,
                    contentDescription = null,
                    tint = SurfaceWhite,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = SurfaceWhite,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SurfaceWhite.copy(alpha = 0.8f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SurfaceWhite)
                    .bentoClickable(scaleDown = 0.94f, onClick = onCtaClick)
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = PureBlack, modifier = Modifier.size(18.dp))
                Text(ctaLabel, style = MaterialTheme.typography.labelLarge, color = PureBlack, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
