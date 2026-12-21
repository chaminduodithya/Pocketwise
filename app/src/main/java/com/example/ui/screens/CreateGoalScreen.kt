package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.local.SavingsGoalEntity
import com.example.ui.components.PocketInputField
import com.example.ui.theme.BudgetProgress
import com.example.ui.theme.PocketCard
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.PrimaryPillButton
import com.example.util.ImageStorageHelper
import com.example.util.LkrFormatter
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun CreateGoalScreen(
    existingGoal: SavingsGoalEntity?,
    bankBalance: Double,
    onSave: (SavingsGoalEntity) -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier,
    goalId: Long = existingGoal?.id ?: -1L
) {
    val colors = PocketTheme.colors
    val isEdit = existingGoal != null || goalId > 0L
    var initializedFromExisting by rememberSaveable(goalId) { mutableStateOf(existingGoal != null) }
    var itemName by rememberSaveable(goalId) { mutableStateOf(existingGoal?.name ?: "") }
    var targetPriceText by rememberSaveable(goalId) {
        mutableStateOf(
            if (existingGoal != null) String.format(Locale.US, "%.2f", existingGoal.targetAmount) else ""
        )
    }
    var storeUrl by rememberSaveable(goalId) { mutableStateOf(existingGoal?.storeUrl ?: "") }
    var storeLabel by rememberSaveable(goalId) { mutableStateOf(existingGoal?.storeLabel ?: "") }
    var notes by rememberSaveable(goalId) { mutableStateOf(existingGoal?.notes ?: "") }
    var imageUri by rememberSaveable(goalId) { mutableStateOf(existingGoal?.imageUri) }
    var allocatedAmount by rememberSaveable(goalId) {
        mutableDoubleStateOf(existingGoal?.allocatedAmount ?: 0.0)
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showWebUrlDialog by remember { mutableStateOf(false) }
    var isSavingImage by remember { mutableStateOf(false) }
    var isSavingGoal by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    val sessionCreatedUris = rememberSaveable(goalId) { arrayListOf<String>() }

    LaunchedEffect(existingGoal?.id) {
        if (existingGoal != null && !initializedFromExisting) {
            itemName = existingGoal.name
            targetPriceText = String.format(Locale.US, "%.2f", existingGoal.targetAmount)
            storeUrl = existingGoal.storeUrl
            storeLabel = existingGoal.storeLabel
            notes = existingGoal.notes
            if (imageUri.isNullOrBlank()) {
                imageUri = existingGoal.imageUri
            }
            allocatedAmount = existingGoal.allocatedAmount
            initializedFromExisting = true
        }
    }

    // Best-effort upgrade for any legacy content:// or remote http(s):// image URI into permanent local storage
    LaunchedEffect(existingGoal?.id, existingGoal?.imageUri) {
        val current = existingGoal?.imageUri ?: return@LaunchedEffect
        val upgraded = when {
            current.startsWith("content://") -> ImageStorageHelper.persistPickedImage(
                context = context,
                sourceUri = Uri.parse(current),
                subdirectory = ImageStorageHelper.GOAL_IMAGES_DIR
            )
            current.startsWith("http://", ignoreCase = true) ||
                current.startsWith("https://", ignoreCase = true) -> ImageStorageHelper.persistImageFromUrl(
                context = context,
                urlString = current,
                subdirectory = ImageStorageHelper.GOAL_IMAGES_DIR
            )
            else -> null
        }
        if (upgraded != null) {
            sessionCreatedUris.add(upgraded)
            if (imageUri == current || imageUri.isNullOrBlank()) {
                imageUri = upgraded
            }
        }
    }

    val discardAndCleanup = {
        sessionCreatedUris.forEach { uriStr ->
            ImageStorageHelper.deleteOwnedImage(context, uriStr)
        }
        sessionCreatedUris.clear()
        onDiscard()
    }

    BackHandler(onBack = discardAndCleanup)

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isSavingImage = true
            validationError = null
            scope.launch {
                val persistedUri = ImageStorageHelper.persistPickedImage(
                    context = context,
                    sourceUri = uri,
                    subdirectory = ImageStorageHelper.GOAL_IMAGES_DIR
                )
                isSavingImage = false
                if (persistedUri != null) {
                    sessionCreatedUris.add(persistedUri)
                    imageUri = persistedUri
                } else {
                    validationError = "Couldn't save the selected photo. Try another image."
                }
            }
        }
    }

    val parsedPrice = targetPriceText.replace(",", "").trim().toDoubleOrNull() ?: 0.0
    val availableTotal = bankBalance + allocatedAmount
    val isAffordableNow = parsedPrice > 0.0 && availableTotal >= parsedPrice
    val deficit = (parsedPrice - availableTotal).coerceAtLeast(0.0)
    val progressFraction = if (parsedPrice > 0.0) {
        (availableTotal / parsedPrice).toFloat().coerceIn(0f, 1f)
    } else 0f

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
                // Photo picker card
                PocketCard(contentPadding = PaddingValues(0.dp)) {
                    if (imageUri == null && !isSavingImage) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.primarySoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddAPhoto,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Text(
                                text = "Add a photo",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink
                            )
                            Text(
                                text = "Saved privately on your device so it stays visible offline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = CircleShape,
                                    color = colors.surfaceMuted,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Outlined.PhotoLibrary, null, tint = colors.ink, modifier = Modifier.size(18.dp))
                                        Text("Gallery", style = MaterialTheme.typography.labelMedium, color = colors.ink)
                                    }
                                }
                                Surface(
                                    onClick = { showWebUrlDialog = true },
                                    shape = CircleShape,
                                    color = colors.surfaceMuted,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Outlined.Link, null, tint = colors.ink, modifier = Modifier.size(18.dp))
                                        Text("Image URL", style = MaterialTheme.typography.labelMedium, color = colors.ink)
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .background(colors.surfaceMuted)
                        ) {
                            if (imageUri != null) {
                                SubcomposeAsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(ImageStorageHelper.toCoilModel(imageUri))
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "Selected goal image",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                    loading = {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(28.dp), color = colors.primary)
                                        }
                                    },
                                    error = {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(16.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Icon(Icons.Outlined.BrokenImage, null, tint = colors.muted, modifier = Modifier.size(32.dp))
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Image unavailable — pick a new photo",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.muted,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                )
                            }
                            if (isSavingImage) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(colors.scrim),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = colors.attentionButton, modifier = Modifier.size(30.dp))
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                IconButton(
                                    onClick = { imageUri = null },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.surface.copy(alpha = 0.94f),
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = "Remove photo",
                                                tint = colors.negative,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isSavingImage) "Saving photo…" else "Photo saved locally",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                            Text(
                                text = "Change",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.primary,
                                modifier = Modifier
                                    .clickable(enabled = !isSavingImage) {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Inputs Card
                PocketCard {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        PocketInputField(
                            label = "Item name",
                            value = itemName,
                            onValueChange = {
                                itemName = it
                                validationError = null
                            },
                            placeholder = "e.g. Wireless headphones",
                            inputTestTag = "goal_name_input"
                        )

                        PocketInputField(
                            label = "Target amount",
                            value = targetPriceText,
                            onValueChange = { raw ->
                                val cleaned = raw.filter { it.isDigit() || it == '.' }
                                if (cleaned.count { it == '.' } <= 1) {
                                    targetPriceText = cleaned
                                    validationError = null
                                }
                            },
                            prefix = "LKR",
                            placeholder = "0.00",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            inputTestTag = "goal_amount_input"
                        )

                        PocketInputField(
                            label = "Store link",
                            value = storeUrl,
                            onValueChange = { storeUrl = it },
                            placeholder = "https://…",
                            optional = true,
                            inputTestTag = "goal_url_input"
                        )

                        PocketInputField(
                            label = "Notes",
                            value = notes,
                            onValueChange = { notes = it },
                            placeholder = "Why you want this or when to buy",
                            optional = true,
                            singleLine = false,
                            minLines = 2,
                            maxLines = 3
                        )
                    }
                }

                // Quick milestone chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Surface(
                            onClick = {
                                targetPriceText = String.format(Locale.US, "%.2f", parsedPrice + 10000.0)
                            },
                            shape = CircleShape,
                            color = colors.surface,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text("+10k", style = MaterialTheme.typography.labelMedium, color = colors.ink)
                            }
                        }
                    }
                    item {
                        Surface(
                            onClick = {
                                targetPriceText = String.format(Locale.US, "%.2f", parsedPrice + 25000.0)
                            },
                            shape = CircleShape,
                            color = colors.surface,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text("+25k", style = MaterialTheme.typography.labelMedium, color = colors.ink)
                            }
                        }
                    }
                    item {
                        val hasReserve = allocatedAmount > 0.0
                        Surface(
                            onClick = { allocatedAmount = if (hasReserve) 0.0 else 5000.0 },
                            shape = CircleShape,
                            color = if (hasReserve) colors.ink else colors.surface,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(
                                    text = if (hasReserve) "Reserved ${LkrFormatter.formatCompactK(allocatedAmount)}" else "Reserve 5k",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (hasReserve) colors.bg else colors.ink
                                )
                            }
                        }
                    }
                }

                // Live affordability card
                PocketCard(
                    containerColor = colors.surface
                ) {
                    Text(
                        text = if (isAffordableNow) "READY TO BUY" else "AFFORDABILITY",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isAffordableNow) colors.positive else colors.muted
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when {
                            parsedPrice <= 0.0 -> "Enter a price to compare against your ${LkrFormatter.format(bankBalance)} balance."
                            isAffordableNow -> "Your balance of ${LkrFormatter.format(bankBalance)} covers this goal."
                            else -> "${LkrFormatter.format(deficit)} left of ${LkrFormatter.format(parsedPrice)}."
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = colors.ink
                    )
                    if (parsedPrice > 0.0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        BudgetProgress(
                            fraction = progressFraction,
                            fillColor = if (isAffordableNow) colors.positive else colors.primary
                        )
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

            // Pinned bottom actions
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.bg)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PrimaryPillButton(
                    text = if (isEdit) "Update goal" else "Save goal",
                    enabled = !isSavingImage && !isSavingGoal,
                    onClick = {
                        if (itemName.isBlank()) {
                            validationError = "Please enter an item name."
                            return@PrimaryPillButton
                        }
                        if (parsedPrice <= 0.0) {
                            validationError = "Please enter a target amount greater than 0."
                            return@PrimaryPillButton
                        }
                        isSavingGoal = true
                        val derivedStoreLabel = storeLabel.ifBlank {
                            runCatching {
                                val host = Uri.parse(
                                    if (storeUrl.startsWith("http")) storeUrl else "https://$storeUrl"
                                ).host.orEmpty().removePrefix("www.")
                                host.replaceFirstChar { it.uppercase() }
                            }.getOrDefault("").ifBlank { "Savings goal" }
                        }
                        sessionCreatedUris
                            .filter { it != imageUri }
                            .forEach { ImageStorageHelper.deleteOwnedImage(context, it) }
                        sessionCreatedUris.clear()
                        onSave(
                            SavingsGoalEntity(
                                id = existingGoal?.id ?: if (goalId > 0L) goalId else 0L,
                                name = itemName.trim(),
                                targetAmount = parsedPrice,
                                allocatedAmount = allocatedAmount,
                                storeUrl = storeUrl.trim(),
                                storeLabel = derivedStoreLabel,
                                imageUri = imageUri,
                                notes = notes.trim(),
                                createdAt = existingGoal?.createdAt ?: System.currentTimeMillis(),
                                isPurchased = existingGoal?.isPurchased ?: false
                            )
                        )
                    },
                    modifier = Modifier.testTag("save_goal_button")
                )

                TextButton(
                    onClick = discardAndCleanup,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Discard",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.muted
                    )
                }
            }
        }
    }

    if (showWebUrlDialog) {
        var urlInput by remember { mutableStateOf(imageUri ?: "") }
        Dialog(onDismissRequest = { showWebUrlDialog = false }) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = colors.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Image URL",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink
                    )
                    PocketInputField(
                        label = "Product image URL",
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        placeholder = "https://…"
                    )
                    PrimaryPillButton(
                        text = "Use image",
                        onClick = {
                            val trimmed = urlInput.trim()
                            showWebUrlDialog = false
                            if (trimmed.isNotBlank()) {
                                if (trimmed.startsWith("http://", ignoreCase = true) ||
                                    trimmed.startsWith("https://", ignoreCase = true)
                                ) {
                                    isSavingImage = true
                                    validationError = null
                                    scope.launch {
                                        val persisted = ImageStorageHelper.persistImageFromUrl(
                                            context = context,
                                            urlString = trimmed,
                                            subdirectory = ImageStorageHelper.GOAL_IMAGES_DIR
                                        )
                                        isSavingImage = false
                                        if (persisted != null) {
                                            sessionCreatedUris.add(persisted)
                                            imageUri = persisted
                                        } else {
                                            imageUri = trimmed
                                        }
                                    }
                                } else {
                                    imageUri = trimmed
                                }
                            }
                        }
                    )
                    TextButton(
                        onClick = { showWebUrlDialog = false },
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
