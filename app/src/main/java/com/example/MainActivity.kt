package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.AppDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserPrefs
import com.example.data.remote.CloudSyncCoordinator
import com.example.data.remote.FirestoreSyncRepository
import com.example.data.repository.FinanceRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.clearLocalDataAndSignOut
import com.example.ui.navigation.FinanceTrackerApp
import com.example.ui.theme.FinanceTrackerTheme
import com.example.ui.viewmodel.FinanceViewModel
import com.example.widget.refreshPocketwiseWidgets
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {

    private val openAddExpenseTrigger = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            handleLaunchIntent(intent)
        }
        val app = application
        val prefsRepo = UserPreferencesRepository(app)
        setContent {
            val auth = remember { Firebase.auth }
            var currentUser by remember { mutableStateOf(auth.currentUser) }
            val scope = rememberCoroutineScope()
            val credentialManager = remember { CredentialManager.create(this@MainActivity) }
            val rootPrefs by prefsRepo.userPrefs.collectAsStateWithLifecycle(initialValue = UserPrefs())

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(auth, lifecycleOwner) {
                val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                    currentUser = firebaseAuth.currentUser
                }
                val lifecycleObserver = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        currentUser = auth.currentUser
                    }
                }
                auth.addAuthStateListener(listener)
                lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
                onDispose {
                    auth.removeAuthStateListener(listener)
                    lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
                }
            }

            val user = currentUser
            if (user == null) {
                FinanceTrackerTheme(themeMode = rootPrefs.themeMode) {
                    AuthScreen(
                        onAuthSuccess = {
                            currentUser = auth.currentUser
                        }
                    )
                }
            } else {
                key(user.uid) {
                    val factory = remember(user.uid) {
                        viewModelFactory {
                            initializer {
                                val db = AppDatabase.getInstance(app)
                                val firestore = FirebaseFirestore.getInstance(
                                    app.getString(R.string.firestore_database_id)
                                )
                                val remoteRepo = FirestoreSyncRepository(firestore)
                                val syncCoordinator = CloudSyncCoordinator(
                                    dao = db.financeDao(),
                                    prefsRepo = prefsRepo,
                                    remote = remoteRepo,
                                    currentUserEmailProvider = { auth.currentUser?.email.orEmpty() },
                                    onLocalDataChanged = { refreshPocketwiseWidgets(app) }
                                )
                                val repository = FinanceRepository(
                                    dao = db.financeDao(),
                                    prefsRepo = prefsRepo,
                                    appContext = app,
                                    syncCoordinator = syncCoordinator
                                )
                                FinanceViewModel(
                                    repository = repository,
                                    currentUserId = user.uid,
                                    userEmail = user.email.orEmpty()
                                )
                            }
                        }
                    }
                    val financeViewModel: FinanceViewModel = viewModel(
                        key = user.uid,
                        factory = factory
                    )
                    FinanceTrackerApp(
                        viewModel = financeViewModel,
                        openAddExpenseTrigger = openAddExpenseTrigger.intValue,
                        onAddExpenseTriggerHandled = { openAddExpenseTrigger.intValue = 0 },
                        onSignOutClick = {
                            clearLocalDataAndSignOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                clearLocalData = {
                                    val dao = AppDatabase.getInstance(app).financeDao()
                                    dao.clearTransactions()
                                    dao.clearGoals()
                                    dao.clearInstallments()
                                    dao.clearCapturedTransactions()
                                    dao.clearCategories()
                                    prefsRepo.resetLocalProfile()
                                    refreshPocketwiseWidgets(app)
                                }
                            )
                        }
                    )
                }
            }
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
            intent.removeExtra(EXTRA_OPEN_ADD_EXPENSE)
        }
    }

    companion object {
        const val EXTRA_OPEN_ADD_EXPENSE = "open_add_expense"
        const val ACTION_OPEN_ADD_EXPENSE = "com.example.action.OPEN_ADD_EXPENSE"
    }
}
