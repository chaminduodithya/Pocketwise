package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SouthWest
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.roundToInt
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.local.CategoryEntity
import com.example.data.local.InstallmentEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.theme.AttentionBanner
import com.example.ui.theme.BudgetProgress
import com.example.ui.theme.CategoryBarSegment
import com.example.ui.theme.CategoryTints
import com.example.ui.theme.HeroGradientCard
import com.example.ui.theme.LocalAmbientSurface
import com.example.ui.theme.PocketCard
import com.example.ui.theme.PocketInsetDivider
import com.example.ui.theme.PocketMotion
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.StackedCategoryBar
import com.example.ui.theme.TransactionRow
import com.example.ui.theme.pocketEntrance
import com.example.ui.theme.pocketPressScale
import com.example.ui.theme.rememberAnimatedDouble
import com.example.ui.theme.rememberReducedMotion
import com.example.ui.viewmodel.HomeUiState
import com.example.util.BnplCalculator
import com.example.util.BucketSummary
import com.example.util.CategoryIcons
import com.example.util.DateFormatters
import com.example.util.ImageStorageHelper
import com.example.util.LkrFormatter
import com.example.util.SalaryRuleSummary
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    categories: List<CategoryEntity>,
    allTransactions: List<TransactionEntity> = emptyList(),
    onSetBalanceClick: () -> Unit,
    onAddIncomeClick: () -> Unit = {},
    onReloadClick: () -> Unit = {},
    onViewAllGoalsClick: () -> Unit,
    onSeeAllActivityClick: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    onInsightClick: () -> Unit,
    onPendingAlertsClick: () -> Unit = {},
    onMarkInstallmentPaid: (InstallmentEntity) -> Unit = {},
    onDeleteInstallment: (InstallmentEntity) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    val isLight = !colors.isDark
    val listState = rememberLazyListState()
    val billsRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    var selectedInstallment by remember { mutableStateOf<InstallmentEntity?>(null) }
    var balanceHidden by rememberSaveable { mutableStateOf(false) }

    val reducedMotion = rememberReducedMotion()
    var screenEntered by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { screenEntered = true }

    // Count up once on first Home load (800ms, ease-out), then smoothly animate value changes
    // (e.g. after adding a transaction) without resetting to 0 on tab return.
    var hasDoneInitialCountUp by rememberSaveable { mutableStateOf(false) }
    val countUpFromZero = state.isLoaded && !hasDoneInitialCountUp
    LaunchedEffect(state.isLoaded) {
        if (state.isLoaded && !hasDoneInitialCountUp) {
            hasDoneInitialCountUp = true
        }
    }
    val displayedBalance = rememberAnimatedDouble(
        targetValue = state.userPrefs.bankBalance,
        durationMillis = PocketMotion.ValueChangeMs,
        startFromZero = countUpFromZero
    )
    val displayedMonthIncome = rememberAnimatedDouble(
        targetValue = state.currentMonthIncome,
        durationMillis = PocketMotion.ValueChangeMs,
        startFromZero = false
    )
    val displayedMonthExpense = rememberAnimatedDouble(
        targetValue = state.currentMonthExpense,
        durationMillis = PocketMotion.ValueChangeMs,
        startFromZero = false
    )

    val categoryIconMap = remember(categories) {
        categories.associate { it.name.lowercase(Locale.US) to it.iconKey }
    }

    val daysLeftInMonth = remember {
        val cal = Calendar.getInstance()
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val today = cal.get(Calendar.DAY_OF_MONTH)
        (maxDay - today + 1).coerceAtLeast(1)
    }

    val lastTx = state.recentTransactions.firstOrNull()
    val balanceContext = remember(lastTx, state.userPrefs.lastUpdatedMillis) {
        when {
            lastTx != null -> {
                val rawTitle = lastTx.title.trim()
                val formattedTitle = if (rawTitle.length >= 2 && rawTitle[0].isUpperCase() && rawTitle[1].isLowerCase()) {
                    rawTitle.replaceFirstChar { it.lowercase(Locale.US) }
                } else {
                    rawTitle
                }
                "After $formattedTitle, ${DateFormatters.formatMuseDay(lastTx.timestamp)}"
            }
            state.userPrefs.lastUpdatedMillis <= 0L -> "Tap Edit to set your starting balance"
            else -> DateFormatters.formatUpdatedTimestamp(state.userPrefs.lastUpdatedMillis)
        }
    }

    val overspentNeeds = state.salaryRule.hasSalaryBase && !state.salaryRule.needs.isOnTrack
    val overspentWants = state.salaryRule.hasSalaryBase && !state.salaryRule.wants.isOnTrack

    val hasAttentionBanner = state.pendingCapturedCount > 0 ||
        state.urgentInstallment != null ||
        overspentNeeds || overspentWants

    // Index of the Upcoming bills card inside LazyColumn so the Bills pill scrolls directly to it.
    val billsCardIndex = 1 + // hero
        1 + // quick actions
        (if (hasAttentionBanner) 1 else 0) +
        1 + // monthly budget + trend
        1   // 50/30/20 split

    // Real last-7-days spending buckets computed directly from transactions (no fake data)
    val last7DaysData = remember(allTransactions) {
        val dayFmt = SimpleDateFormat("EEE", Locale.US)
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        (6 downTo 0).map { offset ->
            val start = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val end = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
            val sum = allTransactions
                .filter {
                    it.type == TransactionType.EXPENSE &&
                        it.timestamp >= start.timeInMillis &&
                        it.timestamp < end.timeInMillis
                }
                .sumOf { it.amount }
            DailySpendBar(
                label = if (offset == 0) "Today" else dayFmt.format(Date(start.timeInMillis)),
                amount = sum
            )
        }
    }

    // Real current-month category breakdown for the stacked bar + legend
    val currentMonthSegments = remember(allTransactions, colors.isDark) {
        val now = Calendar.getInstance()
        val year = now.get(Calendar.YEAR)
        val month = now.get(Calendar.MONTH)
        val monthExpenses = allTransactions.filter { tx ->
            if (tx.type != TransactionType.EXPENSE) return@filter false
            val c = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
            c.get(Calendar.YEAR) == year && c.get(Calendar.MONTH) == month
        }
        val total = monthExpenses.sumOf { it.amount }
        if (total <= 0.0) {
            emptyList()
        } else {
            val grouped = monthExpenses
                .groupBy { it.categoryName }
                .map { (name, txs) -> name to txs.sumOf { it.amount } }
                .sortedByDescending { it.second }
            val top = grouped.take(4)
            val rest = grouped.drop(4)
            val combined = if (rest.isNotEmpty()) {
                top + ("Others" to rest.sumOf { it.second })
            } else {
                top
            }
            combined.map { (name, amt) ->
                CategoryBarSegment(
                    name = name,
                    amount = amt,
                    percentage = ((amt / total) * 100.0).toFloat(),
                    color = CategoryTints.chartColorFor(name, colors.isDark)
                )
            }
        }
    }

    val isAmbient = LocalAmbientSurface.current
    val attentionSlot: (@Composable (quietStyle: Boolean) -> Unit)? = when {
        state.pendingCapturedCount > 0 -> { quiet ->
            AttentionBanner(
                text = "${state.pendingCapturedCount} bank alert${if (state.pendingCapturedCount == 1) "" else "s"} ready for review",
                buttonLabel = "Review",
                onButtonClick = onPendingAlertsClick,
                quietStyle = quiet,
                modifier = Modifier.testTag("home_pending_alerts_banner")
            )
        }
        state.urgentInstallment != null -> { quiet ->
            val urgent = state.urgentInstallment
            AttentionBanner(
                text = "${urgent.provider} ${urgent.installmentNumber}/${urgent.totalInstallments} · ${urgent.title} (${BnplCalculator.formatDueLabel(urgent.dueDateMillis).lowercase(Locale.US)})",
                buttonLabel = "Pay",
                onButtonClick = { selectedInstallment = urgent },
                quietStyle = quiet,
                modifier = Modifier.testTag("home_urgent_installment_banner")
            )
        }
        overspentNeeds || overspentWants -> { quiet ->
            val alertText = when {
                overspentNeeds && overspentWants -> "Needs and wants are over your 50/30/20 plan"
                overspentNeeds -> "Needs are over by ${LkrFormatter.format(-state.salaryRule.needs.remainingOrDelta)}"
                else -> "Wants are over by ${LkrFormatter.format(-state.salaryRule.wants.remainingOrDelta)}"
            }
            AttentionBanner(
                text = alertText,
                buttonLabel = "Review",
                onButtonClick = onInsightClick,
                quietStyle = quiet
            )
        }
        else -> null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isAmbient) Color.Transparent else colors.bg),
        contentAlignment = Alignment.TopCenter
    ) {
        if (isLight) {
            // LIGHT MODE — Zenvest Airy: sky backdrop + layered frosted hero + quiet pills + single overlapping white sheet
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(top = 6.dp, bottom = 0.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                // 1. Layered frosted balance hero card
                item(key = "hero") {
                    HeroBalanceCard(
                        balance = displayedBalance,
                        bankName = state.userPrefs.bankName,
                        contextLine = balanceContext,
                        monthIncome = displayedMonthIncome,
                        monthExpense = displayedMonthExpense,
                        isHidden = balanceHidden,
                        onToggleHidden = { balanceHidden = !balanceHidden },
                        onSetBalanceClick = onSetBalanceClick,
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .pocketEntrance(screenEntered, delayMillis = 0)
                    )
                }

                // 2. Small quiet left-aligned pill row directly beneath hero over the sky
                item(key = "quick_actions") {
                    HomeQuickActionsRow(
                        onAddIncomeClick = onAddIncomeClick,
                        onReloadClick = onReloadClick,
                        onBillsClick = {
                            scope.launch {
                                billsRequester.bringIntoView()
                            }
                        },
                        onGoalsClick = onViewAllGoalsClick,
                        compactLightStyle = true,
                        modifier = Modifier
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                            .pocketEntrance(screenEntered, delayMillis = PocketMotion.StaggerMs)
                    )
                }

                // 3. Single large white rounded sheet (top radius 32dp) layered over the sky boundary
                item(key = "main_sheet") {
                    val sheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                    Surface(
                        shape = sheetShape,
                        color = colors.surface,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .pocketEntrance(screenEntered, delayMillis = PocketMotion.StaggerMs * 2)
                            .shadow(
                                elevation = 14.dp,
                                shape = sheetShape,
                                ambientColor = Color(0xFF7CA8C9).copy(alpha = 0.14f),
                                spotColor = Color(0xFF7CA8C9).copy(alpha = 0.18f),
                                clip = false
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 108.dp)
                        ) {
                            // Monthly Budget + inline quiet banner + visible 7-day chart + category bar
                            Box(modifier = Modifier.pocketEntrance(screenEntered, delayMillis = PocketMotion.StaggerMs * 2 + 20)) {
                                LeftToSpendCard(
                                    summary = state.salaryRule,
                                    monthIncome = state.currentMonthIncome,
                                    monthExpense = state.currentMonthExpense,
                                    daysLeftInMonth = daysLeftInMonth,
                                    last7Days = last7DaysData,
                                    categorySegments = currentMonthSegments,
                                    onClick = onInsightClick,
                                    flatInSheet = true,
                                    animateCountUp = countUpFromZero,
                                    inlineBanner = attentionSlot?.let { slot -> { slot(true) } }
                                )
                            }

                            Spacer(modifier = Modifier.height(22.dp))
                            PocketInsetDivider(startIndent = 0.dp)
                            Spacer(modifier = Modifier.height(22.dp))

                            // 50/30/20 Split section
                            Box(modifier = Modifier.pocketEntrance(screenEntered, delayMillis = PocketMotion.StaggerMs * 3 + 20)) {
                                SalarySplitCard(
                                    summary = state.salaryRule,
                                    onClick = onInsightClick,
                                    flatInSheet = true
                                )
                            }

                            Spacer(modifier = Modifier.height(22.dp))
                            PocketInsetDivider(startIndent = 0.dp)
                            Spacer(modifier = Modifier.height(22.dp))

                            // Upcoming Bills & Installments section
                            Box(
                                modifier = Modifier
                                    .bringIntoViewRequester(billsRequester)
                                    .pocketEntrance(screenEntered, delayMillis = PocketMotion.StaggerMs * 4 + 20)
                            ) {
                                UpcomingInstallmentsCard(
                                    installments = state.upcomingInstallments,
                                    totalPending = state.totalPendingInstallmentAmount,
                                    onPayClick = { selectedInstallment = it },
                                    flatInSheet = true
                                )
                            }

                            if (state.topGoal != null) {
                                Spacer(modifier = Modifier.height(22.dp))
                                PocketInsetDivider(startIndent = 0.dp)
                                Spacer(modifier = Modifier.height(22.dp))

                                Box(modifier = Modifier.pocketEntrance(screenEntered, delayMillis = PocketMotion.StaggerMs * 5 + 20)) {
                                    TopGoalCard(
                                        goal = state.topGoal,
                                        bankBalance = state.userPrefs.bankBalance,
                                        onViewAllClick = onViewAllGoalsClick,
                                        flatInSheet = true
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(22.dp))
                            PocketInsetDivider(startIndent = 0.dp)
                            Spacer(modifier = Modifier.height(22.dp))

                            Box(modifier = Modifier.pocketEntrance(screenEntered, delayMillis = PocketMotion.StaggerMs * 6)) {
                                RecentActivityCard(
                                    transactions = state.recentTransactions.take(5),
                                    categoryIconMap = categoryIconMap,
                                    onSeeAllClick = onSeeAllActivityClick,
                                    onTransactionClick = onTransactionClick,
                                    flatInSheet = true,
                                    entered = screenEntered
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // DARK MODE — Approved Vaulto layout (completely untouched)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Balance Hero Card
                item(key = "hero") {
                    HeroBalanceCard(
                        balance = displayedBalance,
                        bankName = state.userPrefs.bankName,
                        contextLine = balanceContext,
                        monthIncome = displayedMonthIncome,
                        monthExpense = displayedMonthExpense,
                        isHidden = balanceHidden,
                        onToggleHidden = { balanceHidden = !balanceHidden },
                        onSetBalanceClick = onSetBalanceClick,
                        modifier = Modifier.pocketEntrance(screenEntered, delayMillis = 0)
                    )
                }

                // 2. Quick-action pills directly under the hero
                item(key = "quick_actions") {
                    HomeQuickActionsRow(
                        onAddIncomeClick = onAddIncomeClick,
                        onReloadClick = onReloadClick,
                        onBillsClick = {
                            scope.launch {
                                listState.animateScrollToItem(billsCardIndex)
                            }
                        },
                        onGoalsClick = onViewAllGoalsClick,
                        modifier = Modifier.pocketEntrance(screenEntered, delayMillis = PocketMotion.StaggerMs)
                    )
                }

                // 3. Conditional slim attention banner — below hero & quick actions
                if (attentionSlot != null) {
                    item(key = "banner") {
                        Box(modifier = Modifier.pocketEntrance(screenEntered, delayMillis = PocketMotion.StaggerMs * 2)) {
                            attentionSlot(false)
                        }
                    }
                }

                // 4. Monthly Budget + Thin Weekly Spending Chart + Stacked Category Bar
                item(key = "budget") {
                    Box(modifier = Modifier.pocketEntrance(screenEntered, delayMillis = PocketMotion.StaggerMs * 2 + 25)) {
                        LeftToSpendCard(
                            summary = state.salaryRule,
                            monthIncome = state.currentMonthIncome,
                            monthExpense = state.currentMonthExpense,
                            daysLeftInMonth = daysLeftInMonth,
                            last7Days = last7DaysData,
                            categorySegments = currentMonthSegments,
                            onClick = onInsightClick,
                            animateCountUp = countUpFromZero
                        )
                    }
                }

                // 5. 50/30/20 Split Card
                item(key = "split") {
                    Box(modifier = Modifier.pocketEntrance(screenEntered, delayMillis = PocketMotion.StaggerMs * 3 + 25)) {
                        SalarySplitCard(
                            summary = state.salaryRule,
                            onClick = onInsightClick
                        )
                    }
                }

                // 6. Upcoming Bills & Installments Card
                item(key = "bills") {
                    Box(modifier = Modifier.pocketEntrance(screenEntered, delayMillis = PocketMotion.StaggerMs * 4 + 25)) {
                        UpcomingInstallmentsCard(
                            installments = state.upcomingInstallments,
                            totalPending = state.totalPendingInstallmentAmount,
                            onPayClick = { selectedInstallment = it }
                        )
                    }
                }

                // 7. Top Savings Goal Card
                if (state.topGoal != null) {
                    item(key = "top_goal") {
                        Box(modifier = Modifier.pocketEntrance(screenEntered, delayMillis = PocketMotion.StaggerMs * 5 + 25)) {
                            TopGoalCard(
                                goal = state.topGoal,
                                bankBalance = state.userPrefs.bankBalance,
                                onViewAllClick = onViewAllGoalsClick
                            )
                        }
                    }
                }

                // 8. Recent Activity Card
                item(key = "recent") {
                    Box(modifier = Modifier.pocketEntrance(screenEntered, delayMillis = PocketMotion.StaggerMs * 6)) {
                        RecentActivityCard(
                            transactions = state.recentTransactions.take(5),
                            categoryIconMap = categoryIconMap,
                            onSeeAllClick = onSeeAllActivityClick,
                            onTransactionClick = onTransactionClick,
                            entered = screenEntered
                        )
                    }
                }
            }
        }
    }

    val activeInstallment = selectedInstallment
    if (activeInstallment != null) {
        Dialog(onDismissRequest = { selectedInstallment = null }) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = colors.surface,
                shadowElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "${activeInstallment.provider} ${activeInstallment.installmentNumber}/${activeInstallment.totalInstallments}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted
                    )
                    Text(
                        text = activeInstallment.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${LkrFormatter.format(activeInstallment.amount)} · ${BnplCalculator.formatDueLabel(activeInstallment.dueDateMillis)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (BnplCalculator.daysUntilDue(activeInstallment.dueDateMillis) < 0) colors.negative else colors.muted
                    )
                    Text(
                        text = "Marking paid records this expense today and deducts it from your bank balance.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = {
                            val item = activeInstallment
                            selectedInstallment = null
                            onMarkInstallmentPaid(item)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("installment_mark_paid_button")
                    ) {
                        Text("Mark paid", style = MaterialTheme.typography.labelLarge)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                val item = activeInstallment
                                selectedInstallment = null
                                onDeleteInstallment(item)
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("installment_remove_button")
                        ) {
                            Text("Remove", color = colors.negative, style = MaterialTheme.typography.labelLarge)
                        }
                        TextButton(
                            onClick = { selectedInstallment = null },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Cancel", color = colors.muted, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBalanceCard(
    balance: Double,
    bankName: String,
    contextLine: String,
    monthIncome: Double,
    monthExpense: Double,
    isHidden: Boolean,
    onToggleHidden: () -> Unit,
    onSetBalanceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    val fontScale = LocalDensity.current.fontScale
    val isLight = !colors.isDark
    val heroText = colors.onHero
    val heroMuted = if (isLight) colors.muted else heroText.copy(alpha = 0.78f)
    val heroHairline = if (isLight) colors.divider.copy(alpha = 0.72f) else heroText.copy(alpha = 0.18f)
    val heroPillFill = if (isLight) Color.White.copy(alpha = 0.62f) else Color.Black.copy(alpha = 0.24f)
    val heroPillBorder = if (isLight) BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)) else null
    val heroShape = RoundedCornerShape(if (isLight) 28.dp else 26.dp)

    // Light-mode frosted white rim is drawn inside HeroGradientCard after padding/clip.
    val heroBorderModifier = when {
        isLight -> modifier
        LocalAmbientSurface.current && colors.ambientCardBorder != null ->
            modifier.border(BorderStroke(0.75.dp, colors.ambientCardBorder), heroShape)
        else -> modifier
    }
    HeroGradientCard(
        modifier = heroBorderModifier,
        contentPadding = PaddingValues(20.dp)
    ) {
        // Top row: optional account/bank name pill + Edit action
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (bankName.isNotBlank()) {
                Surface(
                    shape = CircleShape,
                    color = heroPillFill,
                    border = heroPillBorder
                ) {
                    Text(
                        text = bankName,
                        style = if (isLight) {
                            MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium)
                        } else {
                            MaterialTheme.typography.labelMedium
                        },
                        color = heroText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            } else {
                Text(
                    text = "BALANCE",
                    style = if (isLight) {
                        MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Normal)
                    } else {
                        MaterialTheme.typography.labelSmall
                    },
                    color = heroMuted
                )
            }

            val editInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = onSetBalanceClick,
                interactionSource = editInteraction,
                shape = CircleShape,
                color = heroPillFill,
                border = heroPillBorder,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 34.dp)
                    .pocketPressScale(editInteraction)
                    .testTag("home_set_balance_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = heroText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Edit",
                        style = if (isLight) {
                            MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal)
                        } else {
                            MaterialTheme.typography.labelMedium
                        },
                        color = heroText
                    )
                }
            }
        }

        // BALANCE label row with hide/show eye toggle aligned neatly inline
        Spacer(modifier = Modifier.height(if (bankName.isNotBlank()) 8.dp else 4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "BALANCE",
                style = MaterialTheme.typography.labelSmall,
                color = heroMuted
            )
            val reducedMotion = rememberReducedMotion()
            IconButton(
                onClick = onToggleHidden,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("home_toggle_balance_visibility")
            ) {
                AnimatedContent(
                    targetState = isHidden,
                    transitionSpec = {
                        if (reducedMotion) {
                            androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                        } else {
                            fadeIn(tween(PocketMotion.CrossfadeMs)) togetherWith fadeOut(tween(PocketMotion.CrossfadeMs))
                        }
                    },
                    label = "balance_eye_crossfade"
                ) { hidden ->
                    Icon(
                        imageVector = if (hidden) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                        contentDescription = if (hidden) "Show balance" else "Hide balance",
                        tint = heroMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Full-width display balance — crossfades smoothly on hide/show with zero layout shift,
        // and scales down cleanly for long amounts or 130% system font scale.
        val balanceDisplayText = if (isHidden) "LKR ••••••" else LkrFormatter.format(balance)
        val reducedMotionHero = rememberReducedMotion()
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val charCount = balanceDisplayText.length.coerceAtLeast(1)
            val estMaxSp = (maxWidth.value / (charCount * 0.62f * fontScale))
            val fittedSp = estMaxSp.coerceIn(20f, 34f)
            val fittedLineHeight = (fittedSp * 1.18f).sp
            AnimatedContent(
                targetState = isHidden,
                transitionSpec = {
                    if (reducedMotionHero) {
                        androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                    } else {
                        fadeIn(tween(PocketMotion.CrossfadeMs)) togetherWith fadeOut(tween(PocketMotion.CrossfadeMs))
                    }
                },
                label = "balance_amount_crossfade"
            ) { hidden ->
                Text(
                    text = if (hidden) "LKR ••••••" else LkrFormatter.format(balance),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = fittedSp.sp,
                        lineHeight = fittedLineHeight,
                        letterSpacing = (-fittedSp * 0.02f).sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = heroText,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_balance_text")
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = contextLine,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Normal),
            color = heroMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(thickness = 1.dp, color = heroHairline)
        Spacer(modifier = Modifier.height(12.dp))

        // Signed monthly income & expense only — crossfades smoothly on hide/show
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Monthly income",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Normal,
                        fontSize = if (isLight) 11.sp else 12.sp
                    ),
                    color = heroMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AnimatedContent(
                    targetState = isHidden,
                    transitionSpec = {
                        if (reducedMotionHero) {
                            androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                        } else {
                            fadeIn(tween(PocketMotion.CrossfadeMs)) togetherWith fadeOut(tween(PocketMotion.CrossfadeMs))
                        }
                    },
                    label = "income_crossfade"
                ) { hidden ->
                    Text(
                        text = if (hidden) "+LKR •••" else LkrFormatter.formatMuseSigned(monthIncome, isIncome = true),
                        style = if (isLight) {
                            MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)
                        } else {
                            MaterialTheme.typography.labelLarge
                        },
                        color = heroText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Monthly expense",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Normal,
                        fontSize = if (isLight) 11.sp else 12.sp
                    ),
                    color = heroMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AnimatedContent(
                    targetState = isHidden,
                    transitionSpec = {
                        if (reducedMotionHero) {
                            androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                        } else {
                            fadeIn(tween(PocketMotion.CrossfadeMs)) togetherWith fadeOut(tween(PocketMotion.CrossfadeMs))
                        }
                    },
                    label = "expense_crossfade"
                ) { hidden ->
                    Text(
                        text = if (hidden) "−LKR •••" else LkrFormatter.formatMuseSigned(monthExpense, isIncome = false),
                        style = if (isLight) {
                            MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)
                        } else {
                            MaterialTheme.typography.labelLarge
                        },
                        color = heroText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private data class DailySpendBar(
    val label: String,
    val amount: Double
)

private data class HomeQuickActionItem(
    val label: String,
    val icon: ImageVector,
    val tag: String,
    val onClick: () -> Unit
)

@Composable
private fun HomeQuickActionsRow(
    onAddIncomeClick: () -> Unit,
    onReloadClick: () -> Unit,
    onBillsClick: () -> Unit,
    onGoalsClick: () -> Unit,
    compactLightStyle: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    val actions = if (compactLightStyle) {
        listOf(
            HomeQuickActionItem("Add income", Icons.Outlined.SouthWest, "home_quick_income", onAddIncomeClick),
            HomeQuickActionItem("Reload", Icons.Outlined.PhoneAndroid, "home_quick_reload", onReloadClick),
            HomeQuickActionItem("Bills", Icons.Outlined.ReceiptLong, "home_quick_bills", onBillsClick),
            HomeQuickActionItem("Goals", Icons.Outlined.Flag, "home_quick_goals", onGoalsClick)
        )
    } else {
        listOf(
            HomeQuickActionItem("Add income", Icons.Rounded.SouthWest, "home_quick_income", onAddIncomeClick),
            HomeQuickActionItem("Reload", Icons.Rounded.PhoneAndroid, "home_quick_reload", onReloadClick),
            HomeQuickActionItem("Bills", Icons.Rounded.ReceiptLong, "home_quick_bills", onBillsClick),
            HomeQuickActionItem("Goals", Icons.Rounded.Flag, "home_quick_goals", onGoalsClick)
        )
    }

    if (compactLightStyle) {
        // Left-aligned quiet translucent pills (~36dp visual inside 48dp accessible hit targets)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            items(actions, key = { it.tag }) { action ->
                val pillInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .clip(CircleShape)
                        .pocketPressScale(pillInteraction)
                        .clickable(
                            interactionSource = pillInteraction,
                            indication = null,
                            onClick = action.onClick
                        )
                        .testTag(action.tag),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.64f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.88f)),
                        shadowElevation = 0.dp
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = action.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Normal
                                ),
                                color = colors.ink,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    } else {
        val pillColor = colors.surface
        val pillBorder = if (LocalAmbientSurface.current && colors.ambientCardBorder != null) {
            BorderStroke(0.75.dp, colors.ambientCardBorder)
        } else null
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            items(actions, key = { it.tag }) { action ->
                val pillInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = action.onClick,
                    interactionSource = pillInteraction,
                    shape = CircleShape,
                    color = pillColor,
                    border = pillBorder,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .pocketPressScale(pillInteraction)
                        .testTag(action.tag)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = action.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = colors.ink,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LeftToSpendCard(
    summary: SalaryRuleSummary,
    monthIncome: Double,
    monthExpense: Double,
    daysLeftInMonth: Int,
    last7Days: List<DailySpendBar>,
    categorySegments: List<CategoryBarSegment>,
    onClick: () -> Unit,
    flatInSheet: Boolean = false,
    animateCountUp: Boolean = false,
    inlineBanner: (@Composable () -> Unit)? = null
) {
    val colors = PocketTheme.colors
    val reducedMotion = rememberReducedMotion()
    var chartStarted by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { chartStarted = true }

    val spendingBudget = when {
        summary.hasSalaryBase -> summary.needs.targetAmount + summary.wants.targetAmount
        monthIncome > 0.0 -> monthIncome
        else -> 0.0
    }
    val hasBudget = spendingBudget > 0.0
    val remaining = spendingBudget - monthExpense
    val isOver = hasBudget && remaining < 0.0
    val fraction = if (hasBudget) (monthExpense / spendingBudget).toFloat() else 0f
    val percentSpent = if (hasBudget) ((monthExpense / spendingBudget) * 100.0).toInt() else 0
    val perDay = if (hasBudget && remaining > 0.0) remaining / daysLeftInMonth else 0.0

    val displayedRemaining = rememberAnimatedDouble(
        targetValue = remaining,
        durationMillis = PocketMotion.ValueChangeMs,
        startFromZero = animateCountUp && !isOver
    )
    val displayedSpent = rememberAnimatedDouble(
        targetValue = monthExpense,
        durationMillis = PocketMotion.ValueChangeMs,
        startFromZero = animateCountUp
    )

    val defaultSelectedIdx = remember(last7Days) {
        val peak = last7Days.indexOfFirst { bar -> bar.amount == (last7Days.maxOfOrNull { it.amount } ?: 0.0) && bar.amount > 0.0 }
        if (peak >= 0) peak else last7Days.lastIndex.coerceAtLeast(0)
    }
    var selectedBarIdx by remember(defaultSelectedIdx) { mutableIntStateOf(defaultSelectedIdx) }

    val innerContent: @Composable () -> Unit = {
        Column(modifier = if (flatInSheet) Modifier.fillMaxWidth().clickable(onClick = onClick) else Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MONTHLY BUDGET",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.muted
                )
                if (hasBudget) {
                    Text(
                        text = "$percentSpent% spent",
                        style = if (flatInSheet) {
                            MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium)
                        } else {
                            MaterialTheme.typography.labelMedium
                        },
                        color = if (isOver) colors.negative else colors.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (hasBudget) {
                Text(
                    text = if (isOver) {
                        "−${LkrFormatter.format((-displayedRemaining).coerceAtLeast(0.0))}"
                    } else {
                        LkrFormatter.format(displayedRemaining)
                    },
                    style = if (flatInSheet) {
                        MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        )
                    } else {
                        MaterialTheme.typography.headlineLarge
                    },
                    color = if (isOver) colors.negative else colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isOver) {
                        "Over budget by ${LkrFormatter.format(-remaining)}"
                    } else {
                        "Left to spend this month"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Normal),
                    color = if (isOver) colors.negative else colors.muted
                )
                Spacer(modifier = Modifier.height(12.dp))
                BudgetProgress(fraction = fraction, height = if (flatInSheet) 6.dp else 8.dp)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Spent ${LkrFormatter.format(displayedSpent)} of ${LkrFormatter.format(spendingBudget)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Normal,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isOver) colors.negative else colors.muted
                    )
                    if (!isOver && perDay > 0.0) {
                        Text(
                            text = "about ${LkrFormatter.format(perDay)} a day",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Normal,
                                fontFeatureSettings = "tnum"
                            ),
                            color = colors.muted
                        )
                    }
                }
            } else {
                Text(
                    text = "Set your monthly salary",
                    style = if (flatInSheet) {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium)
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    color = colors.ink
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Add your income or salary in Insights to track how much is left to spend each day.",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Normal),
                    color = colors.muted
                )
            }

            // Quiet cream-yellow attention banner placed right under Monthly Budget in light mode
            if (inlineBanner != null) {
                Spacer(modifier = Modifier.height(14.dp))
                inlineBanner()
            }

            // Zenvest-style Last 7 Days chart (thin bars + highlighted day + black value pill directly above bar)
            Spacer(modifier = Modifier.height(18.dp))
            PocketInsetDivider(startIndent = 0.dp)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LAST 7 DAYS",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.muted
                )
                if (!flatInSheet) {
                    val safeIdx = selectedBarIdx.coerceIn(0, (last7Days.size - 1).coerceAtLeast(0))
                    val activeDay = last7Days.getOrNull(safeIdx)
                    if (activeDay != null && last7Days.any { it.amount > 0.0 }) {
                        AnimatedContent(
                            targetState = safeIdx to activeDay,
                            transitionSpec = {
                                if (reducedMotion) {
                                    androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                                } else {
                                    (fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.90f)) togetherWith
                                        (fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.92f))
                                }
                            },
                            label = "dark_chart_pill"
                        ) { (_, day) ->
                            Surface(
                                shape = CircleShape,
                                color = colors.ink
                            ) {
                                Text(
                                    text = "${day.label} · ${LkrFormatter.format(day.amount)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 0.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = colors.bg,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (flatInSheet) 10.dp else 14.dp))

            if (last7Days.isEmpty() || last7Days.all { it.amount <= 0.0 }) {
                Text(
                    text = "No expenses in the last 7 days yet.",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Normal),
                    color = colors.muted
                )
            } else if (flatInSheet) {
                // Light-mode Zenvest chart: black value pill sliding smoothly over the selected bar,
                // thin calm bars stagger-growing upward, subtle baseline rule, regular day labels.
                val maxVal = last7Days.maxOf { it.amount }.coerceAtLeast(1.0)
                val safeIdx = selectedBarIdx.coerceIn(0, last7Days.lastIndex)
                val activeDay = last7Days[safeIdx]
                val density = LocalDensity.current

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val totalWidthPx = with(density) { maxWidth.toPx() }
                    var pillWidthPx by remember { mutableIntStateOf(0) }
                    val slotWidthPx = totalWidthPx / last7Days.size.coerceAtLeast(1)
                    val targetCenterX = slotWidthPx * (safeIdx + 0.5f)
                    val targetOffsetX = (targetCenterX - pillWidthPx / 2f)
                        .coerceIn(0f, (totalWidthPx - pillWidthPx).coerceAtLeast(0f))
                    val animatedOffsetX by animateFloatAsState(
                        targetValue = targetOffsetX,
                        animationSpec = if (reducedMotion) {
                            tween(0)
                        } else {
                            tween(durationMillis = 240, easing = PocketMotion.EaseOut)
                        },
                        label = "light_chart_pill_offset"
                    )

                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Value pill row anchored over the highlighted bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.ink,
                                modifier = Modifier
                                    .onSizeChanged { pillWidthPx = it.width }
                                    .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
                            ) {
                                AnimatedContent(
                                    targetState = safeIdx to activeDay,
                                    transitionSpec = {
                                        if (reducedMotion) {
                                            androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                                        } else {
                                            (fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.92f)) togetherWith
                                                (fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.94f))
                                        }
                                    },
                                    label = "light_chart_pill_text"
                                ) { (_, day) ->
                                    Text(
                                        text = "${day.label} · ${LkrFormatter.format(day.amount)}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            letterSpacing = 0.sp,
                                            fontWeight = FontWeight.Medium,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Thin bars area with staggered upward growth
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            last7Days.forEachIndexed { idx, day ->
                                val isSelected = idx == safeIdx
                                val ratio = (day.amount / maxVal).toFloat().coerceIn(0f, 1f)
                                val targetHeightDp = if (day.amount > 0.0) 64f * ratio.coerceAtLeast(0.10f) else 2f
                                val barAnim by animateFloatAsState(
                                    targetValue = if (chartStarted) targetHeightDp else 2f,
                                    animationSpec = if (reducedMotion) {
                                        tween(0)
                                    } else {
                                        tween(
                                            durationMillis = PocketMotion.ChartBarMs,
                                            delayMillis = idx * PocketMotion.ChartStaggerMs,
                                            easing = PocketMotion.EaseOut
                                        )
                                    },
                                    label = "light_bar_$idx"
                                )
                                val barColor = when {
                                    isSelected && day.amount > 0.0 -> colors.primary
                                    day.amount > 0.0 -> colors.ink.copy(alpha = 0.14f)
                                    else -> colors.surfaceMuted
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(72.dp)
                                        .clickable { selectedBarIdx = idx },
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(if (isSelected) 12.dp else 6.dp)
                                            .height(barAnim.dp)
                                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                            .background(barColor)
                                    )
                                }
                            }
                        }

                        // Subtle baseline rule
                        HorizontalDivider(thickness = 1.dp, color = colors.divider)
                        Spacer(modifier = Modifier.height(6.dp))

                        // Day labels row
                        Row(modifier = Modifier.fillMaxWidth()) {
                            last7Days.forEachIndexed { idx, day ->
                                val isSelected = idx == safeIdx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedBarIdx = idx },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            letterSpacing = 0.sp,
                                            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
                                        ),
                                        color = if (isSelected) colors.ink else colors.muted,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Approved Dark Mode chart with staggered upward bar growth
                val maxVal = last7Days.maxOf { it.amount }.coerceAtLeast(1.0)
                val safeIdx = selectedBarIdx.coerceIn(0, last7Days.lastIndex)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    last7Days.forEachIndexed { idx, day ->
                        val isSelected = idx == safeIdx
                        val ratio = (day.amount / maxVal).toFloat().coerceIn(0f, 1f)
                        val targetHeightDp = if (day.amount > 0.0) 72f * ratio.coerceAtLeast(0.10f) else 3f
                        val barAnim by animateFloatAsState(
                            targetValue = if (chartStarted) targetHeightDp else 3f,
                            animationSpec = if (reducedMotion) {
                                tween(0)
                            } else {
                                tween(
                                    durationMillis = PocketMotion.ChartBarMs,
                                    delayMillis = idx * PocketMotion.ChartStaggerMs,
                                    easing = PocketMotion.EaseOut
                                )
                            },
                            label = "dark_bar_$idx"
                        )
                        val barColor = when {
                            isSelected && day.amount > 0.0 -> colors.primary
                            day.amount > 0.0 -> colors.primary.copy(alpha = if (colors.isDark) 0.28f else 0.20f)
                            else -> colors.surfaceMuted
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedBarIdx = idx },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(74.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(if (isSelected) 16.dp else 10.dp)
                                        .height(barAnim.dp)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                        .background(barColor)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = day.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    letterSpacing = 0.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (isSelected) colors.ink else colors.muted,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Stacked category bar with legend (real current-month expenses)
            if (categorySegments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                PocketInsetDivider(startIndent = 0.dp)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "SPENDING BY CATEGORY",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.muted
                )
                Spacer(modifier = Modifier.height(10.dp))
                StackedCategoryBar(
                    segments = categorySegments,
                    valueFormatter = { LkrFormatter.format(it) }
                )
            }
        }
    }

    if (flatInSheet) {
        innerContent()
    } else {
        PocketCard(onClick = onClick) {
            innerContent()
        }
    }
}

@Composable
private fun SalarySplitCard(
    summary: SalaryRuleSummary,
    onClick: () -> Unit,
    flatInSheet: Boolean = false
) {
    val colors = PocketTheme.colors
    val inner: @Composable () -> Unit = {
        Column(
            modifier = (if (flatInSheet) Modifier.fillMaxWidth().clickable(onClick = onClick) else Modifier.fillMaxWidth())
                .testTag("home_salary_rule_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "50/30/20 split",
                    style = if (flatInSheet) {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium)
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    color = colors.ink
                )
                Text(
                    text = if (summary.hasSalaryBase) "Details" else "Set up",
                    style = if (flatInSheet) {
                        MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                    color = colors.primary
                )
            }

            if (summary.hasSalaryBase) {
                Spacer(modifier = Modifier.height(14.dp))
                CompactBucketRow(bucket = summary.needs, isSavings = false, lighterWeight = flatInSheet)
                Spacer(modifier = Modifier.height(12.dp))
                CompactBucketRow(bucket = summary.wants, isSavings = false, lighterWeight = flatInSheet)
                Spacer(modifier = Modifier.height(12.dp))
                CompactBucketRow(bucket = summary.savings, isSavings = true, lighterWeight = flatInSheet)
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Automatically track 50% needs, 30% wants and 20% savings from your salary.",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Normal),
                    color = colors.muted
                )
            }
        }
    }
    if (flatInSheet) {
        inner()
    } else {
        PocketCard(
            onClick = onClick,
            modifier = Modifier.testTag("home_salary_rule_card")
        ) {
            inner()
        }
    }
}

@Composable
private fun CompactBucketRow(
    bucket: BucketSummary,
    isSavings: Boolean,
    lighterWeight: Boolean = false
) {
    val colors = PocketTheme.colors
    val fraction = if (bucket.targetAmount > 0.0) {
        (bucket.actualAmount / bucket.targetAmount).toFloat().coerceAtLeast(0f)
    } else 0f
    val fill = when {
        isSavings && bucket.isOnTrack -> colors.positive
        isSavings -> colors.primary
        fraction > 1f -> colors.negative
        else -> colors.primary
    }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${bucket.bucket.shortLabel} (${bucket.targetPercent}%)",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (lighterWeight) FontWeight.Normal else FontWeight.Medium
                ),
                color = colors.ink
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${LkrFormatter.format(bucket.actualAmount)} of ${LkrFormatter.format(bucket.targetAmount)}",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Normal,
                    fontFeatureSettings = "tnum"
                ),
                color = if (!isSavings && fraction > 1f) colors.negative else colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        BudgetProgress(fraction = fraction, fillColor = fill, height = if (lighterWeight) 5.dp else 6.dp)
    }
}

