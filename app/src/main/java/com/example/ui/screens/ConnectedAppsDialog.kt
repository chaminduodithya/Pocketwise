package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.remote.ConnectedAppsApi
import com.example.data.remote.ConnectedOAuthGrant
import com.example.data.remote.ConnectedPat
import com.example.ui.components.PocketInputField
import com.example.ui.theme.PocketInsetDivider
import com.example.ui.theme.PocketTheme
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConnectedAppsDialog(
    initialServerUrl: String,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val colors = PocketTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsRepo = remember(context) { UserPreferencesRepository(context.applicationContext) }

    var serverUrl by remember { mutableStateOf(initialServerUrl) }
    var isLoading by remember { mutableStateOf(false) }
    var isMutating by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var grants by remember { mutableStateOf<List<ConnectedOAuthGrant>>(emptyList()) }
    var tokens by remember { mutableStateOf<List<ConnectedPat>>(emptyList()) }
    var hasLoaded by remember { mutableStateOf(false) }

    var newPatName by remember { mutableStateOf("") }
    var scopeRead by remember { mutableStateOf(true) }
    var scopeWrite by remember { mutableStateOf(true) }
    var scopeDanger by remember { mutableStateOf(false) }
    var expiresDays by remember { mutableIntStateOf(30) }
    var createdPlaintextToken by remember { mutableStateOf<String?>(null) }

    fun loadApps(targetUrl: String) {
        val check = ConnectedAppsApi.normalizeAndValidateBaseUrl(targetUrl)
        if (check.isFailure) {
            errorText = check.exceptionOrNull()?.message
            return
        }
        val normalized = check.getOrThrow()
        errorText = null
        isLoading = true
        scope.launch {
            prefsRepo.setMcpServerUrl(normalized)
            serverUrl = normalized
            val res = ConnectedAppsApi.fetchConnectedApps(normalized)
            isLoading = false
            hasLoaded = true
            res.fold(
                onSuccess = { snapshot ->
                    grants = snapshot.grants
                    tokens = snapshot.tokens
                },
                onFailure = { err ->
                    errorText = err.message ?: "Could not load connected apps."
                }
            )
        }
    }

    LaunchedEffect(Unit) {
        if (initialServerUrl.isNotBlank()) {
            loadApps(initialServerUrl)
        }
    }

    Dialog(
        onDismissRequest = { if (!isMutating) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.divider),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Connected apps & AI",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.ink
                        )
                        Text(
                            text = "Manage OAuth connections and personal access tokens. Revoking blocks access immediately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("connected_apps_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close connected apps",
                            tint = colors.muted
                        )
                    }
                }

                // MCP Server URL setup
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PocketInputField(
                        label = "MCP server URL",
                        value = serverUrl,
                        onValueChange = {
                            serverUrl = it
                            errorText = null
                        },
                        placeholder = "https://your-project.vercel.app",
                        inputTestTag = "connected_apps_server_url_input"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { loadApps(serverUrl) },
                            enabled = !isLoading && !isMutating,
                            shape = CircleShape,
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("connected_apps_refresh_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = colors.onPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(if (hasLoaded) "Refresh" else "Connect")
                            }
                        }
                        if (serverUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val check = ConnectedAppsApi.normalizeAndValidateBaseUrl(serverUrl)
                                    check.fold(
                                        onSuccess = { url ->
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse("$url/apps"))
                                                )
                                            }.onFailure {
                                                onShowMessage("Could not open browser.")
                                            }
                                        },
                                        onFailure = { errorText = it.message }
                                    )
                                },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, colors.divider),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("connected_apps_open_portal_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.OpenInBrowser,
                                    contentDescription = "Open web portal",
                                    tint = colors.ink,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    if (errorText != null) {
                        Text(
                            text = errorText!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.negative
                        )
                    }
                }

                if (hasLoaded && errorText == null) {
                    PocketInsetDivider()

                    // OAuth Clients
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "OAUTH CLIENTS",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.muted
                        )
                        if (grants.isEmpty()) {
                            Text(
                                text = "No OAuth AI assistants connected yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        } else {
                            grants.forEach { grant ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.surfaceMuted,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = grant.clientName,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                color = colors.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Scopes: ${grant.scopes.joinToString(", ")}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.muted
                                            )
                                            Text(
                                                text = "Last used ${formatShortDate(grant.lastUsedAtMillis)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.faint
                                            )
                                        }
                                        TextButton(
                                            enabled = !isMutating,
                                            onClick = {
                                                isMutating = true
                                                scope.launch {
                                                    val res = ConnectedAppsApi.revokeGrant(serverUrl, grant.grantId)
                                                    isMutating = false
                                                    res.fold(
                                                        onSuccess = {
                                                            onShowMessage("Access revoked immediately.")
                                                            loadApps(serverUrl)
                                                        },
                                                        onFailure = { errorText = it.message }
                                                    )
                                                }
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Revoke", color = colors.negative)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PocketInsetDivider()

                    // Personal Access Tokens
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "PERSONAL ACCESS TOKENS",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.muted
                        )
                        if (tokens.isEmpty()) {
                            Text(
                                text = "No personal access tokens created yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        } else {
                            tokens.forEach { pat ->
                                val status = when {
                                    pat.revoked -> "Revoked"
                                    pat.expiresAtMillis < System.currentTimeMillis() -> "Expired"
                                    else -> "Active"
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.surfaceMuted,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${pat.name} ($status)",
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                                color = colors.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = pat.prefix,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                                color = colors.muted
                                            )
                                            Text(
                                                text = "Expires ${formatShortDate(pat.expiresAtMillis)} • ${pat.scopes.joinToString(", ")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.faint
                                            )
                                        }
                                        if (!pat.revoked) {
                                            TextButton(
                                                enabled = !isMutating,
                                                onClick = {
                                                    isMutating = true
                                                    scope.launch {
                                                        val res = ConnectedAppsApi.revokePat(serverUrl, pat.tokenId)
                                                        isMutating = false
                                                        res.fold(
                                                            onSuccess = {
                                                                onShowMessage("Token revoked immediately.")
                                                                loadApps(serverUrl)
                                                            },
                                                            onFailure = { errorText = it.message }
                                                        )
                                                    }
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Revoke", color = colors.negative)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Create new token",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.ink
                        )
                        PocketInputField(
                            label = "Token name",
                            value = newPatName,
                            onValueChange = { newPatName = it },
                            placeholder = "e.g. Muse AI",
                            inputTestTag = "connected_apps_pat_name_input"
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = scopeRead,
                                onClick = { scopeRead = !scopeRead },
                                label = { Text("Read") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            FilterChip(
                                selected = scopeWrite,
                                onClick = { scopeWrite = !scopeWrite },
                                label = { Text("Write") },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                            FilterChip(
                                selected = scopeDanger,
                                onClick = { scopeDanger = !scopeDanger },
                                label = { Text("Danger (reset)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.negativeSoft,
                                    selectedLabelColor = colors.negative
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(7, 30, 90, 365).forEach { days ->
                                FilterChip(
                                    selected = expiresDays == days,
                                    onClick = { expiresDays = days },
                                    label = { Text("${days}d") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        Button(
                            enabled = !isMutating && newPatName.isNotBlank() && (scopeRead || scopeWrite || scopeDanger),
                            shape = CircleShape,
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("connected_apps_create_pat_button"),
                            onClick = {
                                val scopes = buildList {
                                    if (scopeRead) add("pocketwise:read")
                                    if (scopeWrite) add("pocketwise:write")
                                    if (scopeDanger) add("pocketwise:danger")
                                }
                                isMutating = true
                                errorText = null
                                scope.launch {
                                    val res = ConnectedAppsApi.createPat(
                                        rawBaseUrl = serverUrl,
                                        name = newPatName,
                                        scopes = scopes,
                                        expiresInDays = expiresDays
                                    )
                                    isMutating = false
                                    res.fold(
                                        onSuccess = { created ->
                                            createdPlaintextToken = created.plaintextToken
                                            newPatName = ""
                                            scopeDanger = false
                                            onShowMessage("Token created. Copy it now — shown once.")
                                            loadApps(serverUrl)
                                        },
                                        onFailure = { errorText = it.message }
                                    )
                                }
                            }
                        ) {
                            Text("Create token")
                        }

                        if (createdPlaintextToken != null) {
                            val tokenText = createdPlaintextToken!!
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.positiveSoft)
                                    .clickable {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Pocketwise Token", tokenText))
                                        onShowMessage("Token copied to clipboard.")
                                    }
                                    .padding(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Copy now — shown once",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.positive
                                        )
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = "Copy token",
                                            tint = colors.positive,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = tokenText,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                        color = colors.ink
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

private fun formatShortDate(millis: Long): String {
    if (millis <= 0L) return "—"
    return runCatching { DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(millis)) }
        .getOrDefault("—")
}
