package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.annotation.DrawableRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Notifications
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.ui.theme.PocketMotion
import com.example.ui.theme.pocketPressScale
import com.example.ui.theme.rememberReducedMotion
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.PrimaryPillButton
import java.util.Locale

data class BottomNavItem(
    val route: String,
    val label: String,
    @DrawableRes val selectedIconRes: Int,
    @DrawableRes val unselectedIconRes: Int
)

val bottomNavItems = listOf(
    BottomNavItem("home", "Home", R.drawable.ic_nav_home_filled, R.drawable.ic_nav_home_outlined),
    BottomNavItem("activity", "Activity", R.drawable.ic_nav_activity_filled, R.drawable.ic_nav_activity_outlined),
    BottomNavItem("goals", "Goals", R.drawable.ic_nav_goals_filled, R.drawable.ic_nav_goals_outlined),
    BottomNavItem("insights", "Insights", R.drawable.ic_nav_insights_filled, R.drawable.ic_nav_insights_outlined),
    BottomNavItem("settings", "Settings", R.drawable.ic_nav_settings_filled, R.drawable.ic_nav_settings_outlined)
)

@Composable
fun ProfileAvatar(
    userName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    val initials = remember(userName) {
        val parts = userName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase(Locale.US)
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.US)
            else -> "PW"
        }
    }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("profile_avatar_button"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.primarySoft),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.primary,
                maxLines = 1
            )
        }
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
    showNotificationBell: Boolean = false,
    hasPendingAlerts: Boolean = false,
    useLightAiryStyle: Boolean = false,
    containerColor: Color = PocketTheme.colors.bg,
    onNotificationClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    val colors = PocketTheme.colors
    Surface(
        color = containerColor,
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
                    style = if (useLightAiryStyle) {
                        MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold)
                    } else {
                        MaterialTheme.typography.headlineMedium
                    },
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Normal),
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (showNotificationBell) {
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onNotificationClick)
                        .testTag("home_notifications_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (useLightAiryStyle) Color.White.copy(alpha = 0.68f) else colors.surfaceMuted,
                        border = if (useLightAiryStyle) BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)) else null,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Bank alerts",
                                tint = colors.ink,
                                modifier = Modifier.size(19.dp)
                            )
                            if (hasPendingAlerts) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 7.dp, end = 8.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(colors.primary)
                                )
                            }
                        }
                    }
                }
            }

            if (showProfileAvatar) {
                Spacer(modifier = Modifier.width(2.dp))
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
 * Calm 5-tab bottom navigation bar with outlined -> filled Material icons
 * and a softly sliding, non-bouncy pill indicator behind the selected icon.
 */
@Composable
fun FinanceBottomBar(
    currentRoute: String,
    containerColor: Color = PocketTheme.colors.surface,
    dividerColor: Color = PocketTheme.colors.divider,
    onNavigate: (String) -> Unit
) {
    val colors = PocketTheme.colors
    val reducedMotion = rememberReducedMotion()
    val selectedIndex = remember(currentRoute) {
        bottomNavItems.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    }
    val indicatorColor = if (colors.isDark) {
        colors.primary.copy(alpha = 0.18f)
    } else {
        colors.primarySoft
    }
    val indicatorScale = remember { Animatable(1f) }
    var lastSelectedIndex by remember { mutableIntStateOf(selectedIndex) }

    LaunchedEffect(selectedIndex, reducedMotion) {
        if (selectedIndex != lastSelectedIndex) {
            lastSelectedIndex = selectedIndex
            if (reducedMotion) {
                indicatorScale.snapTo(1f)
            } else {
                indicatorScale.snapTo(0.88f)
                indicatorScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 270, easing = PocketMotion.EaseOut)
                )
            }
        }
    }

    Surface(
        color = containerColor,
        shadowElevation = 0.dp
    ) {
        Column {
            androidx.compose.material3.HorizontalDivider(
                thickness = 1.dp,
                color = dividerColor
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .heightIn(min = 72.dp)
                    .padding(horizontal = 4.dp)
            ) {
                val tabWidth = maxWidth / bottomNavItems.size
                val pillWidth = minOf(56.dp, (tabWidth - 8.dp).coerceAtLeast(36.dp))
                val indicatorOffsetX by animateDpAsState(
                    targetValue = tabWidth * selectedIndex + (tabWidth - pillWidth) / 2,
                    animationSpec = tween(
                        durationMillis = if (reducedMotion) 0 else 270,
                        easing = PocketMotion.EaseOut
                    ),
                    label = "nav_pill_offset_x"
                )

                // Shared sliding soft blue pill aligned with the 32dp icon slot at top = 10dp
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .offset(x = indicatorOffsetX)
                        .size(width = pillWidth, height = 32.dp)
                        .graphicsLayer {
                            scaleX = indicatorScale.value
                            scaleY = indicatorScale.value
                        }
                        .clip(CircleShape)
                        .background(indicatorColor)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    bottomNavItems.forEach { item ->
                        val isSelected = currentRoute == item.route
                        val tabInteraction = remember { MutableInteractionSource() }
                        val iconTint by animateColorAsState(
                            targetValue = if (isSelected) colors.primary else colors.muted,
                            animationSpec = tween(
                                durationMillis = if (reducedMotion) 0 else 240,
                                easing = PocketMotion.EaseOut
                            ),
                            label = "nav_icon_tint_${item.route}"
                        )
                        val labelColor by animateColorAsState(
                            targetValue = if (isSelected) colors.primary else colors.muted,
                            animationSpec = tween(
                                durationMillis = if (reducedMotion) 0 else 240,
                                easing = PocketMotion.EaseOut
                            ),
                            label = "nav_label_color_${item.route}"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1f else 0.94f,
                            animationSpec = tween(
                                durationMillis = if (reducedMotion) 0 else 250,
                                easing = PocketMotion.EaseOut
                            ),
                            label = "nav_icon_scale_${item.route}"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .pocketPressScale(tabInteraction, pressedScale = 0.96f)
                                .clickable(
                                    interactionSource = tabInteraction,
                                    indication = null,
                                    onClick = { onNavigate(item.route) }
                                )
                                .semantics {
                                    role = Role.Tab
                                    selected = isSelected
                                }
                                .padding(top = 10.dp, bottom = 8.dp)
                                .testTag("nav_tab_${item.route}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Top
                        ) {
                            Box(
                                modifier = Modifier.height(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Crossfade(
                                    targetState = isSelected,
                                    animationSpec = tween(
                                        durationMillis = if (reducedMotion) 0 else 240,
                                        easing = PocketMotion.EaseOut
                                    ),
                                    label = "nav_icon_crossfade_${item.route}"
                                ) { active ->
                                    Icon(
                                        painter = painterResource(
                                            id = if (active) item.selectedIconRes else item.unselectedIconRes
                                        ),
                                        contentDescription = item.label,
                                        tint = iconTint,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 12.sp,
                                    lineHeight = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                                    letterSpacing = (-0.15).sp
                                ),
                                color = labelColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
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
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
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

        val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
        var isFocused by remember { mutableStateOf(false) }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surfaceMuted,
            border = if (isFocused) {
                androidx.compose.foundation.BorderStroke(2.dp, if (!errorText.isNullOrBlank()) colors.negative else colors.primary)
            } else if (!errorText.isNullOrBlank()) {
                androidx.compose.foundation.BorderStroke(1.5.dp, colors.negative)
            } else {
                null
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = if (trailingIcon != null) 4.dp else 16.dp,
                        top = if (trailingIcon != null) 4.dp else 14.dp,
                        bottom = if (trailingIcon != null) 4.dp else 14.dp
                    ),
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
                        visualTransformation = visualTransformation,
                        interactionSource = interactionSource,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink),
                        cursorBrush = SolidColor(colors.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused }
                            .then(if (inputTestTag != null) Modifier.testTag(inputTestTag) else Modifier)
                    )
                }
                if (trailingIcon != null) {
                    trailingIcon()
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
            shadowElevation = 0.dp,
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

    val initials = remember(nameText, currentName) {
        val source = nameText.ifBlank { currentName }
        val parts = source.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        when {
            parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase(Locale.US)
            parts.size == 1 -> parts[0].take(2).uppercase(Locale.US)
            else -> "PW"
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface,
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(colors.primarySoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primary,
                        maxLines = 1
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Your profile",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink
                    )
                    Text(
                        text = "Synced privately to your account.",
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
            shadowElevation = 0.dp,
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