@Composable
private fun TopGoalCard(
    goal: SavingsGoalEntity,
    bankBalance: Double,
    onViewAllClick: () -> Unit,
    flatInSheet: Boolean = false
) {
    val colors = PocketTheme.colors
    val context = LocalContext.current
    val effectiveAmount = (bankBalance + goal.allocatedAmount).coerceAtMost(goal.targetAmount)
    val fraction = if (goal.targetAmount > 0.0) {
        (effectiveAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f)
    } else 0f
    val isReady = fraction >= 1f
    val remaining = (goal.targetAmount - effectiveAmount).coerceAtLeast(0.0)

    val inner: @Composable () -> Unit = {
        Column(modifier = if (flatInSheet) Modifier.fillMaxWidth().clickable(onClick = onViewAllClick) else Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Top goal",
                    style = if (flatInSheet) {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium)
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    color = colors.ink
                )
                Text(
                    text = "View all",
                    style = if (flatInSheet) {
                        MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                    color = colors.primary,
                    modifier = Modifier.testTag("home_view_all_goals")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceMuted),
                    contentAlignment = Alignment.Center
                ) {
                    if (!goal.imageUri.isNullOrBlank()) {
                        SubcomposeAsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(ImageStorageHelper.toCoilModel(goal.imageUri))
                                .crossfade(true)
                                .build(),
                            contentDescription = goal.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            error = {
                                Icon(
                                    imageVector = Icons.Outlined.Flag,
                                    contentDescription = null,
                                    tint = colors.muted,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Flag,
                            contentDescription = null,
                            tint = colors.muted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.name,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = if (flatInSheet) FontWeight.Normal else FontWeight.SemiBold
                        ),
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isReady) {
                            "Ready to buy now"
                        } else {
                            "${LkrFormatter.format(remaining)} left of ${LkrFormatter.format(goal.targetAmount)}"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Normal,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isReady) colors.positive else colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "${(fraction * 100).toInt()}%",
                    style = if (flatInSheet) {
                        MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                    color = if (isReady) colors.positive else colors.primary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            BudgetProgress(
                fraction = fraction,
                fillColor = if (isReady) colors.positive else colors.primary,
                height = if (flatInSheet) 5.dp else 6.dp
            )
        }
    }

    if (flatInSheet) {
        inner()
    } else {
        PocketCard(onClick = onViewAllClick) {
            inner()
        }
    }
}

@Composable
private fun RecentActivityCard(
    transactions: List<TransactionEntity>,
    categoryIconMap: Map<String, String>,
    onSeeAllClick: () -> Unit,
    onTransactionClick: (Long) -> Unit,
    flatInSheet: Boolean = false,
    entered: Boolean = true
) {
    val colors = PocketTheme.colors
    val grouped = remember(transactions) {
        transactions.groupBy { DateFormatters.formatMuseDayGroupHeader(it.timestamp) }
    }
    val showDayHeaders = grouped.size > 1

    val inner: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent activity",
                    style = if (flatInSheet) {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium)
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    color = colors.ink
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onSeeAllClick)
                        .padding(horizontal = 6.dp)
                        .semantics { contentDescription = "See all activity" }
                        .testTag("home_see_all_activity"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "See all",
                        style = if (flatInSheet) {
                            MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)
                        } else {
                            MaterialTheme.typography.labelLarge
                        },
                        color = colors.primary
                    )
                }
            }

            if (transactions.isEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "No transactions yet this month.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Normal),
                    color = colors.muted
                )
            } else {
                Spacer(modifier = Modifier.height(6.dp))
                var rowOrdinal = 0
                grouped.entries.forEachIndexed { groupIndex, (dayLabel, dayTxs) ->
                    if (showDayHeaders) {
                        if (groupIndex > 0) Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (flatInSheet) FontWeight.Normal else FontWeight.Medium
                            ),
                            color = colors.muted,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }

                    dayTxs.forEachIndexed { index, tx ->
                        val animDelay = PocketMotion.StaggerMs * 6 + rowOrdinal * 40
                        rowOrdinal++
                        val isIncome = tx.type == TransactionType.INCOME
                        val iconKey = categoryIconMap[tx.categoryName.lowercase(Locale.US)] ?: tx.categoryName
                        val tint = if (isIncome) {
                            colors.positiveSoft to colors.positive
                        } else {
                            CategoryTints.forCategory(tx.categoryName, colors.isDark)
                        }

                        androidx.compose.runtime.key(tx.id) {
                            TransactionRow(
                                name = tx.title,
                                subtitle = if (showDayHeaders) {
                                    tx.categoryName
                                } else {
                                    "${tx.categoryName} · ${DateFormatters.formatMuseDay(tx.timestamp)}"
                                },
                                amount = LkrFormatter.formatMuseSigned(tx.amount, isIncome),
                                tint = tint,
                                amountColor = if (isIncome) colors.positive else colors.ink,
                                lighterWeight = flatInSheet,
                                onClick = { onTransactionClick(tx.id) },
                                modifier = Modifier.pocketEntrance(
                                    visible = entered,
                                    delayMillis = animDelay.coerceAtMost(520),
                                    durationMillis = 320,
                                    riseDp = 10.dp
                                )
                            ) {
                                Icon(
                                    imageVector = CategoryIcons.iconFor(iconKey),
                                    contentDescription = null,
                                    tint = tint.second,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        if (index < dayTxs.lastIndex) {
                            PocketInsetDivider(startIndent = 58.dp)
                        }
                    }
                }
            }
        }
    }

    if (flatInSheet) {
        inner()
    } else {
        PocketCard {
            inner()
        }
    }
}

