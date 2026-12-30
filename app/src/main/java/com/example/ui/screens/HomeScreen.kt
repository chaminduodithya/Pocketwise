package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.local.CategoryEntity
import com.example.data.local.InstallmentEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.theme.AttentionBanner
import com.example.ui.theme.BudgetProgress
import com.example.ui.theme.CategoryTints
import com.example.ui.theme.PocketCard
import com.example.ui.theme.PocketInsetDivider
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.TransactionRow
import com.example.ui.viewmodel.HomeUiState
import com.example.util.BnplCalculator
import com.example.util.BucketSummary
import com.example.util.CategoryIcons
import com.example.util.DateFormatters
import com.example.util.ImageStorageHelper
import com.example.util.LkrFormatter
import com.example.util.SalaryRuleSummary
import java.util.Calendar
import java.util.Locale

@Composable
fun HomeScreen(
    state: HomeUiState,
    categories: List<CategoryEntity>,
    onSetBalanceClick: () -> Unit,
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
    var selectedInstallment by remember { mutableStateOf<InstallmentEntity?>(null) }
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
    val balanceContext = remember(lastTx, state.userPrefs.bankName, state.userPrefs.lastUpdatedMillis) {
        when {
            lastTx != null -> "after ${lastTx.title}, ${DateFormatters.formatMuseDay(lastTx.timestamp)}"
            state.userPrefs.lastUpdatedMillis <= 0L -> "Tap balance to set your starting amount"
            state.userPrefs.bankName.isBlank() -> DateFormatters.formatUpdatedTimestamp(state.userPrefs.lastUpdatedMillis)
            else -> "${state.userPrefs.bankName} · ${DateFormatters.formatUpdatedTimestamp(state.userPrefs.lastUpdatedMillis)}"
        }
    }

    val overspentNeeds = state.salaryRule.hasSalaryBase && !state.salaryRule.needs.isOnTrack
    val overspentWants = state.salaryRule.hasSalaryBase && !state.salaryRule.wants.isOnTrack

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
            // Single AttentionBanner only when something genuinely needs review
            if (state.pendingCapturedCount > 0) {
                item {
                    AttentionBanner(
                        text = "${state.pendingCapturedCount} bank alert${if (state.pendingCapturedCount == 1) "" else "s"} ready for review",
                        buttonLabel = "Review",
                        onButtonClick = onPendingAlertsClick,
                        modifier = Modifier.testTag("home_pending_alerts_banner")
                    )
                }
            } else if (state.urgentInstallment != null) {
                val urgent = state.urgentInstallment
                item {
                    AttentionBanner(
                        text = "${urgent.provider} ${urgent.installmentNumber}/${urgent.totalInstallments} · ${urgent.title} (${BnplCalculator.formatDueLabel(urgent.dueDateMillis).lowercase(Locale.US)})",
                        buttonLabel = "Pay",
                        onButtonClick = { selectedInstallment = urgent },
                        modifier = Modifier.testTag("home_urgent_installment_banner")
                    )
                }
            } else if (overspentNeeds || overspentWants) {
                val alertText = when {
                    overspentNeeds && overspentWants -> "Needs and wants are over your 50/30/20 plan"
                    overspentNeeds -> "Needs are over by ${LkrFormatter.formatCompactK(-state.salaryRule.needs.remainingOrDelta)}"
                    else -> "Wants are over by ${LkrFormatter.formatCompactK(-state.salaryRule.wants.remainingOrDelta)}"
                }
                item {
                    AttentionBanner(
                        text = alertText,
                        buttonLabel = "Review",
                        onButtonClick = onInsightClick
                    )
                }
            }

            // 1. Hero Balance Card
            item {
                HeroBalanceCard(
                    balance = state.userPrefs.bankBalance,
                    contextLine = balanceContext,
                    monthIncome = state.currentMonthIncome,
                    monthExpense = state.currentMonthExpense,
                    onSetBalanceClick = onSetBalanceClick
                )
            }

            // 2. Left to spend this month card
            item {
                LeftToSpendCard(
                    summary = state.salaryRule,
                    monthIncome = state.currentMonthIncome,
                    monthExpense = state.currentMonthExpense,
                    daysLeftInMonth = daysLeftInMonth,
                    onClick = onInsightClick
                )
            }

            // 3. 50/30/20 Split Card
            item {
                SalarySplitCard(
                    summary = state.salaryRule,
                    onClick = onInsightClick
                )
            }

            // 4. Upcoming Koko / Mintpay Installments (shown only when pending plans exist)
            if (state.upcomingInstallments.isNotEmpty()) {
                item {
                    UpcomingInstallmentsCard(
                        installments = state.upcomingInstallments,
                        totalPending = state.totalPendingInstallmentAmount,
                        onPayClick = { selectedInstallment = it }
                    )
                }
            }

            // 5. Top Savings Goal Card
            if (state.topGoal != null) {
                item {
                    TopGoalCard(
                        goal = state.topGoal,
                        bankBalance = state.userPrefs.bankBalance,
                        onViewAllClick = onViewAllGoalsClick
                    )
                }
            }

            // 6. Recent Activity Card
            item {
                RecentActivityCard(
                    transactions = state.recentTransactions.take(5),
                    categoryIconMap = categoryIconMap,
                    onSeeAllClick = onSeeAllActivityClick,
                    onTransactionClick = onTransactionClick
                )
            }
        }
    }

    val activeInstallment = selectedInstallment
    if (activeInstallment != null) {
        Dialog(onDismissRequest = { selectedInstallment = null }) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = colors.surface,
                shadowElevation = 8.dp,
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
    contextLine: String,
    monthIncome: Double,
    monthExpense: Double,
    onSetBalanceClick: () -> Unit
) {
    val colors = PocketTheme.colors
    PocketCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "BALANCE",
                style = MaterialTheme.typography.labelSmall,
                color = colors.muted
            )
            Surface(
                onClick = onSetBalanceClick,
                shape = CircleShape,
                color = colors.surfaceMuted,
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .testTag("home_set_balance_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Edit",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
                        color = colors.ink
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = LkrFormatter.format(balance),
            style = MaterialTheme.typography.displaySmall,
            color = colors.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("home_balance_text")
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = contextLine,
            style = MaterialTheme.typography.bodySmall,
            color = colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(18.dp))
        PocketInsetDivider(startIndent = 0.dp)
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Income",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = LkrFormatter.formatMuseSigned(monthIncome, isIncome = true),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.positive,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            VerticalDivider(
                modifier = Modifier
                    .height(32.dp)
                    .padding(horizontal = 12.dp),
                thickness = 1.dp,
                color = colors.divider
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Spent",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = LkrFormatter.formatMuseSigned(monthExpense, isIncome = false),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LeftToSpendCard(
    summary: SalaryRuleSummary,
    monthIncome: Double,
    monthExpense: Double,
    daysLeftInMonth: Int,
    onClick: () -> Unit
) {
    val colors = PocketTheme.colors
    val spendingBudget = when {
        summary.hasSalaryBase -> summary.needs.targetAmount + summary.wants.targetAmount
        monthIncome > 0.0 -> monthIncome
        else -> 0.0
    }
    val hasBudget = spendingBudget > 0.0
    val remaining = spendingBudget - monthExpense
    val isOver = hasBudget && remaining < 0.0
    val fraction = if (hasBudget) (monthExpense / spendingBudget).toFloat() else 0f
    val perDay = if (hasBudget && remaining > 0.0) remaining / daysLeftInMonth else 0.0

    PocketCard(onClick = onClick) {
        Text(
            text = "LEFT TO SPEND",
            style = MaterialTheme.typography.labelSmall,
            color = colors.muted
        )
        Spacer(modifier = Modifier.height(6.dp))

        if (hasBudget) {
            Text(
                text = if (isOver) {
                    "−${LkrFormatter.format(-remaining)}"
                } else {
                    LkrFormatter.format(remaining)
                },
                style = MaterialTheme.typography.headlineLarge,
                color = if (isOver) colors.negative else colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(12.dp))
            BudgetProgress(fraction = fraction)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isOver) {
                        "Over by ${LkrFormatter.format(-remaining)} of ${LkrFormatter.formatCompactK(spendingBudget)}"
                    } else {
                        "${LkrFormatter.formatCompactK(remaining)} left of ${LkrFormatter.formatCompactK(spendingBudget)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isOver) colors.negative else colors.muted
                )
                if (!isOver && perDay > 0.0) {
                    Text(
                        text = "about ${LkrFormatter.formatCompactK(perDay)} a day",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                }
            }
        } else {
            Text(
                text = "Set your monthly salary",
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Add your income or salary to see how much is left to spend each day.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted
            )
        }
    }
}

