package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

// ---------------------------------------------------------------------------
// Muse-style Colour tokens (see DESIGN.md)
// ---------------------------------------------------------------------------

@Immutable
data class PocketColors(
    val bg: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val ink: Color,
    val muted: Color,
    val faint: Color,
    val primary: Color,
    val onPrimary: Color,
    val primarySoft: Color,
    val attention: Color,
    val attentionInk: Color,
    val attentionButton: Color,
    val attentionButtonInk: Color,
    val positive: Color,
    val onPositive: Color,
    val positiveSoft: Color,
    val negative: Color,
    val onNegative: Color,
    val negativeSoft: Color,
    val divider: Color,
    val scrim: Color,
    val isDark: Boolean
)

val LightPocketColors = PocketColors(
    bg = Color(0xFFF5F5F3),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFEEEEEC),
    ink = Color(0xFF17181A),
    muted = Color(0xFF5F6368),
    faint = Color(0xFF9AA0A6),
    primary = Color(0xFF0057D9),
    onPrimary = Color(0xFFFFFFFF),
    primarySoft = Color(0xFFE5EFFD),
    attention = Color(0xFFE8F0FE),
    attentionInk = Color(0xFF17181A),
    attentionButton = Color(0xFFFFFFFF),
    attentionButtonInk = Color(0xFF17181A),
    positive = Color(0xFF1E7A46),
    onPositive = Color(0xFFFFFFFF),
    positiveSoft = Color(0xFFE5F4EB),
    negative = Color(0xFFC53030),
    onNegative = Color(0xFFFFFFFF),
    negativeSoft = Color(0xFFFCECEC),
    divider = Color(0xFFE4E6E8),
    scrim = Color(0x59000000),
    isDark = false
)

val DarkPocketColors = PocketColors(
    bg = Color(0xFF101112),
    surface = Color(0xFF1C1D1F),
    surfaceMuted = Color(0xFF2A2B2D),
    ink = Color(0xFFF4F4F5),
    muted = Color(0xFFA1A5AB),
    faint = Color(0xFF6B7077),
    primary = Color(0xFF4C9AFF),
    onPrimary = Color(0xFFFFFFFF),
    primarySoft = Color(0xFF1A2D4A),
    attention = Color(0xFF232C3B),
    attentionInk = Color(0xFFF4F4F5),
    attentionButton = Color(0xFFF4F4F5),
    attentionButtonInk = Color(0xFF17181A),
    positive = Color(0xFF4CC38A),
    onPositive = Color(0xFF0D2618),
    positiveSoft = Color(0xFF1A2E24),
    negative = Color(0xFFFF8A80),
    onNegative = Color(0xFF3A1310),
    negativeSoft = Color(0xFF352020),
    divider = Color(0xFF2C2D2F),
    scrim = Color(0x73000000),
    isDark = true
)

val LocalPocketColors = staticCompositionLocalOf { LightPocketColors }

/** Usage anywhere below PocketwiseTheme: `val colors = PocketTheme.colors` */
object PocketTheme {
    val colors: PocketColors
        @Composable get() = LocalPocketColors.current
}

// Category icon-tile tints: neutral soft fill + clean icon colour (no warm/yellowish cast).
object CategoryTints {
    val Food = Color(0xFFF5ECE6) to Color(0xFFC2591A)
    val Transport = LightPocketColors.primarySoft to LightPocketColors.primary
    val Bills = Color(0xFFEEEBFA) to Color(0xFF6447D4)
    val Shopping = Color(0xFFF8EBF2) to Color(0xFFBA3774)
    val Entertainment = Color(0xFFEAF2FA) to Color(0xFF2E64B8)
    val Health = Color(0xFFE5F4EB) to Color(0xFF1E7A46)
    val Salary = Color(0xFFE5F4EB) to Color(0xFF1E7A46)
    val Other = Color(0xFFEEEEEC) to Color(0xFF5F6368)

