package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.CapturedTransactionEntity
import com.example.data.local.TransactionType
import com.example.data.preferences.UserPrefs
import com.example.service.BankNotificationListenerService
import com.example.ui.theme.SereneTheme
import com.example.util.DateFormatters
import com.example.util.LkrFormatter
import kotlinx.coroutines.launch

private data class SampleAlertPreset(
    val chipLabel: String,
    val sourceTitle: String,
    val text: String
)

private val sampleAlerts = listOf(
    SampleAlertPreset(
        chipLabel = "ComBank Spend",
        sourceTitle = "COMB ALERT",
        text = "Your A/C 8001234567 has been debited with LKR 2,450.00 at KEELLS SUPER COLOMBO 03. Avl Bal: LKR 140,050.00"
    ),
    SampleAlertPreset(
        chipLabel = "Sampath Card",
        sourceTitle = "Sampath Bank",
        text = "Card ending 5544 charged LKR 3,490.00 at DIALOG BROADBAND on 20/12/2026. Avail Bal: LKR 95,000.00"
    ),
    SampleAlertPreset(
        chipLabel = "Salary Credit",
        sourceTitle = "HNB Alert",
        text = "HNB Alert: LKR 85,000.00 credited to AC ****4521 Salary from VIRTUSA SL. Avl Bal LKR 142,500.00"
    ),
    SampleAlertPreset(
        chipLabel = "OTP (Ignored)",
        sourceTitle = "COMB ALERT",
        text = "OTP for Commercial Bank online transaction of LKR 12,000.00 is 482910. Do not share."
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoCaptureScreen(
    userPrefs: UserPrefs,
    capturedItems: List<CapturedTransactionEntity>,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleAutoSave: (Boolean) -> Unit,
    onUpdateSources: (sms: Boolean, banks: Boolean, wallets: Boolean) -> Unit,
    onApprove: (CapturedTransactionEntity) -> Unit,
    onApproveAll: () -> Unit,
    onEditCaptured: (CapturedTransactionEntity) -> Unit,
    onDismiss: (Long) -> Unit,
    onTestAndQueue: suspend (sampleText: String, sourceTitle: String) -> Result<CapturedTransactionEntity>,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasNotificationAccess by remember {
        mutableStateOf(BankNotificationListenerService.isNotificationAccessEnabled(context))
    }
    var showTester by remember { mutableStateOf(false) }
    var testSourceTitle by remember { mutableStateOf(sampleAlerts.first().sourceTitle) }
    var testBodyText by remember { mutableStateOf(sampleAlerts.first().text) }
    var testFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    // Automatically re-check notification access whenever user returns from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationAccess = BankNotificationListenerService.isNotificationAccessEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun openNotificationListenerSettings() {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }.onFailure {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS))
            }.onFailure {
                onShowMessage("Could not open Android Notification Access settings")
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Permission & Privacy Status Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (hasNotificationAccess) {
                            SereneTheme.colors.incomeContainer.copy(alpha = 0.5f)
                        } else {
                            SereneTheme.colors.surfaceContainerLow
                        }
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (hasNotificationAccess) SereneTheme.colors.income
                                        else MaterialTheme.colorScheme.primaryContainer
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (hasNotificationAccess) {
                                        Icons.Outlined.NotificationsActive
                                    } else {
                                        Icons.Outlined.NotificationsOff
                                    },
                                    contentDescription = null,
                                    tint = if (hasNotificationAccess) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (hasNotificationAccess) {
                                        "Notification Access Connected"
                                    } else {
                                        "Enable Notification Access"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (hasNotificationAccess) {
                                        "Pocketwise can read incoming bank alerts locally on this device."
                                    } else {
                                        "Required so Pocketwise can detect bank app & SMS transaction alerts."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SereneTheme.colors.surfaceContainerLowest.copy(alpha = 0.85f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = SereneTheme.colors.income,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "100% on-device privacy. OTPs, promos, and declined alerts are automatically ignored. Nothing leaves your phone.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (!hasNotificationAccess) {
                            Button(
                                onClick = ::openNotificationListenerSettings,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("open_notification_access_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Grant Notification Access")
                            }
                        } else {
                            OutlinedButton(
                                onClick = ::openNotificationListenerSettings,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("manage_notification_access_button")
                            ) {
                                Text("Manage Android Permission")
                            }
                        }
                    }
                }
            }

            // Auto-Capture Controls Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SereneTheme.colors.surfaceContainerLow),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "CAPTURE SETTINGS",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )

                        ToggleSettingItem(
                            icon = Icons.Outlined.AutoAwesome,
                            title = "Auto-Capture Bank Alerts",
                            subtitle = "Scan bank app, wallet, and SMS notifications for LKR amounts",
                            checked = userPrefs.autoCaptureEnabled,
                            tag = "auto_capture_master_switch",
                            onCheckedChange = { enabled ->
                                onToggleEnabled(enabled)
                                if (enabled && !hasNotificationAccess) {
                                    onShowMessage("Grant Notification Access above to start capturing live alerts")
                                }
                            }
                        )

                        ToggleSettingItem(
                            icon = Icons.Outlined.CheckCircle,
                            title = "Auto-Save Directly to Ledger",
                            subtitle = if (userPrefs.autoCaptureAutoSave) {
                                "Adds detected alerts immediately and updates balance"
                            } else {
                                "Off (recommended): hold alerts in Review Queue first"
                            },
                            checked = userPrefs.autoCaptureAutoSave,
                            tag = "auto_capture_autosave_switch",
                            onCheckedChange = onToggleAutoSave
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Sources to listen to",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = userPrefs.autoCaptureSms,
                                    onClick = {
                                        onUpdateSources(
                                            !userPrefs.autoCaptureSms,
                                            userPrefs.autoCaptureBanks,
                                            userPrefs.autoCaptureWallets
                                        )
                                    },
                                    label = { Text("SMS Alerts") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (userPrefs.autoCaptureSms) Icons.Outlined.Check else Icons.Outlined.Sms,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SereneTheme.colors.primaryFixed,
                                        selectedLabelColor = SereneTheme.colors.onPrimaryFixed
                                    ),
                                    modifier = Modifier.testTag("source_chip_sms")
                                )
                                FilterChip(
                                    selected = userPrefs.autoCaptureBanks,
                                    onClick = {
                                        onUpdateSources(
                                            userPrefs.autoCaptureSms,
                                            !userPrefs.autoCaptureBanks,
                                            userPrefs.autoCaptureWallets
                                        )
                                    },
                                    label = { Text("Bank Apps") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (userPrefs.autoCaptureBanks) Icons.Outlined.Check else Icons.Outlined.AccountBalance,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SereneTheme.colors.primaryFixed,
                                        selectedLabelColor = SereneTheme.colors.onPrimaryFixed
                                    ),
                                    modifier = Modifier.testTag("source_chip_banks")
                                )
                                FilterChip(
                                    selected = userPrefs.autoCaptureWallets,
                                    onClick = {
                                        onUpdateSources(
                                            userPrefs.autoCaptureSms,
                                            userPrefs.autoCaptureBanks,
                                            !userPrefs.autoCaptureWallets
                                        )
                                    },
                                    label = { Text("Wallet Apps") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (userPrefs.autoCaptureWallets) Icons.Outlined.Check else Icons.Outlined.AccountBalanceWallet,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SereneTheme.colors.primaryFixed,
                                        selectedLabelColor = SereneTheme.colors.onPrimaryFixed
                                    ),
                                    modifier = Modifier.testTag("source_chip_wallets")
                                )
                            }
                            Text(
                                text = "Supports Commercial Bank, Sampath, HNB, BOC, People's Bank, NTB, FriMi, Seylan, DFCC, NDB, Genie, eZ Cash, mCash & LANKAQR.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Review Queue Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Inbox,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "PENDING REVIEW (${capturedItems.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (capturedItems.size > 1) {
                        TextButton(
                            onClick = onApproveAll,
                            modifier = Modifier.testTag("approve_all_captured_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DoneAll,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Approve All")
                        }
                    }
                }
            }

            if (capturedItems.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SereneTheme.colors.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(SereneTheme.colors.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Inbox,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                text = "No captured alerts waiting",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "When a bank or SMS payment alert arrives, it will show up here ready to approve in one tap.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(capturedItems, key = { it.id }) { item ->
                    CapturedAlertCard(
                        item = item,
                        onApprove = { onApprove(item) },
                        onEdit = { onEditCaptured(item) },
                        onDismiss = { onDismiss(item.id) }
                    )
                }
            }

            // Test Parser Tool (Collapsible)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SereneTheme.colors.surfaceContainerLow),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Surface(
                            onClick = { showTester = !showTester },
                            color = SereneTheme.colors.surfaceContainerLowest,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("toggle_alert_tester_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Science,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Test Alert Parser",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Paste a bank SMS or try a sample alert",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (showTester) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = if (showTester) "Collapse tester" else "Expand tester",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        AnimatedVisibility(visible = showTester) {
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    sampleAlerts.forEach { preset ->
                                        FilterChip(
                                            selected = testBodyText == preset.text,
                                            onClick = {
                                                testSourceTitle = preset.sourceTitle
                                                testBodyText = preset.text
                                                testFeedback = null
                                            },
                                            label = { Text(preset.chipLabel, maxLines = 1) }
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = testSourceTitle,
                                    onValueChange = {
                                        testSourceTitle = it
                                        testFeedback = null
                                    },
                                    label = { Text("Sender / Bank App Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = testBodyText,
                                    onValueChange = {
                                        testBodyText = it
                                        testFeedback = null
                                    },
                                    label = { Text("Notification / SMS text") },
                                    minLines = 3,
                                    maxLines = 5,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("test_alert_text_input")
                                )

                                testFeedback?.let { (isSuccess, msg) ->
                                    Text(
                                        text = msg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSuccess) SereneTheme.colors.income else MaterialTheme.colorScheme.error
                                    )
                                }

                                Button(
                                    onClick = {
                                        scope.launch {
                                            val result = onTestAndQueue(testBodyText, testSourceTitle)
                                            result.fold(
                                                onSuccess = { item ->
                                                    val sign = if (item.type == TransactionType.INCOME) "+" else "–"
                                                    testFeedback = true to "Detected: ${item.title} ($sign ${LkrFormatter.format(item.amount)}) → ${item.suggestedCategory}"
                                                },
                                                onFailure = { err ->
                                                    testFeedback = false to (err.message ?: "Alert ignored")
                                                }
                                            )
                                        }
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("test_alert_submit_button")
                                ) {
                                    Text("Parse & Add to Review Queue")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleSettingItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SereneTheme.colors.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(SereneTheme.colors.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.testTag(tag)
            )
        }
    }
}

@Composable
private fun CapturedAlertCard(
    item: CapturedTransactionEntity,
    onApprove: () -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    val isIncome = item.type == TransactionType.INCOME
    val accentColor = if (isIncome) SereneTheme.colors.income else SereneTheme.colors.expense

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SereneTheme.colors.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("captured_alert_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isIncome) SereneTheme.colors.incomeContainer
                            else SereneTheme.colors.expenseContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isIncome) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.sourceLabel} • ${DateFormatters.formatTime(item.timestamp)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = LkrFormatter.formatSigned(item.amount, isIncome = isIncome),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = accentColor
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = SereneTheme.colors.primaryFixed.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = item.suggestedCategory,
                        style = MaterialTheme.typography.labelSmall,
                        color = SereneTheme.colors.onPrimaryFixed,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = SereneTheme.colors.surfaceContainerHigh
                ) {
                    Text(
                        text = item.paymentMethod,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SereneTheme.colors.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = item.rawText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onApprove,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("approve_captured_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Approve")
                }

                OutlinedButton(
                    onClick = onEdit,
                    shape = CircleShape,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("edit_captured_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit")
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dismiss_captured_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Dismiss alert",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
