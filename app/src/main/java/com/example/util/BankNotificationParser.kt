package com.example.util

import com.example.data.local.CapturedTransactionEntity
import com.example.data.local.TransactionType
import java.security.MessageDigest
import java.util.Locale

enum class NotificationSourceType {
    SMS,
    BANK_APP,
    WALLET,
    OTHER
}

data class ParsedBankAlert(
    val sourcePackage: String,
    val sourceLabel: String,
    val sourceType: NotificationSourceType,
    val title: String,
    val amount: Double,
    val type: TransactionType,
    val suggestedCategory: String,
    val paymentMethod: String,
    val rawText: String,
    val timestamp: Long,
    val dedupeKey: String
) {
    fun toEntity(): CapturedTransactionEntity = CapturedTransactionEntity(
        sourcePackage = sourcePackage,
        sourceLabel = sourceLabel,
        rawText = rawText.take(400),
        title = title,
        amount = amount,
        type = type,
        suggestedCategory = suggestedCategory,
        paymentMethod = paymentMethod,
        timestamp = timestamp,
        dedupeKey = dedupeKey
    )
}

object BankNotificationParser {

    private val smsPackages = setOf(
        "com.google.android.apps.messaging",
        "com.samsung.android.messaging",
        "com.android.mms",
        "com.miui.messaging",
        "com.oneplus.mms",
        "com.coloros.mms",
        "com.huawei.message",
        "com.sonyericsson.conversations",
        "com.textra"
    )

    private val bankPackageKeywords = listOf(
        "commercialbank" to "Commercial Bank",
        "combank" to "Commercial Bank",
        "sampath" to "Sampath Bank",
        "vishwa" to "Sampath Vishwa",
        "hnb" to "HNB",
        "hatton" to "HNB",
        "bankofceylon" to "BOC",
        "boc" to "BOC",
        "peoplesbank" to "People's Bank",
        "peopleswave" to "People's Bank",
        "nationstrust" to "NTB",
        "seylan" to "Seylan Bank",
        "dfcc" to "DFCC Bank",
        "ndb" to "NDB Bank",
        "panasia" to "Pan Asia Bank",
        "unionbank" to "Union Bank",
        "cargillsbank" to "Cargills Bank",
        "amana" to "Amana Bank",
        "hsbc" to "HSBC",
        "scb" to "Standard Chartered"
    )

    private val walletPackageKeywords = listOf(
        "frimi" to "FriMi",
        "genie" to "Dialog Genie",
        "ezcash" to "eZ Cash",
        "mcash" to "mCash",
        "helapay" to "HelaPay",
        "payhere" to "PayHere",
        "koko" to "Koko",
        "mintpay" to "Mintpay",
        "solo" to "HNB SOLO"
    )

    private val senderNameHints = listOf(
        "combank" to "Commercial Bank",
        "commercial bank" to "Commercial Bank",
        "comb alert" to "Commercial Bank",
        "comb " to "Commercial Bank",
        "sampath" to "Sampath Bank",
        "vishwa" to "Sampath Bank",
        "hnb" to "HNB",
        "boc" to "BOC",
        "bank of ceylon" to "BOC",
        "people's bank" to "People's Bank",
        "peoples bank" to "People's Bank",
        "ntb" to "NTB",
        "nations trust" to "NTB",
        "frimi" to "FriMi",
        "seylan" to "Seylan Bank",
        "dfcc" to "DFCC Bank",
        "ndb" to "NDB Bank",
        "pan asia" to "Pan Asia Bank",
        "genie" to "Dialog Genie",
        "ez cash" to "eZ Cash",
        "ezcash" to "eZ Cash",
        "mcash" to "mCash",
        "helapay" to "HelaPay",
        "koko" to "Koko",
        "mintpay" to "Mintpay",
        "lankaqr" to "LANKAQR"
    )

    private val ignoredKeywords = listOf(
        "otp",
        "one-time",
        "one time password",
        "verification code",
        "verify your",
        "login code",
        "passcode",
        "cvv",
        "secret code",
        "do not share",
        "declined",
        "unsuccessful",
        "failed",
        "insufficient",
        "statement is ready",
        "statement ready",
        "minimum payment due",
        "minimum due",
        "promo",
        "discount offer",
        "exclusive offer",
        "flash sale",
        "reminder:",
        "due soon",
        "password reset",
        "auth code"
    )

    private val expenseKeywords = listOf(
        "debited",
        "debit alert",
        "spent",
        "purchase",
        "purchased",
        "charged",
        "withdrawn",
        "withdrawal",
        "payment of",
        "payment to",
        "bill payment",
        "paid to",
        "you have paid",
        "paid ",
        "sent to",
        "transferred to",
        "transfer to",
        "qr payment",
        "deducted",
        "pos txn",
        "ecom txn",
        "atm"
    )

