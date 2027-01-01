package com.example.ui.auth

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.AutofillNode
import androidx.compose.ui.autofill.AutofillType
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalAutofill
import androidx.compose.ui.platform.LocalAutofillTree
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PocketMotion
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.rememberReducedMotion

/**
 * Frosted glass card on light Zenvest sky, or hairline-bordered #1C1D1F card on dark Vaulto canvas.
 */
@Composable
fun AuthFrostedCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PocketTheme.colors
    val shape = RoundedCornerShape(26.dp)
    val containerColor = if (colors.isDark) {
        colors.surface
    } else {
        Color.White.copy(alpha = 0.84f)
    }
    val borderColor = if (colors.isDark) {
        Color.White.copy(alpha = 0.06f)
    } else {
        Color.White.copy(alpha = 0.92f)
    }

    Surface(
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (!colors.isDark) {
                    Modifier.shadow(
                        elevation = 24.dp,
                        shape = shape,
                        ambientColor = Color(0xFF0A2A7A).copy(alpha = 0.08f),
                        spotColor = Color(0xFF0A2A7A).copy(alpha = 0.10f)
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

/**
 * Connects a text field to Android Autofill using Compose UI's AutofillTree.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.pocketAutofill(
    autofillTypes: List<AutofillType>,
    onFill: (String) -> Unit
): Modifier = composed {
    val autofill = LocalAutofill.current
    val autofillTree = LocalAutofillTree.current
    val autofillNode = remember(autofillTypes) {
        AutofillNode(
            autofillTypes = autofillTypes,
            onFill = onFill
        )
    }
    DisposableEffect(autofillTree, autofillNode) {
        autofillTree += autofillNode
        onDispose {
            autofillTree.children.remove(autofillNode.id)
        }
    }
    this
        .onGloballyPositioned { coords ->
            autofillNode.boundingBox = coords.boundsInWindow()
        }
        .onFocusChanged { focusState ->
            autofill?.run {
                if (focusState.isFocused) {
                    requestAutofillForNode(autofillNode)
                } else {
                    cancelAutofillForNode(autofillNode)
                }
            }
        }
}

/**
 * Rounded 16dp Auth input with leading Material Symbols Rounded icon, optional trailing toggle,
 * autofill hint, focus ring, and inline announced error message.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AuthInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    leadingIcon: ImageVector,
    placeholder: String,
    modifier: Modifier = Modifier,
    inputTestTag: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
    errorText: String? = null,
    autofillTypes: List<AutofillType> = emptyList(),
    enabled: Boolean = true
) {
    val colors = PocketTheme.colors
    var isFocused by remember { mutableStateOf(false) }
    val hasError = !errorText.isNullOrBlank()
    val shape = RoundedCornerShape(16.dp)
    val fillColor = if (colors.isDark) {
        Color(0xFF25272A)
    } else {
        Color(0xFFF3F6FA)
    }
    val borderStroke = when {
        hasError && isFocused -> BorderStroke(1.8.dp, colors.negative)
        hasError -> BorderStroke(1.3.dp, colors.negative.copy(alpha = 0.85f))
        isFocused -> BorderStroke(1.8.dp, colors.primary)
        colors.isDark -> BorderStroke(0.75.dp, Color.White.copy(alpha = 0.06f))
        else -> BorderStroke(0.75.dp, Color(0xFF0A2A7A).copy(alpha = 0.08f))
    }
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = colors.muted,
            modifier = Modifier.padding(horizontal = 2.dp)
        )

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.ink),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { isFocused = it.isFocused }
                .then(
                    if (autofillTypes.isNotEmpty()) {
                        Modifier.pocketAutofill(autofillTypes = autofillTypes, onFill = onValueChange)
                    } else {
                        Modifier
                    }
                )
                .then(if (inputTestTag != null) Modifier.testTag(inputTestTag) else Modifier),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .background(fillColor, shape)
                        .border(borderStroke, shape)
                        .padding(
                            start = 14.dp,
                            end = if (trailingIcon != null) 4.dp else 14.dp,
                            top = 4.dp,
                            bottom = 4.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = when {
                            hasError -> colors.negative
                            isFocused -> colors.primary
                            else -> colors.muted
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.faint
                            )
                        }
                        innerTextField()
                    }
                    trailingIcon?.invoke()
                }
            }
        )

        if (hasError) {
            Text(
                text = errorText!!,
                style = MaterialTheme.typography.bodySmall,
                color = colors.negative,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
    }
}

@Composable
fun AuthMessageBanner(
    message: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
    bannerTestTag: String? = null,
    textTestTag: String? = null
) {
    val colors = PocketTheme.colors
    val bgColor = if (isError) colors.negativeSoft else colors.positiveSoft
    val fgColor = if (isError) colors.negative else colors.positive
    val icon = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        modifier = modifier
            .fillMaxWidth()
            .then(if (bannerTestTag != null) Modifier.testTag(bannerTestTag) else Modifier)
            .semantics {
                liveRegion = if (isError) LiveRegionMode.Assertive else LiveRegionMode.Polite
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = if (isError) "Error" else "Success",
                tint = fgColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = fgColor,
                modifier = Modifier
                    .weight(1f)
                    .then(if (textTestTag != null) Modifier.testTag(textTestTag) else Modifier)
            )
        }
    }
}

/**
 * Crisp multicolor Google "G" mark drawn with Compose Canvas (no external bitmap needed).
 */
@Composable
fun GoogleGLogo(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val strokeWidth = w * 0.19f
        val inset = strokeWidth / 2f + w * 0.04f
        val arcSize = Size(w - inset * 2f, h - inset * 2f)
        val topLeft = Offset(inset, inset)
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

        // Red (top)
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -140f,
            sweepAngle = 98f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Yellow (left)
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 140f,
            sweepAngle = 82f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Green (bottom)
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 38f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        // Blue (right curve + horizontal bar)
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -12f,
            sweepAngle = 54f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(w * 0.50f, h * 0.50f),
            end = Offset(w - inset * 0.72f, h * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt
        )
    }
}

/**
 * Strips raw Firebase / Credential error codes and turns technical messages into calm plain English.
 */
fun humanizeAuthError(raw: String?): String {
    if (raw.isNullOrBlank()) return "Something went wrong. Please try again."
    val stripped = raw
        .replace(Regex("\\s*\\((?:ERROR_|auth/|TYPE_|android\\.|Exception|[A-Z0-9_]{6,})[^)]*\\)"), "")
        .replace(Regex("\\[\\s*.*?\\s*]\\s*"), "")
        .trim()
    val lower = stripped.lowercase()
    return when {
        lower.contains("network") || lower.contains("unable to resolve host") || lower.contains("timeout") ->
            "You appear to be offline. Check your connection and try again."
        lower.contains("too-many-requests") || lower.contains("unusual activity") ->
            "Too many attempts right now. Please wait a moment and try again."
        lower.contains("malformed or has expired") || lower.contains("invalid credential") || lower.contains("wrong password") || lower.contains("incorrect email or password") ->
            "That email or password doesn't match. Please try again."
        lower.contains("already in use") || lower.contains("already exists") ->
            "An account already exists with that email. Try signing in instead."
        lower.contains("no account found") || lower.contains("user-not-found") ->
            "We couldn't find an account with that email."
        lower.contains("weak password") ->
            "Choose a stronger password with at least 8 characters."
        lower.contains("cancelled") || lower.contains("canceled") ->
            "Sign-in was cancelled. Tap below when you're ready."
        lower.contains("no credentials") || lower.contains("configuration missing") ->
            "Google Sign-In isn't available right now. Please try email and password."
        stripped.isBlank() -> "Something went wrong. Please try again."
        else -> stripped
    }
}

private val StrengthFairLight = Color(0xFFC47F00)

enum class PasswordStrength(
    val label: String,
    val progress: Float,
    val hint: String
) {
    WEAK("Weak", 0.25f, "Use 8+ characters"),
    FAIR("Fair", 0.52f, "Add a number or symbol"),
    GOOD("Good", 0.78f, "Almost there"),
    STRONG("Strong", 1f, "Great password")
}

/**
 * Purely visual strength hint for the Sign Up password meter; does not alter auth validation rules.
 */
fun evaluatePasswordStrength(password: String): PasswordStrength {
    if (password.length < 8) return PasswordStrength.WEAK
    var score = 1 // base point for meeting 8-char minimum
    if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score++
    if (password.any { it.isDigit() }) score++
    if (password.any { !it.isLetterOrDigit() }) score++
    if (password.length >= 12) score++
    return when {
        score >= 4 -> PasswordStrength.STRONG
        score == 3 -> PasswordStrength.GOOD
        score == 2 -> PasswordStrength.FAIR
        else -> PasswordStrength.WEAK
    }
}

/**
 * Thin rounded password strength progress bar with calm color and width transitions.
 */
@Composable
fun PasswordStrengthBar(
    password: String,
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    val reducedMotion = rememberReducedMotion()
    val strength = remember(password) { evaluatePasswordStrength(password) }
    val targetColor = when (strength) {
        PasswordStrength.WEAK -> colors.negative
        PasswordStrength.FAIR -> if (colors.isDark) colors.attention else StrengthFairLight
        PasswordStrength.GOOD -> colors.primary
        PasswordStrength.STRONG -> colors.positive
    }
    val animDuration = if (reducedMotion) 0 else 260
    val animatedProgress by animateFloatAsState(
        targetValue = strength.progress,
        animationSpec = tween(durationMillis = animDuration, easing = PocketMotion.EaseOut),
        label = "password_strength_progress"
    )
    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = animDuration, easing = PocketMotion.EaseOut),
        label = "password_strength_color"
    )
    val trackColor = if (colors.isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF0A2A7A).copy(alpha = 0.08f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
            .testTag("auth_password_strength_meter"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(trackColor)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress.coerceIn(0.05f, 1f))
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(animatedColor)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strength.label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = animatedColor
            )
            Text(
                text = strength.hint,
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted
            )
        }
    }
}

