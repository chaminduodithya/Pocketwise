package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.PocketCard
import com.example.ui.theme.PocketInsetDivider
import com.example.ui.theme.PocketSectionLabel
import com.example.ui.theme.PocketTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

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
            item {
                PocketCard(contentPadding = PaddingValues(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(colors.primarySoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountCircle,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(30.dp)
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
                        Surface(
                            onClick = onEditProfileClick,
                            shape = CircleShape,
                            color = colors.surfaceMuted,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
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
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

            // Connected AI Assistants (Phase 4 placeholder note — no dead-end action)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PocketSectionLabel(text = "Connected apps & AI")
                    PocketCard(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
                        AccountRow(
                            icon = Icons.Outlined.Key,
                            tint = colors.surfaceMuted to colors.muted,
                            title = "OAuth connectors & API tokens",
                            subtitle = "Per-user AI assistant access and token revocation are being upgraded in Phase 4.",
                            showChevron = false,
                            onClick = null
                        )
                    }
                }
            }

            // Session & Danger Zone
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
        AlertDialog(
            onDismissRequest = { if (!isBusy) showLinkPasswordDialog = false },
            containerColor = colors.surface,
            title = { Text("Add password sign-in", color = colors.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Link a password to $email so you can sign in with either Google or email/password using the same account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                    OutlinedTextField(
                        value = newLinkPassword,
                        onValueChange = { newLinkPassword = it },
                        label = { Text("New password (min 8 chars)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmLinkPassword,
                        onValueChange = { confirmLinkPassword = it },
                        label = { Text("Confirm password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (linkPasswordError != null) {
                        Text(
                            text = linkPasswordError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.negative
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary),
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
                    if (isBusy) CircularProgressIndicator(color = colors.onPrimary, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    else Text("Link password")
                }
            },
            dismissButton = {
                TextButton(enabled = !isBusy, onClick = { showLinkPasswordDialog = false }) {
                    Text("Cancel", color = colors.muted)
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { if (!isBusy) showDeleteDialog = false },
            containerColor = colors.surface,
            title = { Text("Delete account permanently?", color = colors.negative) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "This permanently deletes your Pocketwise profile, transactions, goals, installments, categories, and Firebase login. Type DELETE to confirm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                    OutlinedTextField(
                        value = deleteConfirmText,
                        onValueChange = { deleteConfirmText = it },
                        label = { Text("Type DELETE") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_confirm_input")
                    )
                    if (hasPassword && !hasGoogle) {
                        OutlinedTextField(
                            value = deletePassword,
                            onValueChange = { deletePassword = it },
                            label = { Text("Current password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (deleteError != null) {
                        Text(
                            text = deleteError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.negative
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy && deleteConfirmText.trim() == "DELETE",
                    colors = ButtonDefaults.buttonColors(containerColor = colors.negative, contentColor = colors.onNegative),
                    modifier = Modifier.testTag("delete_account_confirm_button"),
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
                    if (isBusy) CircularProgressIndicator(color = colors.onNegative, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    else Text("Delete")
                }
            },
            dismissButton = {
                TextButton(enabled = !isBusy, onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = colors.muted)
                }
            }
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.first),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint.second,
                modifier = Modifier.size(20.dp)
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
