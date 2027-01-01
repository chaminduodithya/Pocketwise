package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.TransactionType
import com.example.ui.theme.BudgetProgress
import com.example.ui.theme.CategoryBarSegment
import com.example.ui.theme.CategoryTints
import com.example.ui.theme.PocketCard
import com.example.ui.theme.PocketInsetDivider
import com.example.ui.theme.PocketMotion
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.PrimaryPillButton
import com.example.ui.theme.StackedCategoryBar
import com.example.ui.theme.pocketEntrance
import com.example.ui.theme.pocketPressScale
import com.example.ui.theme.rememberAnimatedDouble
import com.example.ui.theme.rememberReducedMotion
import com.example.ui.viewmodel.InsightsUiState
import com.example.ui.viewmodel.MonthYearKey
import com.example.util.BucketSummary
import com.example.util.CategoryIcons
import com.example.util.LkrFormatter
import com.example.util.SalaryRuleSummary
import java.io.OutputStream
import java.util.Calendar
import java.util.Locale

private enum class ChartPeriodMode {
    MONTHLY,
    WEEKLY
}

private data class SpendBarDatum(
    val label: String,
    val amount: Double,
    val isCurrent: Boolean,
    val monthKey: MonthYearKey? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InsightsScreen(
    state: InsightsUiState,
    onStepMonth: (Int) -> Unit,
    onSelectMonth: (MonthYearKey) -> Unit,
    onEditSalaryClick: () -> Unit,
    onManageCategoriesClick: () -> Unit,
    onWritePdfReport: (OutputStream) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    val reducedMotion = rememberReducedMotion()
    var entered by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { entered = true }

    val context = LocalContext.current
    var selectedCategoryName by remember(state.selectedMonth) {
        mutableStateOf<String?>(null)
    }
    var chartMode by remember { mutableStateOf(ChartPeriodMode.MONTHLY) }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    onWritePdfReport(stream)
                }
            }.onSuccess {
                onShowMessage("Saved ${state.selectedMonth.shortMonth()} PDF report")
            }.onFailure {
                onShowMessage("Could not save PDF report")
            }
        }
    }

    val weeklyBars = remember(state.monthTransactions, state.daysInMonth) {
        val buckets = DoubleArray(5)
        val cal = Calendar.getInstance()
        state.monthTransactions.forEach { tx ->
            if (tx.type == TransactionType.EXPENSE) {
                cal.timeInMillis = tx.timestamp
                val day = cal.get(Calendar.DAY_OF_MONTH)
                val weekIdx = ((day - 1) / 7).coerceIn(0, 4)
                buckets[weekIdx] += tx.amount
            }
        }
        val todayCal = Calendar.getInstance()
        val isCurrentMonth = state.selectedMonth.year == todayCal.get(Calendar.YEAR) &&
            state.selectedMonth.monthZeroBased == todayCal.get(Calendar.MONTH)
        val currentWeekIdx = if (isCurrentMonth) {
            ((todayCal.get(Calendar.DAY_OF_MONTH) - 1) / 7).coerceIn(0, 4)
        } else {
            val lastNonZero = buckets.indexOfLast { it > 0.0 }
            if (lastNonZero >= 0) lastNonZero else 0
        }
        val weekCount = if (state.daysInMonth > 28) 5 else 4
        (0 until weekCount).map { idx ->
            SpendBarDatum(
                label = "W${idx + 1}",
                amount = buckets[idx],
                isCurrent = idx == currentWeekIdx
            )
        }
    }

    val monthlyBars = remember(state.sixMonthSeries) {
        state.sixMonthSeries.map { bar ->
            SpendBarDatum(
                label = bar.monthKey.shortMonth(),
                amount = bar.expense,
                isCurrent = bar.isSelected,
                monthKey = bar.monthKey
            )
        }
    }

    val categorySegments = remember(state.categoryBreakdown, colors.isDark) {
        val top = state.categoryBreakdown.take(5)
        val rest = state.categoryBreakdown.drop(5)
        val items = top.map {
            CategoryBarSegment(
                name = it.categoryName,
                amount = it.amount,
                percentage = it.percentage,
                color = CategoryTints.chartColorFor(it.categoryName, colors.isDark)
            )
        }
        if (rest.isNotEmpty()) {
            val restAmt = rest.sumOf { it.amount }
            val restPct = rest.sumOf { it.percentage.toDouble() }.toFloat()
            items + CategoryBarSegment(
                name = "Others",
                amount = restAmt,
                percentage = restPct,
                color = colors.faint
            )
        } else {
            items
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Month switcher pill chips + prev/next arrows
            item(key = "insights_month_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pocketEntrance(entered, delayMillis = 0),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { onStepMonth(-1) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("insights_prev_month")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronLeft,
                            contentDescription = "Previous month",
                            tint = colors.ink
                        )
                    }

                    if (state.sixMonthSeries.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                state.sixMonthSeries,
                                key = { "${it.monthKey.year}_${it.monthKey.monthZeroBased}" }
                            ) { bar ->
                                val selected = bar.isSelected
                                val chipInteraction = remember { MutableInteractionSource() }
                                val colorSpec = if (reducedMotion) tween<Color>(0) else tween(PocketMotion.CrossfadeMs, easing = PocketMotion.EaseOut)
                                val chipBg by animateColorAsState(
                                    targetValue = if (selected) colors.ink else colors.surface,
                                    animationSpec = colorSpec,
                                    label = "insights_month_bg"
                                )
                                val chipFg by animateColorAsState(
                                    targetValue = if (selected) colors.bg else colors.muted,
                                    animationSpec = colorSpec,
                                    label = "insights_month_fg"
                                )
                                Surface(
                                    onClick = { onSelectMonth(bar.monthKey) },
                                    interactionSource = chipInteraction,
                                    shape = CircleShape,
                                    color = chipBg,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .pocketPressScale(chipInteraction)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    ) {
                                        Text(
                                            text = bar.monthKey.shortMonth(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = chipFg
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = state.selectedMonth.label(),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink
                            )
                        }
                    }

                    IconButton(
                        onClick = { onStepMonth(1) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("insights_next_month")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = "Next month",
                            tint = colors.ink
                        )
                    }
                }
            }

            // Summary card: big savings rate %, income, spend, saved (consistent LKR format)
            item(key = "insights_summary_card") {
                val savedPositive = state.savedThisMonth >= 0.0
                val monthIncome = state.totalSpend + state.savedThisMonth
                val animatedRate = rememberAnimatedDouble(
                    targetValue = state.savingsRatePercent.toDouble(),
                    startFromZero = false
                )
                val animatedSaved = rememberAnimatedDouble(
                    targetValue = if (savedPositive) state.savedThisMonth else -state.savedThisMonth,
                    startFromZero = false
                )
                val animatedIncome = rememberAnimatedDouble(
                    targetValue = monthIncome.coerceAtLeast(0.0),
                    startFromZero = false
                )
                val animatedSpend = rememberAnimatedDouble(
                    targetValue = state.totalSpend,
                    startFromZero = false
                )
                val animatedDaily = rememberAnimatedDouble(
                    targetValue = state.dailyAverage,
                    startFromZero = false
                )
                PocketCard(modifier = Modifier.pocketEntrance(entered, delayMillis = 50)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SAVINGS RATE · ${state.selectedMonth.shortMonth().uppercase(Locale.US)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = String.format(Locale.US, "%.0f%%", animatedRate),
                                style = MaterialTheme.typography.displaySmall,
                                color = if (savedPositive) colors.positive else colors.negative,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (savedPositive) {
                                    "Saved ${LkrFormatter.format(animatedSaved)} this month"
                                } else {
                                    "Spent ${LkrFormatter.format(animatedSaved)} over income"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = if (savedPositive) colors.muted else colors.negative
                            )
                        }

                        if (state.spendDeltaPercent != null) {
                            val delta = state.spendDeltaPercent
                            val isLess = delta <= 0f
                            Surface(
                                shape = CircleShape,
                                color = if (isLess) colors.positiveSoft else colors.negativeSoft
                            ) {
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%.0f%% %s vs %s",
                                        kotlin.math.abs(delta),
                                        if (isLess) "less" else "more",
                                        state.prevMonthShortLabel
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 0.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (isLess) colors.positive else colors.negative,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    PocketInsetDivider(startIndent = 0.dp)
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Income", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = LkrFormatter.format(animatedIncome),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.positive,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        VerticalDivider(
                            modifier = Modifier
                                .height(30.dp)
                                .padding(horizontal = 8.dp),
                            thickness = 1.dp,
                            color = colors.divider
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Spent", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = LkrFormatter.format(animatedSpend),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Daily average: ${LkrFormatter.format(animatedDaily)} across ${state.daysInMonth} days",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = colors.muted
                    )
                }
            }

            // Clean spend bar chart with Monthly / Weekly toggle (no gridlines, top labels)
            item(key = "insights_trend_card") {
                val activeBars = if (chartMode == ChartPeriodMode.MONTHLY) monthlyBars else weeklyBars
                PocketCard(
                    modifier = Modifier
                        .pocketEntrance(entered, delayMillis = 100)
                        .testTag("insights_line_chart")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Spending trend",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink
                            )
                            Text(
                                text = if (chartMode == ChartPeriodMode.MONTHLY) {
                                    "6-month expenses"
                                } else {
                                    "${state.selectedMonth.shortMonth()} by week"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }

                        // Quiet Monthly / Weekly pill toggle with sliding thumb
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceMuted
                        ) {
                            val pillWidth = 116.dp
                            val thumbOffset by animateDpAsState(
                                targetValue = if (chartMode == ChartPeriodMode.WEEKLY) 56.dp else 0.dp,
                                animationSpec = if (reducedMotion) {
                                    tween(0)
                                } else {
                                    tween(durationMillis = PocketMotion.CrossfadeMs, easing = PocketMotion.EaseOut)
                                },
                                label = "insights_period_thumb"
                            )
                            Box(
                                modifier = Modifier
                                    .width(pillWidth)
                                    .padding(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .offset(x = thumbOffset)
                                        .width(54.dp)
                                        .height(38.dp)
                                        .clip(CircleShape)
                                        .background(colors.ink)
                                )
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    listOf(
                                        ChartPeriodMode.MONTHLY to "Month",
                                        ChartPeriodMode.WEEKLY to "Week"
                                    ).forEach { (period, label) ->
                                        val selected = chartMode == period
                                        val labelColor by animateColorAsState(
                                            targetValue = if (selected) colors.bg else colors.muted,
                                            animationSpec = if (reducedMotion) tween(0) else tween(PocketMotion.CrossfadeMs, easing = PocketMotion.EaseOut),
                                            label = "insights_period_fg"
                                        )
                                        val interaction = remember { MutableInteractionSource() }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .heightIn(min = 38.dp)
                                                .clip(CircleShape)
                                                .pocketPressScale(interaction)
                                                .clickable(
                                                    interactionSource = interaction,
                                                    indication = null
                                                ) { chartMode = period }
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
                                                color = labelColor,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    val maxVal = activeBars.maxOfOrNull { it.amount }?.coerceAtLeast(1.0) ?: 1.0
                    if (activeBars.all { it.amount <= 0.0 }) {
                        Text(
                            text = "No expenses recorded for this period yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted
                        )
                    } else {
                        SimpleSpendBarChart(
                            bars = activeBars,
                            maxValue = maxVal,
                            onBarClick = { datum ->
                                if (datum.monthKey != null) {
                                    onSelectMonth(datum.monthKey)
                                }
                            }
                        )
                    }
                }
            }

            // Category breakdown: shared StackedCategoryBar + legend + category rows
            item(key = "insights_categories_card") {
                PocketCard(modifier = Modifier.pocketEntrance(entered, delayMillis = 150)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Category breakdown",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink
                            )
                            Text(
                                text = "${state.categoryBreakdown.size} active categor${if (state.categoryBreakdown.size == 1) "y" else "ies"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }
                        if (selectedCategoryName != null) {
                            TextButton(
                                onClick = { selectedCategoryName = null },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Clear", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                            }
                        }
                    }

                    if (state.categoryBreakdown.isEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No expenses recorded in ${state.selectedMonth.label()}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted
                        )
                    } else {
                        Spacer(modifier = Modifier.height(14.dp))
                        StackedCategoryBar(
                            segments = categorySegments,
                            selectedName = selectedCategoryName,
                            valueFormatter = { LkrFormatter.format(it) },
                            onSegmentClick = { name ->
                                if (name != "Others") {
                                    selectedCategoryName = if (selectedCategoryName == name) null else name
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        PocketInsetDivider(startIndent = 0.dp)
                        Spacer(modifier = Modifier.height(6.dp))

                        state.categoryBreakdown.forEachIndexed { index, item ->
                            val isHighlighted = item.categoryName == selectedCategoryName
                            val tint = CategoryTints.forCategory(item.categoryName, colors.isDark)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isHighlighted) colors.surfaceMuted else Color.Transparent)
                                    .clickable {
                                        selectedCategoryName =
                                            if (selectedCategoryName == item.categoryName) null else item.categoryName
                                    }
                                    .padding(horizontal = if (isHighlighted) 10.dp else 0.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tint.first),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = CategoryIcons.iconFor(item.categoryName),
                                            contentDescription = null,
                                            tint = tint.second,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.categoryName,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                            color = colors.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${item.percentage.toInt()}% of spend",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.muted
                                        )
                                    }
                                    Text(
                                        text = LkrFormatter.format(item.amount),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.ink,
                                        maxLines = 1
                                    )
                                }
                                BudgetProgress(
                                    fraction = (item.percentage / 100f).coerceIn(0f, 1f),
                                    fillColor = tint.second,
                                    height = 5.dp,
                                    modifier = Modifier.padding(start = 56.dp)
                                )
                            }
                            if (index < state.categoryBreakdown.lastIndex) {
                                PocketInsetDivider(startIndent = 56.dp)
                            }
                        }
                    }
                }
            }

            // 50/30/20 Salary Rule Card
            item(key = "insights_salary_card") {
                InsightsSalaryRuleCard(
                    selectedMonth = state.selectedMonth,
                    summary = state.salaryRule,
                    onEditSalaryClick = onEditSalaryClick,
                    onManageCategoriesClick = onManageCategoriesClick,
                    modifier = Modifier.pocketEntrance(entered, delayMillis = 200)
                )
            }

            // Single primary pill action for PDF Export
            item(key = "insights_pdf_button") {
                PrimaryPillButton(
                    text = "Download ${state.selectedMonth.shortMonth()} PDF report",
                    onClick = {
                        val fileName = "Pocketwise_${state.selectedMonth.shortMonth()}_${state.selectedMonth.year}.pdf"
                        pdfExportLauncher.launch(fileName)
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    modifier = Modifier
                        .pocketEntrance(entered, delayMillis = 250)
                        .testTag("export_pdf_button")
                )
            }
        }
    }
}