    private val incomeKeywords = listOf(
        "credited",
        "credit alert",
        "received from",
        "received ",
        "deposited",
        "deposit of",
        "salary",
        "refund",
        "reversal",
        "cashback",
        "inward",
        "transfer from",
        "transferred from"
    )

    private val balanceClauseRegex = Regex(
        pattern = """(?i)(?:avail(?:able)?|avl|curr(?:ent)?|rem(?:aining)?|closing|new|a/?c(?:ct)?\.?|account)?\s*bal(?:ance)?\s*[:\-]?\s*(?:lkr|rs\.?|slr)\s*[\d,]+(?:\.\d{1,2})?"""
    )

    private val amountRegex = Regex(
        pattern = """(?i)(?:lkr|rs\.?|slr)\s*([\d]{1,3}(?:,\d{3})*(?:\.\d{1,2})?|[\d]+(?:\.\d{1,2})?)"""
    )

    private val reverseAmountRegex = Regex(
        pattern = """(?i)([\d]{1,3}(?:,\d{3})*(?:\.\d{1,2})?|[\d]+(?:\.\d{1,2})?)\s*(?:lkr|rs\.?|slr)\b"""
    )

    private val merchantAtRegex = Regex(
        pattern = """(?i)\b(?:at|to|from|for|merchant[:\s]+)\s+([A-Za-z0-9&'.,\-/\s]{2,48}?)(?=\s+(?:on|using|via|avl|avail|bal|balance|ref|txn|card|a/?c|acc|dated)\b|[.\n;]|$)"""
    )

    fun classifySource(packageName: String): Pair<NotificationSourceType, String?> {
        val pkg = packageName.lowercase(Locale.US)
        if (pkg in smsPackages || pkg.contains(".messaging") || pkg.endsWith(".mms")) {
            return NotificationSourceType.SMS to null
        }
        walletPackageKeywords.firstOrNull { pkg.contains(it.first) }?.let { (_, label) ->
            return NotificationSourceType.WALLET to label
        }
        bankPackageKeywords.firstOrNull { pkg.contains(it.first) }?.let { (_, label) ->
            return NotificationSourceType.BANK_APP to label
        }
        return NotificationSourceType.OTHER to null
    }

    fun isSourceAllowed(
        sourceType: NotificationSourceType,
        allowSms: Boolean,
        allowBanks: Boolean,
        allowWallets: Boolean
    ): Boolean {
        return when (sourceType) {
            NotificationSourceType.SMS -> allowSms
            NotificationSourceType.BANK_APP -> allowBanks
            NotificationSourceType.WALLET -> allowWallets
            NotificationSourceType.OTHER -> allowBanks || allowWallets
        }
    }

