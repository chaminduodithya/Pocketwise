package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.TransactionType
import com.example.data.preferences.UserPreferencesRepository
import com.example.ui.theme.DarkPocketColors
import com.example.ui.theme.LightPocketColors
import com.example.util.BudgetRuleHelper
import com.example.util.LkrFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

/**
 * Neutral day/night widget tokens mapped directly from PocketColors in PocketwiseTheme.kt.
 * No gradients, follows system light/dark mode.
 */
private object WidgetColors {
    val surface = ColorProvider(day = LightPocketColors.surface, night = DarkPocketColors.surface)
    val ink = ColorProvider(day = LightPocketColors.ink, night = DarkPocketColors.ink)
    val muted = ColorProvider(day = LightPocketColors.muted, night = DarkPocketColors.muted)
    val primary = ColorProvider(day = LightPocketColors.primary, night = DarkPocketColors.primary)
    val onPrimary = ColorProvider(day = LightPocketColors.onPrimary, night = DarkPocketColors.onPrimary)
    val track = ColorProvider(day = LightPocketColors.surfaceMuted, night = DarkPocketColors.surfaceMuted)
    val negative = ColorProvider(day = LightPocketColors.negative, night = DarkPocketColors.negative)
}

data class WidgetData(
    val leftToSpend: String,
    val perDay: String,
    val balance: String,
    val budgetSummary: String,
    val budgetFraction: Float,
    val hasBudget: Boolean
)

private val COMPACT_SIZE = DpSize(160.dp, 160.dp) // 2x2
private val WIDE_SIZE = DpSize(320.dp, 160.dp)    // 4x2

private suspend fun loadWidgetData(context: Context): WidgetData = withContext(Dispatchers.IO) {
    val prefs = UserPreferencesRepository(context).getPrefsOnce()
    val dao = AppDatabase.getInstance(context).financeDao()
    val allTransactions = dao.getAllTransactionsOnce()
    val categories = dao.getAllCategoriesOnce()

    val cal = Calendar.getInstance()
    val curYear = cal.get(Calendar.YEAR)
    val curMonth = cal.get(Calendar.MONTH)
    val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val today = cal.get(Calendar.DAY_OF_MONTH)
    val daysLeftInMonth = (maxDay - today + 1).coerceAtLeast(1)

    val monthTransactions = allTransactions.filter { tx ->
        val txCal = Calendar.getInstance().apply { timeInMillis = tx.timestamp }
        txCal.get(Calendar.YEAR) == curYear && txCal.get(Calendar.MONTH) == curMonth
    }

    val monthIncome = monthTransactions
        .filter { it.type == TransactionType.INCOME }
        .sumOf { it.amount }
    val monthExpense = monthTransactions
        .filter { it.type == TransactionType.EXPENSE }
        .sumOf { it.amount }

    val salaryRule = BudgetRuleHelper.calculate(
        monthTransactions = monthTransactions,
        categories = categories,
        customSalaryBudget = prefs.monthlySalaryBudget
    )

    val spendingBudget = when {
        salaryRule.hasSalaryBase -> salaryRule.needs.targetAmount + salaryRule.wants.targetAmount
        monthIncome > 0.0 -> monthIncome
        else -> 0.0
    }
    val hasBudget = spendingBudget > 0.0
    val remaining = spendingBudget - monthExpense
    val isOver = hasBudget && remaining < 0.0
    val fraction = if (hasBudget) (monthExpense / spendingBudget).toFloat().coerceAtLeast(0f) else 0f
    val perDayAmount = if (hasBudget && remaining > 0.0) remaining / daysLeftInMonth else 0.0

    val leftToSpendText = when {
        !hasBudget -> "Set budget"
        isOver -> "−${LkrFormatter.formatWhole(-remaining)}"
        else -> LkrFormatter.formatWhole(remaining)
    }

    val perDayText = when {
        !hasBudget -> "Add salary to start"
        isOver -> "over by ${LkrFormatter.formatWhole(-remaining)}"
        perDayAmount > 0.0 -> "about ${LkrFormatter.formatWhole(perDayAmount)} a day"
        else -> "budget reached"
    }

    val summaryText = if (hasBudget) {
        "${LkrFormatter.formatCompactK(monthExpense)} of ${LkrFormatter.formatCompactK(spendingBudget)} spent"
    } else {
        "No monthly budget yet"
    }

    WidgetData(
        leftToSpend = leftToSpendText,
        perDay = perDayText,
        balance = "Balance ${LkrFormatter.formatWhole(prefs.bankBalance)}",
        budgetSummary = summaryText,
        budgetFraction = fraction,
        hasBudget = hasBudget
    )
}

