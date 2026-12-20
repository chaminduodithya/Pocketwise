package com.example.service

import android.app.Notification
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.example.data.local.AppDatabase
import com.example.data.local.TransactionEntity
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.FinanceRepository
import com.example.util.BankNotificationParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class BankNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBarNotification = sbn ?: return
        val sourcePackage = statusBarNotification.packageName ?: return

        // Ignore our own notifications, ongoing banners, and group summary cards
        if (sourcePackage == packageName) return
        val notification = statusBarNotification.notification ?: return
        if (statusBarNotification.isOngoing) return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val (title, text) = extractContent(notification)
        if (title.isBlank() && text.isBlank()) return
        val timestamp = statusBarNotification.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()

        serviceScope.launch {
            runCatching {
                val prefsRepo = UserPreferencesRepository(applicationContext)
                val prefs = prefsRepo.getPrefsOnce()
                if (!prefs.autoCaptureEnabled) return@launch

                val db = AppDatabase.getInstance(applicationContext)
                val dao = db.financeDao()
                val categoryNames = dao.getAllCategoriesOnce().map { it.name }

                val parsed = BankNotificationParser.parse(
                    packageName = sourcePackage,
                    notificationTitle = title,
                    notificationText = text,
                    timestamp = timestamp,
                    availableCategories = categoryNames.ifEmpty {
                        listOf("Food", "Salary", "Transport", "Bills", "Shopping", "Health", "Entertainment", "Other")
                    },
                    allowSms = prefs.autoCaptureSms,
                    allowBanks = prefs.autoCaptureBanks,
                    allowWallets = prefs.autoCaptureWallets
                ) ?: return@launch

                // Prevent duplicate logging when both SMS and bank push alerts arrive together
                val alreadyLogged = dao.countMatchingRecentTransactions(
                    amount = parsed.amount,
                    type = parsed.type,
                    timestamp = parsed.timestamp
                ) > 0
                if (alreadyLogged) return@launch

                if (prefs.autoCaptureAutoSave) {
                    val repo = FinanceRepository(dao, prefsRepo, applicationContext)
                    repo.saveTransaction(
                        TransactionEntity(
                            title = parsed.title,
                            amount = parsed.amount,
                            type = parsed.type,
                            categoryName = parsed.suggestedCategory,
                            paymentMethod = parsed.paymentMethod,
                            timestamp = parsed.timestamp,
                            notes = "Auto-captured from ${parsed.sourceLabel}"
                        )
                    )
                } else {
                    dao.insertCapturedTransaction(parsed.toEntity())
                }
            }
        }
    }

    private fun extractContent(notification: Notification): Pair<String, String> {
        val extras = notification.extras ?: return "" to ""
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val normalText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()

        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim() }
            ?.filter { it.isNotEmpty() }
            ?.joinToString(" ")
            .orEmpty()

        val body = when {
            bigText.isNotEmpty() -> bigText
            normalText.isNotEmpty() -> normalText
            else -> textLines
        }
        return title to body
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        fun isNotificationAccessEnabled(context: Context): Boolean {
            return runCatching {
                NotificationManagerCompat.getEnabledListenerPackages(context)
                    .contains(context.packageName)
            }.getOrDefault(false)
        }
    }
}
