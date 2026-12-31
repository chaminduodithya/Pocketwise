package com.example.ui.auth

import android.content.Context
import android.util.Log
import android.util.Patterns
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object AuthValidation {
    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()
    }

    fun passwordValidationError(password: String): String? = when {
        password.length < 8 -> "Password must be at least 8 characters."
        else -> null
    }
}

fun formatAccountAuthError(error: Throwable, fallback: String): String {
    return when (error) {
        is FirebaseAuthUserCollisionException ->
            "An account already exists for this email. Sign in with your original method, then link the other method in Account settings."
        is FirebaseAuthInvalidCredentialsException ->
            "Incorrect email or password."
        is FirebaseAuthInvalidUserException ->
            "No account found for that email address."
        is FirebaseAuthRecentLoginRequiredException ->
            "Please verify your identity again before completing this action."
        is FirebaseAuthException ->
            error.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
        else ->
            error.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
    }
}

fun FirebaseUser.hasProvider(providerId: String): Boolean =
    providerData.any { it.providerId == providerId }

suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> {
    return try {
        val trimmed = email.trim()
        if (!AuthValidation.isValidEmail(trimmed)) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        if (password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter your password."))
        }
        val result = Firebase.auth.signInWithEmailAndPassword(trimmed, password).await()
        val user = result.user ?: return Result.failure(IllegalStateException("Sign-in did not return a user."))
        Result.success(user)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Auth", "Email sign-in failed (${e.javaClass.simpleName})")
        Result.failure(Exception(formatAccountAuthError(e, "Could not sign in.")))
    }
}

suspend fun signUpWithEmail(
    displayName: String,
    email: String,
    password: String
): Result<FirebaseUser> {
    return try {
        val cleanName = displayName.trim()
        val trimmedEmail = email.trim()
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter your name."))
        }
        if (!AuthValidation.isValidEmail(trimmedEmail)) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        AuthValidation.passwordValidationError(password)?.let { msg ->
            return Result.failure(IllegalArgumentException(msg))
        }

        val result = Firebase.auth.createUserWithEmailAndPassword(trimmedEmail, password).await()
        val user = result.user ?: return Result.failure(IllegalStateException("Account creation failed."))
        runCatching {
            user.updateProfile(userProfileChangeRequest { this.displayName = cleanName.take(60) }).await()
        }
        runCatching {
            user.sendEmailVerification().await()
        }
        Result.success(user)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Auth", "Email sign-up failed (${e.javaClass.simpleName})")
        Result.failure(Exception(formatAccountAuthError(e, "Could not create account.")))
    }
}

suspend fun sendPasswordResetEmailSafe(email: String): Result<Unit> {
    return try {
        val trimmed = email.trim()
        if (!AuthValidation.isValidEmail(trimmed)) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        Firebase.auth.sendPasswordResetEmail(trimmed).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseAuthInvalidUserException) {
        // Avoid confirming whether an email address is registered.
        Result.success(Unit)
    } catch (e: Exception) {
        Log.w("Auth", "Password reset failed (${e.javaClass.simpleName})")
        Result.failure(Exception(formatAccountAuthError(e, "Could not send reset email.")))
    }
}

suspend fun sendEmailVerificationToCurrentUser(): Result<Unit> {
    return try {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("You are not signed in."))
        user.sendEmailVerification().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(Exception(formatAccountAuthError(e, "Could not send verification email.")))
    }
}

suspend fun reloadCurrentFirebaseUser(): Result<FirebaseUser> {
    return try {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("You are not signed in."))
        user.reload().await()
        val refreshed = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("Session expired. Please sign in again."))
        Result.success(refreshed)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(Exception(formatAccountAuthError(e, "Could not refresh account status.")))
    }
}

suspend fun linkEmailPasswordToCurrentUser(password: String): Result<FirebaseUser> {
    return try {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("You are not signed in."))
        val email = user.email?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Your account has no email address to link."))
        AuthValidation.passwordValidationError(password)?.let { msg ->
            return Result.failure(IllegalArgumentException(msg))
        }
        val credential = EmailAuthProvider.getCredential(email, password)
        val result = user.linkWithCredential(credential).await()
        Result.success(result.user ?: user)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Auth", "Link email/password failed (${e.javaClass.simpleName})")
        Result.failure(Exception(formatAccountAuthError(e, "Could not link password login.")))
    }
}

private suspend fun fetchGoogleIdToken(
    context: Context,
    credentialManager: CredentialManager
): String {
    val activity = context.findActivity()
        ?: throw IllegalStateException("Unable to open Google Sign-In without an Activity context.")
    val clientId = context.getString(R.string.default_web_client_id)
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    val cred = credentialManager.getCredential(activity, request).credential
    if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        return GoogleIdTokenCredential.createFrom(cred.data).idToken
    }
    throw IllegalStateException("Unexpected credential type returned.")
}

suspend fun linkGoogleToCurrentUser(
    context: Context,
    credentialManager: CredentialManager
): Result<FirebaseUser> {
    return try {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("You are not signed in."))
        val idToken = fetchGoogleIdToken(context, credentialManager)
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val result = user.linkWithCredential(credential).await()
        Result.success(result.user ?: user)
    } catch (e: GetCredentialCancellationException) {
        Result.failure(Exception("Google linking was cancelled."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("Auth", "Link Google failed (${e.javaClass.simpleName})")
        Result.failure(Exception(formatAccountAuthError(e, "Could not link Google account.")))
    }
}

suspend fun reauthenticateWithPassword(password: String): Result<Unit> {
    return try {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("You are not signed in."))
        val email = user.email?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Account email is missing."))
        val cred = EmailAuthProvider.getCredential(email, password)
        user.reauthenticate(cred).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(Exception(formatAccountAuthError(e, "Could not verify password.")))
    }
}

suspend fun reauthenticateWithGoogle(
    context: Context,
    credentialManager: CredentialManager
): Result<Unit> {
    return try {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("You are not signed in."))
        val idToken = fetchGoogleIdToken(context, credentialManager)
        val cred = GoogleAuthProvider.getCredential(idToken, null)
        user.reauthenticate(cred).await()
        Result.success(Unit)
    } catch (e: GetCredentialCancellationException) {
        Result.failure(Exception("Verification was cancelled."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(Exception(formatAccountAuthError(e, "Could not verify Google account.")))
    }
}

suspend fun deleteCurrentFirebaseUser(): Result<Unit> {
    return try {
        val user = Firebase.auth.currentUser
            ?: return Result.failure(IllegalStateException("You are not signed in."))
        user.delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(Exception(formatAccountAuthError(e, "Could not delete account.")))
    }
}

/**
 * Awaits clearing all local financial cache and preferences BEFORE signing out of Firebase,
 * ensuring the next user on the same device never flashes leftover data.
 */
fun clearLocalDataAndSignOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    clearLocalData: suspend () -> Unit,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                withContext(Dispatchers.IO) {
                    clearLocalData()
                }
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear local cache on sign-out (${e.javaClass.simpleName})")
            }
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state (${e.javaClass.simpleName})")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
