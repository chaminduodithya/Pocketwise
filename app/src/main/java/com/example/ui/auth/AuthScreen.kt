package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.AutofillType
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.ui.components.PocketwiseLogoTile
import com.example.ui.theme.PocketAmbientBackground
import com.example.ui.theme.PocketMotion
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.pocketPressScale
import com.example.ui.theme.rememberReducedMotion
import kotlinx.coroutines.launch

private enum class AuthMode {
    WELCOME,
    LOGIN,
    SIGN_UP,
    FORGOT_PASSWORD,
    SIGN_UP_SUCCESS
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier,
    onHoldForSignUpSuccess: (Boolean) -> Unit = {},
    skipInitialSessionCheck: Boolean = false,
    initialErrorMessage: String? = null
) {
    val colors = PocketTheme.colors
    val reducedMotion = rememberReducedMotion()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val credentialManager = remember(activity, context) {
        CredentialManager.create(activity ?: context)
    }

    val welcomeWasEntryPoint = remember(initialErrorMessage) { initialErrorMessage == null }
    var mode by remember {
        mutableStateOf(if (welcomeWasEntryPoint) AuthMode.WELCOME else AuthMode.LOGIN)
    }
    var signUpBackTarget by remember { mutableStateOf(AuthMode.LOGIN) }
    var isCheckingSession by remember { mutableStateOf(!skipInitialSessionCheck) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember(initialErrorMessage) {
        mutableStateOf(initialErrorMessage?.let(::humanizeAuthError))
    }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    var displayName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }

    // Inline field-level validation errors
    var nameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmPasswordError by remember { mutableStateOf<String?>(null) }

    var entered by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { entered = true }

    val cardAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 380,
            easing = PocketMotion.EaseOut
        ),
        label = "auth_card_alpha"
    )
    val cardOffsetY by animateDpAsState(
        targetValue = if (entered) 0.dp else 12.dp,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 380,
            easing = PocketMotion.EaseOut
        ),
        label = "auth_card_offset_y"
    )

    fun clearAllErrors() {
        errorMessage = null
        infoMessage = null
        nameError = null
        emailError = null
        passwordError = null
        confirmPasswordError = null
    }

    fun switchMode(target: AuthMode) {
        mode = target
        showPassword = false
        showConfirmPassword = false
        clearAllErrors()
    }

    val canHandleBack = when (mode) {
        AuthMode.WELCOME -> false
        AuthMode.LOGIN -> welcomeWasEntryPoint
        AuthMode.SIGN_UP, AuthMode.FORGOT_PASSWORD, AuthMode.SIGN_UP_SUCCESS -> true
    }
    BackHandler(enabled = canHandleBack) {
        when (mode) {
            AuthMode.SIGN_UP_SUCCESS -> onAuthSuccess()
            AuthMode.SIGN_UP -> switchMode(signUpBackTarget)
            AuthMode.FORGOT_PASSWORD -> switchMode(AuthMode.LOGIN)
            AuthMode.LOGIN -> if (welcomeWasEntryPoint) switchMode(AuthMode.WELCOME)
            AuthMode.WELCOME -> Unit
        }
    }

    fun submitPrimary() {
        if (isLoading || isCheckingSession) return
        clearAllErrors()
        focusManager.clearFocus()

        when (mode) {
            AuthMode.WELCOME -> Unit
            AuthMode.LOGIN -> {
                var valid = true
                if (!AuthValidation.isValidEmail(email)) {
                    emailError = "Enter a valid email address."
                    valid = false
                }
                if (password.isEmpty()) {
                    passwordError = "Enter your password."
                    valid = false
                }
                if (!valid) return

                isLoading = true
                scope.launch {
                    val res = signInWithEmail(email, password)
                    isLoading = false
                    res.fold(
                        onSuccess = { onAuthSuccess() },
                        onFailure = { errorMessage = humanizeAuthError(it.message) }
                    )
                }
            }

            AuthMode.SIGN_UP -> {
                var valid = true
                if (displayName.trim().isEmpty()) {
                    nameError = "Enter your name."
                    valid = false
                }
                if (!AuthValidation.isValidEmail(email)) {
                    emailError = "Enter a valid email address."
                    valid = false
                }
                val pwErr = AuthValidation.passwordValidationError(password)
                if (pwErr != null) {
                    passwordError = pwErr
                    valid = false
                }
                if (password != confirmPassword) {
                    confirmPasswordError = "Passwords do not match."
                    valid = false
                }
                if (!valid) return

                isLoading = true
                onHoldForSignUpSuccess(true)
                scope.launch {
                    val res = signUpWithEmail(displayName, email, password)
                    isLoading = false
                    res.fold(
                        onSuccess = {
                            mode = AuthMode.SIGN_UP_SUCCESS
                            clearAllErrors()
                        },
                        onFailure = {
                            onHoldForSignUpSuccess(false)
                            errorMessage = humanizeAuthError(it.message)
                        }
                    )
                }
            }

            AuthMode.SIGN_UP_SUCCESS -> {
                onAuthSuccess()
            }

            AuthMode.FORGOT_PASSWORD -> {
                if (!AuthValidation.isValidEmail(email)) {
                    emailError = "Enter a valid email address."
                    return
                }
                isLoading = true
                scope.launch {
                    val res = sendPasswordResetEmailSafe(email)
                    isLoading = false
                    res.fold(
                        onSuccess = {
                            infoMessage = "If an account exists for that email, we've sent a password reset link."
                        },
                        onFailure = { errorMessage = humanizeAuthError(it.message) }
                    )
                }
            }
        }
    }

    LaunchedEffect(skipInitialSessionCheck) {
        if (skipInitialSessionCheck) {
            isCheckingSession = false
            return@LaunchedEffect
        }
        attemptAutoSignIn(
            context = activity ?: context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingSession = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingSession = false
            },
            scope = scope,
            onAuthError = { message ->
                errorMessage = humanizeAuthError(message)
            }
        )
    }

    PocketAmbientBackground(
        intensity = 1f,
        modifier = modifier.fillMaxSize()
    ) {
        AnimatedContent(
            targetState = mode,
            transitionSpec = {
                val goingForward = targetState.ordinal >= initialState.ordinal
                val duration = if (reducedMotion) 0 else 270
                val offsetFraction = { fullWidth: Int ->
                    if (goingForward) (fullWidth * 0.08f).toInt() else -(fullWidth * 0.08f).toInt()
                }
                val exitFraction = { fullWidth: Int ->
                    if (goingForward) -(fullWidth * 0.08f).toInt() else (fullWidth * 0.08f).toInt()
                }
                (fadeIn(tween(duration, easing = PocketMotion.EaseOut)) +
                    slideInHorizontally(tween(duration, easing = PocketMotion.EaseOut), offsetFraction)) togetherWith
                    (fadeOut(tween(duration / 2 + 40, easing = PocketMotion.EaseOut)) +
                        slideOutHorizontally(tween(duration, easing = PocketMotion.EaseOut), exitFraction))
            },
            modifier = Modifier.fillMaxSize(),
            label = "auth_mode_transition"
        ) { activeMode ->
            if (activeMode == AuthMode.WELCOME) {
                WelcomeContent(
                    onGetStarted = {
                        signUpBackTarget = AuthMode.WELCOME
                        switchMode(AuthMode.SIGN_UP)
                    },
                    onAlreadyHaveAccount = {
                        switchMode(AuthMode.LOGIN)
                    }
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .imePadding(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 460.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 24.dp)
                            .graphicsLayer {
                                alpha = cardAlpha
                                translationY = cardOffsetY.toPx()
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        if (activeMode == AuthMode.SIGN_UP_SUCCESS) {
                            AuthFrostedCard(
                                modifier = Modifier.testTag("auth_signup_success_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    AnimatedSuccessCheckmark(size = 72.dp)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Account created",
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = colors.ink,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "We sent a verification email to ${email.trim()}. You can verify anytime from Account settings.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.muted,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    val continueInteraction = remember { MutableInteractionSource() }
                                    Button(
                                        onClick = onAuthSuccess,
                                        interactionSource = continueInteraction,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.primary,
                                            contentColor = colors.onPrimary
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp)
                                            .heightIn(min = 52.dp)
                                            .pocketPressScale(continueInteraction, pressedScale = 0.98f)
                                            .testTag("auth_success_continue_button")
                                    ) {
                                        Text(
                                            text = "Continue",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        } else {
                        AuthFrostedCard {
                            // Compact Concept 1 wallet logo tile + header copy inside frosted card
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PocketwiseLogoTile(
                                    size = 52.dp,
                                    cornerRadius = 15.dp,
                                    elevation = if (colors.isDark) 0.dp else 10.dp
                                )
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = when (activeMode) {
                                            AuthMode.LOGIN -> "Welcome back"
                                            AuthMode.SIGN_UP -> "Create your account"
                                            AuthMode.FORGOT_PASSWORD -> "Reset password"
                                            AuthMode.SIGN_UP_SUCCESS -> "Account created"
                                            AuthMode.WELCOME -> "Pocketwise"
                                        },
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = colors.ink,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = when (activeMode) {
                                            AuthMode.LOGIN -> "Sign in to see your money clearly."
                                            AuthMode.SIGN_UP -> "Start tracking in under a minute."
                                            AuthMode.FORGOT_PASSWORD -> "Enter your email and we'll send a reset link."
                                            AuthMode.SIGN_UP_SUCCESS, AuthMode.WELCOME -> ""
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.muted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            if (activeMode == AuthMode.SIGN_UP) {
                                AuthInputField(
                                    label = "Display name",
                                    value = displayName,
                                    onValueChange = {
                                        displayName = it
                                        nameError = null
                                    },
                                    leadingIcon = Icons.Rounded.Person,
                                    placeholder = "Your name",
                                    errorText = nameError,
                                    enabled = !isLoading && !isCheckingSession,
                                    autofillTypes = listOf(AutofillType.PersonFullName),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Words,
                                        imeAction = ImeAction.Next
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                                    ),
                                    inputTestTag = "auth_name_input"
                                )
                            }

                            AuthInputField(
                                label = "Email",
                                value = email,
                                onValueChange = {
                                    email = it
                                    emailError = null
                                    errorMessage = null
                                },
                                leadingIcon = Icons.Rounded.Mail,
                                placeholder = "you@example.com",
                                errorText = emailError,
                                enabled = !isLoading && !isCheckingSession,
                                autofillTypes = listOf(AutofillType.EmailAddress),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = if (activeMode == AuthMode.FORGOT_PASSWORD) ImeAction.Done else ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { focusManager.moveFocus(FocusDirection.Down) },
                                    onDone = { submitPrimary() }
                                ),
                                inputTestTag = "auth_email_input"
                            )

                            if (activeMode != AuthMode.FORGOT_PASSWORD) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    AuthInputField(
                                        label = "Password",
                                        value = password,
                                        onValueChange = {
                                            password = it
                                            passwordError = null
                                            errorMessage = null
                                        },
                                        leadingIcon = Icons.Rounded.Lock,
                                        placeholder = "Enter password",
                                        errorText = passwordError,
                                        enabled = !isLoading && !isCheckingSession,
                                        autofillTypes = listOf(
                                            if (activeMode == AuthMode.SIGN_UP) AutofillType.NewPassword else AutofillType.Password
                                        ),
                                        visualTransformation = if (showPassword) {
                                            VisualTransformation.None
                                        } else {
                                            PasswordVisualTransformation()
                                        },
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Password,
                                            imeAction = if (activeMode == AuthMode.SIGN_UP) ImeAction.Next else ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onNext = { focusManager.moveFocus(FocusDirection.Down) },
                                            onDone = { submitPrimary() }
                                        ),
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { showPassword = !showPassword },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("auth_toggle_password")
                                            ) {
                                                Icon(
                                                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                    contentDescription = if (showPassword) "Hide password" else "Show password",
                                                    tint = colors.muted,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        },
                                        inputTestTag = "auth_password_input"
                                    )

                                    if (activeMode == AuthMode.SIGN_UP) {
                                        AnimatedVisibility(
                                            visible = password.isNotEmpty(),
                                            enter = if (reducedMotion) {
                                                fadeIn(tween(0))
                                            } else {
                                                fadeIn(tween(200, easing = PocketMotion.EaseOut)) +
                                                    expandVertically(tween(220, easing = PocketMotion.EaseOut))
                                            },
                                            exit = if (reducedMotion) {
                                                fadeOut(tween(0))
                                            } else {
                                                fadeOut(tween(150, easing = PocketMotion.EaseOut)) +
                                                    shrinkVertically(tween(180, easing = PocketMotion.EaseOut))
                                            }
                                        ) {
                                            PasswordStrengthBar(
                                                password = password,
                                                modifier = Modifier.padding(top = 6.dp)
                                            )
                                        }
                                    }

                                    if (activeMode == AuthMode.LOGIN) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            TextButton(
                                                onClick = { switchMode(AuthMode.FORGOT_PASSWORD) },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("auth_forgot_password_link")
                                            ) {
                                                Text(
                                                    text = "Forgot password?",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = colors.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (activeMode == AuthMode.SIGN_UP) {
                                AuthInputField(
                                    label = "Confirm password",
                                    value = confirmPassword,
                                    onValueChange = {
                                        confirmPassword = it
                                        confirmPasswordError = null
                                    },
                                    leadingIcon = Icons.Rounded.Lock,
                                    placeholder = "Re-enter password",
                                    errorText = confirmPasswordError,
                                    enabled = !isLoading && !isCheckingSession,
                                    autofillTypes = listOf(AutofillType.NewPassword),
                                    visualTransformation = if (showConfirmPassword) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = { submitPrimary() }
                                    ),
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showConfirmPassword = !showConfirmPassword },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("auth_toggle_confirm_password")
                                        ) {
                                            Icon(
                                                imageVector = if (showConfirmPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = if (showConfirmPassword) "Hide confirm password" else "Show confirm password",
                                                tint = colors.muted,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    },
                                    inputTestTag = "auth_confirm_password_input"
                                )
                            }

                            if (errorMessage != null) {
                                AuthMessageBanner(
                                    message = errorMessage!!,
                                    isError = true,
                                    bannerTestTag = "auth_error_banner",
                                    textTestTag = "auth_error_text"
                                )
                            }

                            if (infoMessage != null) {
                                AuthMessageBanner(
                                    message = infoMessage!!,
                                    isError = false,
                                    bannerTestTag = "auth_info_banner"
                                )
                            }

                            val primaryInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = ::submitPrimary,
                                interactionSource = primaryInteraction,
                                enabled = !isLoading && !isCheckingSession,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primary,
                                    contentColor = colors.onPrimary,
                                    disabledContainerColor = colors.primary.copy(alpha = 0.55f),
                                    disabledContentColor = colors.onPrimary.copy(alpha = 0.90f)
                                ),
                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .pocketPressScale(primaryInteraction, pressedScale = 0.98f)
                                    .testTag("auth_primary_submit_button")
                            ) {
                                if (isLoading || isCheckingSession) {
                                    CircularProgressIndicator(
                                        color = colors.onPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = when (activeMode) {
                                            AuthMode.LOGIN -> "Sign in"
                                            AuthMode.SIGN_UP -> "Create account"
                                            AuthMode.FORGOT_PASSWORD -> "Send reset link"
                                            AuthMode.SIGN_UP_SUCCESS, AuthMode.WELCOME -> "Continue"
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }

                            if (activeMode == AuthMode.SIGN_UP) {
                                Text(
                                    text = "By creating an account, you agree to keep your sign-in details private and secure.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.muted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp)
                                )
                            }

                            if (activeMode == AuthMode.FORGOT_PASSWORD) {
                                TextButton(
                                    onClick = { switchMode(AuthMode.LOGIN) },
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .heightIn(min = 48.dp)
                                        .testTag("auth_back_to_login_button")
                                ) {
                                    Text(
                                        text = "Back to sign in",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.primary
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    HorizontalDivider(
                                        modifier = Modifier.weight(1f),
                                        color = if (colors.isDark) Color.White.copy(alpha = 0.08f) else colors.divider
                                    )
                                    Text(
                                        text = "or continue with",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.muted
                                    )
                                    HorizontalDivider(
                                        modifier = Modifier.weight(1f),
                                        color = if (colors.isDark) Color.White.copy(alpha = 0.08f) else colors.divider
                                    )
                                }

                                val googleInteraction = remember { MutableInteractionSource() }
                                OutlinedButton(
                                    onClick = {
                                        clearAllErrors()
                                        isLoading = true
                                        onGoogleSignInClicked(
                                            context = activity ?: context,
                                            credentialManager = credentialManager,
                                            onAuthSuccess = {
                                                isLoading = false
                                                onAuthSuccess()
                                            },
                                            onAuthError = { message ->
                                                isLoading = false
                                                errorMessage = humanizeAuthError(message)
                                            },
                                            scope = scope,
                                            onAuthCancelled = { reason ->
                                                isLoading = false
                                                errorMessage = reason?.let(::humanizeAuthError)
                                            }
                                        )
                                    },
                                    interactionSource = googleInteraction,
                                    enabled = !isLoading && !isCheckingSession,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (colors.isDark) Color.White.copy(alpha = 0.03f) else Color.White,
                                        contentColor = colors.ink
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (colors.isDark) Color.White.copy(alpha = 0.12f) else colors.divider
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .pocketPressScale(googleInteraction, pressedScale = 0.98f)
                                        .testTag("google_sign_in_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        GoogleGLogo()
                                        Text(
                                            text = "Continue with Google",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colors.ink
                                        )
                                    }
                                }
                            }
                        }
                        }

                        // Bottom switcher link
                        if (activeMode == AuthMode.LOGIN || activeMode == AuthMode.SIGN_UP) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (activeMode == AuthMode.LOGIN) {
                                        "New to Pocketwise?"
                                    } else {
                                        "Already have an account?"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.muted
                                )
                                TextButton(
                                    onClick = {
                                        if (activeMode == AuthMode.LOGIN) {
                                            signUpBackTarget = AuthMode.LOGIN
                                            switchMode(AuthMode.SIGN_UP)
                                        } else {
                                            switchMode(AuthMode.LOGIN)
                                        }
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag(
                                            if (activeMode == AuthMode.LOGIN) "auth_switch_to_signup"
                                            else "auth_switch_to_login"
                                        )
                                ) {
                                    Text(
                                        text = if (activeMode == AuthMode.LOGIN) "Create account" else "Sign in",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = colors.primary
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
