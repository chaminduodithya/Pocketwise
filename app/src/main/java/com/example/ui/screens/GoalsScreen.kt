package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.local.SavingsGoalEntity
import com.example.ui.components.PocketInputField
import com.example.ui.theme.BudgetProgress
import com.example.ui.theme.PocketCard
import com.example.ui.theme.PocketInsetDivider
import com.example.ui.theme.PocketMotion
import com.example.ui.theme.PocketSectionLabel
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.PrimaryPillButton
import com.example.ui.theme.pocketEntrance
import com.example.ui.theme.pocketPressScale
import com.example.ui.theme.rememberAnimatedDouble
import com.example.ui.theme.rememberReducedMotion
import com.example.util.ImageStorageHelper
import com.example.util.LkrFormatter

@Composable
fun GoalsScreen(
    goals: List<SavingsGoalEntity>,
    bankBalance: Double,
    onEditGoal: (Long) -> Unit,
    onDeleteGoal: (SavingsGoalEntity) -> Unit,
    onAllocateGoal: (SavingsGoalEntity, Double) -> Unit,
    onMarkBought: (SavingsGoalEntity) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    val reducedMotion = rememberReducedMotion()
    var entered by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { entered = true }

    val context = LocalContext.current
    val activeGoals = remember(goals) { goals.filter { !it.isPurchased } }
    val purchasedGoals = remember(goals) { goals.filter { it.isPurchased } }

    val totalWishlistValue = remember(activeGoals) { activeGoals.sumOf { it.targetAmount } }
    val animatedWishlistValue = rememberAnimatedDouble(
        targetValue = totalWishlistValue,
        startFromZero = false
    )
    val readyCount = remember(activeGoals, bankBalance) {
        activeGoals.count { (bankBalance + it.allocatedAmount) >= it.targetAmount }
    }

    var goalToAllocate by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var goalToBuy by remember { mutableStateOf<SavingsGoalEntity?>(null) }
    var goalToDelete by remember { mutableStateOf<SavingsGoalEntity?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Flat Wishlist Summary Card
            item(key = "goals_summary_card") {
                PocketCard(modifier = Modifier.pocketEntrance(entered, delayMillis = 0)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TOTAL WISHLIST",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.muted
                        )
                        if (readyCount > 0) {
                            Surface(
                                shape = CircleShape,
                                color = colors.positiveSoft
                            ) {
                                Text(
                                    text = "$readyCount ready",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
                                    color = colors.positive,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = LkrFormatter.format(animatedWishlistValue),
                        style = MaterialTheme.typography.displaySmall,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = when (activeGoals.size) {
                            0 -> "No active goals yet"
                            1 -> "1 item planned against your balance"
                            else -> "${activeGoals.size} items planned against your balance"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                }
            }

            if (activeGoals.isEmpty()) {
                item(key = "goals_empty_state") {
                    PocketCard(
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp),
                        modifier = Modifier.pocketEntrance(entered, delayMillis = 60)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Nothing on your wishlist yet.",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Tap the bar below to save something you want to buy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(activeGoals, key = { _, g -> g.id }) { idx, goal ->
                    GoalWishlistCard(
                        goal = goal,
                        bankBalance = bankBalance,
                        onEdit = { onEditGoal(goal.id) },
                        onDelete = { goalToDelete = goal },
                        onOpenLink = {
                            val rawUrl = goal.storeUrl.trim()
                            if (rawUrl.isEmpty()) {
                                onShowMessage("No store link saved for this goal")
                            } else {
                                val formattedUrl = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
                                    rawUrl
                                } else {
                                    "https://$rawUrl"
                                }
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(formattedUrl)))
                                }.onFailure {
                                    onShowMessage("Could not open link")
                                }
                            }
                        },
                        onBoughtClick = { goalToBuy = goal },
                        onAllocateClick = { goalToAllocate = goal },
                        modifier = Modifier
                            .then(
                                if (reducedMotion) Modifier else Modifier.animateItem(
                                    fadeInSpec = tween(260, easing = PocketMotion.EaseOut),
                                    fadeOutSpec = tween(180),
                                    placementSpec = tween(260, easing = PocketMotion.EaseOut)
                                )
                            )
                            .pocketEntrance(
                                visible = entered,
                                delayMillis = 60 + (idx.coerceAtMost(5) * PocketMotion.StaggerMs)
                            )
                    )
                }
            }

            if (purchasedGoals.isNotEmpty()) {
                item(key = "goals_purchased_section") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.pocketEntrance(
                            visible = entered,
                            delayMillis = 120 + (activeGoals.size.coerceAtMost(4) * PocketMotion.StaggerMs)
                        )
                    ) {
                        PocketSectionLabel(text = "Purchased · ${purchasedGoals.size}")
                        PocketCard(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
                        ) {
                            purchasedGoals.forEachIndexed { idx, goal ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 64.dp)
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = colors.positive,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column {
                                            Text(
                                                text = goal.name,
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                                color = colors.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = LkrFormatter.format(goal.targetAmount),
                                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                color = colors.muted
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = { goalToDelete = goal },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            text = "Remove",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.negative
                                        )
                                    }
                                }
                                if (idx < purchasedGoals.lastIndex) {
                                    PocketInsetDivider(startIndent = 34.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (goalToAllocate != null) {
        AllocateGoalDialog(
            goal = goalToAllocate!!,
            onDismiss = { goalToAllocate = null },
            onConfirm = { amount ->
                onAllocateGoal(goalToAllocate!!, amount)
                onShowMessage("Reserved ${LkrFormatter.format(amount)} toward ${goalToAllocate!!.name}")
                goalToAllocate = null
            }
        )
    }

    if (goalToBuy != null) {
        val g = goalToBuy!!
        Dialog(onDismissRequest = { goalToBuy = null }) {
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
                        text = "Mark as bought?",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink
                    )
                    Text(
                        text = "Record an expense of ${LkrFormatter.format(g.targetAmount)} for \"${g.name}\" and deduct it from your balance.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.muted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    PrimaryPillButton(
                        text = "Confirm purchase",
                        onClick = {
                            onMarkBought(g)
                            onShowMessage("Purchased ${g.name}!")
                            goalToBuy = null
                        }
                    )
                    TextButton(
                        onClick = { goalToBuy = null },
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

    if (goalToDelete != null) {
        val g = goalToDelete!!
        Dialog(onDismissRequest = { goalToDelete = null }) {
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
                        text = "Delete goal?",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink
                    )
                    Text(
                        text = "Remove \"${g.name}\" from your wishlist?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.muted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = {
                            onDeleteGoal(g)
                            goalToDelete = null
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
                        onClick = { goalToDelete = null },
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
private fun GoalWishlistCard(
    goal: SavingsGoalEntity,
    bankBalance: Double,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenLink: () -> Unit,
    onBoughtClick: () -> Unit,
    onAllocateClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    val context = LocalContext.current
    val effectiveAmount = (bankBalance + goal.allocatedAmount).coerceAtMost(goal.targetAmount)
    val fraction = if (goal.targetAmount > 0.0) {
        (effectiveAmount / goal.targetAmount).toFloat().coerceIn(0f, 1f)
    } else 0f
    val isReady = fraction >= 1f
    val remaining = (goal.targetAmount - effectiveAmount).coerceAtLeast(0.0)

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("goal_card_${goal.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Cover photo with flat pill badges
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.85f)
                    .background(colors.surfaceMuted)
            ) {
                if (!goal.imageUri.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(ImageStorageHelper.toCoilModel(goal.imageUri))
                            .crossfade(true)
                            .build(),
                        contentDescription = goal.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        error = {
                            GoalImagePlaceholder(goalName = goal.name, isUnavailable = true)
                        }
                    )
                } else {
                    GoalImagePlaceholder(goalName = goal.name)
                }

                // Solid status pill top-left (no glass/translucency)
                Surface(
                    shape = CircleShape,
                    color = if (isReady) colors.positiveSoft else colors.surface,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                ) {
                    Text(
                        text = if (isReady) "Ready to buy" else "${(fraction * 100).toInt()}% funded",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
                        color = if (isReady) colors.positive else colors.ink,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                // Edit & delete icon buttons top-right with 48dp touch targets
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("edit_goal_${goal.id}")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.surface,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit goal",
                                    tint = colors.ink,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_goal_${goal.id}")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.surface,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Delete goal",
                                    tint = colors.negative,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = goal.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = goal.storeLabel.ifBlank { "Savings goal" },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = LkrFormatter.format(goal.targetAmount),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.ink
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BudgetProgress(
                        fraction = fraction,
                        fillColor = if (isReady) colors.positive else colors.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isReady) {
                                "You can afford this now"
                            } else {
                                "${LkrFormatter.format(remaining)} left of ${LkrFormatter.format(goal.targetAmount)}"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = if (isReady) colors.positive else colors.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (goal.allocatedAmount > 0.0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${LkrFormatter.format(goal.allocatedAmount)} reserved",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.muted,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val linkInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = onOpenLink,
                        interactionSource = linkInteraction,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.surfaceMuted,
                            contentColor = colors.ink
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .pocketPressScale(linkInteraction)
                    ) {
                        Text("Open link", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    if (isReady) {
                        val buyInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = onBoughtClick,
                            interactionSource = buyInteraction,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .pocketPressScale(buyInteraction)
                                .testTag("goal_bought_${goal.id}")
                        ) {
                            Text("Mark bought", style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        val allocInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = onAllocateClick,
                            interactionSource = allocInteraction,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .pocketPressScale(allocInteraction)
                                .testTag("goal_allocate_${goal.id}")
                        ) {
                            Text("Reserve", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalImagePlaceholder(
    goalName: String,
    isUnavailable: Boolean = false
) {
    val colors = PocketTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surfaceMuted),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Flag,
                contentDescription = null,
                tint = colors.muted,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = goalName,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isUnavailable) {
                Text(
                    text = "Photo unavailable · tap edit to re-upload",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.negative,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun AllocateGoalDialog(
    goal: SavingsGoalEntity,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    val colors = PocketTheme.colors
    var amountText by remember { mutableStateOf("10000") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface,
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Reserve money",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink
                    )
                    Text(
                        text = "Set aside funds for \"${goal.name}\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                }

                PocketInputField(
                    label = "Amount (LKR)",
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    prefix = "LKR",
                    placeholder = "10000",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5000, 10000, 25000).forEach { preset ->
                        val presetInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = { amountText = preset.toString() },
                            interactionSource = presetInteraction,
                            shape = CircleShape,
                            color = colors.surfaceMuted,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .pocketPressScale(presetInteraction)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Text(
                                    text = "+${preset / 1000}k",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.ink
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    PrimaryPillButton(
                        text = "Reserve funds",
                        onClick = {
                            val value = amountText.toDoubleOrNull() ?: 0.0
                            if (value > 0.0) onConfirm(value)
                        }
                    )
                    TextButton(
                        onClick = onDismiss,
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