@Composable
private fun SimpleSpendBarChart(
    bars: List<SpendBarDatum>,
    maxValue: Double,
    onBarClick: (SpendBarDatum) -> Unit
) {
    val colors = PocketTheme.colors
    val reducedMotion = rememberReducedMotion()
    var chartStarted by remember(bars.size) { mutableStateOf(reducedMotion) }
    LaunchedEffect(bars.size) { chartStarted = true }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEachIndexed { idx, datum ->
            val ratio = (datum.amount / maxValue).toFloat().coerceIn(0f, 1f)
            val targetColor = if (datum.isCurrent) colors.primary else colors.primary.copy(alpha = 0.40f)
            val barColor by animateColorAsState(
                targetValue = if (datum.amount > 0.0) targetColor else colors.surfaceMuted,
                animationSpec = if (reducedMotion) tween(0) else tween(PocketMotion.CrossfadeMs, easing = PocketMotion.EaseOut),
                label = "insights_bar_color_$idx"
            )
            val growProgress by animateFloatAsState(
                targetValue = if (chartStarted || reducedMotion) 1f else 0f,
                animationSpec = if (reducedMotion) {
                    tween(0)
                } else {
                    tween(
                        durationMillis = PocketMotion.ChartBarMs,
                        delayMillis = idx * PocketMotion.ChartStaggerMs,
                        easing = PocketMotion.EaseOut
                    )
                },
                label = "insights_bar_grow_$idx"
            )
            val barHeightFraction = if (datum.amount > 0.0) ratio.coerceAtLeast(0.06f) else 0.02f
            val animatedHeightFraction by animateFloatAsState(
                targetValue = barHeightFraction,
                animationSpec = if (reducedMotion) tween(0) else tween(PocketMotion.ValueChangeMs, easing = PocketMotion.EaseOut),
                label = "insights_bar_height_$idx"
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = datum.monthKey != null) { onBarClick(datum) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = if (datum.amount > 0.0) shortBarLabel(datum.amount) else "",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        letterSpacing = 0.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (datum.isCurrent) colors.ink else colors.muted,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer { alpha = growProgress }
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(116.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height((116f * animatedHeightFraction).dp)
                            .graphicsLayer {
                                transformOrigin = TransformOrigin(0.5f, 1f)
                                scaleY = growProgress.coerceAtLeast(0.02f)
                            }
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                            .background(barColor)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = datum.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.sp,
                        fontWeight = if (datum.isCurrent) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (datum.isCurrent) colors.ink else colors.muted,
                    maxLines = 1
                )
            }
        }
    }
}