/**
 * Calm stroke-drawn checkmark inside a softly tinted circle for Sign Up completion.
 */
@Composable
fun AnimatedSuccessCheckmark(
    modifier: Modifier = Modifier,
    size: Dp = 68.dp
) {
    val colors = PocketTheme.colors
    val reducedMotion = rememberReducedMotion()
    var started by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { started = true }

    val ringProgress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 360,
            easing = PocketMotion.EaseOut
        ),
        label = "success_ring_progress"
    )
    val checkProgress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 320,
            delayMillis = if (reducedMotion) 0 else 160,
            easing = PocketMotion.EaseOut
        ),
        label = "success_check_progress"
    )

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Account created" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val strokePx = w * 0.068f
            val inset = strokePx / 2f + w * 0.04f

            drawCircle(
                color = colors.positiveSoft,
                radius = (w / 2f) * ringProgress.coerceIn(0f, 1f)
            )
            drawArc(
                color = colors.positive,
                startAngle = -90f,
                sweepAngle = 360f * ringProgress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(w - inset * 2f, h - inset * 2f),
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (checkProgress > 0f) {
                val fullCheck = Path().apply {
                    moveTo(w * 0.30f, h * 0.52f)
                    lineTo(w * 0.44f, h * 0.66f)
                    lineTo(w * 0.71f, h * 0.37f)
                }
                val measure = PathMeasure().apply { setPath(fullCheck, false) }
                val partial = Path()
                measure.getSegment(0f, measure.length * checkProgress.coerceIn(0f, 1f), partial, true)
                drawPath(
                    path = partial,
                    color = colors.positive,
                    style = Stroke(
                        width = strokePx * 1.1f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

