package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BudgetBucket
import com.example.ui.theme.BudgetProgress
import com.example.ui.theme.CategoryTints
import com.example.ui.theme.PocketCard
import com.example.ui.theme.PocketInsetDivider
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.PrimaryPillButton
import com.example.ui.viewmodel.CategoryBreakdownItem
import com.example.ui.viewmodel.InsightsUiState
import com.example.ui.viewmodel.MonthYearKey
import com.example.ui.viewmodel.MonthlyComparisonBar
import com.example.util.BucketSummary
import com.example.util.CategoryIcons
import com.example.util.LkrFormatter
import com.example.util.SalaryRuleSummary
import java.io.OutputStream
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.hypot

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
    val context = LocalContext.current
    var selectedCategoryName by remember(state.selectedMonth) {
        mutableStateOf<String?>(null)
    }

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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                            items(state.sixMonthSeries, key = { "${it.monthKey.year}_${it.monthKey.monthZeroBased}" }) { bar ->
                                val selected = bar.isSelected
                                Surface(
                                    onClick = { onSelectMonth(bar.monthKey) },
                                    shape = CircleShape,
                                    color = if (selected) colors.ink else colors.surface,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    ) {
                                        Text(
                                            text = bar.monthKey.shortMonth(),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) colors.bg else colors.muted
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

            // Summary Hero Card: Spent, Income, Saved, Big Savings Rate %
            item {
                val savedPositive = state.savedThisMonth >= 0
                PocketCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.selectedMonth.label().uppercase(Locale.US),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = LkrFormatter.format(state.totalSpend),
                                style = MaterialTheme.typography.displaySmall,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "spent across ${state.daysInMonth} days · ${LkrFormatter.formatCompactK(state.dailyAverage)}/day",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(horizontalAlignment = Alignment.End) {
                            Surface(
                                shape = CircleShape,
                                color = if (savedPositive) colors.positiveSoft else colors.negativeSoft
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.0f%% saved", state.savingsRatePercent),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 0.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = if (savedPositive) colors.positive else colors.negative,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            if (state.spendDeltaPercent != null) {
                                val delta = state.spendDeltaPercent
                                val isLess = delta <= 0f
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%.0f%% %s vs %s",
                                        kotlin.math.abs(delta),
                                        if (isLess) "less" else "more",
                                        state.prevMonthShortLabel
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isLess) colors.muted else colors.negative
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))
                    PocketInsetDivider(startIndent = 0.dp)
                    Spacer(modifier = Modifier.height(14.dp))

                    val monthIncome = state.totalSpend + state.savedThisMonth
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Income", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = LkrFormatter.formatCompactK(monthIncome.coerceAtLeast(0.0)),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.positive,
                                maxLines = 1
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
                            Text("Saved", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = LkrFormatter.formatMuseSigned(state.savedThisMonth, savedPositive),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (savedPositive) colors.positive else colors.negative,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 50/30/20 Salary Rule Card
            item {
                MuseSalaryRuleCard(
                    selectedMonth = state.selectedMonth,
                    summary = state.salaryRule,
                    onEditSalaryClick = onEditSalaryClick,
                    onManageCategoriesClick = onManageCategoriesClick
                )
            }

            // Expense Breakdown Card (Donut + Tinted Category Rows with Share Bars)
            item {
                val activeSlice = state.categoryBreakdown.firstOrNull {
                    it.categoryName == selectedCategoryName
                } ?: state.categoryBreakdown.firstOrNull()

                PocketCard {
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
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "No expenses recorded in ${state.selectedMonth.label()}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.muted
                        )
                    } else {
                        Spacer(modifier = Modifier.height(16.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            MuseDonutChart(
                                items = state.categoryBreakdown,
                                selectedCategory = activeSlice?.categoryName,
                                trackColor = colors.surfaceMuted,
                                isDark = colors.isDark,
                                onSelectCategory = { name ->
                                    selectedCategoryName = if (selectedCategoryName == name) null else name
                                }
                            )
                            if (activeSlice != null) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${activeSlice.percentage.toInt()}%",
                                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                                        color = colors.ink
                                    )
                                    Text(
                                        text = activeSlice.categoryName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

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
                                        color = colors.ink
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

            // 6-Month Trend Line Chart (preserves user's explicit line chart preference in clean Muse aesthetic)
            item {
                SixMonthTrendLineCard(
                    selectedMonth = state.selectedMonth,
                    savedThisMonth = state.savedThisMonth,
                    bars = state.sixMonthSeries,
                    onSelectMonth = onSelectMonth
                )
            }

            // Single primary pill action for PDF Export
            item {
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
                    modifier = Modifier.testTag("export_pdf_button")
                )
            }
        }
    }
}

@Composable
private fun MuseDonutChart(
    items: List<CategoryBreakdownItem>,
    selectedCategory: String?,
    trackColor: Color,
    isDark: Boolean,
    onSelectCategory: (String) -> Unit
) {
    val gapDegrees = if (items.size > 1) 4f else 0f
    val totalGap = gapDegrees * items.size
    val usableDegrees = (360f - totalGap).coerceAtLeast(1f)

    val sliceAngles = remember(items) {
        var currentStart = -90f
        items.map { item ->
            val sweep = (item.percentage / 100f) * usableDegrees
            val triple = Triple(item.categoryName, currentStart, sweep)
            currentStart += sweep + gapDegrees
            triple
        }
    }

    Canvas(
        modifier = Modifier
            .size(188.dp)
            .pointerInput(sliceAngles) {
                detectTapGestures { offset ->
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val dx = offset.x - center.x
                    val dy = offset.y - center.y
                    val dist = hypot(dx, dy)
                    val outerRadius = minOf(size.width, size.height) / 2f
                    val innerRadius = outerRadius * 0.45f
                    if (dist in innerRadius..outerRadius) {
                        var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                        if (angle < -90f) angle += 360f
                        val hit = sliceAngles.firstOrNull { (_, start, sweep) ->
                            angle >= start && angle <= start + sweep
                        }
                        if (hit != null) {
                            onSelectCategory(hit.first)
                        }
                    }
                }
            }
    ) {
        val strokeWidth = 22.dp.toPx()
        val inset = strokeWidth / 2f + 6.dp.toPx()
        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth)
        )

        sliceAngles.forEachIndexed { index, (catName, startAngle, sweepAngle) ->
            val item = items[index]
            val isSelected = selectedCategory == null || selectedCategory == catName
            val alpha = if (isSelected) 1f else 0.30f
            val sliceColor = CategoryTints.chartColorFor(item.categoryName, isDark)
            val width = if (selectedCategory == catName) strokeWidth + 4.dp.toPx() else strokeWidth
            if (sweepAngle > 0.5f) {
                drawArc(
                    color = sliceColor.copy(alpha = alpha),
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = width, cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
private fun SixMonthTrendLineCard(
    selectedMonth: MonthYearKey,
    savedThisMonth: Double,
    bars: List<MonthlyComparisonBar>,
    onSelectMonth: (MonthYearKey) -> Unit
) {
    val colors = PocketTheme.colors
    val maxVal = remember(bars) {
        bars.maxOfOrNull { maxOf(it.income, it.expense) }?.coerceAtLeast(1.0) ?: 1.0
    }
    val selectedBar = remember(bars) {
        bars.firstOrNull { it.isSelected } ?: bars.lastOrNull()
    }

    val incomeColor = colors.positive
    val expenseColor = colors.primary
    val surfaceColor = colors.surface
    val dividerColor = colors.divider

    PocketCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Text(
                    text = "Income vs spending",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink
                )
                Text(
                    text = "6-month trend",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendDot(label = "Income", color = incomeColor)
                LegendDot(label = "Spent", color = expenseColor)
            }
        }

        if (bars.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
                    .testTag("insights_line_chart")
                    .pointerInput(bars) {
                        detectTapGestures { offset ->
                            if (bars.isNotEmpty() && size.width > 0) {
                                val stepX = size.width.toFloat() / bars.size
                                val tappedIdx = (offset.x / stepX).toInt().coerceIn(0, bars.lastIndex)
                                onSelectMonth(bars[tappedIdx].monthKey)
                            }
                        }
                    }
            ) {
                val topPad = 14.dp.toPx()
                val bottomPad = 10.dp.toPx()
                val chartHeight = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                val baselineY = topPad + chartHeight
                val stepX = size.width / bars.size

                // Minimal baseline only (calm Muse aesthetic)
                drawLine(
                    color = dividerColor,
                    start = Offset(0f, baselineY),
                    end = Offset(size.width, baselineY),
                    strokeWidth = 1.dp.toPx()
                )

                val incomePoints = bars.mapIndexed { index, bar ->
                    val x = (index + 0.5f) * stepX
                    val y = baselineY - (bar.income / maxVal).toFloat().coerceIn(0f, 1f) * chartHeight
                    Offset(x, y)
                }
                val expensePoints = bars.mapIndexed { index, bar ->
                    val x = (index + 0.5f) * stepX
                    val y = baselineY - (bar.expense / maxVal).toFloat().coerceIn(0f, 1f) * chartHeight
                    Offset(x, y)
                }

                val selectedIndex = bars.indexOfFirst { it.isSelected }
                if (selectedIndex >= 0) {
                    val selX = (selectedIndex + 0.5f) * stepX
                    drawLine(
                        color = dividerColor,
                        start = Offset(selX, topPad),
                        end = Offset(selX, baselineY),
                        strokeWidth = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    )
                }

                fun smoothPath(pts: List<Offset>): Path = Path().apply {
                    if (pts.isEmpty()) return@apply
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 1 until pts.size) {
                        val prev = pts[i - 1]
                        val curr = pts[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }

                fun areaPath(line: Path, pts: List<Offset>): Path = Path().apply {
                    addPath(line)
                    if (pts.isNotEmpty()) {
                        lineTo(pts.last().x, baselineY)
                        lineTo(pts.first().x, baselineY)
                        close()
                    }
                }

                val incPath = smoothPath(incomePoints)
                val expPath = smoothPath(expensePoints)

                drawPath(
                    path = areaPath(incPath, incomePoints),
                    brush = Brush.verticalGradient(
                        colors = listOf(incomeColor.copy(alpha = 0.12f), Color.Transparent),
                        startY = topPad,
                        endY = baselineY
                    )
                )
                drawPath(
                    path = areaPath(expPath, expensePoints),
                    brush = Brush.verticalGradient(
                        colors = listOf(expenseColor.copy(alpha = 0.12f), Color.Transparent),
                        startY = topPad,
                        endY = baselineY
                    )
                )

                drawPath(
                    path = incPath,
                    color = incomeColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = expPath,
                    color = expenseColor,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                bars.forEachIndexed { index, bar ->
                    val incPt = incomePoints[index]
                    val expPt = expensePoints[index]
                    val dotRadius = if (bar.isSelected) 5.dp.toPx() else 3.dp.toPx()
                    drawCircle(color = surfaceColor, radius = dotRadius + 1.5.dp.toPx(), center = incPt)
                    drawCircle(color = incomeColor, radius = dotRadius, center = incPt)
                    drawCircle(color = surfaceColor, radius = dotRadius + 1.5.dp.toPx(), center = expPt)
                    drawCircle(color = expenseColor, radius = dotRadius, center = expPt)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                bars.forEach { bar ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 36.dp)
                            .clip(CircleShape)
                            .background(if (bar.isSelected) colors.surfaceMuted else Color.Transparent)
                            .clickable { onSelectMonth(bar.monthKey) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = bar.monthKey.shortMonth(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.sp,
                                fontWeight = if (bar.isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (bar.isSelected) colors.ink else colors.muted
                        )
                    }
                }
            }

            if (selectedBar != null) {
                Spacer(modifier = Modifier.height(10.dp))
                PocketInsetDivider(startIndent = 0.dp)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${selectedMonth.shortMonth()} net",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                    Text(
                        text = LkrFormatter.formatMuseSigned(savedThisMonth, savedThisMonth >= 0),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (savedThisMonth >= 0) colors.positive else colors.negative
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    val colors = PocketTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted
        )
    }
}

@Composable
private fun MuseSalaryRuleCard(
    selectedMonth: MonthYearKey,
    summary: SalaryRuleSummary,
    onEditSalaryClick: () -> Unit,
    onManageCategoriesClick: () -> Unit
) {
    val colors = PocketTheme.colors
    PocketCard(modifier = Modifier.testTag("insights_salary_rule_card")) {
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
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }
            Surface(
                onClick = onEditSalaryClick,
                shape = CircleShape,
                color = colors.surfaceMuted,
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .testTag("insights_edit_salary_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (summary.isCustomSalary) "Edit" else "Set salary",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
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
            MuseBucketRow(bucketSummary = summary.needs, isSavings = false)
            Spacer(modifier = Modifier.height(14.dp))
            PocketInsetDivider(startIndent = 0.dp)
            Spacer(modifier = Modifier.height(14.dp))
            MuseBucketRow(bucketSummary = summary.wants, isSavings = false)
            Spacer(modifier = Modifier.height(14.dp))
            PocketInsetDivider(startIndent = 0.dp)
            Spacer(modifier = Modifier.height(14.dp))
            MuseBucketRow(bucketSummary = summary.savings, isSavings = true)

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
private fun MuseBucketRow(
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
            "Ahead by ${LkrFormatter.formatCompactK(bucketSummary.remainingOrDelta)}"
        isSavings ->
            "${LkrFormatter.formatCompactK(-bucketSummary.remainingOrDelta)} short of goal"
        bucketSummary.remainingOrDelta >= 0 ->
            "${LkrFormatter.formatCompactK(bucketSummary.remainingOrDelta)} left of ${LkrFormatter.formatCompactK(bucketSummary.targetAmount)}"
        else ->
            "Over by ${LkrFormatter.formatCompactK(-bucketSummary.remainingOrDelta)}"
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
        BudgetProgress(fraction = fraction, fillColor = barColor, height = 7.dp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = if (isOver) colors.negative else colors.muted
            )
            Text(
                text = "${bucketSummary.actualPercent.toInt().coerceAtLeast(0)}% of pay",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = colors.muted
            )
        }
    }
}
