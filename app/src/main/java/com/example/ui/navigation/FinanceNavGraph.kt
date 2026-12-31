package com.example.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.TransactionType
import com.example.ui.components.EditProfileDialog
import com.example.ui.components.FinanceBottomBar
import com.example.ui.components.FinanceStackTopBar
import com.example.ui.components.FinanceTabTopBar
import com.example.ui.components.SetBalanceDialog
import com.example.ui.components.SetSalaryBudgetDialog
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AddTransactionScreen
import com.example.ui.screens.AutoCaptureScreen
import com.example.ui.screens.CreateGoalScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.ManageCategoriesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AddExpenseBar
import com.example.ui.theme.FinanceTrackerTheme
import com.example.ui.theme.PocketTheme
import com.example.ui.viewmodel.FinanceViewModel
import com.example.util.DateFormatters
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val ACTIVITY = "activity"
    const val GOALS = "goals"
    const val INSIGHTS = "insights"
    const val ADD_TRANSACTION = "add_transaction"
    const val CREATE_GOAL = "create_goal"
    const val SETTINGS = "settings"
    const val AUTO_CAPTURE = "auto_capture"
    const val MANAGE_CATEGORIES = "manage_categories"
    const val ACCOUNT = "account"
}

@Composable
fun FinanceTrackerApp(
    viewModel: FinanceViewModel,
    openAddExpenseTrigger: Int = 0,
    onAddExpenseTriggerHandled: () -> Unit = {},
    onSignOutClick: () -> Unit = {}
) {
    val userPrefs by viewModel.userPrefs.collectAsStateWithLifecycle()
    val homeState by viewModel.homeUiState.collectAsStateWithLifecycle()
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()
    val goals by viewModel.allGoals.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    val capturedItems by viewModel.capturedTransactions.collectAsStateWithLifecycle()
    val activityFilter by viewModel.activityFilter.collectAsStateWithLifecycle()
    val insightsState by viewModel.insightsUiState.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.HOME

    LaunchedEffect(openAddExpenseTrigger) {
        if (openAddExpenseTrigger > 0) {
            navController.navigate("${Routes.ADD_TRANSACTION}?txId=-1&defaultType=EXPENSE") {
                launchSingleTop = true
            }
            onAddExpenseTriggerHandled()
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showSetBalanceDialog by remember { mutableStateOf(false) }
    var showSalaryBudgetDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }

    val tabRoutes = setOf(Routes.HOME, Routes.ACTIVITY, Routes.GOALS, Routes.INSIGHTS, Routes.SETTINGS)
    val isTabRoute = currentRoute in tabRoutes

    fun showToast(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    FinanceTrackerTheme(themeMode = userPrefs.themeMode) {
        val colors = PocketTheme.colors
        val currentMonthName = remember { DateFormatters.formatCurrentMonthName() }

        Scaffold(
            containerColor = colors.bg,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                when {
                    isTabRoute -> {
                        val (title, subtitle) = when (currentRoute) {
                            Routes.HOME -> currentMonthName to "everything about your money this month"
                            Routes.ACTIVITY -> "Activity" to "every transaction, searchable and grouped"
                            Routes.GOALS -> "Goals" to "things you are saving up for"
                            Routes.INSIGHTS -> "Insights" to "monthly trends and 50/30/20 split"
                            Routes.SETTINGS -> "Settings" to "preferences, cloud sync and backup"
                            else -> currentMonthName to "everything about your money this month"
                        }
                        FinanceTabTopBar(
                            title = title,
                            subtitle = subtitle,
                            userName = userPrefs.userName,
                            showProfileAvatar = currentRoute == Routes.HOME,
                            onProfileClick = { navController.navigate(Routes.ACCOUNT) }
                        )
                    }
                    currentRoute.startsWith(Routes.ADD_TRANSACTION) -> {
                        val txId = navBackStackEntry?.arguments?.getLong("txId") ?: -1L
                        val existingTx = transactions.firstOrNull { it.id == txId }
                        val barTitle = if (existingTx != null) "Edit entry" else "Add entry"
                        FinanceStackTopBar(
                            title = barTitle,
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    currentRoute.startsWith(Routes.CREATE_GOAL) -> {
                        val goalId = navBackStackEntry?.arguments?.getLong("goalId") ?: -1L
                        FinanceStackTopBar(
                            title = if (goalId > 0) "Edit goal" else "New goal",
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    currentRoute == Routes.AUTO_CAPTURE -> {
                        FinanceStackTopBar(
                            title = "Auto-capture",
                            subtitle = "on-device bank alert reader",
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    currentRoute == Routes.MANAGE_CATEGORIES -> {
                        FinanceStackTopBar(
                            title = "Categories",
                            subtitle = "assign each to needs, wants or savings",
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                    currentRoute == Routes.ACCOUNT -> {
                        FinanceStackTopBar(
                            title = "Account",
                            subtitle = "profile, sign-in methods & security",
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                }
            },
            bottomBar = {
                if (isTabRoute) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (currentRoute != Routes.SETTINGS) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 600.dp)
                                    .padding(horizontal = 20.dp, vertical = 10.dp)
                            ) {
                                if (currentRoute == Routes.GOALS) {
                                    AddExpenseBar(
                                        placeholder = "Add a savings goal…",
                                        actionContentDescription = "Create goal",
                                        onClick = {
                                            navController.navigate("${Routes.CREATE_GOAL}?goalId=-1")
                                        },
                                        modifier = Modifier.testTag("main_fab")
                                    )
                                } else {
                                    AddExpenseBar(
                                        placeholder = "Add an expense…",
                                        actionContentDescription = "Add transaction",
                                        onClick = {
                                            navController.navigate("${Routes.ADD_TRANSACTION}?txId=-1&defaultType=EXPENSE")
                                        },
                                        modifier = Modifier.testTag("main_fab")
                                    )
                                }
                            }
                        }
                        FinanceBottomBar(
                            currentRoute = currentRoute,
                            onNavigate = { route -> navigateToTab(route) }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    enterTransition = {
                        fadeIn(animationSpec = tween(240)) +
                            slideInHorizontally(animationSpec = tween(240)) { it / 24 }
                    },
                    exitTransition = { fadeOut(animationSpec = tween(180)) },
                    popEnterTransition = { fadeIn(animationSpec = tween(220)) },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(180)) +
                            slideOutHorizontally(animationSpec = tween(180)) { it / 24 }
                    }
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            state = homeState,
                            categories = categories,
                            onSetBalanceClick = { showSetBalanceDialog = true },
                            onViewAllGoalsClick = { navigateToTab(Routes.GOALS) },
                            onSeeAllActivityClick = { navigateToTab(Routes.ACTIVITY) },
                            onTransactionClick = { txId ->
                                navController.navigate("${Routes.ADD_TRANSACTION}?txId=$txId&defaultType=EXPENSE")
                            },
                            onInsightClick = { navigateToTab(Routes.INSIGHTS) },
                            onPendingAlertsClick = { navController.navigate(Routes.AUTO_CAPTURE) },
                            onMarkInstallmentPaid = { installment ->
                                viewModel.markInstallmentPaid(installment) {
                                    showToast("${installment.provider} ${installment.installmentNumber}/${installment.totalInstallments} marked paid")
                                }
                            },
                            onDeleteInstallment = { installment ->
                                viewModel.deleteInstallment(installment) {
                                    showToast("Installment reminder removed")
                                }
                            }
                        )
                    }

                    composable(Routes.ACTIVITY) {
                        val availableMonths = remember(transactions) {
                            viewModel.availableMonthKeys(transactions)
                        }
                        ActivityScreen(
                            allTransactions = transactions,
                            categories = categories,
                            filterState = activityFilter,
                            availableMonths = availableMonths,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onMonthSelect = viewModel::updateActivityMonth,
                            onTypeFilterSelect = viewModel::updateActivityTypeFilter,
                            onCategoryFilterSelect = viewModel::updateActivityCategoryFilter,
                            onResetFilters = viewModel::resetActivityFilters,
                            onTransactionClick = { txId ->
                                navController.navigate("${Routes.ADD_TRANSACTION}?txId=$txId&defaultType=EXPENSE")
                            },
                            onDeleteTransaction = { tx ->
                                viewModel.deleteTransaction(tx)
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    val res = snackbarHostState.showSnackbar(
                                        message = "Deleted \"${tx.title}\"",
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (res == SnackbarResult.ActionPerformed) {
                                        viewModel.restoreDeletedTransaction(tx)
                                    }
                                }
                            },
                            pendingCapturedCount = capturedItems.size,
                            onPendingAlertsClick = { navController.navigate(Routes.AUTO_CAPTURE) }
                        )
                    }

                    composable(Routes.GOALS) {
                        GoalsScreen(
                            goals = goals,
                            bankBalance = userPrefs.bankBalance,
                            onEditGoal = { goalId ->
                                navController.navigate("${Routes.CREATE_GOAL}?goalId=$goalId")
                            },
                            onDeleteGoal = { goal ->
                                viewModel.deleteGoal(goal.id)
                                showToast("Removed \"${goal.name}\"")
                            },
                            onAllocateGoal = viewModel::allocateToGoal,
                            onMarkBought = viewModel::markGoalBought,
                            onShowMessage = ::showToast
                        )
                    }

                    composable(Routes.INSIGHTS) {
                        InsightsScreen(
                            state = insightsState,
                            onStepMonth = viewModel::stepInsightsMonth,
                            onSelectMonth = viewModel::selectInsightsMonth,
                            onEditSalaryClick = { showSalaryBudgetDialog = true },
                            onManageCategoriesClick = { navController.navigate(Routes.MANAGE_CATEGORIES) },
                            onWritePdfReport = viewModel::writeInsightsPdf,
                            onShowMessage = ::showToast
                        )
                    }

                    composable(
                        route = "${Routes.ADD_TRANSACTION}?txId={txId}&defaultType={defaultType}&capturedId={capturedId}",
                        arguments = listOf(
                            navArgument("txId") {
                                type = NavType.LongType
                                defaultValue = -1L
                            },
                            navArgument("defaultType") {
                                type = NavType.StringType
                                defaultValue = TransactionType.EXPENSE.name
                            },
                            navArgument("capturedId") {
                                type = NavType.LongType
                                defaultValue = -1L
                            }
                        )
                    ) { entry ->
                        val txId = entry.arguments?.getLong("txId") ?: -1L
                        val capturedId = entry.arguments?.getLong("capturedId") ?: -1L
                        val typeArg = entry.arguments?.getString("defaultType") ?: TransactionType.EXPENSE.name
                        val defaultType = runCatching { TransactionType.valueOf(typeArg) }
                            .getOrDefault(TransactionType.EXPENSE)
                        val existing = transactions.firstOrNull { it.id == txId }
                        val prefilledCaptured = capturedItems.firstOrNull { it.id == capturedId }

                        AddTransactionScreen(
                            existingTransaction = existing,
                            initialType = defaultType,
                            bankName = userPrefs.bankName,
                            categories = categories,
                            txId = txId,
                            prefilledCaptured = prefilledCaptured,
                            onSave = { entity ->
                                viewModel.saveTransaction(entity) {
                                    if (capturedId > 0L) {
                                        viewModel.dismissCaptured(capturedId)
                                    }
                                    navController.popBackStack()
                                    showToast(
                                        when {
                                            existing != null -> "Transaction updated"
                                            capturedId > 0L -> "Captured alert approved & saved"
                                            else -> "Transaction saved"
                                        }
                                    )
                                }
                            },
                            onSaveBnpl = { title, baseAmount, feeAmount, categoryName, provider, timestamp, receiptImageUri, notes ->
                                viewModel.saveBnplPurchase(
                                    title = title,
                                    baseAmount = baseAmount,
                                    feeAmount = feeAmount,
                                    categoryName = categoryName,
                                    provider = provider,
                                    timestamp = timestamp,
                                    receiptImageUri = receiptImageUri,
                                    notes = notes
                                ) {
                                    if (capturedId > 0L) {
                                        viewModel.dismissCaptured(capturedId)
                                    }
                                    navController.popBackStack()
                                    showToast("Split into 3 $provider installments")
                                }
                            },
                            onDelete = { entity ->
                                viewModel.deleteTransaction(entity)
                                navController.popBackStack()
                                showToast("Transaction deleted")
                            },
                            onCancel = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = "${Routes.CREATE_GOAL}?goalId={goalId}",
                        arguments = listOf(
                            navArgument("goalId") {
                                type = NavType.LongType
                                defaultValue = -1L
                            }
                        )
                    ) { entry ->
                        val goalId = entry.arguments?.getLong("goalId") ?: -1L
                        val existing = goals.firstOrNull { it.id == goalId }

                        CreateGoalScreen(
                            existingGoal = existing,
                            bankBalance = userPrefs.bankBalance,
                            goalId = goalId,
                            onSave = { entity ->
                                viewModel.saveGoal(entity) {
                                    navController.popBackStack()
                                    showToast(if (existing != null) "Goal updated!" else "Goal locked in!")
                                }
                            },
                            onDiscard = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            userPrefs = userPrefs,
                            categories = categories,
                            pendingCapturedCount = capturedItems.size,
                            onEditBalanceClick = { showSetBalanceDialog = true },
                            onEditSalaryBudgetClick = { showSalaryBudgetDialog = true },
                            onAutoCaptureClick = { navController.navigate(Routes.AUTO_CAPTURE) },
                            onManageCategoriesClick = { navController.navigate(Routes.MANAGE_CATEGORIES) },
                            onThemeSelect = { mode ->
                                viewModel.setThemeMode(mode)
                                showToast("Theme set to ${mode.name.lowercase().replaceFirstChar { it.uppercase() }}")
                            },
                            onGenerateCsv = viewModel::generateCsvContent,
                            onGenerateBackupJson = viewModel::generateBackupJson,
                            onRestoreBackupJson = viewModel::restoreFromBackupJson,
                            onShowMessage = ::showToast,
                            userEmail = viewModel.userEmail,
                            syncState = syncState,
                            onSyncNowClick = {
                                viewModel.syncNow { result ->
                                    result.fold(
                                        onSuccess = { showToast("Cloud sync complete") },
                                        onFailure = { err ->
                                            showToast(err.localizedMessage ?: "Cloud sync failed")
                                        }
                                    )
                                }
                            },
                            onAccountClick = { navController.navigate(Routes.ACCOUNT) },
                            onSignOutClick = onSignOutClick
                        )
                    }

                    composable(Routes.AUTO_CAPTURE) {
                        AutoCaptureScreen(
                            userPrefs = userPrefs,
                            capturedItems = capturedItems,
                            onToggleEnabled = { enabled ->
                                viewModel.setAutoCaptureEnabled(enabled)
                                showToast(
                                    if (enabled) "Bank Auto-Capture enabled"
                                    else "Bank Auto-Capture paused"
                                )
                            },
                            onToggleAutoSave = { autoSave ->
                                viewModel.setAutoCaptureAutoSave(autoSave)
                                showToast(
                                    if (autoSave) "Alerts will save directly to ledger"
                                    else "Alerts will wait in Review Queue"
                                )
                            },
                            onUpdateSources = viewModel::setAutoCaptureSources,
                            onApprove = { item ->
                                viewModel.approveCaptured(item)
                                showToast("Added \"${item.title}\" to transactions")
                            },
                            onApproveAll = {
                                val count = capturedItems.size
                                viewModel.approveAllCaptured(capturedItems)
                                showToast("Approved $count captured alert${if (count == 1) "" else "s"}")
                            },
                            onEditCaptured = { item ->
                                navController.navigate(
                                    "${Routes.ADD_TRANSACTION}?txId=-1&defaultType=${item.type.name}&capturedId=${item.id}"
                                )
                            },
                            onDismiss = { id ->
                                viewModel.dismissCaptured(id)
                                showToast("Alert dismissed")
                            },
                            onTestAndQueue = viewModel::testAndQueueAlert,
                            onShowMessage = ::showToast
                        )
                    }

                    composable(Routes.MANAGE_CATEGORIES) {
                        ManageCategoriesScreen(
                            categories = categories,
                            onAddCategory = { name, iconKey, colorHex, bucket ->
                                viewModel.addCategory(name, iconKey, colorHex, bucket)
                                showToast("Added category \"$name\"")
                            },
                            onUpdateCategoryBucket = { id, bucket ->
                                viewModel.updateCategoryBucket(id, bucket)
                                showToast("Assigned to ${bucket.shortLabel} (${bucket.targetPercent}%)")
                            },
                            onDeleteCategory = { id ->
                                viewModel.deleteCategory(id)
                                showToast("Category removed")
                            }
                        )
                    }

                    composable(Routes.ACCOUNT) {
                        AccountScreen(
                            userPrefs = userPrefs,
                            onEditProfileClick = { showProfileDialog = true },
                            onSignOutClick = onSignOutClick,
                            onDeleteCloudAndLocalData = viewModel::deleteAllUserCloudAndLocalData,
                            onAccountDeleted = onSignOutClick,
                            onShowMessage = ::showToast
                        )
                    }
                }
            }
        }

        if (showSetBalanceDialog) {
            SetBalanceDialog(
                currentBalance = userPrefs.bankBalance,
                currentBankName = userPrefs.bankName,
                onDismiss = { showSetBalanceDialog = false },
                onSave = { newBalance, newBank ->
                    viewModel.setBankBalance(newBalance, newBank)
                    showSetBalanceDialog = false
                    showToast("Bank balance updated")
                }
            )
        }

        if (showSalaryBudgetDialog) {
            SetSalaryBudgetDialog(
                currentSalaryBudget = userPrefs.monthlySalaryBudget,
                onDismiss = { showSalaryBudgetDialog = false },
                onSave = { newSalary ->
                    viewModel.setMonthlySalaryBudget(newSalary)
                    showSalaryBudgetDialog = false
                    showToast(
                        if (newSalary > 0.0) "Monthly salary rule updated"
                        else "50/30/20 rule set to follow monthly income"
                    )
                }
            )
        }

        if (showProfileDialog) {
            EditProfileDialog(
                currentName = userPrefs.userName,
                currentBank = userPrefs.bankName,
                onDismiss = { showProfileDialog = false },
                onSave = { newName, newBank ->
                    viewModel.setUserProfile(newName, newBank)
                    showProfileDialog = false
                    showToast("Profile updated")
                }
            )
        }
    }
}
