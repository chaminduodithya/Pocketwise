package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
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
import com.example.ui.components.TransactionNumericKeypad
import com.example.ui.components.appendKeypadDigit
import com.example.ui.theme.CategoryTints
import com.example.ui.theme.PocketInsetDivider
import com.example.ui.theme.PocketMotion
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.PrimaryPillButton
import com.example.ui.theme.pocketPressScale
import com.example.ui.theme.rememberReducedMotion
import com.example.util.BnplCalculator
import com.example.util.CategoryIcons
import com.example.util.DateFormatters
import com.example.util.ImageStorageHelper
import com.example.util.LkrFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

private val paymentMethodOptions = listOf(
    "Debit Card" to Icons.Outlined.CreditCard,
    "Cash" to Icons.Outlined.Payments,
    "Koko" to Icons.Outlined.DateRange,
    "Mintpay" to Icons.Outlined.Schedule,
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
    monthlyBudgetSpent: Double = 0.0,
    monthlyBudgetTotal: Double = 0.0,
    isSheetMode: Boolean = false,
    initialCategory: String? = null,
    initialTitle: String? = null,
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
    val reducedMotion = rememberReducedMotion()
    val focusManager = LocalFocusManager.current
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
    var titleText by rememberSaveable(txId, prefilledCaptured?.id ?: -1L, initialTitle) {
        mutableStateOf(existingTransaction?.title ?: prefilledCaptured?.title ?: initialTitle.orEmpty())
    }
    var notesText by rememberSaveable(txId, prefilledCaptured?.id ?: -1L) {
        mutableStateOf(
            existingTransaction?.notes
                ?: prefilledCaptured?.let { "Auto-captured from ${it.sourceLabel}" }
                ?: ""
        )
    }
    var selectedCategory by rememberSaveable(txId, prefilledCaptured?.id ?: -1L, initialType, initialCategory) {
        mutableStateOf(
            existingTransaction?.categoryName
                ?: prefilledCaptured?.suggestedCategory
                ?: initialCategory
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
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var isSavingReceipt by remember { mutableStateOf(false) }
    var isSavingTx by remember { mutableStateOf(false) }
    var showSavedCheck by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var budgetAlertDismissed by rememberSaveable(txId) { mutableStateOf(false) }
    var useSystemKeyboardForAmount by remember { mutableStateOf(false) }
    var isTextFieldFocused by remember { mutableStateOf(false) }
    val sessionCreatedUris = rememberSaveable(txId, prefilledCaptured?.id ?: -1L) { arrayListOf<String>() }

    // Subtle micro-bounce when keypad digits update the amount
    val amountScale = remember { Animatable(1f) }
    var hasObservedAmount by remember { mutableStateOf(false) }
    LaunchedEffect(amountText, reducedMotion) {
        if (!hasObservedAmount) {
            hasObservedAmount = true
            return@LaunchedEffect
        }
        if (!reducedMotion && amountText.isNotEmpty()) {
            amountScale.snapTo(1.035f)
            amountScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 150, easing = PocketMotion.EaseOut)
            )
        }
    }

    LaunchedEffect(existingTransaction?.id, prefilledCaptured?.id) {
        if (!initializedFromExisting) {
            if (existingTransaction != null) {
                selectedType = existingTransaction.type.name
                amountText = String.format(Locale.US, "%.2f", existingTransaction.amount)
                titleText = existingTransaction.title
                notesText = existingTransaction.notes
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
                notesText = "Auto-captured from ${prefilledCaptured.sourceLabel}"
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

    val parsedAmountForButton = amountText.replace(",", "").trim().toDoubleOrNull() ?: 0.0
    val isSaveEnabled = parsedAmountForButton > 0.0 && !isSavingReceipt && !isSavingTx

    // Real contextual budget alert (only for expenses when budget > 0 and >= 50% spent)
    val budgetPercent = remember(monthlyBudgetSpent, monthlyBudgetTotal) {
        if (monthlyBudgetTotal > 0.0) ((monthlyBudgetSpent / monthlyBudgetTotal) * 100.0).toInt() else 0
    }
    val showBudgetAlert = !isIncome && !budgetAlertDismissed && monthlyBudgetTotal > 0.0 && budgetPercent >= 50
    val isOverBudget = budgetPercent > 100

    val categoryIconKey = remember(categories, selectedCategory) {
        categories.firstOrNull { it.name.equals(selectedCategory, ignoreCase = true) }?.iconKey ?: selectedCategory
    }
    val categoryTint = CategoryTints.forCategory(selectedCategory, colors.isDark)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .background(if (isSheetMode) colors.surface else colors.bg)
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
        // Scrollable top section (segmented control, alert, amount, pills, payment, note, BNPL)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isEdit) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Edit entry",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink
                    )
                    IconButton(
                        onClick = cancelAndCleanup,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close",
                            tint = colors.muted
                        )
                    }
                }
            }

            // Segmented Expense / Income pill control with sliding ink thumb
            Surface(
                shape = CircleShape,
                color = colors.surfaceMuted,
                modifier = Modifier.fillMaxWidth()
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    val segmentGap = 4.dp
                    val segmentWidth = (maxWidth - segmentGap) / 2f
                    val thumbOffset by animateDpAsState(
                        targetValue = if (isIncome) segmentWidth + segmentGap else 0.dp,
                        animationSpec = if (reducedMotion) {
                            tween(0)
                        } else {
                            tween(durationMillis = PocketMotion.CrossfadeMs, easing = PocketMotion.EaseOut)
                        },
                        label = "tx_type_thumb_offset"
                    )
                    // Sliding thumb
                    Box(
                        modifier = Modifier
                            .offset(x = thumbOffset)
                            .width(segmentWidth)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(colors.ink)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(segmentGap)
                    ) {
                        listOf(
                            TransactionType.EXPENSE to "Expense",
                            TransactionType.INCOME to "Income"
                        ).forEach { (type, label) ->
                            val selected = txType == type
                            val labelColor by animateColorAsState(
                                targetValue = if (selected) colors.bg else colors.muted,
                                animationSpec = if (reducedMotion) tween(0) else tween(PocketMotion.CrossfadeMs, easing = PocketMotion.EaseOut),
                                label = "tx_type_label_color"
                            )
                            val interaction = remember { MutableInteractionSource() }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(CircleShape)
                                    .pocketPressScale(interaction)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null
                                    ) {
                                        selectedType = type.name
                                        if (!isEdit) {
                                            if (type == TransactionType.INCOME && selectedCategory == "Food") {
                                                selectedCategory = "Salary"
                                            } else if (type == TransactionType.EXPENSE && selectedCategory == "Salary") {
                                                selectedCategory = "Food"
                                            }
                                        }
                                    }
                                    .testTag(if (type == TransactionType.INCOME) "toggle_income" else "toggle_expense")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = labelColor
                                )
                            }
                        }
                    }
                }
            }

            // Optional quiet contextual budget alert (real values only, dismissible)
            AnimatedVisibility(
                visible = showBudgetAlert,
                enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(220, easing = PocketMotion.EaseOut)) + expandVertically(tween(240, easing = PocketMotion.EaseOut)),
                exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(180)) + shrinkVertically(tween(200))
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isOverBudget) colors.negativeSoft else colors.primarySoft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_budget_alert_strip")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = if (isOverBudget) colors.negative else colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isOverBudget) {
                                "Over monthly budget ($budgetPercent% spent)"
                            } else {
                                "You've spent $budgetPercent% of your monthly budget"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = if (isOverBudget) colors.negative else colors.ink,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { budgetAlertDismissed = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("tx_budget_alert_dismiss")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Dismiss budget alert",
                                tint = colors.muted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Huge centred amount display (live from custom keypad, with system keyboard toggle)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (isIncome) "AMOUNT RECEIVED" else "AMOUNT",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.muted
                )
                val prefixColor by animateColorAsState(
                    targetValue = if (isIncome) colors.positive else colors.muted,
                    animationSpec = if (reducedMotion) tween(0) else tween(PocketMotion.CrossfadeMs, easing = PocketMotion.EaseOut),
                    label = "tx_amount_prefix_color"
                )
                val amountTextColor by animateColorAsState(
                    targetValue = when {
                        amountText.isEmpty() -> colors.faint
                        isIncome -> colors.positive
                        else -> colors.ink
                    },
                    animationSpec = if (reducedMotion) tween(0) else tween(PocketMotion.CrossfadeMs, easing = PocketMotion.EaseOut),
                    label = "tx_amount_text_color"
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isIncome) "+LKR" else "−LKR",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = prefixColor,
                        modifier = Modifier.padding(end = 6.dp, top = 4.dp)
                    )
                    if (useSystemKeyboardForAmount) {
                        Box(
                            modifier = Modifier.widthIn(min = 90.dp, max = 230.dp),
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
                                modifier = Modifier
                                    .onFocusChanged { isTextFieldFocused = it.isFocused }
                                    .testTag("tx_amount_input")
                            )
                        }
                    } else {
                        Text(
                            text = amountText.ifEmpty { "0.00" },
                            style = MaterialTheme.typography.displayLarge,
                            color = amountTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = amountScale.value
                                    scaleY = amountScale.value
                                }
                                .clickable {
                                    useSystemKeyboardForAmount = true
                                }
                                .testTag("tx_amount_input")
                        )
                    }
                    IconButton(
                        onClick = {
                            useSystemKeyboardForAmount = !useSystemKeyboardForAmount
                            if (!useSystemKeyboardForAmount) {
                                focusManager.clearFocus()
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("tx_toggle_system_keyboard")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Keyboard,
                            contentDescription = if (useSystemKeyboardForAmount) "Use numeric keypad" else "Use system keyboard",
                            tint = if (useSystemKeyboardForAmount) colors.primary else colors.faint,
                            modifier = Modifier.size(20.dp)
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
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Side-by-side Category pill + Date pill (Contra layout)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    val catInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = {
                            focusManager.clearFocus()
                            showCategoryMenu = true
                        },
                        interactionSource = catInteraction,
                        shape = CircleShape,
                        color = colors.surfaceMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .pocketPressScale(catInteraction)
                            .testTag("tx_category_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = CategoryIcons.iconFor(categoryIconKey),
                                contentDescription = null,
                                tint = categoryTint.second,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = selectedCategory,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = colors.muted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showCategoryMenu,
                        onDismissRequest = { showCategoryMenu = false },
                        containerColor = colors.surface
                    ) {
                        categories.forEach { cat ->
                            val tint = CategoryTints.forCategory(cat.name, colors.isDark)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = cat.name,
                                        color = if (cat.name.equals(selectedCategory, ignoreCase = true)) {
                                            colors.primary
                                        } else {
                                            colors.ink
                                        },
                                        fontWeight = if (cat.name.equals(selectedCategory, ignoreCase = true)) {
                                            FontWeight.SemiBold
                                        } else {
                                            FontWeight.Normal
                                        }
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = CategoryIcons.iconFor(cat.iconKey),
                                        contentDescription = null,
                                        tint = tint.second,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                onClick = {
                                    selectedCategory = cat.name
                                    showCategoryMenu = false
                                },
                                modifier = Modifier.testTag("tx_cat_chip_${cat.name}")
                            )
                        }
                    }
                }

                val dateInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = {
                        focusManager.clearFocus()
                        showDatePicker = true
                    },
                    interactionSource = dateInteraction,
                    shape = CircleShape,
                    color = colors.surfaceMuted,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .pocketPressScale(dateInteraction)
                        .testTag("tx_change_date_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = colors.ink,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = DateFormatters.formatShortDay(selectedTimestamp),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Outlined.ExpandMore,
                            contentDescription = null,
                            tint = colors.muted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Payment method pills (keeps all existing methods: Bank/Debit/Cash/Koko/Mintpay/LANKAQR/Wallet)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(paymentMethodOptions) { (methodName, methodIcon) ->
                    val isSelected = selectedPaymentMethod == methodName
                    val chipInteraction = remember { MutableInteractionSource() }
                    val chipBg by animateColorAsState(
                        targetValue = if (isSelected) colors.ink else colors.surfaceMuted,
                        animationSpec = if (reducedMotion) tween(0) else tween(PocketMotion.CrossfadeMs, easing = PocketMotion.EaseOut),
                        label = "tx_pay_chip_bg"
                    )
                    val chipFg by animateColorAsState(
                        targetValue = if (isSelected) colors.bg else colors.ink,
                        animationSpec = if (reducedMotion) tween(0) else tween(PocketMotion.CrossfadeMs, easing = PocketMotion.EaseOut),
                        label = "tx_pay_chip_fg"
                    )
                    Surface(
                        onClick = { selectedPaymentMethod = methodName },
                        interactionSource = chipInteraction,
                        shape = CircleShape,
                        color = chipBg,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .pocketPressScale(chipInteraction)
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
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = methodName,
                                style = MaterialTheme.typography.labelMedium,
                                color = chipFg,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Title / description + compact receipt attachment pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                PocketInputField(
                    label = "Note",
                    value = titleText,
                    onValueChange = {
                        titleText = it
                        validationError = null
                    },
                    placeholder = "What was this for?",
                    optional = true,
                    inputTestTag = "tx_description_input",
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { isTextFieldFocused = it.hasFocus }
                )

                Surface(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = if (receiptUri != null) colors.primarySoft else colors.surfaceMuted,
                    modifier = Modifier
                        .height(50.dp)
                        .widthIn(min = 50.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                        when {
                            isSavingReceipt -> CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = colors.primary
                            )
                            receiptUri != null -> SubcomposeAsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(ImageStorageHelper.toCoilModel(receiptUri))
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "Receipt attached, tap to replace",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                error = {
                                    Icon(
                                        imageVector = Icons.Outlined.Receipt,
                                        contentDescription = "Receipt attached",
                                        tint = colors.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            )
                            else -> Icon(
                                imageVector = Icons.Outlined.AddPhotoAlternate,
                                contentDescription = "Attach receipt photo",
                                tint = colors.muted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            if (receiptUri != null && !isSavingReceipt) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Receipt photo attached",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.primary
                    )
                    TextButton(
                        onClick = { receiptUri = null },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Remove", color = colors.negative, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // BNPL 3×0% split preview (preserved when Koko / Mintpay is selected)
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

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceMuted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bnpl_preview_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$selectedPaymentMethod split (3 × 0%)",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.ink
                            )
                            Text(
                                text = "60 days",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.muted
                            )
                        }
                        PocketInputField(
                            label = "Convenience fee",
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
                            inputTestTag = "bnpl_fee_input",
                            modifier = Modifier.onFocusChanged { isTextFieldFocused = it.hasFocus }
                        )
                        PocketInsetDivider(startIndent = 0.dp)
                        BnplScheduleRow("1/3 · Due today", split.firstInstallment, highlight = true)
                        BnplScheduleRow("2/3 · ${DateFormatters.formatMuseDay(due2)}", split.secondInstallment, highlight = false)
                        BnplScheduleRow("3/3 · ${DateFormatters.formatMuseDay(due3)}", split.thirdInstallment, highlight = false)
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
        }

        // Custom numeric keypad (hidden while typing in Note/Fee or using system keyboard)
        AnimatedVisibility(
            visible = !useSystemKeyboardForAmount && !isTextFieldFocused,
            enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(200, easing = PocketMotion.EaseOut)) + expandVertically(tween(240, easing = PocketMotion.EaseOut)),
            exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(150)) + shrinkVertically(tween(200))
        ) {
            TransactionNumericKeypad(
                onKeyPress = { key ->
                    amountText = appendKeypadDigit(amountText, key)
                    validationError = null
                },
                onBackspace = {
                    if (amountText.isNotEmpty()) {
                        amountText = amountText.dropLast(1)
                        validationError = null
                    }
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }

        // Pinned full-width pill Save button (+ destructive Delete text link in Edit mode)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            PrimaryPillButton(
                text = when {
                    isEdit -> "Save entry"
                    isIncome -> "Save income"
                    isBnplMode -> "Pay 1/3 & schedule 2"
                    else -> "Save expense"
                },
                enabled = isSaveEnabled,
                onClick = {
                    val parsedAmount = amountText.replace(",", "").trim().toDoubleOrNull()
                    if (parsedAmount == null || parsedAmount <= 0.0) {
                        validationError = "Enter an amount greater than 0."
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
                    val commitSave: () -> Unit = {
                        if (isBnplMode) {
                            onSaveBnpl(
                                finalTitle,
                                parsedAmount,
                                parsedFee,
                                selectedCategory,
                                selectedPaymentMethod,
                                selectedTimestamp,
                                receiptUri,
                                notesText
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
                                    notes = notesText
                                )
                            )
                        }
                    }
                    if (reducedMotion) {
                        commitSave()
                    } else {
                        showSavedCheck = true
                        scope.launch {
                            delay(500)
                            commitSave()
                        }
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
            }
        }
        } // end content Column

        // Brief calm animated checkmark confirmation drawn on save before dismissing
        AnimatedVisibility(
            visible = showSavedCheck,
            enter = fadeIn(tween(160, easing = PocketMotion.EaseOut)),
            exit = fadeOut(tween(140)),
            modifier = Modifier.matchParentSize()
        ) {
            SaveCheckmarkOverlay(
                accentColor = if (isIncome) colors.positive else colors.primary,
                surfaceColor = (if (isSheetMode) colors.surface else colors.bg).copy(alpha = 0.92f)
            )
        }
    } // end outer Box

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
                shadowElevation = 0.dp,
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
            shadowElevation = 0.dp,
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
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous month", tint = colors.ink)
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
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Next month", tint = colors.ink)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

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
                                                        Modifier.border(1.5.dp, colors.primary, CircleShape)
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelLarge, color = colors.muted)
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
private fun SaveCheckmarkOverlay(
    accentColor: Color,
    surfaceColor: Color
) {
    val circleProgress = remember { Animatable(0f) }
    val checkProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        circleProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 180, easing = PocketMotion.EaseOut)
        )
        checkProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 260, easing = PocketMotion.EaseOut)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaceColor),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .graphicsLayer {
                        val s = 0.85f + 0.15f * circleProgress.value
                        scaleX = s
                        scaleY = s
                        alpha = circleProgress.value
                    }
                    .clip(CircleShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(34.dp)) {
                    val path = Path().apply {
                        moveTo(size.width * 0.18f, size.height * 0.52f)
                        lineTo(size.width * 0.42f, size.height * 0.76f)
                        lineTo(size.width * 0.84f, size.height * 0.28f)
                    }
                    val trimmed = Path()
                    val measure = PathMeasure().apply { setPath(path, false) }
                    measure.getSegment(0f, measure.length * checkProgress.value, trimmed, true)
                    drawPath(
                        path = trimmed,
                        color = Color.White,
                        style = Stroke(
                            width = 3.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
            Text(
                text = "Saved",
                style = MaterialTheme.typography.titleMedium,
                color = PocketTheme.colors.ink
            )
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
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = CircleShape,
        color = if (selected) colors.primarySoft else colors.surfaceMuted,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .pocketPressScale(interaction)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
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