private fun shortBarLabel(amount: Double): String {
    return when {
        amount >= 1000.0 -> String.format(Locale.US, "%.0fk", amount / 1000.0)
        else -> String.format(Locale.US, "%.0f", amount)
    }
}

@Composable
private fun InsightsSalaryRuleCard(
    selectedMonth: MonthYearKey,
    summary: SalaryRuleSummary,
    onEditSalaryClick: () -> Unit,
    onManageCategoriesClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    PocketCard(modifier = modifier.testTag("insights_salary_rule_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "50/30/20 salary rule",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink
                )
                Text(
                    text = when {
                        summary.isCustomSalary -> "Fixed salary ${LkrFormatter.format(summary.salaryBase)}"
                        summary.hasSalaryBase -> "From ${selectedMonth.shortMonth()} income · ${LkrFormatter.format(summary.salaryBase)}"
                        else -> "Set monthly salary or log income"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.muted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            val editInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = onEditSalaryClick,
                interactionSource = editInteraction,
                shape = CircleShape,
                color = colors.surfaceMuted,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .pocketPressScale(editInteraction)
                    .testTag("insights_edit_salary_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = if (summary.isCustomSalary) "Edit" else "Set salary",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.ink
                    )
                }
            }
        }

        if (!summary.hasSalaryBase) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Split your pay into 50% needs, 30% wants and 20% savings. Set a salary or record income for ${selectedMonth.shortMonth()} to start tracking.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted
            )
        } else {
            Spacer(modifier = Modifier.height(16.dp))
            InsightsBucketRow(bucketSummary = summary.needs, isSavings = false)
            Spacer(modifier = Modifier.height(14.dp))
            PocketInsetDivider(startIndent = 0.dp)
            Spacer(modifier = Modifier.height(14.dp))
            InsightsBucketRow(bucketSummary = summary.wants, isSavings = false)
            Spacer(modifier = Modifier.height(14.dp))
            PocketInsetDivider(startIndent = 0.dp)
            Spacer(modifier = Modifier.height(14.dp))
            InsightsBucketRow(bucketSummary = summary.savings, isSavings = true)

            Spacer(modifier = Modifier.height(12.dp))
            TextButton(
                onClick = onManageCategoriesClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("insights_configure_buckets_button")
            ) {
                Text(
                    text = "Customize needs & wants categories",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary
                )
            }
        }
    }
}

