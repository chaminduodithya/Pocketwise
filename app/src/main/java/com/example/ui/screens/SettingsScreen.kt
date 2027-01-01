package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryEntity
import com.example.data.preferences.UserPrefs
import com.example.data.remote.CloudSyncState
import com.example.ui.theme.CategoryTints
import com.example.ui.theme.PocketCard
import com.example.ui.theme.PocketInsetDivider
import com.example.ui.theme.PocketMotion
import com.example.ui.theme.PocketSectionLabel
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.pocketEntrance
import com.example.ui.theme.pocketPressScale
import com.example.ui.theme.rememberReducedMotion
import com.example.util.LkrFormatter
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    userPrefs: UserPrefs,
    categories: List<CategoryEntity>,
    pendingCapturedCount: Int = 0,
    onEditBalanceClick: () -> Unit,
    onEditSalaryBudgetClick: () -> Unit,
    onAutoCaptureClick: () -> Unit,
    onManageCategoriesClick: () -> Unit,
    onThemeSelect: (ThemeMode) -> Unit,
    onGenerateCsv: suspend () -> String,
    onGenerateBackupJson: suspend () -> String,
    onRestoreBackupJson: suspend (String) -> Result<Int>,
    onShowMessage: (String) -> Unit,
    userEmail: String = "",
    syncState: CloudSyncState = CloudSyncState.Idle,
    onSyncNowClick: () -> Unit = {},
    onAccountClick: () -> Unit = {},
    onSignOutClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    val reducedMotion = rememberReducedMotion()
    var entered by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { entered = true }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val csv = onGenerateCsv()
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(csv.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    onShowMessage("Exported CSV ledger successfully")
                }.onFailure {
                    onShowMessage("Failed to export CSV")
                }
            }
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onGenerateBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    onShowMessage("Backup file saved safely")
                }.onFailure {
                    onShowMessage("Failed to write backup file")
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("Empty file")
                }.fold(
                    onSuccess = { jsonText ->
                        val result = onRestoreBackupJson(jsonText)
                        result.fold(
                            onSuccess = { txCount ->
                                onShowMessage("Restored $txCount transactions from backup")
                            },
                            onFailure = {
                                onShowMessage("Invalid backup file format")
                            }
                        )
                    },
                    onFailure = {
                        onShowMessage("Could not read selected backup file")
                    }
                )
            }
        }
    }

    val bankTint = CategoryTints.forCategory("Transport", colors.isDark)
    val salaryTint = CategoryTints.forCategory("Salary", colors.isDark)
    val alertTint = CategoryTints.forCategory("Bills", colors.isDark)
    val catTint = CategoryTints.forCategory("Food", colors.isDark)
    val dataTint = CategoryTints.forCategory("Other", colors.isDark)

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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Money & Budget group
            item(key = "settings_money") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.pocketEntrance(entered, delayMillis = 0)
                ) {
                    PocketSectionLabel(text = "Money & budget")
                    PocketCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                        SettingsRow(
                            icon = Icons.Outlined.AccountBalance,
                            iconTint = bankTint,
                            title = "Bank balance",
                            value = LkrFormatter.format(userPrefs.bankBalance),
                            tag = "settings_edit_balance",
                            onClick = onEditBalanceClick
                        )
                        PocketInsetDivider(startIndent = 58.dp)
                        SettingsRow(
                            icon = Icons.Outlined.Savings,
                            iconTint = salaryTint,
                            title = "50/30/20 salary",
                            value = if (userPrefs.monthlySalaryBudget > 0.0) {
                                LkrFormatter.format(userPrefs.monthlySalaryBudget)
                            } else {
                                "Auto"
                            },
                            tag = "settings_edit_salary_budget",
                            onClick = onEditSalaryBudgetClick
                        )
                        PocketInsetDivider(startIndent = 58.dp)
                        SettingsRow(
                            icon = Icons.Outlined.Payments,
                            iconTint = salaryTint,
                            title = "Currency",
                            value = "LKR",
                            showChevron = false,
                            onClick = null
                        )
                    }
                }
            }

            // Smart Automation & Categories
            item(key = "settings_automation") {
                val alertStatus = when {
                    pendingCapturedCount > 0 -> "$pendingCapturedCount to review"
                    userPrefs.autoCaptureEnabled && userPrefs.autoCaptureAutoSave -> "Auto-saving"
                    userPrefs.autoCaptureEnabled -> "Review queue"
                    else -> "Off"
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.pocketEntrance(entered, delayMillis = 50)
                ) {
                    PocketSectionLabel(text = "Alerts & categories")
                    PocketCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                        SettingsRow(
                            icon = Icons.Outlined.NotificationsActive,
                            iconTint = alertTint,
                            title = "Bank auto-capture",
                            value = alertStatus,
                            valueColor = if (pendingCapturedCount > 0) colors.primary else colors.muted,
                            tag = "settings_auto_capture_row",
                            onClick = onAutoCaptureClick
                        )
                        PocketInsetDivider(startIndent = 58.dp)
                        SettingsRow(
                            icon = Icons.Outlined.Category,
                            iconTint = catTint,
                            title = "Categories",
                            value = "${categories.size}",
                            tag = "manage_categories_button",
                            onClick = onManageCategoriesClick
                        )
                    }
                }
            }

            // Data & Backup group
            item(key = "settings_backup") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.pocketEntrance(entered, delayMillis = 100)
                ) {
                    PocketSectionLabel(text = "Data & backup")
                    PocketCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                        SettingsRow(
                            icon = Icons.Outlined.Download,
                            iconTint = dataTint,
                            title = "Export CSV",
                            subtitle = "Spreadsheet summary",
                            tag = "export_csv_button",
                            onClick = { csvLauncher.launch("pocketwise_export.csv") }
                        )
                        PocketInsetDivider(startIndent = 58.dp)
                        SettingsRow(
                            icon = Icons.Outlined.CloudUpload,
                            iconTint = dataTint,
                            title = "Back up to file",
                            subtitle = "Offline JSON snapshot",
                            tag = "backup_file_button",
                            onClick = { backupLauncher.launch("pocketwise_backup.ftracker") }
                        )
                        PocketInsetDivider(startIndent = 58.dp)
                        SettingsRow(
                            icon = Icons.Outlined.Restore,
                            iconTint = dataTint,
                            title = "Restore from backup",
                            subtitle = "Import .ftracker file",
                            tag = "restore_file_button",
                            onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) }
                        )
                    }
                }
            }

            // Cloud sync group
            item {
                val syncedTimestamp = when (syncState) {
                    is CloudSyncState.Synced -> syncState.lastSyncedMillis
                    else -> userPrefs.lastCloudSyncedMillis
                }
                val syncStatusText = when (syncState) {
                    CloudSyncState.Syncing -> "Syncing…"
                    is CloudSyncState.Error -> syncState.message
                    is CloudSyncState.Synced -> "Synced · ${formatSyncTimestamp(syncState.lastSyncedMillis)}"
                    CloudSyncState.Idle -> if (syncedTimestamp > 0L) {
                        "Synced · ${formatSyncTimestamp(syncedTimestamp)}"
                    } else {
                        "Ready to sync"
                    }
                }
                val syncStatusColor = when (syncState) {
                    CloudSyncState.Syncing -> colors.primary
                    is CloudSyncState.Error -> colors.negative
                    is CloudSyncState.Synced -> colors.positive
                    CloudSyncState.Idle -> colors.muted
                }
                val accountLabel = userEmail.ifBlank { "Pocketwise account" }
                val cloudTint = colors.primarySoft to colors.primary
                val signOutTint = colors.negativeSoft to colors.negative

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.pocketEntrance(entered, delayMillis = 150)
                ) {
                    PocketSectionLabel(text = "Account & cloud sync")
                    PocketCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                        SettingsRow(
                            icon = Icons.Outlined.CloudSync,
                            iconTint = cloudTint,
                            title = accountLabel,
                            subtitle = "$syncStatusText · Manage profile & sign-in",
                            subtitleColor = syncStatusColor,
                            tag = "settings_account_row",
                            onClick = onAccountClick
                        )
                        PocketInsetDivider(startIndent = 58.dp)
                        SettingsRow(
                            icon = Icons.Outlined.Sync,
                            iconTint = cloudTint,
                            title = "Sync now",
                            subtitle = if (syncState is CloudSyncState.Syncing) {
                                "Updating cloud ledger…"
                            } else {
                                "Refresh latest changes from cloud"
                            },
                            value = if (syncState is CloudSyncState.Syncing) "…" else null,
                            tag = "settings_sync_now_row",
                            onClick = if (syncState is CloudSyncState.Syncing) null else onSyncNowClick
                        )
                        PocketInsetDivider(startIndent = 58.dp)
                        SettingsRow(
                            icon = Icons.Outlined.Logout,
                            iconTint = signOutTint,
                            title = "Sign out",
                            titleColor = colors.negative,
                            subtitle = "Clear cached data on this phone",
                            tag = "settings_sign_out_row",
                            onClick = onSignOutClick
                        )
                    }
                }
            }

            // Appearance group
            item(key = "settings_appearance") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.pocketEntrance(entered, delayMillis = 200)
                ) {
                    PocketSectionLabel(text = "Appearance")
                    PocketCard {
                        Text(
                            text = "Theme",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = colors.ink
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = CircleShape,
                            color = colors.surfaceMuted,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val options = remember {
                                listOf(
                                    Triple(ThemeMode.LIGHT, "Light", Icons.Outlined.LightMode),
                                    Triple(ThemeMode.DARK, "Dark", Icons.Outlined.DarkMode),
                                    Triple(ThemeMode.SYSTEM, "System", Icons.Outlined.SettingsBrightness)
                                )
                            }
                            val selectedIndex = options.indexOfFirst { it.first == userPrefs.themeMode }.coerceAtLeast(0)
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp)
                            ) {
                                val gap = 4.dp
                                val segWidth = (maxWidth - gap * 2) / 3f
                                val thumbOffset by animateDpAsState(
                                    targetValue = (segWidth + gap) * selectedIndex,
                                    animationSpec = if (reducedMotion) {
                                        tween(0)
                                    } else {
                                        tween(durationMillis = PocketMotion.CrossfadeMs, easing = PocketMotion.EaseOut)
                                    },
                                    label = "settings_theme_thumb"
                                )
                                Box(
                                    modifier = Modifier
                                        .offset(x = thumbOffset)
                                        .width(segWidth)
                                        .height(48.dp)
                                        .clip(CircleShape)
                                        .background(colors.surface)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(gap)
                                ) {
                                    options.forEach { (mode, label, icon) ->
                                        val selected = userPrefs.themeMode == mode
                                        val interaction = remember { MutableInteractionSource() }
                                        val fg by animateColorAsState(
                                            targetValue = if (selected) colors.ink else colors.muted,
                                            animationSpec = if (reducedMotion) tween(0) else tween(PocketMotion.CrossfadeMs, easing = PocketMotion.EaseOut),
                                            label = "settings_theme_fg"
                                        )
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
                                                ) { onThemeSelect(mode) }
                                                .testTag("theme_option_${mode.name.lowercase()}")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(horizontal = 8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    tint = fg,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                                    ),
                                                    color = fg,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // About group
            item(key = "settings_about") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.pocketEntrance(entered, delayMillis = 250)
                ) {
                    PocketSectionLabel(text = "About")
                    PocketCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surfaceMuted),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = colors.muted,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Pocketwise v1.2.0",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.ink
                                )
                                Text(
                                    text = "Synced privately to your Pocketwise account.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.muted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    iconTint: Pair<Color, Color>,
    title: String,
    titleColor: Color = PocketTheme.colors.ink,
    subtitle: String? = null,
    subtitleColor: Color = PocketTheme.colors.muted,
    value: String? = null,
    valueColor: Color = PocketTheme.colors.muted,
    showChevron: Boolean = true,
    tag: String? = null,
    onClick: (() -> Unit)?
) {
    val colors = PocketTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(
                if (onClick != null) {
                    Modifier
                        .pocketPressScale(interaction, pressedScale = PocketMotion.CardPressScale)
                        .clickable(
                            interactionSource = interaction,
                            indication = LocalIndication.current,
                            onClick = onClick
                        )
                } else {
                    Modifier
                }
            )
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(iconTint.first),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint.second,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (!value.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Medium
                ),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showChevron) {
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = colors.faint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun formatSyncTimestamp(millis: Long): String {
    return SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(millis))
}