    fun forCategory(name: String, isDark: Boolean = false): Pair<Color, Color> {
        val lower = name.lowercase(Locale.US)
        val lightPair = when {
            lower.contains("food") || lower.contains("dining") || lower.contains("grocer") -> Food
            lower.contains("transport") || lower.contains("fuel") || lower.contains("bus") || lower.contains("uber") -> Transport
            lower.contains("bill") || lower.contains("utilit") || lower.contains("wifi") || lower.contains("reload") || lower.contains("electric") -> Bills
            lower.contains("shop") || lower.contains("cloth") -> Shopping
            lower.contains("entertain") || lower.contains("movie") || lower.contains("fun") -> Entertainment
            lower.contains("health") || lower.contains("med") -> Health
            lower.contains("salary") || lower.contains("income") || lower.contains("bonus") || lower.contains("freelance") -> Salary
            else -> Other
        }
        return if (!isDark) {
            lightPair
        } else {
            val darkIcon = when {
                lower.contains("food") || lower.contains("dining") || lower.contains("grocer") -> Color(0xFFF09D67)
                lower.contains("transport") || lower.contains("fuel") || lower.contains("bus") || lower.contains("uber") -> DarkPocketColors.primary
                lower.contains("bill") || lower.contains("utilit") || lower.contains("wifi") || lower.contains("reload") || lower.contains("electric") -> Color(0xFFB39DFF)
                lower.contains("shop") || lower.contains("cloth") -> Color(0xFFEC8AB6)
                lower.contains("entertain") || lower.contains("movie") || lower.contains("fun") -> DarkPocketColors.primary
                lower.contains("health") || lower.contains("med") -> Color(0xFF4CC38A)
                lower.contains("salary") || lower.contains("income") || lower.contains("bonus") || lower.contains("freelance") -> Color(0xFF4CC38A)
                else -> Color(0xFFA1A5AB)
            }
            darkIcon.copy(alpha = 0.16f) to darkIcon
        }
    }

    fun chartColorFor(name: String, isDark: Boolean = false): Color {
        return forCategory(name, isDark).second
    }
}

// ---------------------------------------------------------------------------
// Typography — system font, tabular figures for money
// ---------------------------------------------------------------------------

private const val TABULAR = "tnum"

val PocketTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 40.sp, lineHeight = 46.sp,
        fontWeight = FontWeight.Bold, fontFeatureSettings = TABULAR
    ),
    displayMedium = TextStyle(
        fontSize = 36.sp, lineHeight = 42.sp,
        fontWeight = FontWeight.Bold, fontFeatureSettings = TABULAR
    ),
    displaySmall = TextStyle( // balance hero
        fontSize = 34.sp, lineHeight = 40.sp,
        fontWeight = FontWeight.Bold, fontFeatureSettings = TABULAR
    ),
    headlineLarge = TextStyle(
        fontSize = 28.sp, lineHeight = 34.sp,
        fontWeight = FontWeight.Bold, fontFeatureSettings = TABULAR
    ),
    headlineMedium = TextStyle( // screen title
        fontSize = 24.sp, lineHeight = 30.sp,
        fontWeight = FontWeight.Bold
    ),
    headlineSmall = TextStyle(
        fontSize = 20.sp, lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp, lineHeight = 25.sp,
        fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR
    ),
    titleMedium = TextStyle( // card title
        fontSize = 18.sp, lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleSmall = TextStyle(
        fontSize = 15.sp, lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp, lineHeight = 22.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 15.sp, lineHeight = 22.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle( // captions
        fontSize = 13.sp, lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle( // button labels, amounts in rows
        fontSize = 15.sp, lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR
    ),
    labelMedium = TextStyle(
        fontSize = 13.sp, lineHeight = 18.sp,
        fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR
    ),
    labelSmall = TextStyle( // section labels, uppercase them at call site
        fontSize = 12.sp, lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp
    )
)

val PocketShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp), // icon tiles
    small = RoundedCornerShape(16.dp),      // inputs
    medium = RoundedCornerShape(26.dp),     // cards
    large = RoundedCornerShape(28.dp),      // bottom sheets
    extraLarge = RoundedCornerShape(50)     // pills
)

// ---------------------------------------------------------------------------
// Theme
// ---------------------------------------------------------------------------