@Composable
private fun InsightsBucketRow(
    bucketSummary: BucketSummary,
    isSavings: Boolean
) {
    val colors = PocketTheme.colors
    val fraction = if (bucketSummary.targetAmount > 0.0) {
        (bucketSummary.actualAmount / bucketSummary.targetAmount).toFloat().coerceAtLeast(0f)
    } else 0f
    val isOver = !isSavings && fraction > 1f
    val barColor = when {
        isSavings && bucketSummary.isOnTrack -> colors.positive
        isSavings -> colors.primary
        isOver -> colors.negative
        else -> colors.primary
    }
    val statusText = when {
        isSavings && bucketSummary.remainingOrDelta >= 0 ->
            "Ahead by ${LkrFormatter.format(bucketSummary.remainingOrDelta)}"
        isSavings ->
            "${LkrFormatter.format(-bucketSummary.remainingOrDelta)} short of goal"
        bucketSummary.remainingOrDelta >= 0 ->
            "${LkrFormatter.format(bucketSummary.remainingOrDelta)} left of ${LkrFormatter.format(bucketSummary.targetAmount)}"
        else ->
            "Over by ${LkrFormatter.format(-bucketSummary.remainingOrDelta)}"
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${bucketSummary.bucket.shortLabel} (${bucketSummary.targetPercent}%)",
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colors.ink
            )
            Text(
                text = LkrFormatter.format(bucketSummary.actualAmount),
                style = MaterialTheme.typography.labelLarge,
                color = if (isOver) colors.negative else colors.ink
            )
        }
        BudgetProgress(fraction = fraction, fillColor = barColor, height = 8.dp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = if (isOver) colors.negative else colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${bucketSummary.actualPercent.toInt().coerceAtLeast(0)}% of pay",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = colors.muted
            )
        }
    }
}