@Composable
private fun SalarySplitCard(
    summary: SalaryRuleSummary,
    onClick: () -> Unit
) {
    val colors = PocketTheme.colors
    PocketCard(
        onClick = onClick,
        modifier = Modifier.testTag("home_salary_rule_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "50/30/20 split",
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink
            )
            Text(
                text = if (summary.hasSalaryBase) "Details" else "Set up",
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary
            )
        }

        if (summary.hasSalaryBase) {
            Spacer(modifier = Modifier.height(14.dp))
            CompactBucketRow(bucket = summary.needs, isSavings = false)
            Spacer(modifier = Modifier.height(12.dp))
            CompactBucketRow(bucket = summary.wants, isSavings = false)
            Spacer(modifier = Modifier.height(12.dp))
            CompactBucketRow(bucket = summary.savings, isSavings = true)
        } else {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Automatically track 50% needs, 30% wants and 20% savings from your salary.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted
            )
        }
    }
}

@Composable
private fun CompactBucketRow(
    bucket: BucketSummary,
    isSavings: Boolean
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
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.ink
            )
            Text(
                text = "${LkrFormatter.formatCompactK(bucket.actualAmount)} of ${LkrFormatter.formatCompactK(bucket.targetAmount)}",
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = if (!isSavings && fraction > 1f) colors.negative else colors.muted
            )
        }
        BudgetProgress(fraction = fraction, fillColor = fill, height = 6.dp)
    }
}

