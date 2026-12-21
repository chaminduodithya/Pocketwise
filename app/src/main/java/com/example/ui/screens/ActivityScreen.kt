package com.example.ui.screens

import androidx.compose.foundation.background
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
import com.example.ui.theme.CategoryTints
import com.example.ui.theme.PocketCard
import com.example.ui.theme.PocketInsetDivider
import com.example.ui.theme.PocketSectionLabel
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.TransactionRow
import com.example.ui.viewmodel.ActivityFilterState
import com.example.ui.viewmodel.ActivityTypeFilter
import com.example.ui.viewmodel.MonthYearKey
import com.example.util.CategoryIcons
import com.example.util.DateFormatters
import com.example.util.LkrFormatter
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (pendingCapturedCount > 0) {
                item {
                    AttentionBanner(
                        text = "$pendingCapturedCount auto-captured alert${if (pendingCapturedCount == 1) "" else "s"} waiting",
                        buttonLabel = "Review",
                        onButtonClick = onPendingAlertsClick,
                        modifier = Modifier.testTag("activity_pending_alerts_banner")
                    )
                }
            }

            // Borderless pill search bar + compact month switcher
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceMuted,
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
                                        text = "Find a transaction…",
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
                        Surface(
                            onClick = { showMonthMenu = true },
                            shape = CircleShape,
                            color = colors.surface,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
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
                                Text(
                                    text = filterState.selectedMonth?.shortMonth() ?: "All",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.ink
                                )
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
                            onDismissRequest = { showMonthMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All months") },
                                onClick = {
                                    onMonthSelect(null)
                                    showMonthMenu = false
                                }
                            )
                            availableMonths.forEach { monthKey ->
                                DropdownMenuItem(
                                    text = { Text(monthKey.label()) },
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

            // Muse-style filter chips: selected = ink fill + white/bg text; unselected = surface + muted text
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        MuseFilterChip(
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
                        val isSelected = filterState.typeFilter == ActivityTypeFilter.EXPENSE
                        MuseFilterChip(
                            label = "Expenses · $expenseCount",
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
                        val isSelected = filterState.typeFilter == ActivityTypeFilter.INCOME
                        MuseFilterChip(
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
                        val hasCat = filterState.categoryFilter != null
                        Box {
                            MuseFilterChip(
                                label = filterState.categoryFilter ?: "Category",
                                selected = hasCat,
                                onClick = { showCategoryMenu = true },
                                trailingChevron = true,
                                modifier = Modifier.testTag("filter_chip_categories")
                            )

                            DropdownMenu(
                                expanded = showCategoryMenu,
                                onDismissRequest = { showCategoryMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("All categories") },
                                    onClick = {
                                        onCategoryFilterSelect(null)
                                        showCategoryMenu = false
                                    }
                                )
                                categories.forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat.name) },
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

            if (filteredTransactions.isEmpty()) {
                item {
                    PocketCard(
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "No transactions found.",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Try adjusting your filters or tap the bar below to add an entry.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onResetFilters,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.surfaceMuted,
                                    contentColor = colors.ink
                                ),
                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("reset_filters_button")
                            ) {
                                Text("Reset filters", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            } else {
                groupedByDay.forEach { (dayHeader, dayTransactions) ->
                    val dayNet = dayTransactions.sumOf {
                        if (it.type == TransactionType.INCOME) it.amount else -it.amount
                    }
                    item(key = "day_card_$dayHeader") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
private fun MuseFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingChevron: Boolean = false
) {
    val colors = PocketTheme.colors
    val bg = if (selected) colors.ink else colors.surface
    val fg = if (selected) colors.bg else colors.muted
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        modifier = modifier.heightIn(min = 48.dp)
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
