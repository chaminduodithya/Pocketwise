package com.chamindu.pocketwise.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------------------------------------------------------------------------
// Colour tokens (see DESIGN.md)
// ---------------------------------------------------------------------------

data class PocketColors(
    val bg: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val ink: Color,
    val muted: Color,
    val faint: Color,
    val primary: Color,
    val primarySoft: Color,
    val attention: Color,
    val attentionInk: Color,
    val positive: Color,
    val positiveSoft: Color,
    val negative: Color,
    val negativeSoft: Color,
    val divider: Color,
)

val LightPocketColors = PocketColors(
    bg = Color(0xFFF3F2EC),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFECEAE1),
    ink = Color(0xFF1D211A),
    muted = Color(0xFF5D6457),
    faint = Color(0xFF9AA08F),
    primary = Color(0xFF2F55E6),
    primarySoft = Color(0xFFE3E9FD),
    attention = Color(0xFFF8E27A),
    attentionInk = Color(0xFF4A3F00),
    positive = Color(0xFF1E7A46),
    positiveSoft = Color(0xFFE2F2E7),
    negative = Color(0xFFC0392B),
    negativeSoft = Color(0xFFFBE9E6),
    divider = Color(0xFFE6E4DA),
)

val DarkPocketColors = PocketColors(
    bg = Color(0xFF141613),
    surface = Color(0xFF1F221E),
    surfaceMuted = Color(0xFF2A2E28),
    ink = Color(0xFFF2F1EA),
    muted = Color(0xFFA8AD9E),
    faint = Color(0xFF6E7466),
    primary = Color(0xFF7D9BFF),
    primarySoft = Color(0xFF26315C),
    attention = Color(0xFFF8E27A),
    attentionInk = Color(0xFF4A3F00),
    positive = Color(0xFF4CC38A),
    positiveSoft = Color(0xFF1D3325),
    negative = Color(0xFFFF8A7A),
    negativeSoft = Color(0xFF3A2422),
    divider = Color(0xFF2E332C),
)

val LocalPocketColors = staticCompositionLocalOf { LightPocketColors }

/** Usage anywhere below PocketwiseTheme: `val colors = PocketTheme.colors` */
object PocketTheme {
    val colors: PocketColors
        @Composable get() = LocalPocketColors.current
}

// Category icon-tile tints: soft fill + saturated icon colour.
object CategoryTints {
    val Food = Color(0xFFFDEBD8) to Color(0xFFD97A16)
    val Transport = Color(0xFFE3E9FD) to Color(0xFF2F55E6)
    val Bills = Color(0xFFE8E4FB) to Color(0xFF6C4FD8)
    val Shopping = Color(0xFFFBE3EE) to Color(0xFFC2437E)
    val Entertainment = Color(0xFFFFF3C4) to Color(0xFFB8860B)
    val Health = Color(0xFFE2F2E7) to Color(0xFF1E7A46)
    val Other = Color(0xFFECEAE1) to Color(0xFF5D6457)
}

// ---------------------------------------------------------------------------
// Typography — system font, tabular figures for money
// ---------------------------------------------------------------------------

private val tabular = "tnum"

val PocketTypography = Typography(
    displaySmall = TextStyle( // balance hero
        fontSize = 34.sp, lineHeight = 40.sp,
        fontWeight = FontWeight.Bold, fontFeatureSettings = tabular,
    ),
    headlineMedium = TextStyle( // screen title
        fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold,
    ),
    titleMedium = TextStyle( // card title
        fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold,
    ),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    labelLarge = TextStyle( // button labels, amounts in rows
        fontSize = 15.sp, lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold, fontFeatureSettings = tabular,
    ),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp), // captions
    labelSmall = TextStyle( // section labels, uppercase them at call site
        fontSize = 12.sp, lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp,
    ),
)

val PocketShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp), // icon tiles
    small = RoundedCornerShape(16.dp),      // inputs
    medium = RoundedCornerShape(26.dp),     // cards
    large = RoundedCornerShape(28.dp),      // bottom sheets
    extraLarge = RoundedCornerShape(50),    // pills
)

// ---------------------------------------------------------------------------
// Theme
// ---------------------------------------------------------------------------

@Composable
fun PocketwiseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkPocketColors else LightPocketColors

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = colors.primary,
            onPrimary = Color.White,
            background = colors.bg,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            surfaceVariant = colors.surfaceMuted,
            onSurfaceVariant = colors.muted,
            error = colors.negative,
            outline = colors.divider,
        )
    } else {
        lightColorScheme(
            primary = colors.primary,
            onPrimary = Color.White,
            background = colors.bg,
            onBackground = colors.ink,
            surface = colors.surface,
            onSurface = colors.ink,
            surfaceVariant = colors.surfaceMuted,
            onSurfaceVariant = colors.muted,
            error = colors.negative,
            outline = colors.divider,
        )
    }

    CompositionLocalProvider(LocalPocketColors provides colors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PocketTypography,
            shapes = PocketShapes,
            content = content,
        )
    }
}

// ---------------------------------------------------------------------------
// Core components
// ---------------------------------------------------------------------------

/** White flat card on warm paper. No border, no shadow. */
@Composable
fun PocketCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = PocketTheme.colors
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
    ) {
        Column(Modifier.padding(20.dp)) { content() }
    }
}

/** The one loud thing: yellow "needs you" banner with a white pill button. */
@Composable
fun AttentionBanner(
    text: String,
    buttonLabel: String,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = colors.attention,
    ) {
        Row(
            Modifier.padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = colors.attentionInk,
            )
            Spacer(Modifier.width(12.dp))
            Button(
                onClick = onButtonClick,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = colors.ink,
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
            ) { Text(buttonLabel) }
        }
    }
}

/** Primary action: blue pill, 52dp tall. One per screen. */
@Composable
fun PrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PocketTheme.colors
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(52.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.primary,
            contentColor = Color.White,
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
    ) { Text(text, style = MaterialTheme.typography.labelLarge) }
}

/** Budget progress: muted track, blue fill, red when over. Pair with words. */
@Composable
fun BudgetProgress(
    fraction: Float, // spent / budget, can exceed 1f
    modifier: Modifier = Modifier,
) {
    val colors = PocketTheme.colors
    LinearProgressIndicator(
        progress = { fraction.coerceIn(0f, 1f) },
        modifier = modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
        color = if (fraction > 1f) colors.negative else colors.primary,
        trackColor = colors.surfaceMuted,
        strokeCap = StrokeCap.Round,
    )
}

/**
 * Transaction row. Put rows inside a PocketCard with hairline dividers
 * (colors.divider) between them.
 *
 * @param tint category tint pair from [CategoryTints]
 * @param icon 22dp line icon, tinted with tint.second
 */
@Composable
fun TransactionRow(
    name: String,
    subtitle: String, // "Keells · 20 December"
    amount: String,   // "−LKR 4,205.00" or "+LKR 40,000.00"
    tint: Pair<Color, Color>,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    icon: @Composable () -> Unit,
) {
    val colors = PocketTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(tint.first),
            contentAlignment = Alignment.Center,
        ) { icon() }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge, color = colors.ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.muted)
        }
        Text(amount, style = MaterialTheme.typography.labelLarge, color = colors.ink)
    }
}

/**
 * Composer-style add bar: white pill with placeholder text and a round blue
 * "+" button. Sits above the bottom tab bar; tapping opens the entry sheet.
 */
@Composable
fun AddExpenseBar(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Add an expense…",
) {
    val colors = PocketTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth().clickable { onClick() },
        shape = CircleShape,
        color = colors.surface,
        shadowElevation = 8.dp,
    ) {
        Row(
            Modifier.padding(start = 20.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                placeholder,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.faint,
            )
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text("+", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}
