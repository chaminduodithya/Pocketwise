package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "finance_prefs")

data class UserPrefs(
    val bankBalance: Double = 0.0,
    val bankName: String = "",
    val userName: String = "",
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val lastUpdatedMillis: Long = 0L,
    val monthlySalaryBudget: Double = 0.0,
    val autoCaptureEnabled: Boolean = false,
    val autoCaptureAutoSave: Boolean = false,
    val autoCaptureSms: Boolean = true,
    val autoCaptureBanks: Boolean = true,
    val autoCaptureWallets: Boolean = true,
    val lastCloudSyncedMillis: Long = 0L,
    val mcpServerUrl: String = ""
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val BANK_BALANCE = doublePreferencesKey("bank_balance")
        val BANK_NAME = stringPreferencesKey("bank_name")
        val USER_NAME = stringPreferencesKey("user_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_UPDATED = longPreferencesKey("last_updated")
        val MONTHLY_SALARY_BUDGET = doublePreferencesKey("monthly_salary_budget")
        val AUTO_CAPTURE_ENABLED = booleanPreferencesKey("auto_capture_enabled")
        val AUTO_CAPTURE_AUTO_SAVE = booleanPreferencesKey("auto_capture_auto_save")
        val AUTO_CAPTURE_SMS = booleanPreferencesKey("auto_capture_sms")
        val AUTO_CAPTURE_BANKS = booleanPreferencesKey("auto_capture_banks")
        val AUTO_CAPTURE_WALLETS = booleanPreferencesKey("auto_capture_wallets")
        val LAST_CLOUD_SYNCED = longPreferencesKey("last_cloud_synced")
        val MCP_SERVER_URL = stringPreferencesKey("mcp_server_url")
    }

    val userPrefs: Flow<UserPrefs> = context.dataStore.data.map { prefs ->
        UserPrefs(
            bankBalance = prefs[Keys.BANK_BALANCE] ?: 0.0,
            bankName = prefs[Keys.BANK_NAME] ?: "",
            userName = prefs[Keys.USER_NAME] ?: "",
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name)
            }.getOrDefault(ThemeMode.LIGHT),
            lastUpdatedMillis = prefs[Keys.LAST_UPDATED] ?: 0L,
            monthlySalaryBudget = (prefs[Keys.MONTHLY_SALARY_BUDGET] ?: 0.0).coerceAtLeast(0.0),
            autoCaptureEnabled = prefs[Keys.AUTO_CAPTURE_ENABLED] ?: false,
            autoCaptureAutoSave = prefs[Keys.AUTO_CAPTURE_AUTO_SAVE] ?: false,
            autoCaptureSms = prefs[Keys.AUTO_CAPTURE_SMS] ?: true,
            autoCaptureBanks = prefs[Keys.AUTO_CAPTURE_BANKS] ?: true,
            autoCaptureWallets = prefs[Keys.AUTO_CAPTURE_WALLETS] ?: true,
            lastCloudSyncedMillis = prefs[Keys.LAST_CLOUD_SYNCED] ?: 0L,
            mcpServerUrl = prefs[Keys.MCP_SERVER_URL] ?: ""
        )
    }

    suspend fun getPrefsOnce(): UserPrefs = userPrefs.first()

    suspend fun setBankBalance(newBalance: Double, bankName: String? = null) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BANK_BALANCE] = newBalance
            if (!bankName.isNullOrBlank()) {
                prefs[Keys.BANK_NAME] = bankName.trim()
            }
            prefs[Keys.LAST_UPDATED] = System.currentTimeMillis()
        }
    }

    suspend fun adjustBankBalance(delta: Double) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.BANK_BALANCE] ?: 0.0
            prefs[Keys.BANK_BALANCE] = (current + delta).coerceAtLeast(0.0)
            prefs[Keys.LAST_UPDATED] = System.currentTimeMillis()
        }
    }

    suspend fun setUserProfile(userName: String, bankName: String) {
        context.dataStore.edit { prefs ->
            if (userName.isNotBlank()) prefs[Keys.USER_NAME] = userName.trim()
            if (bankName.isNotBlank()) prefs[Keys.BANK_NAME] = bankName.trim()
            prefs[Keys.LAST_UPDATED] = System.currentTimeMillis()
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setMonthlySalaryBudget(amount: Double) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MONTHLY_SALARY_BUDGET] = amount.coerceAtLeast(0.0)
            prefs[Keys.LAST_UPDATED] = System.currentTimeMillis()
        }
    }

    suspend fun setAutoCaptureEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_CAPTURE_ENABLED] = enabled
        }
    }

    suspend fun setAutoCaptureAutoSave(autoSave: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_CAPTURE_AUTO_SAVE] = autoSave
        }
    }

    suspend fun setAutoCaptureSources(sms: Boolean, banks: Boolean, wallets: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_CAPTURE_SMS] = sms
            prefs[Keys.AUTO_CAPTURE_BANKS] = banks
            prefs[Keys.AUTO_CAPTURE_WALLETS] = wallets
        }
    }

    suspend fun applyCloudProfile(
        userName: String,
        bankName: String,
        bankBalance: Double,
        monthlySalaryBudget: Double,
        updatedAtMillis: Long
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = userName.trim()
            prefs[Keys.BANK_NAME] = bankName.trim()
            prefs[Keys.BANK_BALANCE] = bankBalance.coerceAtLeast(0.0)
            prefs[Keys.MONTHLY_SALARY_BUDGET] = monthlySalaryBudget.coerceAtLeast(0.0)
            prefs[Keys.LAST_UPDATED] = updatedAtMillis
        }
    }

    suspend fun resetLocalProfile() {
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = ""
            prefs[Keys.BANK_NAME] = ""
            prefs[Keys.BANK_BALANCE] = 0.0
            prefs[Keys.MONTHLY_SALARY_BUDGET] = 0.0
            prefs[Keys.LAST_UPDATED] = 0L
            prefs[Keys.LAST_CLOUD_SYNCED] = 0L
        }
    }

    suspend fun setLastCloudSyncedMillis(millis: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_CLOUD_SYNCED] = millis
        }
    }

    suspend fun setMcpServerUrl(url: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MCP_SERVER_URL] = url.trim().trimEnd('/')
        }
    }
}