@Composable
private fun UpcomingInstallmentsCard(
    installments: List<InstallmentEntity>,
    totalPending: Double,
    onPayClick: (InstallmentEntity) -> Unit,
    flatInSheet: Boolean = false
) {
    val colors = PocketTheme.colors
    val visibleItems = installments.take(3)
    val extraCount = (installments.size - visibleItems.size).coerceAtLeast(0)

    val inner: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxWidth().testTag("home_upcoming_installments_card")) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Upcoming bills",
                    style = if (flatInSheet) {
                        MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium)
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    color = colors.ink
                )
                if (installments.isNotEmpty()) {
                    Text(
                        text = "${LkrFormatter.format(totalPending)} left",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Normal,
                            fontFeatureSettings = "tnum"
                        ),
                        color = colors.muted
                    )
                }
            }

            if (visibleItems.isEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "No upcoming bills or installments scheduled.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Normal),
                    color = colors.muted
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))

                visibleItems.forEachIndexed { index, item ->
                    val days = BnplCalculator.daysUntilDue(item.dueDateMillis)
                    val isOverdue = days < 0
                    val dueText = BnplCalculator.formatDueLabel(item.dueDateMillis)
                    val tileTint = if (isOverdue) {
                        colors.negativeSoft to colors.negative
                    } else {
                        CategoryTints.forCategory("Bills", colors.isDark)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clickable { onPayClick(item) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tileTint.first),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (item.provider.equals(BnplCalculator.PROVIDER_KOKO, ignoreCase = true)) {
                                    Icons.Outlined.DateRange
                                } else {
                                    Icons.Outlined.Schedule
                                },
                                contentDescription = null,
                                tint = tileTint.second,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (flatInSheet) FontWeight.Normal else FontWeight.Medium
                                ),
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.provider} · ${item.installmentNumber}/${item.totalInstallments} · $dueText",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Normal),
                                color = if (isOverdue) colors.negative else colors.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = LkrFormatter.format(item.amount),
                                style = if (flatInSheet) {
                                    MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)
                                } else {
                                    MaterialTheme.typography.labelLarge
                                },
                                color = if (isOverdue) colors.negative else colors.ink,
                                maxLines = 1
                            )
                            val payInteraction = remember { MutableInteractionSource() }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .pocketPressScale(payInteraction)
                                    .clickable(
                                        interactionSource = payInteraction,
                                        indication = null,
                                        onClick = { onPayClick(item) }
                                    )
                                    .testTag("home_pay_installment_${item.id}"),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.primarySoft
                                ) {
                                    Text(
                                        text = "Pay",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            letterSpacing = 0.sp,
                                            fontWeight = if (flatInSheet) FontWeight.Medium else FontWeight.SemiBold
                                        ),
                                        color = colors.primary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (index < visibleItems.lastIndex) {
                        PocketInsetDivider(startIndent = 58.dp)
                    }
                }

                if (extraCount > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "+$extraCount more scheduled later",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Normal),
                        color = colors.muted
                    )
                }
            }
        }
    }

    if (flatInSheet) {
        inner()
    } else {
        PocketCard(modifier = Modifier.testTag("home_upcoming_installments_card")) {
            inner()
        }
    }
}