@Composable
private fun TopGoalCard(
    goal: SavingsGoalEntity,
    bankBalance: Double,
    onViewAllClick: () -> Unit
) {
    val colors = PocketTheme.colors
    val context = LocalContext.current
    val effectiveAmount = (bankBalance + goal.allocatedAmount).coerceAtMost(goal.targetAmount)
    val fraction = if (goal.targetAmount > 0.0) {
        (effectiveAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f)
    } else 0f
    val isReady = fraction >= 1f
    val remaining = (goal.targetAmount - effectiveAmount).coerceAtLeast(0.0)

    PocketCard(onClick = onViewAllClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Top goal",
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink
            )
            Text(
                text = "View all",
                style = MaterialTheme.typography.labelLarge,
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
                    .size(48.dp)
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
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isReady) {
                        "Ready to buy now"
                    } else {
                        "${LkrFormatter.formatCompactK(remaining)} left of ${LkrFormatter.formatCompactK(goal.targetAmount)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isReady) colors.positive else colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "${(fraction * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge,
                color = if (isReady) colors.positive else colors.primary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        BudgetProgress(
            fraction = fraction,
            fillColor = if (isReady) colors.positive else colors.primary,
            height = 6.dp
        )
    }
}

@Composable
private fun RecentActivityCard(
    transactions: List<TransactionEntity>,
    categoryIconMap: Map<String, String>,
    onSeeAllClick: () -> Unit,
    onTransactionClick: (Long) -> Unit
) {
    val colors = PocketTheme.colors
    PocketCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Recent activity",
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink
            )
            Box(
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSeeAllClick)
                    .padding(horizontal = 6.dp)
                    .testTag("home_see_all_activity"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "See all",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary
                )
            }
        }

        if (transactions.isEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "No expenses yet this month. Enjoy it while it lasts.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.muted
            )
        } else {
            Spacer(modifier = Modifier.height(6.dp))
            transactions.forEachIndexed { index, tx ->
                val isIncome = tx.type == TransactionType.INCOME
                val iconKey = categoryIconMap[tx.categoryName.lowercase(Locale.US)] ?: tx.categoryName
                val tint = if (isIncome) {
                    colors.positiveSoft to colors.positive
                } else {
                    CategoryTints.forCategory(tx.categoryName, colors.isDark)
                }

                TransactionRow(
                    name = tx.title,
                    subtitle = "${tx.categoryName} · ${DateFormatters.formatMuseDay(tx.timestamp)}",
                    amount = LkrFormatter.formatMuseSigned(tx.amount, isIncome),
                    tint = tint,
                    amountColor = if (isIncome) colors.positive else colors.ink,
                    onClick = { onTransactionClick(tx.id) }
                ) {
                    Icon(
                        imageVector = CategoryIcons.iconFor(iconKey),
                        contentDescription = null,
                        tint = tint.second,
                        modifier = Modifier.size(22.dp)
                    )
                }

                if (index < transactions.lastIndex) {
                    PocketInsetDivider(startIndent = 58.dp)
                }
            }
        }
    }
}

@Composable
private fun UpcomingInstallmentsCard(
    installments: List<InstallmentEntity>,
    totalPending: Double,
    onPayClick: (InstallmentEntity) -> Unit
) {
    val colors = PocketTheme.colors
    val visibleItems = installments.take(3)
    val extraCount = (installments.size - visibleItems.size).coerceAtLeast(0)

    PocketCard(modifier = Modifier.testTag("home_upcoming_installments_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Upcoming installments",
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink
            )
            Text(
                text = "${LkrFormatter.formatCompactK(totalPending)} left",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = colors.muted
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        visibleItems.forEachIndexed { index, item ->
            val days = BnplCalculator.daysUntilDue(item.dueDateMillis)
            val isOverdue = days < 0
            val dueText = BnplCalculator.formatDueLabel(item.dueDateMillis)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPayClick(item) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceMuted),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (item.provider.equals(BnplCalculator.PROVIDER_KOKO, ignoreCase = true)) {
                            Icons.Outlined.DateRange
                        } else {
                            Icons.Outlined.Schedule
                        },
                        contentDescription = null,
                        tint = if (isOverdue) colors.negative else colors.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.provider} · ${item.installmentNumber}/${item.totalInstallments} · $dueText",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOverdue) colors.negative else colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = LkrFormatter.formatCompactK(item.amount),
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = colors.ink
                    )
                    Surface(
                        onClick = { onPayClick(item) },
                        shape = CircleShape,
                        color = colors.primarySoft,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 32.dp)
                            .testTag("home_pay_installment_${item.id}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Pay",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
                                color = colors.primary
                            )
                        }
                    }
                }
            }

            if (index < visibleItems.lastIndex) {
                PocketInsetDivider(startIndent = 56.dp)
            }
        }

        if (extraCount > 0) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "+$extraCount more scheduled later",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted
            )
        }
    }
}