suspend fun refreshPocketwiseWidgets(context: Context) {
    runCatching {
        PocketwiseWidget().updateAll(context.applicationContext)
    }
}

class PocketwiseWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, WIDE_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = loadWidgetData(context)
        provideContent {
            GlanceTheme {
                WidgetContent(data)
            }
        }
    }
}

class PocketwiseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PocketwiseWidget()
}

@Composable
private fun WidgetContent(data: WidgetData) {
    val size = LocalSize.current
    val isWide = size.width >= 250.dp
    val overBudget = data.hasBudget && data.budgetFraction > 1f
    val heroColor = if (overBudget) WidgetColors.negative else WidgetColors.ink
    val barColor = if (overBudget) WidgetColors.negative else WidgetColors.primary

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(WidgetColors.surface)
            .cornerRadius(26.dp)
            .clickable(actionStartActivity<MainActivity>())
            .padding(if (isWide) 20.dp else 16.dp)
    ) {
        if (isWide) {
            WideWidgetBody(
                data = data,
                heroColor = heroColor,
                barColor = barColor,
                overBudget = overBudget
            )
        } else {
            CompactWidgetBody(
                data = data,
                heroColor = heroColor,
                barColor = barColor,
                overBudget = overBudget
            )
        }
    }
}

@Composable
private fun CompactWidgetBody(
    data: WidgetData,
    heroColor: ColorProvider,
    barColor: ColorProvider,
    overBudget: Boolean
) {
    Column(modifier = GlanceModifier.fillMaxSize()) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LEFT TO SPEND",
                style = TextStyle(
                    color = WidgetColors.muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(GlanceModifier.width(6.dp))
            QuickAddButton()
        }

        Spacer(GlanceModifier.height(6.dp))

        Text(
            text = data.leftToSpend,
            style = TextStyle(
                color = heroColor,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )

        Spacer(GlanceModifier.height(2.dp))

        Text(
            text = data.perDay,
            style = TextStyle(
                color = if (overBudget) WidgetColors.negative else WidgetColors.muted,
                fontSize = 12.sp
            ),
            maxLines = 1
        )

        Spacer(GlanceModifier.height(10.dp))

        LinearProgressIndicator(
            progress = data.budgetFraction.coerceIn(0f, 1f),
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(6.dp),
            color = barColor,
            backgroundColor = WidgetColors.track
        )

        Spacer(GlanceModifier.defaultWeight())

        Text(
            text = data.balance,
            style = TextStyle(
                color = WidgetColors.muted,
                fontSize = 12.sp
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun WideWidgetBody(
    data: WidgetData,
    heroColor: ColorProvider,
    barColor: ColorProvider,
    overBudget: Boolean
) {
    Column(modifier = GlanceModifier.fillMaxSize()) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "LEFT TO SPEND",
                    style = TextStyle(
                        color = WidgetColors.muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(GlanceModifier.height(4.dp))
                Text(
                    text = data.leftToSpend,
                    style = TextStyle(
                        color = heroColor,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(GlanceModifier.height(2.dp))
                Text(
                    text = data.perDay,
                    style = TextStyle(
                        color = if (overBudget) WidgetColors.negative else WidgetColors.muted,
                        fontSize = 13.sp
                    ),
                    maxLines = 1
                )
            }
            Spacer(GlanceModifier.width(12.dp))
            QuickAddButton()
        }

        Spacer(GlanceModifier.height(12.dp))

        LinearProgressIndicator(
            progress = data.budgetFraction.coerceIn(0f, 1f),
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(8.dp),
            color = barColor,
            backgroundColor = WidgetColors.track
        )

        Spacer(GlanceModifier.defaultWeight())

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = data.balance,
                style = TextStyle(
                    color = WidgetColors.ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight()
            )
            Spacer(GlanceModifier.width(8.dp))
            Text(
                text = data.budgetSummary,
                style = TextStyle(
                    color = WidgetColors.muted,
                    fontSize = 12.sp
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickAddButton() {
    val context = LocalContext.current
    val intent = Intent(context, MainActivity::class.java).apply {
        action = MainActivity.ACTION_OPEN_ADD_EXPENSE
        putExtra(MainActivity.EXTRA_OPEN_ADD_EXPENSE, true)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
    }
    Box(
        modifier = GlanceModifier
            .size(40.dp)
            .background(WidgetColors.primary)
            .cornerRadius(20.dp)
            .clickable(actionStartActivity(intent)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_add_rounded),
            contentDescription = "Add an expense",
            modifier = GlanceModifier.size(22.dp),
            colorFilter = ColorFilter.tint(WidgetColors.onPrimary)
        )
    }
}
