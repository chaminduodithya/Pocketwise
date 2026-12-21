package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.FinanceTrackerApp
import com.example.ui.viewmodel.FinanceViewModel

class MainActivity : ComponentActivity() {

    private val openAddExpenseTrigger = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            handleLaunchIntent(intent)
        }
        setContent {
            val financeViewModel: FinanceViewModel = viewModel()
            FinanceTrackerApp(
                viewModel = financeViewModel,
                openAddExpenseTrigger = openAddExpenseTrigger.intValue,
                onAddExpenseTriggerHandled = { openAddExpenseTrigger.intValue = 0 }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        val shouldOpenAdd = intent?.getBooleanExtra(EXTRA_OPEN_ADD_EXPENSE, false) == true ||
            intent?.action == ACTION_OPEN_ADD_EXPENSE
        if (shouldOpenAdd) {
            openAddExpenseTrigger.intValue += 1
            intent?.removeExtra(EXTRA_OPEN_ADD_EXPENSE)
        }
    }

    companion object {
        const val EXTRA_OPEN_ADD_EXPENSE = "open_add_expense"
        const val ACTION_OPEN_ADD_EXPENSE = "com.example.action.OPEN_ADD_EXPENSE"
    }
}
