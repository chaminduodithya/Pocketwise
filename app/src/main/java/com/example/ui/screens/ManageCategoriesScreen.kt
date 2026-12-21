package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.local.BudgetBucket
import com.example.data.local.CategoryEntity
import com.example.ui.components.PocketInputField
import com.example.ui.theme.CategoryTints
import com.example.ui.theme.PocketCard
import com.example.ui.theme.PocketInsetDivider
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.PrimaryPillButton
import com.example.util.CategoryIcons

@Composable
fun ManageCategoriesScreen(
    categories: List<CategoryEntity>,
    onAddCategory: (String, String, Long, BudgetBucket) -> Unit,
    onUpdateCategoryBucket: (Long, BudgetBucket) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    var showAddDialog by remember { mutableStateOf(false) }
    var bucketEditCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bg),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                PocketCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${categories.size} categories",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink
                            )
                            Text(
                                text = "Tap any bucket pill to change its 50/30/20 group.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Button(
                            onClick = { showAddDialog = true },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("add_category_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            item {
                PocketCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                    categories.forEachIndexed { idx, cat ->
                        val tint = CategoryTints.forCategory(cat.name, colors.isDark)
                        val (bucketBg, bucketFg) = museBucketChipColors(cat.budgetBucket)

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
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(tint.first),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = CategoryIcons.iconFor(cat.iconKey),
                                        contentDescription = null,
                                        tint = tint.second,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = colors.ink
                                    )
                                    Text(
                                        text = if (cat.isDefault) "Built-in" else "Custom",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.muted
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    onClick = { bucketEditCategory = cat },
                                    shape = CircleShape,
                                    color = bucketBg,
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .testTag("category_bucket_chip_${cat.name}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "${cat.budgetBucket.shortLabel} ${cat.budgetBucket.targetPercent}%",
                                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
                                            color = bucketFg
                                        )
                                    }
                                }

                                if (!cat.isDefault) {
                                    IconButton(
                                        onClick = { onDeleteCategory(cat.id) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "Delete category",
                                            tint = colors.negative,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (idx < categories.lastIndex) {
                            PocketInsetDivider(startIndent = 56.dp)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var selectedIconKey by remember { mutableStateOf("other") }
        var selectedColorHex by remember { mutableLongStateOf(CategoryIcons.availableColorChoices.first()) }
        var selectedBucket by remember { mutableStateOf(BudgetBucket.NEEDS) }

        Dialog(onDismissRequest = { showAddDialog = false }) {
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
                        text = "New category",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink
                    )

                    PocketInputField(
                        label = "Name",
                        value = name,
                        onValueChange = { name = it },
                        placeholder = "e.g. Subscriptions",
                        inputTestTag = "new_category_name_input"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("50/30/20 bucket", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BudgetBucket.entries.forEach { bucket ->
                                val isSelected = selectedBucket == bucket
                                val (bg, fg) = if (isSelected) {
                                    museBucketChipColors(bucket)
                                } else {
                                    colors.surfaceMuted to colors.muted
                                }
                                Surface(
                                    onClick = { selectedBucket = bucket },
                                    shape = CircleShape,
                                    color = bg,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${bucket.shortLabel}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = fg
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Icon", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CategoryIcons.availableIconChoices) { (key, _) ->
                                val selected = selectedIconKey == key
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) colors.ink else colors.surfaceMuted)
                                        .clickable { selectedIconKey = key },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = CategoryIcons.iconFor(key),
                                        contentDescription = key,
                                        tint = if (selected) colors.bg else colors.muted,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tint", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(CategoryIcons.availableColorChoices) { hex ->
                                val selected = selectedColorHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .then(
                                            if (selected) {
                                                Modifier.border(3.dp, colors.ink, CircleShape)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable { selectedColorHex = hex }
                                )
                            }
                        }
                    }

                    PrimaryPillButton(
                        text = "Create category",
                        onClick = {
                            if (name.isNotBlank()) {
                                onAddCategory(name.trim(), selectedIconKey, selectedColorHex, selectedBucket)
                                showAddDialog = false
                            }
                        },
                        modifier = Modifier.testTag("save_new_category_button")
                    )

                    TextButton(
                        onClick = { showAddDialog = false },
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

    if (bucketEditCategory != null) {
        val targetCat = bucketEditCategory!!
        Dialog(onDismissRequest = { bucketEditCategory = null }) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = colors.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = targetCat.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink
                    )
                    Text(
                        text = "Choose its 50/30/20 rule group.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    BudgetBucket.entries.forEach { bucket ->
                        val isSelected = targetCat.budgetBucket == bucket
                        val (bg, fg) = if (isSelected) {
                            museBucketChipColors(bucket)
                        } else {
                            colors.surfaceMuted to colors.ink
                        }
                        Surface(
                            onClick = {
                                onUpdateCategoryBucket(targetCat.id, bucket)
                                bucketEditCategory = null
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = bg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = fg,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${bucket.shortLabel} (${bucket.targetPercent}%)",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = fg
                                    )
                                    Text(
                                        text = bucket.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = fg.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = { bucketEditCategory = null },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Close", color = colors.muted, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun museBucketChipColors(bucket: BudgetBucket): Pair<Color, Color> {
    val colors = PocketTheme.colors
    return when (bucket) {
        BudgetBucket.NEEDS -> colors.primarySoft to colors.primary
        BudgetBucket.WANTS -> CategoryTints.forCategory("Food", colors.isDark)
        BudgetBucket.SAVINGS -> colors.positiveSoft to colors.positive
    }
}
