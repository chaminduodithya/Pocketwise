package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.CapturedTransactionEntity
import com.example.data.local.TransactionType
import com.example.data.preferences.UserPrefs
import com.example.service.BankNotificationListenerService
import com.example.ui.components.PocketInputField
import com.example.ui.theme.AttentionBanner
import com.example.ui.theme.PocketCard
import com.example.ui.theme.PocketInsetDivider
import com.example.ui.theme.PocketSectionLabel
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.PrimaryPillButton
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
    val colors = PocketTheme.colors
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
            // Yellow AttentionBanner when access isn't granted; calm green card when connected
            item {
                if (!hasNotificationAccess) {
                    AttentionBanner(
                        text = "Turn on Notification Access so Pocketwise can read bank alerts",
                        buttonLabel = "Enable",
                        onButtonClick = ::openNotificationListenerSettings,
                        modifier = Modifier.testTag("open_notification_access_button")
                    )
                } else {
                    PocketCard(
                        containerColor = colors.surface,
                        onClick = ::openNotificationListenerSettings,
                        modifier = Modifier.testTag("manage_notification_access_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = colors.ink,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Connected on this device",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.ink
                                )
                                Text(
                                    text = "Tap to manage Android permission",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.muted
                                )
                            }
                        }
                    }
                }
            }

            // Capture Settings Card
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PocketSectionLabel(text = "Capture settings")
                    PocketCard(contentPadding = PaddingValues(20.dp)) {
                        MuseToggleRow(
                            title = "Auto-capture bank alerts",
                            subtitle = "Detect LKR payments from notifications",
                            checked = userPrefs.autoCaptureEnabled,
                            tag = "auto_capture_master_switch",
                            onCheckedChange = { enabled ->
                                onToggleEnabled(enabled)
                                if (enabled && !hasNotificationAccess) {
                                    onShowMessage("Grant Notification Access above to capture live alerts")
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        PocketInsetDivider(startIndent = 0.dp)
                        Spacer(modifier = Modifier.height(10.dp))
                        MuseToggleRow(
                            title = "Auto-save directly",
                            subtitle = if (userPrefs.autoCaptureAutoSave) {
                                "Adds straight to ledger and updates balance"
                            } else {
                                "Off: hold alerts in queue for review"
                            },
                            checked = userPrefs.autoCaptureAutoSave,
                            tag = "auto_capture_autosave_switch",
                            onCheckedChange = onToggleAutoSave
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        PocketInsetDivider(startIndent = 0.dp)
                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "Sources",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.muted
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SourcePillChip(
                                label = "SMS Alerts",
                                selected = userPrefs.autoCaptureSms,
                                tag = "source_chip_sms",
                                onClick = {
                                    onUpdateSources(!userPrefs.autoCaptureSms, userPrefs.autoCaptureBanks, userPrefs.autoCaptureWallets)
                                }
                            )
                            SourcePillChip(
                                label = "Bank Apps",
                                selected = userPrefs.autoCaptureBanks,
                                tag = "source_chip_banks",
                                onClick = {
                                    onUpdateSources(userPrefs.autoCaptureSms, !userPrefs.autoCaptureBanks, userPrefs.autoCaptureWallets)
                                }
                            )
                            SourcePillChip(
                                label = "Wallet Apps",
                                selected = userPrefs.autoCaptureWallets,
                                tag = "source_chip_wallets",
                                onClick = {
                                    onUpdateSources(userPrefs.autoCaptureSms, userPrefs.autoCaptureBanks, !userPrefs.autoCaptureWallets)
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = colors.muted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "OTPs and promos are ignored. Everything stays on your phone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }
                    }
                }
            }

            // Review Queue Header
            item {
                PocketSectionLabel(
                    text = "Pending review · ${capturedItems.size}",
                    trailing = {
                        if (capturedItems.size > 1) {
                            Text(
                                text = "Approve all",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.primary,
                                modifier = Modifier
                                    .clickable(onClick = onApproveAll)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("approve_all_captured_button")
                            )
                        }
                    }
                )
            }

            if (capturedItems.isEmpty()) {
                item {
                    PocketCard(contentPadding = PaddingValues(horizontal = 24.dp, vertical = 28.dp)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "All caught up",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.ink
                            )
                            Text(
                                text = "Incoming bank or SMS alerts will appear here ready to approve.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }
                    }
                }
            } else {
                items(capturedItems, key = { it.id }) { item ->
                    MuseCapturedAlertCard(
                        item = item,
                        onApprove = { onApprove(item) },
                        onEdit = { onEditCaptured(item) },
                        onDismiss = { onDismiss(item.id) }
                    )
                }
            }

            // Collapsible Test Alert Parser
            item {
                PocketCard(contentPadding = PaddingValues(20.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { showTester = !showTester }
                            .testTag("toggle_alert_tester_button"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.primarySoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Science,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Test alert parser",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = colors.ink
                                )
                                Text(
                                    text = "Try a sample SMS or paste your own",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.muted
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showTester) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (showTester) "Collapse tester" else "Expand tester",
                            tint = colors.faint
                        )
                    }

                    AnimatedVisibility(visible = showTester) {
                        Column(
                            modifier = Modifier.padding(top = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                sampleAlerts.forEach { preset ->
                                    SourcePillChip(
                                        label = preset.chipLabel,
                                        selected = testBodyText == preset.text,
                                        onClick = {
                                            testSourceTitle = preset.sourceTitle
                                            testBodyText = preset.text
                                            testFeedback = null
                                        }
                                    )
                                }
                            }

                            PocketInputField(
                                label = "Sender or bank app",
                                value = testSourceTitle,
                                onValueChange = {
                                    testSourceTitle = it
                                    testFeedback = null
                                }
                            )

                            PocketInputField(
                                label = "Notification or SMS text",
                                value = testBodyText,
                                onValueChange = {
                                    testBodyText = it
                                    testFeedback = null
                                },
                                singleLine = false,
                                minLines = 3,
                                maxLines = 5,
                                inputTestTag = "test_alert_text_input"
                            )

                            testFeedback?.let { (isSuccess, msg) ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSuccess) colors.ink else colors.negative
                                )
                            }

                            PrimaryPillButton(
                                text = "Parse & add to queue",
                                onClick = {
                                    scope.launch {
                                        val result = onTestAndQueue(testBodyText, testSourceTitle)
                                        result.fold(
                                            onSuccess = { item ->
                                                val sign = if (item.type == TransactionType.INCOME) "+" else "−"
                                                testFeedback = true to "Detected ${item.title} ($sign${LkrFormatter.format(item.amount)}) → ${item.suggestedCategory}"
                                            },
                                            onFailure = { err ->
                                                testFeedback = false to (err.message ?: "Alert ignored")
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("test_alert_submit_button")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MuseToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = PocketTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colors.ink
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.surface,
                uncheckedTrackColor = colors.surfaceMuted,
                uncheckedBorderColor = Color.Transparent
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
private fun SourcePillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String? = null
) {
    val colors = PocketTheme.colors
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) colors.ink else colors.surfaceMuted,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) colors.bg else colors.muted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MuseCapturedAlertCard(
    item: CapturedTransactionEntity,
    onApprove: () -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PocketTheme.colors
    val isIncome = item.type == TransactionType.INCOME
    val tileBg = if (isIncome) colors.positiveSoft else colors.surfaceMuted
    val tileFg = if (isIncome) colors.positive else colors.ink

    PocketCard(modifier = Modifier.testTag("captured_alert_card_${item.id}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(tileBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
                    contentDescription = null,
                    tint = tileFg,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.sourceLabel} · ${DateFormatters.formatTime(item.timestamp)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = LkrFormatter.formatMuseSigned(item.amount, isIncome = isIncome),
                style = MaterialTheme.typography.labelLarge,
                color = if (isIncome) colors.positive else colors.ink
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = CircleShape, color = colors.primarySoft) {
                Text(
                    text = item.suggestedCategory,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
                    color = colors.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Surface(shape = CircleShape, color = colors.surfaceMuted) {
                Text(
                    text = item.paymentMethod,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
                    color = colors.muted,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.surfaceMuted,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = item.rawText,
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(12.dp)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onApprove,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("approve_captured_${item.id}")
            ) {
                Text("Approve", style = MaterialTheme.typography.labelLarge)
            }

            Button(
                onClick = onEdit,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.surfaceMuted,
                    contentColor = colors.ink
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("edit_captured_${item.id}")
            ) {
                Text("Edit", style = MaterialTheme.typography.labelLarge)
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("dismiss_captured_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Dismiss alert",
                    tint = colors.muted
                )
            }
        }
    }
}