@Composable
fun PocketwiseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkPocketColors else LightPocketColors

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            primaryContainer = colors.primarySoft,
            onPrimaryContainer = colors.primary,
            secondary = colors.positive,
            onSecondary = colors.onPositive,
            secondaryContainer = colors.positiveSoft,
            onSecondaryContainer = colors.positive,
            tertiary = colors.negative,
            onTertiary = colors.onNegative,
            tertiaryContainer = colors.negativeSoft,
            onTertiaryContainer = colors.negative,
            background = colors.bg,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            surfaceVariant = colors.surfaceMuted,
            onSurfaceVariant = colors.muted,
            surfaceContainerLowest = colors.bg,
            surfaceContainerLow = colors.surface,
            surfaceContainer = colors.surface,
            surfaceContainerHigh = colors.surface,
            surfaceContainerHighest = colors.surfaceMuted,
            error = colors.negative,
            onError = colors.onNegative,
            errorContainer = colors.negativeSoft,
            onErrorContainer = colors.negative,
            outline = colors.faint,
            outlineVariant = colors.divider
        )
    } else {
        lightColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            primaryContainer = colors.primarySoft,
            onPrimaryContainer = colors.primary,
            secondary = colors.positive,
            onSecondary = colors.onPositive,
            secondaryContainer = colors.positiveSoft,
            onSecondaryContainer = colors.positive,
            tertiary = colors.negative,
            onTertiary = colors.onNegative,
            tertiaryContainer = colors.negativeSoft,
            onTertiaryContainer = colors.negative,
            background = colors.bg,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            surfaceVariant = colors.surfaceMuted,
            onSurfaceVariant = colors.muted,
            surfaceContainerLowest = colors.surface,
            surfaceContainerLow = colors.surface,
            surfaceContainer = colors.surface,
            surfaceContainerHigh = colors.surface,
            surfaceContainerHighest = colors.surfaceMuted,
            error = colors.negative,
            onError = colors.onNegative,
            errorContainer = colors.negativeSoft,
            onErrorContainer = colors.negative,
            outline = colors.faint,
            outlineVariant = colors.divider
        )
    }

    CompositionLocalProvider(LocalPocketColors provides colors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PocketTypography,
            shapes = PocketShapes,
            content = content
        )
    }
}

// ---------------------------------------------------------------------------
// Core Muse-style components
// ---------------------------------------------------------------------------

/** White flat card on warm paper. No border, no shadow. */
@Composable
fun PocketCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    containerColor: Color = PocketTheme.colors.surface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

/** Hairline divider used only inside cards, inset to align with row text. */
@Composable
fun PocketInsetDivider(
    startIndent: Dp = 58.dp,
    endIndent: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    HorizontalDivider(
        modifier = modifier.padding(start = startIndent, end = endIndent),
        thickness = 1.dp,
        color = PocketTheme.colors.divider
    )
}

/** Section label above a card or group, rendered uppercase with +0.6 tracking. */
@Composable
fun PocketSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = PocketTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall,
            color = colors.muted
        )
        trailing?.invoke()
    }
}

/** The one loud thing: yellow "needs you" banner with a white pill button. */
@Composable
fun AttentionBanner(
    text: String,
    buttonLabel: String,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = colors.attention
    ) {
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = colors.attentionInk
            )
            Spacer(Modifier.width(12.dp))
            Button(
                onClick = onButtonClick,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.attentionButton,
                    contentColor = colors.attentionButtonInk
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(text = buttonLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Primary action: blue pill, 52dp tall. One per screen. */
@Composable
fun PrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val colors = PocketTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = colors.onPrimary,
            disabledContainerColor = colors.surfaceMuted,
            disabledContentColor = colors.faint
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp)
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Budget progress: muted track, blue fill, red when over. Pair with words. */
@Composable
fun BudgetProgress(
    fraction: Float,
    modifier: Modifier = Modifier,
    fillColor: Color? = null,
    height: Dp = 8.dp
) {
    val colors = PocketTheme.colors
    val resolvedFill = fillColor ?: if (fraction > 1f) colors.negative else colors.primary
    LinearProgressIndicator(
        progress = { fraction.coerceIn(0f, 1f) },
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape),
        color = resolvedFill,
        trackColor = colors.surfaceMuted,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {}
    )
}

/**
 * Transaction row inside a PocketCard with hairline dividers (colors.divider) between rows.
 */
@Composable
fun TransactionRow(
    name: String,
    subtitle: String,
    amount: String,
    tint: Pair<Color, Color>,
    modifier: Modifier = Modifier,
    amountColor: Color = PocketTheme.colors.ink,
    secondaryMeta: String? = null,
    onClick: (() -> Unit)? = null,
    icon: @Composable () -> Unit
) {
    val colors = PocketTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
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
            icon()
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = amount,
                style = MaterialTheme.typography.labelLarge,
                color = amountColor,
                maxLines = 1
            )
            if (!secondaryMeta.isNullOrBlank()) {
                Text(
                    text = secondaryMeta,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Composer-style add bar: white pill with placeholder text and a round blue
 * "+" button. Sits above the bottom tab bar; tapping opens the entry screen.
 */
@Composable
fun AddExpenseBar(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Add an expense…",
    actionContentDescription: String = "Add transaction"
) {
    val colors = PocketTheme.colors
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .semantics { contentDescription = actionContentDescription },
        shape = CircleShape,
        color = colors.surface,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 7.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = placeholder,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
