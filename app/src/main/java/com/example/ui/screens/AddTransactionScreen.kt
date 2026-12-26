package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.local.CapturedTransactionEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.TransactionType
import com.example.ui.components.PocketInputField
import com.example.ui.theme.CategoryTints
import com.example.ui.theme.PocketCard
import com.example.ui.theme.PocketInsetDivider
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.PrimaryPillButton
import com.example.util.BnplCalculator
import com.example.util.CategoryIcons
import com.example.util.DateFormatters
import com.example.util.ImageStorageHelper
import com.example.util.LkrFormatter
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

private val paymentMethodOptions = listOf(
    "Debit Card" to Icons.Outlined.CreditCard,
    "Koko" to Icons.Outlined.DateRange,
    "Mintpay" to Icons.Outlined.Schedule,
    "Cash" to Icons.Outlined.Payments,
    "Bank Transfer" to Icons.Outlined.AccountBalance,
    "LANKAQR" to Icons.Outlined.QrCodeScanner,
    "Digital Wallet" to Icons.Outlined.AccountBalanceWallet
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionScreen(
    existingTransaction: TransactionEntity?,
    initialType: TransactionType,
    bankName: String,
    categories: List<CategoryEntity>,
    onSave: (TransactionEntity) -> Unit,
    onDelete: (TransactionEntity) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    txId: Long = existingTransaction?.id ?: -1L,
    prefilledCaptured: CapturedTransactionEntity? = null,
    onSaveBnpl: (
        title: String,
        baseAmount: Double,
        feeAmount: Double,
        categoryName: String,
        provider: String,
        timestamp: Long,
        receiptImageUri: String?,
        notes: String
    ) -> Unit = { _, _, _, _, _, _, _, _ -> }
) {
    val colors = PocketTheme.colors
    val isEdit = existingTransaction != null || txId > 0L

    var selectedType by rememberSaveable(txId, prefilledCaptured?.id ?: -1L, initialType) {
        mutableStateOf((existingTransaction?.type ?: prefilledCaptured?.type ?: initialType).name)
    }
    val txType = runCatching { TransactionType.valueOf(selectedType) }.getOrDefault(initialType)
    val isIncome = txType == TransactionType.INCOME

    var initializedFromExisting by rememberSaveable(txId, prefilledCaptured?.id ?: -1L) {
        mutableStateOf(existingTransaction != null || prefilledCaptured != null)
    }
    var amountText by rememberSaveable(txId, prefilledCaptured?.id ?: -1L) {
        mutableStateOf(
            when {
                existingTransaction != null -> String.format(Locale.US, "%.2f", existingTransaction.amount)
                prefilledCaptured != null -> String.format(Locale.US, "%.2f", prefilledCaptured.amount)
                else -> ""
            }
        )
    }
    var titleText by rememberSaveable(txId, prefilledCaptured?.id ?: -1L) {
        mutableStateOf(existingTransaction?.title ?: prefilledCaptured?.title ?: "")
    }
    var selectedCategory by rememberSaveable(txId, prefilledCaptured?.id ?: -1L, initialType) {
        mutableStateOf(
            existingTransaction?.categoryName
                ?: prefilledCaptured?.suggestedCategory
                ?: if (initialType == TransactionType.INCOME) "Salary" else "Food"
        )
    }
    var selectedPaymentMethod by rememberSaveable(txId, prefilledCaptured?.id ?: -1L) {
        mutableStateOf(
            existingTransaction?.paymentMethod
                ?: prefilledCaptured?.paymentMethod
                ?: "Debit Card"
        )
    }
    var selectedTimestamp by rememberSaveable(txId, prefilledCaptured?.id ?: -1L) {
        mutableLongStateOf(
            existingTransaction?.timestamp
                ?: prefilledCaptured?.timestamp
                ?: System.currentTimeMillis()
        )
    }
    var receiptUri by rememberSaveable(txId, prefilledCaptured?.id ?: -1L) {
        mutableStateOf(existingTransaction?.receiptImageUri)
    }
    var feeText by rememberSaveable(txId, prefilledCaptured?.id ?: -1L) {
        mutableStateOf("")
    }
    val isBnplMode = !isEdit && !isIncome && BnplCalculator.isBnplMethod(selectedPaymentMethod)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isSavingReceipt by remember { mutableStateOf(false) }
    var isSavingTx by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    val sessionCreatedUris = rememberSaveable(txId, prefilledCaptured?.id ?: -1L) { arrayListOf<String>() }

    LaunchedEffect(existingTransaction?.id, prefilledCaptured?.id) {
        if (!initializedFromExisting) {
            if (existingTransaction != null) {
                selectedType = existingTransaction.type.name
                amountText = String.format(Locale.US, "%.2f", existingTransaction.amount)
                titleText = existingTransaction.title
                selectedCategory = existingTransaction.categoryName
                selectedPaymentMethod = existingTransaction.paymentMethod
                selectedTimestamp = existingTransaction.timestamp
                if (receiptUri.isNullOrBlank()) {
                    receiptUri = existingTransaction.receiptImageUri
                }
                initializedFromExisting = true
            } else if (prefilledCaptured != null) {
                selectedType = prefilledCaptured.type.name
                amountText = String.format(Locale.US, "%.2f", prefilledCaptured.amount)
                titleText = prefilledCaptured.title
                selectedCategory = prefilledCaptured.suggestedCategory
                selectedPaymentMethod = prefilledCaptured.paymentMethod
                selectedTimestamp = prefilledCaptured.timestamp
                initializedFromExisting = true
            }
        }
    }

    LaunchedEffect(existingTransaction?.id, existingTransaction?.receiptImageUri) {
        val current = existingTransaction?.receiptImageUri ?: return@LaunchedEffect
        val upgraded = when {
            current.startsWith("content://") -> ImageStorageHelper.persistPickedImage(
                context = context,
                sourceUri = Uri.parse(current),
                subdirectory = ImageStorageHelper.RECEIPT_IMAGES_DIR
            )
            current.startsWith("http://", ignoreCase = true) ||
                current.startsWith("https://", ignoreCase = true) -> ImageStorageHelper.persistImageFromUrl(
                context = context,
                urlString = current,
                subdirectory = ImageStorageHelper.RECEIPT_IMAGES_DIR
            )
            else -> null
        }
        if (upgraded != null) {
            sessionCreatedUris.add(upgraded)
            if (receiptUri == current || receiptUri.isNullOrBlank()) {
                receiptUri = upgraded
            }
        }
    }

    val cancelAndCleanup = {
        sessionCreatedUris.forEach { uriStr ->
            ImageStorageHelper.deleteOwnedImage(context, uriStr)
        }
        sessionCreatedUris.clear()
        onCancel()
    }

    BackHandler(onBack = cancelAndCleanup)

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isSavingReceipt = true
            validationError = null
            scope.launch {
                val persistedUri = ImageStorageHelper.persistPickedImage(
                    context = context,
                    sourceUri = uri,
                    subdirectory = ImageStorageHelper.RECEIPT_IMAGES_DIR
                )
                isSavingReceipt = false
                if (persistedUri != null) {
                    sessionCreatedUris.add(persistedUri)
                    receiptUri = persistedUri
                } else {
                    validationError = "Couldn't save that receipt photo. Try another image."
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Two-segment Expense / Income pill toggle at top
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceMuted,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            TransactionType.EXPENSE to "Expense",
                            TransactionType.INCOME to "Income"
                        ).forEach { (type, label) ->
                            val selected = txType == type
                            Surface(
                                onClick = {
                                    selectedType = type.name
                                    if (!isEdit) {
                                        if (type == TransactionType.INCOME && selectedCategory == "Food") {
                                            selectedCategory = "Salary"
                                        } else if (type == TransactionType.EXPENSE && selectedCategory == "Salary") {
                                            selectedCategory = "Food"
                                        }
                                    }
                                },
                                shape = CircleShape,
                                color = if (selected) colors.surface else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag(if (type == TransactionType.INCOME) "toggle_income" else "toggle_expense")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = when {
                                            selected && type == TransactionType.INCOME -> colors.positive
                                            selected -> colors.ink
                                            else -> colors.muted
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Huge centred Display-size amount card
                PocketCard(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 26.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isIncome) "AMOUNT RECEIVED" else "AMOUNT SPENT",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.muted
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "LKR",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.muted,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier.widthIn(min = 90.dp, max = 240.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (amountText.isEmpty()) {
                                    Text(
                                        text = "0.00",
                                        style = MaterialTheme.typography.displayLarge,
                                        color = colors.faint,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                BasicTextField(
                                    value = amountText,
                                    onValueChange = { input ->
                                        val cleaned = input.filter { it.isDigit() || it == '.' }
                                        if (cleaned.count { it == '.' } <= 1) {
                                            amountText = cleaned
                                            validationError = null
                                        }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    textStyle = MaterialTheme.typography.displayLarge.copy(
                                        color = if (isIncome) colors.positive else colors.ink,
                                        textAlign = TextAlign.Center
                                    ),
                                    cursorBrush = SolidColor(colors.primary),
                                    modifier = Modifier.testTag("tx_amount_input")
                                )
                            }
                        }

                        val isCashSelected = selectedPaymentMethod.equals("Cash", ignoreCase = true)
                        Text(
                            text = when {
                                isCashSelected -> "Cash · won't change $bankName balance"
                                isBnplMode -> "$selectedPaymentMethod · 1/3 deducted today, 2 scheduled"
                                else -> "$bankName · $selectedPaymentMethod"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isCashSelected || isBnplMode) colors.primary else colors.muted,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Category chips
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "CATEGORY",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(categories, key = { it.id }) { cat ->
                            val isSelected = cat.name.equals(selectedCategory, ignoreCase = true)
                            val tint = CategoryTints.forCategory(cat.name, colors.isDark)
                            Surface(
                                onClick = { selectedCategory = cat.name },
                                shape = CircleShape,
                                color = if (isSelected) colors.ink else colors.surface,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("tx_cat_chip_${cat.name}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = CategoryIcons.iconFor(cat.iconKey),
                                        contentDescription = null,
                                        tint = if (isSelected) colors.bg else tint.second,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) colors.bg else colors.ink
                                    )
                                }
                            }
                        }
                    }
                }

                // Details card: Description, Date, Receipt
                PocketCard(contentPadding = PaddingValues(20.dp)) {
                    PocketInputField(
                        label = "Description",
                        value = titleText,
                        onValueChange = {
                            titleText = it
                            validationError = null
                        },
                        placeholder = "What was this for?",
                        inputTestTag = "tx_description_input"
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    PocketInsetDivider(startIndent = 0.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .clickable { showDatePicker = true }
                            .padding(vertical = 10.dp)
                            .testTag("tx_change_date_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceMuted),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = null,
                                    tint = colors.ink,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text("Date", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                                Text(
                                    text = DateFormatters.formatPickerDate(selectedTimestamp),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = colors.ink
                                )
                            }
                        }
                        Text("Change", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                    }

                    PocketInsetDivider(startIndent = 0.dp)

                    // Receipt attachment row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isSavingReceipt) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.primary
                                )
                                Text("Saving receipt…", style = MaterialTheme.typography.bodyMedium, color = colors.muted)
                            } else if (receiptUri != null) {
                                SubcomposeAsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(ImageStorageHelper.toCoilModel(receiptUri))
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "Receipt photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    error = {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(colors.surfaceMuted),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Outlined.Receipt, null, tint = colors.muted)
                                        }
                                    }
                                )
                                Column {
                                    Text(
                                        text = "Receipt attached",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "Tap to replace photo",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.muted
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surfaceMuted),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = colors.ink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Receipt photo",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "Optional · stored privately on device",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.muted
                                    )
                                }
                            }
                        }

                        if (receiptUri != null && !isSavingReceipt) {
                            IconButton(
                                onClick = { receiptUri = null },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Remove receipt",
                                    tint = colors.negative
                                )
                            }
                        } else if (!isSavingReceipt) {
                            Text("Add", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                        }
                    }
                }

                // Payment method pills
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "PAYMENT METHOD",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(paymentMethodOptions) { (methodName, methodIcon) ->
                            val isSelected = selectedPaymentMethod == methodName
                            Surface(
                                onClick = { selectedPaymentMethod = methodName },
                                shape = CircleShape,
                                color = if (isSelected) colors.ink else colors.surface,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("tx_payment_chip_$methodName")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = methodIcon,
                                        contentDescription = null,
                                        tint = if (isSelected) colors.bg else colors.muted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = methodName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) colors.bg else colors.ink
                                    )
                                }
                            }
                        }
                    }
                }

                if (isBnplMode) {
                    val baseAmount = amountText.replace(",", "").trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val feeAmount = feeText.replace(",", "").trim().toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val split = remember(baseAmount, feeAmount) {
                        BnplCalculator.splitIntoThree(baseAmount, feeAmount)
                    }
                    val due2 = remember(selectedTimestamp) {
                        BnplCalculator.dueDatePlusDays(selectedTimestamp, BnplCalculator.DEFAULT_INTERVAL_DAYS)
                    }
                    val due3 = remember(selectedTimestamp) {
                        BnplCalculator.dueDatePlusDays(selectedTimestamp, BnplCalculator.DEFAULT_INTERVAL_DAYS * 2)
                    }

                    PocketCard(
                        contentPadding = PaddingValues(20.dp),
                        modifier = Modifier.testTag("bnpl_preview_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$selectedPaymentMethod split (3 × 0%)",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink
                            )
                            Text(
                                text = "60 days",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        PocketInputField(
                            label = "Convenience fee / surcharge",
                            value = feeText,
                            onValueChange = { input ->
                                val cleaned = input.filter { it.isDigit() || it == '.' }
                                if (cleaned.count { it == '.' } <= 1) {
                                    feeText = cleaned
                                    validationError = null
                                }
                            },
                            placeholder = "0.00",
                            prefix = "LKR",
                            optional = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            inputTestTag = "bnpl_fee_input"
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        PocketInsetDivider(startIndent = 0.dp)
                        Spacer(modifier = Modifier.height(12.dp))

                        BnplScheduleRow(
                            label = "1/3 · Due today",
                            amount = split.firstInstallment,
                            highlight = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        BnplScheduleRow(
                            label = "2/3 · ${DateFormatters.formatMuseDay(due2)} (+30 days)",
                            amount = split.secondInstallment,
                            highlight = false
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        BnplScheduleRow(
                            label = "3/3 · ${DateFormatters.formatMuseDay(due3)} (+60 days)",
                            amount = split.thirdInstallment,
                            highlight = false
                        )

                        if (feeAmount > 0.0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            PocketInsetDivider(startIndent = 0.dp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Total with fee",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.muted
                                )
                                Text(
                                    text = LkrFormatter.format(split.totalAmount),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    color = colors.ink
                                )
                            }
                        }
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.negative,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }

            // Pinned bottom action area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.bg)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PrimaryPillButton(
                    text = when {
                        isEdit -> "Save entry"
                        isIncome -> "Save income"
                        isBnplMode -> "Pay 1/3 & schedule 2"
                        else -> "Save expense"
                    },
                    enabled = !isSavingReceipt && !isSavingTx,
                    onClick = {
                        val parsedAmount = amountText.replace(",", "").trim().toDoubleOrNull()
                        if (parsedAmount == null || parsedAmount <= 0.0) {
                            validationError = "Enter a valid amount greater than 0."
                            return@PrimaryPillButton
                        }
                        val parsedFee = feeText.replace(",", "").trim().toDoubleOrNull() ?: 0.0
                        if (parsedFee < 0.0) {
                            validationError = "Fee cannot be negative."
                            return@PrimaryPillButton
                        }
                        isSavingTx = true
                        val finalTitle = titleText.trim().ifBlank { selectedCategory }
                        sessionCreatedUris
                            .filter { it != receiptUri }
                            .forEach { ImageStorageHelper.deleteOwnedImage(context, it) }
                        sessionCreatedUris.clear()
                        val notesValue = existingTransaction?.notes
                            ?: prefilledCaptured?.let { "Auto-captured from ${it.sourceLabel}" }
                            ?: ""
                        if (isBnplMode) {
                            onSaveBnpl(
                                finalTitle,
                                parsedAmount,
                                parsedFee,
                                selectedCategory,
                                selectedPaymentMethod,
                                selectedTimestamp,
                                receiptUri,
                                notesValue
                            )
                        } else {
                            onSave(
                                TransactionEntity(
                                    id = existingTransaction?.id ?: if (txId > 0L) txId else 0L,
                                    title = finalTitle,
                                    amount = parsedAmount,
                                    type = txType,
                                    categoryName = selectedCategory,
                                    paymentMethod = selectedPaymentMethod,
                                    timestamp = selectedTimestamp,
                                    receiptImageUri = receiptUri,
                                    notes = notesValue
                                )
                            )
                        }
                    },
                    modifier = Modifier.testTag("save_transaction_button")
                )

                if (existingTransaction != null) {
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("delete_transaction_button")
                    ) {
                        Text(
                            text = "Delete entry",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.negative
                        )
                    }
                } else {
                    TextButton(
                        onClick = cancelAndCleanup,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.muted
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        PocketwiseDatePickerDialog(
            initialTimestamp = selectedTimestamp,
            onDismiss = { showDatePicker = false },
            onConfirm = { newTimestamp ->
                selectedTimestamp = newTimestamp
                showDatePicker = false
            }
        )
    }

    if (showDeleteConfirm && existingTransaction != null) {
        Dialog(onDismissRequest = { showDeleteConfirm = false }) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = colors.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Delete entry?",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink
                    )
                    Text(
                        text = "Remove \"${existingTransaction.title}\" and revert its effect on your balance.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.muted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            showDeleteConfirm = false
                            onDelete(existingTransaction)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.negative,
                            contentColor = colors.onNegative
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Delete", style = MaterialTheme.typography.labelLarge)
                    }
                    TextButton(
                        onClick = { showDeleteConfirm = false },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Cancel", color = colors.muted, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun PocketwiseDatePickerDialog(
    initialTimestamp: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    val colors = PocketTheme.colors
    val initialCal = remember(initialTimestamp) {
        Calendar.getInstance().apply { timeInMillis = initialTimestamp }
    }
    val todayCal = remember { Calendar.getInstance() }
    val todayYear = todayCal.get(Calendar.YEAR)
    val todayMonth = todayCal.get(Calendar.MONTH)
    val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)

    val yesterdayCal = remember {
        Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    }
    val yestYear = yesterdayCal.get(Calendar.YEAR)
    val yestMonth = yesterdayCal.get(Calendar.MONTH)
    val yestDay = yesterdayCal.get(Calendar.DAY_OF_MONTH)

    var selectedYear by remember(initialTimestamp) { mutableStateOf(initialCal.get(Calendar.YEAR)) }
    var selectedMonth by remember(initialTimestamp) { mutableStateOf(initialCal.get(Calendar.MONTH)) }
    var selectedDay by remember(initialTimestamp) { mutableStateOf(initialCal.get(Calendar.DAY_OF_MONTH)) }

    var displayYear by remember(initialTimestamp) { mutableStateOf(selectedYear) }
    var displayMonth by remember(initialTimestamp) { mutableStateOf(selectedMonth) }

    val selectedPreviewMillis = remember(selectedYear, selectedMonth, selectedDay) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.YEAR, selectedYear)
            set(Calendar.MONTH, selectedMonth)
            set(Calendar.DAY_OF_MONTH, selectedDay)
        }.timeInMillis
    }

    val isTodaySelected = selectedYear == todayYear && selectedMonth == todayMonth && selectedDay == todayDay
    val isYesterdaySelected = selectedYear == yestYear && selectedMonth == yestMonth && selectedDay == yestDay

    val firstOfMonth = remember(displayYear, displayMonth) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth)
        }
    }
    val leadingEmptyCells = remember(firstOfMonth) {
        firstOfMonth.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }
    val daysInMonth = remember(displayYear, displayMonth) {
        DateFormatters.daysInMonth(displayYear, displayMonth)
    }
    val totalCells = remember(leadingEmptyCells, daysInMonth) {
        val raw = leadingEmptyCells + daysInMonth
        ((raw + 6) / 7) * 7
    }
    val weekCount = totalCells / 7
    val weekdayLabels = remember { listOf("S", "M", "T", "W", "T", "F", "S") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 400.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Text(
                    text = "SELECT DATE",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.muted
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = DateFormatters.formatMuseDayGroupHeader(selectedPreviewMillis),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Quick Today / Yesterday chips
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickDateChip(
                        label = "Today",
                        selected = isTodaySelected,
                        onClick = {
                            selectedYear = todayYear
                            selectedMonth = todayMonth
                            selectedDay = todayDay
                            displayYear = todayYear
                            displayMonth = todayMonth
                        }
                    )
                    QuickDateChip(
                        label = "Yesterday",
                        selected = isYesterdaySelected,
                        onClick = {
                            selectedYear = yestYear
                            selectedMonth = yestMonth
                            selectedDay = yestDay
                            displayYear = yestYear
                            displayMonth = yestMonth
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                PocketInsetDivider(startIndent = 0.dp)
                Spacer(modifier = Modifier.height(8.dp))

                // Month navigation header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (displayMonth == 0) {
                                displayMonth = 11
                                displayYear -= 1
                            } else {
                                displayMonth -= 1
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("date_picker_prev_month")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronLeft,
                            contentDescription = "Previous month",
                            tint = colors.ink
                        )
                    }

                    Text(
                        text = DateFormatters.formatMonthYear(displayYear, displayMonth),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.ink
                    )

                    IconButton(
                        onClick = {
                            if (displayMonth == 11) {
                                displayMonth = 0
                                displayYear += 1
                            } else {
                                displayMonth += 1
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("date_picker_next_month")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = "Next month",
                            tint = colors.ink
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Weekday headers
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekdayLabels.forEach { dayLabel ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Calendar grid
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (week in 0 until weekCount) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            for (col in 0 until 7) {
                                val cellIndex = week * 7 + col
                                val dayNum = cellIndex - leadingEmptyCells + 1
                                if (dayNum in 1..daysInMonth) {
                                    val isSelected = displayYear == selectedYear &&
                                        displayMonth == selectedMonth &&
                                        dayNum == selectedDay
                                    val isToday = displayYear == todayYear &&
                                        displayMonth == todayMonth &&
                                        dayNum == todayDay

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                selectedYear = displayYear
                                                selectedMonth = displayMonth
                                                selectedDay = dayNum
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) colors.primary else Color.Transparent)
                                                .then(
                                                    if (!isSelected && isToday) {
                                                        Modifier.border(
                                                            width = 1.5.dp,
                                                            color = colors.primary,
                                                            shape = CircleShape
                                                        )
                                                    } else {
                                                        Modifier
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = dayNum.toString(),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = when {
                                                    isSelected -> colors.onPrimary
                                                    isToday -> colors.primary
                                                    else -> colors.ink
                                                }
                                            )
                                        }
                                    }
                                } else {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Footer actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.muted
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val resultCal = Calendar.getInstance().apply {
                                timeInMillis = initialTimestamp
                                set(Calendar.DAY_OF_MONTH, 1)
                                set(Calendar.YEAR, selectedYear)
                                set(Calendar.MONTH, selectedMonth)
                                set(Calendar.DAY_OF_MONTH, selectedDay)
                            }
                            onConfirm(resultCal.timeInMillis)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("date_picker_confirm_button")
                    ) {
                        Text("OK", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickDateChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = PocketTheme.colors
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) colors.primarySoft else colors.surfaceMuted,
        modifier = Modifier.heightIn(min = 38.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) colors.primary else colors.ink
            )
        }
    }
}

@Composable
private fun BnplScheduleRow(
    label: String,
    amount: Double,
    highlight: Boolean
) {
    val colors = PocketTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (highlight) colors.ink else colors.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = LkrFormatter.format(amount),
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (highlight) FontWeight.SemiBold else FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = if (highlight) colors.primary else colors.ink
        )
    }
}