    fun parse(
        packageName: String,
        notificationTitle: String?,
        notificationText: String?,
        timestamp: Long,
        availableCategories: List<String> = defaultCategoryNames,
        allowSms: Boolean = true,
        allowBanks: Boolean = true,
        allowWallets: Boolean = true
    ): ParsedBankAlert? {
        val combinedRaw = buildString {
            val t = notificationTitle?.trim().orEmpty()
            val b = notificationText?.trim().orEmpty()
            if (t.isNotEmpty()) append(t)
            if (t.isNotEmpty() && b.isNotEmpty() && !b.startsWith(t, ignoreCase = true)) {
                append(" - ")
            }
            if (b.isNotEmpty()) append(b)
        }.trim()

        if (combinedRaw.length < 8) return null

        val (pkgSourceType, pkgLabel) = classifySource(packageName)
        val lowerCombined = combinedRaw.lowercase(Locale.US)

        // Reject OTPs, promos, failed/declined alerts, and balance reminders
        if (ignoredKeywords.any { lowerCombined.contains(it) }) {
            return null
        }

        // Detect bank/wallet label from text when coming through SMS or generic package
        val textMatchedHint = senderNameHints.firstOrNull { lowerCombined.contains(it.first) }?.second
        val resolvedSourceType = when {
            pkgSourceType != NotificationSourceType.OTHER -> pkgSourceType
            textMatchedHint != null && (textMatchedHint == "FriMi" || textMatchedHint == "Dialog Genie" ||
                textMatchedHint == "eZ Cash" || textMatchedHint == "mCash" || textMatchedHint == "HelaPay" ||
                textMatchedHint == "Koko" || textMatchedHint == "Mintpay") ->
                NotificationSourceType.WALLET
            textMatchedHint != null -> NotificationSourceType.BANK_APP
            else -> NotificationSourceType.OTHER
        }

        if (!isSourceAllowed(resolvedSourceType, allowSms, allowBanks, allowWallets)) {
            return null
        }

        // If source is completely unknown package with no bank/wallet hint, require strict bank phrasing
        val hasStrongFinancialContext = resolvedSourceType != NotificationSourceType.OTHER ||
            lowerCombined.contains("a/c") ||
            lowerCombined.contains("account") ||
            lowerCombined.contains("card ending") ||
            lowerCombined.contains("debited") ||
            lowerCombined.contains("credited") ||
            lowerCombined.contains("lankaqr")

        if (!hasStrongFinancialContext) {
            return null
        }

        // Detect direction
        val type = detectDirection(lowerCombined) ?: return null

        // Strip balance clauses before searching for transaction amount
        val textWithoutBalance = balanceClauseRegex.replace(combinedRaw, " ")
        val amount = extractAmount(textWithoutBalance) ?: return null
        if (amount <= 0.0 || amount > 100_000_000.0) return null

        val sourceLabel = pkgLabel ?: textMatchedHint ?: when (resolvedSourceType) {
            NotificationSourceType.SMS -> "SMS Alert"
            NotificationSourceType.WALLET -> "Wallet Alert"
            NotificationSourceType.BANK_APP -> "Bank Alert"
            NotificationSourceType.OTHER -> "Payment Alert"
        }

        val merchantTitle = extractTitle(textWithoutBalance, type, sourceLabel)
        val paymentMethod = detectPaymentMethod(lowerCombined, resolvedSourceType)
        val suggestedCategory = suggestCategory(lowerCombined, type, availableCategories)
        val dedupeKey = computeDedupeKey(type, amount, merchantTitle, timestamp)

        return ParsedBankAlert(
            sourcePackage = packageName,
            sourceLabel = sourceLabel,
            sourceType = resolvedSourceType,
            title = merchantTitle,
            amount = amount,
            type = type,
            suggestedCategory = suggestedCategory,
            paymentMethod = paymentMethod,
            rawText = combinedRaw,
            timestamp = timestamp,
            dedupeKey = dedupeKey
        )
    }

    private fun detectDirection(lowerText: String): TransactionType? {
        val expenseIdx = expenseKeywords
            .map { lowerText.indexOf(it) }
            .filter { it >= 0 }
            .minOrNull()
        val incomeIdx = incomeKeywords
            .map { lowerText.indexOf(it) }
            .filter { it >= 0 }
            .minOrNull()

        return when {
            expenseIdx == null && incomeIdx == null -> null
            expenseIdx != null && incomeIdx == null -> TransactionType.EXPENSE
            incomeIdx != null && expenseIdx == null -> TransactionType.INCOME
            // When both appear (e.g., "received cashback" vs "transfer from"), pick the earliest primary verb
            else -> if (expenseIdx!! <= incomeIdx!!) TransactionType.EXPENSE else TransactionType.INCOME
        }
    }

    private fun extractAmount(textWithoutBalance: String): Double? {
        val match = amountRegex.find(textWithoutBalance)
            ?: reverseAmountRegex.find(textWithoutBalance)
            ?: return null
        val cleaned = match.groupValues[1].replace(",", "").trim()
        return cleaned.toDoubleOrNull()
    }

    private fun extractTitle(
        textWithoutBalance: String,
        type: TransactionType,
        sourceLabel: String
    ): String {
        val rawCandidate = merchantAtRegex.findAll(textWithoutBalance)
            .map { it.groupValues[1].trim() }
            .firstOrNull { candidate ->
                val lower = candidate.lowercase(Locale.US)
                candidate.length >= 2 &&
                    !lower.startsWith("your ") &&
                    !lower.startsWith("ac ") &&
                    !lower.startsWith("a/c") &&
                    !lower.startsWith("account") &&
                    !lower.startsWith("card ") &&
                    !lower.startsWith("lkr") &&
                    !lower.startsWith("rs") &&
                    !lower.all { it.isDigit() || it == '*' || it == 'x' || it == 'X' || it == ' ' }
            }

        if (!rawCandidate.isNullOrBlank()) {
            return rawCandidate
                .replace(Regex("""\s+"""), " ")
                .trim(' ', '-', ':', ',', '.')
                .toTitleCasePreservingAcronyms()
                .take(48)
        }

        return if (type == TransactionType.INCOME) {
            "Deposit • $sourceLabel"
        } else {
            "Payment • $sourceLabel"
        }
    }

