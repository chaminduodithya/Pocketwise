package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.theme.AttentionBanner
import com.example.ui.theme.CategoryBarSegment
import com.example.ui.theme.CategoryTints
import com.example.ui.theme.LocalAmbientSurface
import com.example.ui.theme.PocketCard
import com.example.ui.theme.PocketInsetDivider
import com.example.ui.theme.PocketMotion
import com.example.ui.theme.PocketSectionLabel
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.StackedCategoryBar
import com.example.ui.theme.TransactionRow
import com.example.ui.theme.pocketEntrance
import com.example.ui.theme.pocketPressScale
import com.example.ui.theme.rememberAnimatedDouble
import com.example.ui.theme.rememberReducedMotion
import com.example.ui.viewmodel.ActivityFilterState
import com.example.ui.viewmodel.ActivityTypeFilter
import com.example.ui.viewmodel.MonthYearKey
import com.example.util.CategoryIcons
import com.example.util.DateFormatters
import com.example.util.LkrFormatter
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ActivityScreen(
    allTransactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    filterState: ActivityFilterState,
    availableMonths: List<MonthYearKey>,
    onSearchQueryChange: (String) -> Unit,
    onMonthSelect: (MonthYearKey?) -> Unit,
    onTypeFilterSelect: (ActivityTypeFilter) -> Unit,
    onCategoryFilterSelect: (String?) -> Unit,
    onResetFilters: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    pendingCapturedCount: Int = 0,
    onPendingAlertsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    val reducedMotion = rememberReducedMotion()
    var entered by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { entered = true }

    var showMonthMenu by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }

    val categoryIconMap = remember(categories) {
        categories.associate { it.name.lowercase(Locale.US) to it.iconKey }
    }

    val monthFiltered = remember(allTransactions, filterState.selectedMonth) {
        val targetMonth = filterState.selectedMonth
        if (targetMonth == null) {
            allTransactions
        } else {
            allTransactions.filter { tx ->
                val c = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
                c.get(Calendar.YEAR) == targetMonth.year &&
                    c.get(Calendar.MONTH) == targetMonth.monthZeroBased
            }
        }
    }

    val incomeCount = remember(monthFiltered) {
        monthFiltered.count { it.type == TransactionType.INCOME }
    }
    val expenseCount = remember(monthFiltered) {
        monthFiltered.count { it.type == TransactionType.EXPENSE }
    }

    val hasActiveFilter = filterState.typeFilter != ActivityTypeFilter.ALL ||
        filterState.categoryFilter != null ||
        filterState.searchQuery.isNotBlank()

    // Base list matched by month + type + search (before category chip) so tapping the
    // stacked bar legend filters in place while keeping the full breakdown visible.
    val summarySource = remember(monthFiltered, filterState.typeFilter, filterState.searchQuery) {
        val isIncomeView = filterState.typeFilter == ActivityTypeFilter.INCOME
        val query = filterState.searchQuery.trim().lowercase(Locale.US)
        monthFiltered.filter { tx ->
            val matchesKind = if (isIncomeView) {
                tx.type == TransactionType.INCOME
            } else {
                tx.type == TransactionType.EXPENSE
            }
            val matchesQuery = query.isEmpty() ||
                tx.title.lowercase(Locale.US).contains(query) ||
                tx.categoryName.lowercase(Locale.US).contains(query) ||
                tx.paymentMethod.lowercase(Locale.US).contains(query) ||
                tx.notes.lowercase(Locale.US).contains(query)
            matchesKind && matchesQuery
        }
    }

    val summaryTotal = remember(summarySource) { summarySource.sumOf { it.amount } }
    val summarySegments = remember(summarySource, summaryTotal, colors.isDark) {
        if (summaryTotal <= 0.0) {
            emptyList()
        } else {
            val grouped = summarySource.groupBy { it.categoryName }
                .map { (name, txs) -> name to txs.sumOf { it.amount } }
                .sortedByDescending { it.second }
            val top = grouped.take(5)
            val rest = grouped.drop(5)
            val combined = if (rest.isNotEmpty()) {
                top + ("Others" to rest.sumOf { it.second })
            } else {
                top
            }
            combined.map { (name, amt) ->
                CategoryBarSegment(
                    name = name,
                    amount = amt,
                    percentage = ((amt / summaryTotal) * 100.0).toFloat(),
                    color = CategoryTints.chartColorFor(name, colors.isDark)
                )
            }
        }
    }

    val filteredTransactions = remember(monthFiltered, filterState) {
        monthFiltered.filter { tx ->
            val matchesType = when (filterState.typeFilter) {
                ActivityTypeFilter.ALL -> true
                ActivityTypeFilter.INCOME -> tx.type == TransactionType.INCOME
                ActivityTypeFilter.EXPENSE -> tx.type == TransactionType.EXPENSE
            }
            val matchesCat = filterState.categoryFilter == null ||
                tx.categoryName.equals(filterState.categoryFilter, ignoreCase = true)
            val query = filterState.searchQuery.trim().lowercase(Locale.US)
            val matchesQuery = query.isEmpty() ||
                tx.title.lowercase(Locale.US).contains(query) ||
                tx.categoryName.lowercase(Locale.US).contains(query) ||
                tx.paymentMethod.lowercase(Locale.US).contains(query) ||
                tx.notes.lowercase(Locale.US).contains(query)
            matchesType && matchesCat && matchesQuery
        }
    }

    val groupedByDay = remember(filteredTransactions) {
        filteredTransactions.groupBy { tx ->
            DateFormatters.formatMuseDayGroupHeader(tx.timestamp)
        }
    }

    val isIncomeSummary = filterState.typeFilter == ActivityTypeFilter.INCOME

    val isAmbient = LocalAmbientSurface.current
    val pillBorder = if (isAmbient && colors.ambientCardBorder != null) {
        BorderStroke(0.75.dp, colors.ambientCardBorder)
    } else {
        null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isAmbient) Color.Transparent else colors.bg),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (pendingCapturedCount > 0) {
                item(key = "activity_pending_banner") {
                    AttentionBanner(
                        text = "$pendingCapturedCount bank alert${if (pendingCapturedCount == 1) "" else "s"} ready for review",
                        buttonLabel = "Review",
                        onButtonClick = onPendingAlertsClick,
                        modifier = Modifier
                            .pocketEntrance(entered, delayMillis = 0)
                            .testTag("activity_pending_alerts_banner")
                    )
                }
            }

            // Quiet search bar + month switcher pill
            item(key = "activity_search_row") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pocketEntrance(entered, delayMillis = 40),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceMuted,
                        border = pillBorder,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = colors.muted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (filterState.searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search transactions…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = filterState.searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
                                    cursorBrush = SolidColor(colors.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("activity_search_input")
                                )
                            }
                            if (filterState.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear search",
                                        tint = colors.muted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.width(12.dp))
                            }
                        }
                    }

                    Box {
                        val monthInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = { showMonthMenu = true },
                            interactionSource = monthInteraction,
                            shape = CircleShape,
                            color = colors.surface,
                            border = pillBorder,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .pocketPressScale(monthInteraction)
                                .testTag("activity_month_selector")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    tint = colors.ink,
                                    modifier = Modifier.size(18.dp)
                                )
                                AnimatedContent(
                                    targetState = filterState.selectedMonth,
                                    transitionSpec = {
                                        if (reducedMotion) {
                                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                        } else {
                                            val target = targetState
                                            val initial = initialState
                                            val dir = when {
                                                target == null || initial == null -> 1
                                                target.year != initial.year -> if (target.year > initial.year) 1 else -1
                                                else -> if (target.monthZeroBased >= initial.monthZeroBased) 1 else -1
                                            }
                                            (slideInHorizontally(tween(220, easing = PocketMotion.EaseOut)) { it * dir / 2 } + fadeIn(tween(200))) togetherWith
                                                (slideOutHorizontally(tween(180)) { -it * dir / 2 } + fadeOut(tween(160)))
                                        }
                                    },
                                    label = "activity_month_label"
                                ) { month ->
                                    Text(
                                        text = month?.shortMonth() ?: "All",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.ink,
                                        maxLines = 1
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.ExpandMore,
                                    contentDescription = null,
                                    tint = colors.faint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showMonthMenu,
                            onDismissRequest = { showMonthMenu = false },
                            containerColor = colors.surface
                        ) {
                            DropdownMenuItem(
                                text = { Text("All months", color = colors.ink) },
                                onClick = {
                                    onMonthSelect(null)
                                    showMonthMenu = false
                                }
                            )
                            availableMonths.forEach { monthKey ->
                                DropdownMenuItem(
                                    text = { Text(monthKey.label(), color = colors.ink) },
                                    onClick = {
                                        onMonthSelect(monthKey)
                                        showMonthMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Filter chips: solid ink selected, quiet surface unselected
            item(key = "activity_filters_row") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.pocketEntrance(entered, delayMillis = 90)
                ) {
                    item {
                        ActivityFilterChip(
                            label = "All · ${monthFiltered.size}",
                            selected = filterState.typeFilter == ActivityTypeFilter.ALL &&
                                filterState.categoryFilter == null,
                            onClick = {
                                onTypeFilterSelect(ActivityTypeFilter.ALL)
                                onCategoryFilterSelect(null)
                            },
                            modifier = Modifier.testTag("filter_chip_all")
                        )
                    }
                    item {
                        val isSelected = filterState.typeFilter == ActivityTypeFilter.INCOME
                        ActivityFilterChip(
                            label = "Income · $incomeCount",
                            selected = isSelected,
                            onClick = {
                                onTypeFilterSelect(
                                    if (isSelected) ActivityTypeFilter.ALL else ActivityTypeFilter.INCOME
                                )
                            },
                            modifier = Modifier.testTag("filter_chip_income")
                        )
                    }
                    item {
                        val isSelected = filterState.typeFilter == ActivityTypeFilter.EXPENSE
                        ActivityFilterChip(
                            label = "Expense · $expenseCount",
                            selected = isSelected,
                            onClick = {
                                onTypeFilterSelect(
                                    if (isSelected) ActivityTypeFilter.ALL else ActivityTypeFilter.EXPENSE
                                )
                            },
                            modifier = Modifier.testTag("filter_chip_expense")
                        )
                    }
                    item {
                        val hasCat = filterState.categoryFilter != null
                        Box {
                            ActivityFilterChip(
                                label = filterState.categoryFilter ?: "Category",
                                selected = hasCat,
                                onClick = { showCategoryMenu = true },
                                trailingChevron = true,
                                modifier = Modifier.testTag("filter_chip_categories")
                            )

                            DropdownMenu(
                                expanded = showCategoryMenu,
                                onDismissRequest = { showCategoryMenu = false },
                                containerColor = colors.surface
                            ) {
                                DropdownMenuItem(
                                    text = { Text("All categories", color = colors.ink) },
                                    onClick = {
                                        onCategoryFilterSelect(null)
                                        showCategoryMenu = false
                                    }
                                )
                                categories.forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat.name, color = colors.ink) },
                                        onClick = {
                                            onCategoryFilterSelect(cat.name)
                                            showCategoryMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Total spend / income summary card with interactive stacked category bar
            if (summarySegments.isNotEmpty()) {
                item(key = "activity_summary_card") {
                    PocketCard(
                        modifier = Modifier
                            .pocketEntrance(entered, delayMillis = 140)
                            .testTag("activity_summary_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isIncomeSummary) "TOTAL INCOME" else "TOTAL SPEND",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted
                            )
                            if (filterState.categoryFilter != null) {
                                TextButton(
                                    onClick = { onCategoryFilterSelect(null) },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = "Show all",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.primary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        val displayTotal = if (filterState.categoryFilter != null) {
                            summarySource
                                .filter { it.categoryName.equals(filterState.categoryFilter, ignoreCase = true) }
                                .sumOf { it.amount }
                        } else {
                            summaryTotal
                        }
                        val animatedTotal = rememberAnimatedDouble(
                            targetValue = displayTotal,
                            startFromZero = false
                        )

                        Text(
                            text = if (isIncomeSummary) {
                                LkrFormatter.formatMuseSigned(animatedTotal, isIncome = true)
                            } else {
                                LkrFormatter.format(animatedTotal)
                            },
                            style = MaterialTheme.typography.headlineLarge,
                            color = if (isIncomeSummary) colors.positive else colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        StackedCategoryBar(
                            segments = summarySegments,
                            selectedName = filterState.categoryFilter,
                            valueFormatter = { LkrFormatter.format(it) },
                            onSegmentClick = { clickedName ->
                                if (clickedName != "Others") {
                                    val next = if (clickedName.equals(filterState.categoryFilter, ignoreCase = true)) {
                                        null
                                    } else {
                                        clickedName
                                    }
                                    onCategoryFilterSelect(next)
                                }
                            }
                        )
                    }
                }
            }

            // Empty state or date-grouped transactions
            if (filteredTransactions.isEmpty()) {
                item(key = "activity_empty_state") {
                    PocketCard(
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp),
                        modifier = Modifier.pocketEntrance(entered, delayMillis = 180)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (hasActiveFilter) {
                                    "No transactions match your current filters."
                                } else {
                                    "No transactions recorded for this period yet."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.muted,
                                textAlign = TextAlign.Center
                            )
                            if (hasActiveFilter) {
                                val resetInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = onResetFilters,
                                    interactionSource = resetInteraction,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.surfaceMuted,
                                        contentColor = colors.ink
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .pocketPressScale(resetInteraction)
                                        .testTag("reset_filters_button")
                                ) {
                                    Text("Reset filters", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            } else {
                groupedByDay.entries.forEachIndexed { groupIdx, (dayHeader, dayTransactions) ->
                    val dayNet = dayTransactions.sumOf {
                        if (it.type == TransactionType.INCOME) it.amount else -it.amount
                    }
                    item(key = "day_card_$dayHeader") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .then(
                                    if (reducedMotion) Modifier else Modifier.animateItem(
                                        fadeInSpec = tween(260, easing = PocketMotion.EaseOut),
                                        fadeOutSpec = tween(180),
                                        placementSpec = tween(260, easing = PocketMotion.EaseOut)
                                    )
                                )
                                .pocketEntrance(
                                    visible = entered,
                                    delayMillis = 190 + (groupIdx.coerceAtMost(5) * PocketMotion.StaggerMs)
                                )
                        ) {
                            PocketSectionLabel(
                                text = dayHeader,
                                trailing = {
                                    Text(
                                        text = LkrFormatter.formatMuseSigned(dayNet, dayNet >= 0),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFeatureSettings = "tnum",
                                            letterSpacing = 0.sp
                                        ),
                                        color = if (dayNet > 0) colors.positive else colors.muted
                                    )
                                }
                            )

                            PocketCard(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                dayTransactions.forEachIndexed { idx, tx ->
                                    val iconKey = categoryIconMap[tx.categoryName.lowercase(Locale.US)] ?: tx.categoryName
                                    SwipeableDayTransactionRow(
                                        transaction = tx,
                                        iconKey = iconKey,
                                        onClick = { onTransactionClick(tx.id) },
                                        onDelete = { onDeleteTransaction(tx) }
                                    )
                                    if (idx < dayTransactions.lastIndex) {
                                        PocketInsetDivider(startIndent = 58.dp)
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
private fun ActivityFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingChevron: Boolean = false
) {
    val colors = PocketTheme.colors
    val reducedMotion = rememberReducedMotion()
    val interaction = remember { MutableInteractionSource() }
    val colorSpec = if (reducedMotion) tween<Color>(0) else tween(PocketMotion.CrossfadeMs, easing = PocketMotion.EaseOut)
    val bg by animateColorAsState(
        targetValue = if (selected) colors.ink else colors.surface,
        animationSpec = colorSpec,
        label = "activity_chip_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) colors.bg else colors.muted,
        animationSpec = colorSpec,
        label = "activity_chip_fg"
    )
    val chipBorder = if (!selected && LocalAmbientSurface.current && colors.ambientCardBorder != null) {
        BorderStroke(0.75.dp, colors.ambientCardBorder)
    } else {
        null
    }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = CircleShape,
        color = bg,
        border = chipBorder,
        modifier = modifier
            .heightIn(min = 48.dp)
            .pocketPressScale(interaction)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = fg,
                maxLines = 1
            )
            if (trailingChevron) {
                Icon(
                    imageVector = Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableDayTransactionRow(
    transaction: TransactionEntity,
    iconKey: String,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = PocketTheme.colors
    val dismissState = rememberSwipeToDismissBoxState()

    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
            onDelete()
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.negativeSoft)
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.negative
                    )
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Delete transaction",
                        tint = colors.negative,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    ) {
        val isIncome = transaction.type == TransactionType.INCOME
        val tint = if (isIncome) {
            colors.positiveSoft to colors.positive
        } else {
            CategoryTints.forCategory(transaction.categoryName, colors.isDark)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .testTag("tx_row_${transaction.id}")
        ) {
            TransactionRow(
                name = transaction.title,
                subtitle = "${transaction.categoryName} · ${DateFormatters.formatTime(transaction.timestamp)}",
                amount = LkrFormatter.formatMuseSigned(transaction.amount, isIncome),
                tint = tint,
                amountColor = if (isIncome) colors.positive else colors.ink,
                secondaryMeta = transaction.paymentMethod,
                onClick = onClick
            ) {
                Icon(
                    imageVector = CategoryIcons.iconFor(iconKey),
                    contentDescription = null,
                    tint = tint.second,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
