package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.PrimaryPillButton
import java.util.Locale

data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    BottomNavItem("activity", "Activity", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    BottomNavItem("goals", "Goals", Icons.Rounded.Flag, Icons.Outlined.Flag),
    BottomNavItem("insights", "Insights", Icons.Rounded.PieChart, Icons.Outlined.PieChart),
    BottomNavItem("settings", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
)

@Composable
fun ProfileAvatar(
    userName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("profile_avatar_button"),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_profile_avatar_minimal_1795417639564),
            contentDescription = "${userName.ifBlank { "Your" }} profile avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .scale(1.22f)
        )
    }
}

/**
 * Quiet Muse-style top bar on warm paper: bold title + muted plain-language subtitle
 * on the left, optional single icon button (e.g. profile avatar) on the right.
 */
@Composable
fun FinanceTabTopBar(
    title: String,
    subtitle: String,
    userName: String,
    showProfileAvatar: Boolean = false,
    onProfileClick: () -> Unit = {}
) {
    val colors = PocketTheme.colors
    Surface(
        color = colors.bg,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (showProfileAvatar) {
                Spacer(modifier = Modifier.width(8.dp))
                ProfileAvatar(userName = userName, onClick = onProfileClick)
            }
        }
    }
}

/**
 * Quiet stack-screen top bar on warm paper with back chevron and bold title.
 */
@Composable
fun FinanceStackTopBar(
    title: String,
    onBackClick: () -> Unit,
    subtitle: String? = null
) {
    val colors = PocketTheme.colors
    Surface(
        color = colors.bg,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Go back",
                    tint = colors.ink
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Flat white Muse-style 5-tab bottom bar. No indicator pill behind the icon:
 * primary colour marks selection; faint marks inactive.
 */
@Composable
fun FinanceBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    val colors = PocketTheme.colors
    Surface(
        color = colors.surface,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(68.dp)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            bottomNavItems.forEach { item ->
                val selected = currentRoute == item.route
                val tint = if (selected) colors.primary else colors.faint
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onNavigate(item.route) }
                        .padding(vertical = 8.dp)
                        .testTag("nav_tab_${item.route}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        tint = tint,
                        modifier = Modifier.size(23.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            letterSpacing = 0.sp
                        ),
                        color = if (selected) colors.primary else colors.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Borderless Muse-style input container: surfaceMuted fill, radius 16dp, caption label above.
 */
@Composable
fun PocketInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    inputTestTag: String? = null,
    prefix: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    errorText: String? = null,
    optional: Boolean = false
) {
    val colors = PocketTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = colors.muted
            )
            if (optional) {
                Text(
                    text = "Optional",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.faint
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surfaceMuted,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
            ) {
                if (!prefix.isNullOrBlank()) {
                    Text(
                        text = prefix,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.muted
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty() && placeholder.isNotEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.faint
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = singleLine,
                        minLines = minLines,
                        maxLines = maxLines,
                        keyboardOptions = keyboardOptions,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink),
                        cursorBrush = SolidColor(colors.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (inputTestTag != null) Modifier.testTag(inputTestTag) else Modifier)
                    )
                }
            }
        }

        if (!errorText.isNullOrBlank()) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = colors.negative,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}

@Composable
fun SetBalanceDialog(
    currentBalance: Double,
    currentBankName: String,
    onDismiss: () -> Unit,
    onSave: (Double, String) -> Unit
) {
    val colors = PocketTheme.colors
    var balanceText by remember {
        mutableStateOf(String.format(Locale.US, "%.2f", currentBalance))
    }
    var bankText by remember { mutableStateOf(currentBankName) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Set balance",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink
                    )
                    Text(
                        text = "Update your current bank balance in LKR.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                }

                PocketInputField(
                    label = "Balance (LKR)",
                    value = balanceText,
                    onValueChange = {
                        balanceText = it
                        errorMsg = null
                    },
                    prefix = "LKR",
                    placeholder = "0.00",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    errorText = errorMsg,
                    inputTestTag = "balance_input"
                )

                PocketInputField(
                    label = "Bank or account name",
                    value = bankText,
                    onValueChange = { bankText = it },
                    placeholder = "e.g. Commercial Bank",
                    inputTestTag = "bank_name_input"
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    PrimaryPillButton(
                        text = "Save balance",
                        onClick = {
                            val parsed = balanceText.replace(",", "").trim().toDoubleOrNull()
                            if (parsed == null || parsed < 0.0) {
                                errorMsg = "Enter a valid amount of 0 or more"
                            } else {
                                onSave(parsed, bankText.ifBlank { currentBankName })
                            }
                        },
                        modifier = Modifier.testTag("save_balance_confirm")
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

@Composable
fun EditProfileDialog(
    currentName: String,
    currentBank: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val colors = PocketTheme.colors
    var nameText by remember { mutableStateOf(currentName) }
    var bankText by remember { mutableStateOf(currentBank) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_profile_avatar_minimal_1795417639564),
                    contentDescription = "Profile illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .scale(1.22f)
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Your profile",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink
                    )
                    Text(
                        text = "Everything stays on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                }

                PocketInputField(
                    label = "Display name",
                    value = nameText,
                    onValueChange = { nameText = it },
                    placeholder = "Your name"
                )

                PocketInputField(
                    label = "Primary bank",
                    value = bankText,
                    onValueChange = { bankText = it },
                    placeholder = "e.g. Commercial Bank"
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    PrimaryPillButton(
                        text = "Save",
                        onClick = {
                            onSave(
                                nameText.ifBlank { currentName },
                                bankText.ifBlank { currentBank }
                            )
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

@Composable
fun SetSalaryBudgetDialog(
    currentSalaryBudget: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    val colors = PocketTheme.colors
    var salaryText by remember {
        mutableStateOf(
            if (currentSalaryBudget > 0.0) String.format(Locale.US, "%.2f", currentSalaryBudget) else ""
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "50/30/20 salary",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink
                    )
                    Text(
                        text = "Enter your monthly take-home pay for 50% needs, 30% wants and 20% savings, or follow logged income automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                }

                PocketInputField(
                    label = "Monthly salary (LKR)",
                    value = salaryText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1) {
                            salaryText = cleaned
                            errorMsg = null
                        }
                    },
                    prefix = "LKR",
                    placeholder = "85000",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    errorText = errorMsg,
                    inputTestTag = "salary_budget_input"
                )

                Button(
                    onClick = { onSave(0.0) },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surfaceMuted,
                        contentColor = colors.ink
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("salary_budget_auto_button")
                ) {
                    Text("Follow monthly income automatically", style = MaterialTheme.typography.labelLarge)
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    PrimaryPillButton(
                        text = "Save salary",
                        onClick = {
                            val parsed = salaryText.replace(",", "").trim().toDoubleOrNull()
                            if (parsed == null || parsed <= 0.0) {
                                errorMsg = "Enter a salary above 0, or choose auto."
                            } else {
                                onSave(parsed)
                            }
                        },
                        modifier = Modifier.testTag("save_salary_budget_confirm")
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