    private fun detectPaymentMethod(
        lowerText: String,
        sourceType: NotificationSourceType
    ): String {
        return when {
            lowerText.contains("koko") -> "Koko"
            lowerText.contains("mintpay") || lowerText.contains("mint pay") -> "Mintpay"
            lowerText.contains("lankaqr") || lowerText.contains("qr payment") || lowerText.contains(" qr ") ->
                "LANKAQR"
            lowerText.contains("atm") || lowerText.contains("cash withdrawal") ->
                "Cash"
            sourceType == NotificationSourceType.WALLET ||
                lowerText.contains("frimi") || lowerText.contains("genie") ||
                lowerText.contains("ez cash") || lowerText.contains("mcash") ->
                "Digital Wallet"
            lowerText.contains("card") || lowerText.contains("visa") ||
                lowerText.contains("mastercard") || lowerText.contains("pos") ||
                lowerText.contains("ecom") || lowerText.contains("purchase") ->
                "Debit Card"
            else -> "Bank Transfer"
        }
    }

    private fun suggestCategory(
        lowerText: String,
        type: TransactionType,
        availableCategories: List<String>
    ): String {
        fun pick(preferred: String, fallback: String): String {
            return availableCategories.firstOrNull { it.equals(preferred, ignoreCase = true) }
                ?: availableCategories.firstOrNull { it.equals(fallback, ignoreCase = true) }
                ?: preferred
        }

        if (type == TransactionType.INCOME) {
            return when {
                lowerText.contains("salary") || lowerText.contains("payroll") -> pick("Salary", "Other")
                lowerText.contains("refund") || lowerText.contains("reversal") -> pick("Shopping", "Other")
                else -> pick("Salary", "Other")
            }
        }

        return when {
            listOf(
                "keells", "cargills", "glomark", "arpico", "laugfs", "supermarket",
                "food", "cafe", "coffee", "java", "kfc", "pizza", "mcdonald",
                "restaurant", "bakery", "dining", "uber eats", "pickme food", "barista"
            ).any { lowerText.contains(it) } -> pick("Food", "Other")

            listOf(
                "uber", "pickme", "fuel", "ceypetco", "ioc", "shed", "petrol",
                "diesel", "highway", "bus", "train", "taxi", "ride", "commute"
            ).any { lowerText.contains(it) } -> pick("Transport", "Other")

            listOf(
                "ceb", "leco", "electricity", "dialog", "mobitel", "hutch", "airtel",
                "slt", "broadband", "fiber", "water", "nwsdb", "bill", "reload",
                "insurance", "internet", "utility"
            ).any { lowerText.contains(it) } -> pick("Bills", "Other")

            listOf(
                "pharmacy", "hospital", "asiri", "nawaloka", "durdans", "lanka hospital",
                "medical", "clinic", "health", "doctor", "dental", "channel"
            ).any { lowerText.contains(it) } -> pick("Health", "Other")

            listOf(
                "scope", "cinema", "pvr", "netflix", "spotify", "movie", "ticket", "game"
            ).any { lowerText.contains(it) } -> pick("Entertainment", "Other")

            listOf(
                "odel", "daraz", "takas", "cool planet", "cotton", "fashion",
                "nolimit", "koko", "mintpay", "abans", "singer", "shop", "store", "mall"
            ).any { lowerText.contains(it) } -> pick("Shopping", "Other")

            else -> pick("Other", availableCategories.firstOrNull() ?: "Other")
        }
    }

    internal fun computeDedupeKey(
        type: TransactionType,
        amount: Double,
        title: String,
        timestamp: Long
    ): String {
        val bucket = timestamp / 120_000L // 2-minute dedupe window
        val amountKey = String.format(Locale.US, "%.2f", amount)
        val normalizedTitle = title.lowercase(Locale.US).replace(Regex("""[^a-z0-9]"""), "")
        val payload = "${type.name}|$amountKey|$normalizedTitle|$bucket"
        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(24)
    }

    private fun String.toTitleCasePreservingAcronyms(): String {
        val words = split(" ")
        return words.joinToString(" ") { word ->
            when {
                word.isEmpty() -> word
                word.length <= 3 && word.all { it.isUpperCase() } -> word
                word.all { it.isUpperCase() } -> word.lowercase(Locale.US)
                    .replaceFirstChar { it.uppercase(Locale.US) }
                else -> word.replaceFirstChar { it.uppercase(Locale.US) }
            }
        }
    }

    private val defaultCategoryNames = listOf(
        "Food", "Salary", "Transport", "Bills", "Shopping", "Health", "Entertainment", "Other"
    )
}
