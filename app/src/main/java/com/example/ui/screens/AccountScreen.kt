package com.example.ui.screens

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.credentials.CredentialManager
import com.example.data.preferences.UserPrefs
import com.example.ui.auth.AuthValidation
import com.example.ui.auth.deleteCurrentFirebaseUser
import com.example.ui.auth.findActivity
import com.example.ui.auth.hasProvider
import com.example.ui.auth.linkEmailPasswordToCurrentUser
import com.example.ui.auth.linkGoogleToCurrentUser
import com.example.ui.auth.reauthenticateWithGoogle
import com.example.ui.auth.reauthenticateWithPassword
import com.example.ui.auth.reloadCurrentFirebaseUser
import com.example.ui.auth.sendEmailVerificationToCurrentUser
import com.example.ui.components.PocketInputField
import com.example.ui.theme.PocketCard
import com.example.ui.theme.PocketInsetDivider
import com.example.ui.theme.PocketMotion
import com.example.ui.theme.PocketSectionLabel
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.pocketEntrance
import com.example.ui.theme.pocketPressScale
import com.example.ui.theme.rememberReducedMotion
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun AccountScreen(
    userPrefs: UserPrefs,
    onEditProfileClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onDeleteCloudAndLocalData: suspend () -> Result<Unit>,
    onAccountDeleted: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    val reducedMotion = rememberReducedMotion()
    var entered by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { entered = true }

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(activity, context) {
        CredentialManager.create(activity ?: context)
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isBusy by remember { mutableStateOf(false) }

    var showLinkPasswordDialog by remember { mutableStateOf(false) }
    var newLinkPassword by remember { mutableStateOf("") }
    var confirmLinkPassword by remember { mutableStateOf("") }
    var linkPasswordError by remember { mutableStateOf<String?>(null) }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteConfirmText by remember { mutableStateOf("") }
    var deletePassword by remember { mutableStateOf("") }
    var deleteError by remember { mutableStateOf<String?>(null) }

    var showConnectedAppsDialog by remember { mutableStateOf(false) }

    val user = currentUser
    val email = user?.email.orEmpty()
    val isEmailVerified = user?.isEmailVerified == true
    val hasGoogle = user?.hasProvider(GoogleAuthProvider.PROVIDER_ID) == true
    val hasPassword = user?.hasProvider(EmailAuthProvider.PROVIDER_ID) == true
    val displayName = userPrefs.userName.ifBlank { user?.displayName.orEmpty().ifBlank { "Pocketwise user" } }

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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Profile Summary
            item(key = "account_profile") {
                PocketCard(
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.pocketEntrance(entered, delayMillis = 0)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val initials = remember(displayName) {
                            val parts = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                            when {
                                parts.size >= 2 -> "${parts[0].first()}${parts[1].first()}".uppercase(Locale.US)
                                parts.size == 1 -> parts[0].take(2).uppercase(Locale.US)
                                else -> "PW"
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(colors.primarySoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.primary,
                                maxLines = 1
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = email.ifBlank { "No email" },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (userPrefs.bankName.isNotBlank()) {
                                Text(
                                    text = userPrefs.bankName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.faint
                                )
                            }
                        }
                        val editInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = onEditProfileClick,
                            interactionSource = editInteraction,
                            shape = CircleShape,
                            color = colors.surfaceMuted,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .pocketPressScale(editInteraction)
                                .testTag("account_edit_profile_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit profile",
                                    tint = colors.ink,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Edit",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.ink
                                )
                            }
                        }
                    }
                }
            }

            // Email Verification
            item(key = "account_verification") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.pocketEntrance(entered, delayMillis = 50)
                ) {
                    PocketSectionLabel(text = "Email verification")
                    PocketCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                        AccountRow(
                            icon = if (isEmailVerified) Icons.Outlined.MarkEmailRead else Icons.Outlined.MarkEmailUnread,
                            tint = if (isEmailVerified) (colors.positiveSoft to colors.positive) else (colors.primarySoft to colors.primary),
                            title = if (isEmailVerified) "Email verified" else "Email not verified",
                            subtitle = if (isEmailVerified) {
                                email.ifBlank { "Your email address is confirmed." }
                            } else {
                                "Verify your email to secure password resets and linking."
                            },
                            showChevron = false,
                            onClick = null
                        )
                        if (!isEmailVerified) {
                            PocketInsetDivider(startIndent = 58.dp)
                            AccountRow(
                                icon = Icons.Outlined.Refresh,
                                tint = colors.primarySoft to colors.primary,
                                title = "Resend verification email",
                                subtitle = "Send a fresh confirmation link",
                                tag = "account_resend_verification_row",
                                onClick = if (isBusy) null else {
                                    {
                                        isBusy = true
                                        scope.launch {
                                            val res = sendEmailVerificationToCurrentUser()
                                            isBusy = false
                                            res.fold(
                                                onSuccess = { onShowMessage("Verification email sent.") },
                                                onFailure = { onShowMessage(it.message ?: "Failed to send email.") }
                                            )
                                        }
                                    }
                                }
                            )
                            PocketInsetDivider(startIndent = 58.dp)
                            AccountRow(
                                icon = Icons.Outlined.CheckCircle,
                                tint = colors.surfaceMuted to colors.ink,
                                title = "Refresh verification status",
                                subtitle = "Tap after clicking the link in your inbox",
                                tag = "account_refresh_verification_row",
                                onClick = if (isBusy) null else {
                                    {
                                        isBusy = true
                                        scope.launch {
                                            val res = reloadCurrentFirebaseUser()
                                            isBusy = false
                                            res.fold(
                                                onSuccess = { refreshed ->
                                                    currentUser = refreshed
                                                    onShowMessage(
                                                        if (refreshed.isEmailVerified) "Email verified!"
                                                        else "Still awaiting verification."
                                                    )
                                                },
                                                onFailure = { onShowMessage(it.message ?: "Refresh failed.") }
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Linked Sign-In Methods (prevents duplicate accounts for the same email)
            item(key = "account_signin_methods") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.pocketEntrance(entered, delayMillis = 100)
                ) {
                    PocketSectionLabel(text = "Sign-in methods")
                    PocketCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                        AccountRow(
                            icon = Icons.Outlined.Link,
                            tint = if (hasGoogle) (colors.positiveSoft to colors.positive) else (colors.surfaceMuted to colors.muted),
                            title = "Google",
                            subtitle = if (hasGoogle) "Linked to this account" else "Tap to link Google sign-in",
                            value = if (hasGoogle) "Linked" else "Link",
                            showChevron = !hasGoogle,
                            tag = "account_link_google_row",
                            onClick = if (hasGoogle || isBusy) null else {
                                {
                                    isBusy = true
                                    scope.launch {
                                        val res = linkGoogleToCurrentUser(activity ?: context, credentialManager)
                                        isBusy = false
                                        res.fold(
                                            onSuccess = { updated ->
                                                currentUser = updated
                                                onShowMessage("Google account linked!")
                                            },
                                            onFailure = { onShowMessage(it.message ?: "Could not link Google.") }
                                        )
                                    }
                                }
                            }
                        )
                        PocketInsetDivider(startIndent = 58.dp)
                        AccountRow(
                            icon = Icons.Outlined.Password,
                            tint = if (hasPassword) (colors.positiveSoft to colors.positive) else (colors.surfaceMuted to colors.muted),
                            title = "Email & password",
                            subtitle = if (hasPassword) "Password sign-in enabled" else "Add a password for this email",
                            value = if (hasPassword) "Linked" else "Set up",
                            showChevron = !hasPassword,
                            tag = "account_link_password_row",
                            onClick = if (hasPassword || isBusy) null else {
                                {
                                    newLinkPassword = ""
                                    confirmLinkPassword = ""
                                    linkPasswordError = null
                                    showLinkPasswordDialog = true
                                }
                            }
                        )
                    }
                }
            }

            // Connected AI Assistants (OAuth 2.1 + Personal Access Tokens)
            item(key = "account_connected_apps") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.pocketEntrance(entered, delayMillis = 150)
                ) {
                    PocketSectionLabel(text = "Connected apps & AI")
                    PocketCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                        AccountRow(
                            icon = Icons.Outlined.Key,
                            tint = colors.primarySoft to colors.primary,
                            title = "OAuth connectors & API tokens",
                            subtitle = if (userPrefs.mcpServerUrl.isBlank()) {
                                "Connect your MCP server URL to manage AI clients and personal tokens."
                            } else {
                                "View connected AI assistants, create tokens, or revoke access immediately."
                            },
                            tag = "account_connected_apps_row",
                            onClick = if (isBusy) null else {
                                { showConnectedAppsDialog = true }
                            }
                        )
                    }
                }
            }

            // Session & Danger Zone
            item(key = "account_session") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.pocketEntrance(entered, delayMillis = 200)
                ) {
                    PocketSectionLabel(text = "Session")
                    PocketCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                        AccountRow(
                            icon = Icons.Outlined.Logout,
                            tint = colors.negativeSoft to colors.negative,
                            title = "Sign out",
                            titleColor = colors.negative,
                            subtitle = "Clears cached financial data on this phone",
                            tag = "account_sign_out_row",
                            onClick = if (isBusy) null else onSignOutClick
                        )
                        PocketInsetDivider(startIndent = 58.dp)
                        AccountRow(
                            icon = Icons.Outlined.DeleteForever,
                            tint = colors.negativeSoft to colors.negative,
                            title = "Delete account",
                            titleColor = colors.negative,
                            subtitle = "Permanently remove your cloud data and login",
                            tag = "account_delete_row",
                            onClick = if (isBusy) null else {
                                {
                                    deleteConfirmText = ""
                                    deletePassword = ""
                                    deleteError = null
                                    showDeleteDialog = true
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showLinkPasswordDialog) {
        Dialog(onDismissRequest = { if (!isBusy) showLinkPasswordDialog = false }) {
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
                            text = "Add password sign-in",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.ink
                        )
                        Text(
                            text = "Link a password to $email so you can sign in with either Google or email/password using the same account.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                    }
                    PocketInputField(
                        label = "New password (min 8 chars)",
                        value = newLinkPassword,
                        onValueChange = {
                            newLinkPassword = it
                            linkPasswordError = null
                        },
                        placeholder = "Enter password",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                    PocketInputField(
                        label = "Confirm password",
                        value = confirmLinkPassword,
                        onValueChange = {
                            confirmLinkPassword = it
                            linkPasswordError = null
                        },
                        placeholder = "Re-enter password",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        errorText = linkPasswordError
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Button(
                            enabled = !isBusy,
                            shape = CircleShape,
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            onClick = {
                                val err = AuthValidation.passwordValidationError(newLinkPassword)
                                if (err != null) {
                                    linkPasswordError = err
                                    return@Button
                                }
                                if (newLinkPassword != confirmLinkPassword) {
                                    linkPasswordError = "Passwords do not match."
                                    return@Button
                                }
                                linkPasswordError = null
                                isBusy = true
                                scope.launch {
                                    val res = linkEmailPasswordToCurrentUser(newLinkPassword)
                                    isBusy = false
                                    res.fold(
                                        onSuccess = { updated ->
                                            currentUser = updated
                                            showLinkPasswordDialog = false
                                            onShowMessage("Password sign-in linked!")
                                        },
                                        onFailure = { linkPasswordError = it.message }
                                    )
                                }
                            }
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    color = colors.onPrimary,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Link password", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        TextButton(
                            enabled = !isBusy,
                            onClick = { showLinkPasswordDialog = false },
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

    if (showDeleteDialog) {
        Dialog(onDismissRequest = { if (!isBusy) showDeleteDialog = false }) {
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
                            text = "Delete account permanently?",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.negative
                        )
                        Text(
                            text = "This permanently deletes your Pocketwise profile, transactions, goals, installments, categories, and Firebase login. Type DELETE to confirm.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                    }
                    PocketInputField(
                        label = "Type DELETE",
                        value = deleteConfirmText,
                        onValueChange = {
                            deleteConfirmText = it
                            deleteError = null
                        },
                        placeholder = "DELETE",
                        inputTestTag = "delete_account_confirm_input"
                    )
                    if (hasPassword && !hasGoogle) {
                        PocketInputField(
                            label = "Current password",
                            value = deletePassword,
                            onValueChange = {
                                deletePassword = it
                                deleteError = null
                            },
                            placeholder = "Enter password",
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                        )
                    }
                    if (deleteError != null) {
                        Text(
                            text = deleteError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.negative
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Button(
                            enabled = !isBusy && deleteConfirmText.trim() == "DELETE",
                            shape = CircleShape,
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.negative,
                                contentColor = colors.onNegative
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("delete_account_confirm_button"),
                            onClick = {
                                deleteError = null
                                isBusy = true
                                scope.launch {
                                    val reauthResult = if (hasPassword && !hasGoogle) {
                                        reauthenticateWithPassword(deletePassword)
                                    } else {
                                        reauthenticateWithGoogle(activity ?: context, credentialManager)
                                    }
                                    if (reauthResult.isFailure) {
                                        isBusy = false
                                        deleteError = reauthResult.exceptionOrNull()?.message ?: "Re-authentication failed."
                                        return@launch
                                    }
                                    val cloudRes = onDeleteCloudAndLocalData()
                                    if (cloudRes.isFailure) {
                                        isBusy = false
                                        deleteError = cloudRes.exceptionOrNull()?.message ?: "Could not delete cloud data."
                                        return@launch
                                    }
                                    val authRes = deleteCurrentFirebaseUser()
                                    isBusy = false
                                    authRes.fold(
                                        onSuccess = {
                                            showDeleteDialog = false
                                            onAccountDeleted()
                                        },
                                        onFailure = { deleteError = it.message }
                                    )
                                }
                            }
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    color = colors.onNegative,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("Delete account", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        TextButton(
                            enabled = !isBusy,
                            onClick = { showDeleteDialog = false },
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

    if (showConnectedAppsDialog) {
        ConnectedAppsDialog(
            initialServerUrl = userPrefs.mcpServerUrl,
            onDismiss = { showConnectedAppsDialog = false },
            onShowMessage = onShowMessage
        )
    }
}

@Composable
private fun AccountRow(
    icon: ImageVector,
    tint: Pair<Color, Color>,
    title: String,
    titleColor: Color = PocketTheme.colors.ink,
    subtitle: String? = null,
    value: String? = null,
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
                .background(tint.first),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint.second,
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
                    color = colors.muted
                )
            }
        }
        if (!value.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = colors.muted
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
