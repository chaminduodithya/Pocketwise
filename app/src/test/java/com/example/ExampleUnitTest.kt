package com.example

import com.example.data.local.BudgetBucket
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.data.repository.FinanceRepository
import com.example.util.BankNotificationParser
import com.example.util.BnplCalculator
import com.example.util.BudgetRuleHelper
import com.example.util.DateFormatters
import com.example.util.ImageStorageHelper
import com.example.util.LkrFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExampleUnitTest {
    @Test
    fun `lkr formatter formats positive and negative currency accurately`() {
        assertEquals("LKR 142,500.00", LkrFormatter.format(142500.0))
        assertEquals("142,500.00", LkrFormatter.format(142500.0, showPrefix = false))
        assertEquals("+ LKR 85,000.00", LkrFormatter.formatSigned(85000.0, isIncome = true))
        assertEquals("– LKR 8,450.00", LkrFormatter.formatSigned(8450.0, isIncome = false))
        assertEquals("LKR 142.5k", LkrFormatter.formatCompactK(142500.0))
        assertEquals("LKR 185k", LkrFormatter.formatCompactK(185000.0))
    }

    @Test
    fun `date formatters compute month labels and days in month`() {
        assertEquals("October 2024", DateFormatters.formatMonthYear(2024, 9))
        assertEquals("Oct 2024", DateFormatters.formatShortMonthYear(2024, 9))
        assertEquals("Oct", DateFormatters.formatShortMonth(2024, 9))
        assertEquals(31, DateFormatters.daysInMonth(2024, 9))
        assertEquals(29, DateFormatters.daysInMonth(2024, 1))
        assertTrue(DateFormatters.formatDayGroupHeader(System.currentTimeMillis()).startsWith("Today"))
    }

    @Test
    fun `cash payments do not deduct from or alter bank balance`() {
        val cashExpense = TransactionEntity(
            title = "Street Food",
            amount = 750.0,
            type = TransactionType.EXPENSE,
            categoryName = "Food",
            paymentMethod = "Cash",
            timestamp = 1_700_000_000_000L
        )
        val cashIncome = cashExpense.copy(
            title = "Cash Gift",
            amount = 5000.0,
            type = TransactionType.INCOME,
            paymentMethod = "cash"
        )
        val cardExpense = cashExpense.copy(paymentMethod = "Debit Card")
        val bankIncome = cashIncome.copy(paymentMethod = "Bank Transfer")

        assertEquals(0.0, FinanceRepository.bankBalanceEffect(cashExpense), 0.001)
        assertEquals(0.0, FinanceRepository.bankBalanceEffect(cashIncome), 0.001)
        assertEquals(-750.0, FinanceRepository.bankBalanceEffect(cardExpense), 0.001)
        assertEquals(5000.0, FinanceRepository.bankBalanceEffect(bankIncome), 0.001)

        // Switching an expense from Debit Card to Cash refunds the bank balance (+750.0)
        val switchCardToCashDelta =
            FinanceRepository.bankBalanceEffect(cashExpense) - FinanceRepository.bankBalanceEffect(cardExpense)
        assertEquals(750.0, switchCardToCashDelta, 0.001)

        // Switching an expense from Cash to Debit Card deducts from bank balance (-750.0)
        val switchCashToCardDelta =
            FinanceRepository.bankBalanceEffect(cardExpense) - FinanceRepository.bankBalanceEffect(cashExpense)
        assertEquals(-750.0, switchCashToCardDelta, 0.001)
    }

    @Test
    fun `image storage helper validates directory ownership and extensions`() {
        val baseDir = File("/tmp/pocketwise_files")
        val goalDir = File(baseDir, ImageStorageHelper.GOAL_IMAGES_DIR)
        val validFile = File(goalDir, "goal_123.png")
        val outsideFile = File(baseDir, "other/evil.jpg")
        val traversalFile = File(goalDir, "../other/evil.jpg")

        assertTrue(ImageStorageHelper.isFileInsideDirectory(validFile, goalDir))
        assertFalse(ImageStorageHelper.isFileInsideDirectory(outsideFile, goalDir))
        assertFalse(ImageStorageHelper.isFileInsideDirectory(traversalFile, goalDir))

        assertEquals("png", ImageStorageHelper.resolveExtension(null, "image.PNG"))
        assertEquals("webp", ImageStorageHelper.resolveExtension(null, "photo.webp"))
        assertEquals("jpg", ImageStorageHelper.resolveExtension(null, "no_ext"))

        val tempFile = File.createTempFile("goal_test_", ".jpg")
        try {
            tempFile.writeBytes(byteArrayOf(1, 2, 3))
            val fileUriString = tempFile.toURI().toString()
            val model = ImageStorageHelper.toCoilModel(fileUriString)
            assertTrue(model is File)
            assertEquals(tempFile.canonicalPath, (model as File).canonicalPath)
            assertFalse(ImageStorageHelper.isLocalFileMissing(fileUriString))
        } finally {
            tempFile.delete()
        }
        assertTrue(ImageStorageHelper.isLocalFileMissing(tempFile.toURI().toString()))
        assertEquals("https://example.com/img.png", ImageStorageHelper.toCoilModel("https://example.com/img.png"))
        assertFalse(ImageStorageHelper.isLocalFileMissing("https://example.com/img.png"))
    }

    @Test
    fun `50 30 20 budget rule computes needs wants and savings accurately`() {
        val categories = listOf(
            CategoryEntity(id = 1, name = "Food", iconKey = "food", colorHex = 0xFF005048L, budgetBucket = BudgetBucket.NEEDS),
            CategoryEntity(id = 2, name = "Bills", iconKey = "bills", colorHex = 0xFFB91919L, budgetBucket = BudgetBucket.NEEDS),
            CategoryEntity(id = 3, name = "Shopping", iconKey = "shopping", colorHex = 0xFF016A60L, budgetBucket = BudgetBucket.WANTS),
            CategoryEntity(id = 4, name = "Emergency Fund", iconKey = "other", colorHex = 0xFF076D2EL, budgetBucket = BudgetBucket.SAVINGS)
        )
        val txs = listOf(
            TransactionEntity(title = "Salary", amount = 100_000.0, type = TransactionType.INCOME, categoryName = "Salary", paymentMethod = "Bank Transfer", timestamp = 1_700_000_000_000L),
            TransactionEntity(title = "Groceries", amount = 30_000.0, type = TransactionType.EXPENSE, categoryName = "Food", paymentMethod = "Debit Card", timestamp = 1_700_000_100_000L),
            TransactionEntity(title = "Electricity", amount = 15_000.0, type = TransactionType.EXPENSE, categoryName = "Bills", paymentMethod = "Bank Transfer", timestamp = 1_700_000_200_000L),
            TransactionEntity(title = "Sneakers", amount = 35_000.0, type = TransactionType.EXPENSE, categoryName = "Shopping", paymentMethod = "Debit Card", timestamp = 1_700_000_300_000L),
            TransactionEntity(title = "FD Transfer", amount = 10_000.0, type = TransactionType.EXPENSE, categoryName = "Emergency Fund", paymentMethod = "Bank Transfer", timestamp = 1_700_000_400_000L)
        )

        val summary = BudgetRuleHelper.calculate(txs, categories, customSalaryBudget = 0.0)
        assertTrue(summary.hasSalaryBase)
        assertFalse(summary.isCustomSalary)
        assertEquals(100_000.0, summary.salaryBase, 0.001)

        // Needs: 45,000 / 50,000 (45% <= 50% -> on track)
        assertEquals(45_000.0, summary.needs.actualAmount, 0.001)
        assertEquals(50_000.0, summary.needs.targetAmount, 0.001)
        assertEquals(5_000.0, summary.needs.remainingOrDelta, 0.001)
        assertTrue(summary.needs.isOnTrack)

        // Wants: 35,000 / 30,000 (35% > 30% -> over budget by 5,000)
        assertEquals(35_000.0, summary.wants.actualAmount, 0.001)
        assertEquals(30_000.0, summary.wants.targetAmount, 0.001)
        assertEquals(-5_000.0, summary.wants.remainingOrDelta, 0.001)
        assertFalse(summary.wants.isOnTrack)

        // Savings: 100k - 45k - 35k = 20k (10k explicit transfer + 10k remaining = 20% -> on track!)
        assertEquals(20_000.0, summary.savings.actualAmount, 0.001)
        assertEquals(20_000.0, summary.savings.targetAmount, 0.001)
        assertTrue(summary.savings.isOnTrack)
        assertFalse(summary.isOverallOnTrack)

        // Fixed custom salary overrides monthly income
        val customSummary = BudgetRuleHelper.calculate(txs, categories, customSalaryBudget = 120_000.0)
        assertTrue(customSummary.isCustomSalary)
        assertEquals(120_000.0, customSummary.salaryBase, 0.001)
        assertEquals(60_000.0, customSummary.needs.targetAmount, 0.001)
    }

    @Test
    fun `bank notification parser captures valid Sri Lankan alerts and ignores OTPs`() {
        val now = 1_766_230_000_000L

        // Commercial Bank debit SMS with balance clause
        val comBank = BankNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            notificationTitle = "COMB ALERT",
            notificationText = "Your A/C 8001234567 has been debited with LKR 2,450.00 on 20/12/2026 at KEELLS SUPER COLOMBO 03. Avl Bal: LKR 140,050.00",
            timestamp = now
        )
        assertNotNull(comBank)
        assertEquals(2450.0, comBank!!.amount, 0.001)
        assertEquals(TransactionType.EXPENSE, comBank.type)
        assertEquals("Food", comBank.suggestedCategory)
        assertEquals("Commercial Bank", comBank.sourceLabel)
        assertTrue(comBank.title.contains("Keells", ignoreCase = true))

        // Sampath Bank card charge
        val sampath = BankNotificationParser.parse(
            packageName = "com.sampath.vishwa",
            notificationTitle = "Sampath Card Alert",
            notificationText = "Card ending 5544 charged LKR 3,490.00 at DIALOG BROADBAND on 20/12/2026. Avail Bal: LKR 95,000.00",
            timestamp = now
        )
        assertNotNull(sampath)
        assertEquals(3490.0, sampath!!.amount, 0.001)
        assertEquals("Bills", sampath.suggestedCategory)
        assertEquals("Debit Card", sampath.paymentMethod)

        // HNB salary credit
        val hnbSalary = BankNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            notificationTitle = "HNB Alert",
            notificationText = "HNB Alert: LKR 85,000.00 credited to AC ****4521 Salary from VIRTUSA SL. Avl Bal LKR 142,500.00",
            timestamp = now
        )
        assertNotNull(hnbSalary)
        assertEquals(85_000.0, hnbSalary!!.amount, 0.001)
        assertEquals(TransactionType.INCOME, hnbSalary.type)
        assertEquals("Salary", hnbSalary.suggestedCategory)

        // FriMi LANKAQR payment
        val frimi = BankNotificationParser.parse(
            packageName = "lk.ntb.frimi",
            notificationTitle = "FriMi",
            notificationText = "LKR 480.00 paid to Bus Fare via LANKAQR. Remaining balance: LKR 4,520.00",
            timestamp = now
        )
        assertNotNull(frimi)
        assertEquals(480.0, frimi!!.amount, 0.001)
        assertEquals("LANKAQR", frimi.paymentMethod)
        assertEquals("Transport", frimi.suggestedCategory)

        // OTP must be strictly ignored
        val otp = BankNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            notificationTitle = "COMB ALERT",
            notificationText = "OTP for Commercial Bank online transaction of LKR 12,000.00 is 482910. Do not share.",
            timestamp = now
        )
        assertNull(otp)

        // Declined alert must be ignored
        val declined = BankNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            notificationTitle = "Sampath Bank",
            notificationText = "Transaction declined at DARAZ for LKR 5,000.00 due to insufficient funds",
            timestamp = now
        )
        assertNull(declined)

        // Statement due reminder must be ignored
        val statement = BankNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            notificationTitle = "HNB Alert",
            notificationText = "Your monthly statement is ready. Total due LKR 24,000.00",
            timestamp = now
        )
        assertNull(statement)

        // Dedupe key matches within same 2-minute window
        val key1 = BankNotificationParser.computeDedupeKey(TransactionType.EXPENSE, 2450.0, "Keells Super", now)
        val key2 = BankNotificationParser.computeDedupeKey(TransactionType.EXPENSE, 2450.0, "Keells Super", now + 30_000L)
        assertEquals(key1, key2)

        // Source filter respected
        val smsBlocked = BankNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            notificationTitle = "COMB ALERT",
            notificationText = "Your A/C has been debited with LKR 1,200.00 at UBER RIDE. Avl Bal: LKR 10,000.00",
            timestamp = now,
            allowSms = false
        )
        assertNull(smsBlocked)
    }

    @Test
    fun `bnpl calculator splits into three exact installments with optional fee`() {
        val even = BnplCalculator.splitIntoThree(9000.0)
        assertEquals(3000.0, even.firstInstallment, 0.001)
        assertEquals(3000.0, even.secondInstallment, 0.001)
        assertEquals(3000.0, even.thirdInstallment, 0.001)
        assertEquals(9000.0, even.totalAmount, 0.001)

        val odd = BnplCalculator.splitIntoThree(1000.0)
        assertEquals(333.34, odd.firstInstallment, 0.001)
        assertEquals(333.33, odd.secondInstallment, 0.001)
        assertEquals(333.33, odd.thirdInstallment, 0.001)
        assertEquals(1000.0, odd.firstInstallment + odd.secondInstallment + odd.thirdInstallment, 0.001)

        val withFee = BnplCalculator.splitIntoThree(10000.0, feeAmount = 1000.0)
        assertEquals(11000.0, withFee.totalAmount, 0.001)
        assertEquals(1000.0, withFee.feeAmount, 0.001)
        assertEquals(3666.68, withFee.firstInstallment, 0.001)
        assertEquals(3666.66, withFee.secondInstallment, 0.001)
        assertEquals(3666.66, withFee.thirdInstallment, 0.001)

        assertTrue(BnplCalculator.isBnplMethod("Koko"))
        assertTrue(BnplCalculator.isBnplMethod("mintpay"))
        assertFalse(BnplCalculator.isBnplMethod("Debit Card"))

        val now = 1_766_230_000_000L
        assertEquals(0, BnplCalculator.daysUntilDue(now, now))
        assertEquals("Due today", BnplCalculator.formatDueLabel(now, now))
        assertEquals("Due tomorrow", BnplCalculator.formatDueLabel(BnplCalculator.dueDatePlusDays(now, 1), now))
        assertEquals("Due in 5 days", BnplCalculator.formatDueLabel(BnplCalculator.dueDatePlusDays(now, 5), now))
        assertEquals("Overdue by 2 days", BnplCalculator.formatDueLabel(BnplCalculator.dueDatePlusDays(now, -2), now))
    }

    @Test
    fun `bank notification parser detects Koko and Mintpay payments`() {
        val now = 1_766_230_000_000L

        val koko = BankNotificationParser.parse(
            packageName = "com.koko.pay",
            notificationTitle = "Koko",
            notificationText = "Your Koko installment of LKR 3,333.33 paid for ODEL COLOMBO.",
            timestamp = now
        )
        assertNotNull(koko)
        assertEquals(3333.33, koko!!.amount, 0.001)
        assertEquals("Koko", koko.paymentMethod)
        assertEquals(TransactionType.EXPENSE, koko.type)

        val mintpay = BankNotificationParser.parse(
            packageName = "com.google.android.apps.messaging",
            notificationTitle = "MINTPAY",
            notificationText = "LKR 2,500.00 paid to Mintpay installment for DARAZ order.",
            timestamp = now
        )
        assertNotNull(mintpay)
        assertEquals(2500.0, mintpay!!.amount, 0.001)
        assertEquals("Mintpay", mintpay.paymentMethod)
        assertEquals(TransactionType.EXPENSE, mintpay.type)
    }
}
