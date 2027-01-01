package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
    val heroGradientStart: Color,
    val heroGradientMid: Color,
    val heroGradientEnd: Color,
    val heroAccent: Color,
    val onHero: Color,
    val ambientTopBg: Color,
    val ambientBottomBg: Color,
    val ambientNeutralGlow: Color,
    val ambientBlueGlow: Color,
    val ambientBlueGlowCore: Color,
    val ambientVignette: Color,
    val ambientCardBorder: Color?,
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
    primarySoft = Color(0xFFE1EDFB),
    attention = Color(0xFFF8E27A),
    attentionInk = Color(0xFF4A3F00),
    attentionButton = Color(0xFFFFFFFF),
    attentionButtonInk = Color(0xFF17181A),
    positive = Color(0xFF1E7A46),
    onPositive = Color(0xFFFFFFFF),
    positiveSoft = Color(0xFFE2F2E7),
    negative = Color(0xFFC0392B),
    onNegative = Color(0xFFFFFFFF),
    negativeSoft = Color(0xFFFBE9E6),
    divider = Color(0xFFE8E8E6),
    scrim = Color(0x59000000),
    heroGradientStart = Color(0xFF050B2E),
    heroGradientMid = Color(0xFF0A2A7A),
    heroGradientEnd = Color(0xFF0057D9),
    heroAccent = Color(0xFF3DA9FF),
    onHero = Color(0xFF17181A),
    ambientTopBg = Color(0xFFC9E6F5),
    ambientBottomBg = Color(0xFFF7FAFA),
    ambientNeutralGlow = Color(0xFFFFFFFF).copy(alpha = 0.72f),
    ambientBlueGlow = Color(0xFFDCEEF7).copy(alpha = 0.80f),
    ambientBlueGlowCore = Color(0xFFC5E3FB).copy(alpha = 0.24f),
    ambientVignette = Color.Transparent,
    ambientCardBorder = null,
    isDark = false
)

val DarkPocketColors = PocketColors(
    bg = Color(0xFF101112),
    surface = Color(0xFF1C1D1F),
    surfaceMuted = Color(0xFF2A2B2D),
    ink = Color(0xFFF4F4F5),
    muted = Color(0xFFA1A5AB),
    faint = Color(0xFF6B7078),
    primary = Color(0xFF4C9AFF),
    onPrimary = Color(0xFFFFFFFF),
    primarySoft = Color(0xFF1E2A44),
    attention = Color(0xFFF8E27A),
    attentionInk = Color(0xFF4A3F00),
    attentionButton = Color(0xFFFFFFFF),
    attentionButtonInk = Color(0xFF17181A),
    positive = Color(0xFF4CC38A),
    onPositive = Color(0xFF0D2618),
    positiveSoft = Color(0xFF1A2E24),
    negative = Color(0xFFFF8A7A),
    onNegative = Color(0xFF3A1310),
    negativeSoft = Color(0xFF352020),
    divider = Color(0xFF2C2D2F),
    scrim = Color(0x73000000),
    heroGradientStart = Color(0xFF03061A),
    heroGradientMid = Color(0xFF06194A),
    heroGradientEnd = Color(0xFF003482),
    heroAccent = Color(0xFF2366AD),
    onHero = Color(0xFFF4F4F5),
    ambientTopBg = Color(0xFF050607),
    ambientBottomBg = Color(0xFF101112),
    ambientNeutralGlow = Color(0xFFEAECEF).copy(alpha = 0.15f),
    ambientBlueGlow = Color(0xFF0057D9).copy(alpha = 0.24f),
    ambientBlueGlowCore = Color(0xFF4C9AFF).copy(alpha = 0.13f),
    ambientVignette = Color(0xFF050607).copy(alpha = 0.24f),
    ambientCardBorder = Color(0xFFFFFFFF).copy(alpha = 0.06f),
    isDark = true
)

val LocalPocketColors = staticCompositionLocalOf { LightPocketColors }
val LocalAmbientSurface = staticCompositionLocalOf { false }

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
// Typography — bundled Inter (Regular / Medium / SemiBold / Bold), tnum money
// ---------------------------------------------------------------------------

private const val TABULAR = "tnum"

val PocketTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 38.sp, lineHeight = 44.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.76).sp,
        fontFeatureSettings = TABULAR
    ),
    displayMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 36.sp, lineHeight = 42.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.72).sp,
        fontFeatureSettings = TABULAR
    ),
    displaySmall = TextStyle( // balance hero: 34sp SemiBold, -0.02em, tnum
        fontFamily = InterFontFamily,
        fontSize = 34.sp, lineHeight = 40.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.68).sp,
        fontFeatureSettings = TABULAR
    ),
    headlineLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 28.sp, lineHeight = 34.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.56).sp,
        fontFeatureSettings = TABULAR
    ),
    headlineMedium = TextStyle( // screen title (e.g. December): 24sp SemiBold, tight
        fontFamily = InterFontFamily,
        fontSize = 24.sp, lineHeight = 30.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.36).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 20.sp, lineHeight = 26.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.25).sp,
        fontFeatureSettings = TABULAR
    ),
    titleLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 19.sp, lineHeight = 25.sp,
        fontWeight = FontWeight.SemiBold, letterSpacing = (-0.20).sp,
        fontFeatureSettings = TABULAR
    ),
    titleMedium = TextStyle( // card headings: 17sp Medium
        fontFamily = InterFontFamily,
        fontSize = 17.sp, lineHeight = 23.sp,
        fontWeight = FontWeight.Medium, letterSpacing = (-0.15).sp
    ),
    titleSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 15.sp, lineHeight = 20.sp,
        fontWeight = FontWeight.Medium
    ),
    bodyLarge = TextStyle( // body / list rows: 15sp Regular
        fontFamily = InterFontFamily,
        fontSize = 15.sp, lineHeight = 21.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontSize = 15.sp, lineHeight = 21.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle( // captions / secondary: 13sp Regular
        fontFamily = InterFontFamily,
        fontSize = 13.sp, lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle( // buttons, row amounts: 15sp Medium, tnum
        fontFamily = InterFontFamily,
        fontSize = 15.sp, lineHeight = 20.sp,
        fontWeight = FontWeight.Medium, fontFeatureSettings = TABULAR
    ),
    labelMedium = TextStyle( // pills, chips, nav labels: 13sp Medium, tnum
        fontFamily = InterFontFamily,
        fontSize = 13.sp, lineHeight = 18.sp,
        fontWeight = FontWeight.Medium, fontFeatureSettings = TABULAR
    ),
    labelSmall = TextStyle( // uppercase labels: 11sp Medium, +0.08em
        fontFamily = InterFontFamily,
        fontSize = 11.sp, lineHeight = 15.sp,
        fontWeight = FontWeight.Medium, letterSpacing = 0.88.sp,
        fontFeatureSettings = TABULAR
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

/**
 * Fixed ambient gradient backdrop rendered purely with Compose brushes (no image asset,
 * no blur over scrolling content). Used on Home only until approved for other tabs.
 */
@Composable
fun PocketAmbientBackground(
    modifier: Modifier = Modifier,
    intensity: Float = 1f,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = PocketTheme.colors
    val clamped = intensity.coerceIn(0f, 1.5f)
    val reducedMotion = rememberReducedMotion()
    val isResumed = rememberIsResumed()

    // Extremely slow ambient drift (28-34s); stops automatically off-screen or under reduced motion.
    val driftX: Float
    val driftY: Float
    if (!reducedMotion && isResumed) {
        val drift = rememberInfiniteTransition(label = "ambient_drift")
        val xAnim by drift.animateFloat(
            initialValue = -0.04f,
            targetValue = 0.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 28_000, easing = PocketMotion.EaseOut),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ambient_drift_x"
        )
        val yAnim by drift.animateFloat(
            initialValue = -0.02f,
            targetValue = 0.02f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 34_000, easing = PocketMotion.EaseOut),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ambient_drift_y"
        )
        driftX = xAnim
        driftY = yAnim
    } else {
        driftX = 0f
        driftY = 0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val w = size.width
                val h = size.height

                if (!colors.isDark) {
                    // Light mode: Stronger Zenvest sky covering top 45-50%, fading to near-white low down
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.00f to colors.ambientTopBg,
                            0.24f to Color(0xFFD6EBF6),
                            0.48f to Color(0xFFE4F1F9),
                            0.74f to Color(0xFFF3F8FB),
                            1.00f to colors.ambientBottomBg
                        )
                    )

                    // 3 large soft white cloud-like radial glows with ultra-slow drift
                    val cloud1 = Color.White.copy(alpha = (0.72f * clamped).coerceIn(0f, 1f))
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to cloud1,
                            0.50f to cloud1.copy(alpha = cloud1.alpha * 0.42f),
                            1.0f to Color.Transparent,
                            center = Offset(w * (0.22f + driftX), h * (0.13f + driftY)),
                            radius = maxOf(w * 0.85f, h * 0.28f)
                        )
                    )
                    val cloud2 = Color.White.copy(alpha = (0.64f * clamped).coerceIn(0f, 1f))
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to cloud2,
                            0.55f to cloud2.copy(alpha = cloud2.alpha * 0.36f),
                            1.0f to Color.Transparent,
                            center = Offset(w * (0.80f - driftX * 0.8f), h * (0.17f - driftY * 0.8f)),
                            radius = maxOf(w * 0.78f, h * 0.26f)
                        )
                    )
                    val cloud3 = Color.White.copy(alpha = (0.50f * clamped).coerceIn(0f, 1f))
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to cloud3,
                            0.55f to cloud3.copy(alpha = cloud3.alpha * 0.30f),
                            1.0f to Color.Transparent,
                            center = Offset(w * (0.48f + driftX * 0.6f), h * (0.31f + driftY * 0.5f)),
                            radius = maxOf(w * 0.74f, h * 0.22f)
                        )
                    )

                    // Very faint pastel aurora atmosphere behind the hero (low opacity, never loud)
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to Color(0xFFB8DCF7).copy(alpha = (0.20f * clamped).coerceIn(0f, 1f)),
                            1.0f to Color.Transparent,
                            center = Offset(w * (0.18f + driftX * 0.5f), h * (0.23f - driftY * 0.4f)),
                            radius = maxOf(w * 0.62f, h * 0.22f)
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to Color(0xFFF5C7DB).copy(alpha = (0.13f * clamped).coerceIn(0f, 1f)),
                            1.0f to Color.Transparent,
                            center = Offset(w * (0.82f - driftX * 0.5f), h * (0.24f + driftY * 0.4f)),
                            radius = maxOf(w * 0.54f, h * 0.20f)
                        )
                    )
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to Color(0xFFFFD9C2).copy(alpha = (0.10f * clamped).coerceIn(0f, 1f)),
                            1.0f to Color.Transparent,
                            center = Offset(w * (0.64f + driftX * 0.4f), h * (0.29f - driftY * 0.3f)),
                            radius = maxOf(w * 0.48f, h * 0.18f)
                        )
                    )
                } else {
                    // Dark mode: Approved Vaulto near-black base + subtle neutral/blue top glows
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to colors.ambientTopBg,
                            0.55f to colors.ambientBottomBg,
                            1.0f to colors.ambientBottomBg
                        )
                    )

                    val neutralGlow = colors.ambientNeutralGlow.copy(
                        alpha = (colors.ambientNeutralGlow.alpha * clamped).coerceIn(0f, 1f)
                    )
                    val neutralRadius = maxOf(w * 0.92f, h * 0.42f)
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to neutralGlow,
                            0.52f to neutralGlow.copy(alpha = neutralGlow.alpha * 0.36f),
                            1.0f to Color.Transparent,
                            center = Offset(w * (0.28f + driftX * 0.7f), h * (0.01f + driftY * 0.5f)),
                            radius = neutralRadius
                        )
                    )

                    val blueGlow = colors.ambientBlueGlow.copy(
                        alpha = (colors.ambientBlueGlow.alpha * clamped).coerceIn(0f, 1f)
                    )
                    val blueRadius = maxOf(w * 0.88f, h * 0.44f)
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to blueGlow,
                            0.48f to blueGlow.copy(alpha = blueGlow.alpha * 0.40f),
                            1.0f to Color.Transparent,
                            center = Offset(w * (0.92f - driftX * 0.7f), h * (0.02f - driftY * 0.4f)),
                            radius = blueRadius
                        )
                    )

                    val coreGlow = colors.ambientBlueGlowCore.copy(
                        alpha = (colors.ambientBlueGlowCore.alpha * clamped).coerceIn(0f, 1f)
                    )
                    val coreRadius = maxOf(w * 0.50f, h * 0.25f)
                    drawRect(
                        brush = Brush.radialGradient(
                            0.0f to coreGlow,
                            1.0f to Color.Transparent,
                            center = Offset(w * 0.96f, 0f),
                            radius = coreRadius
                        )
                    )

                    if (colors.ambientVignette != Color.Transparent) {
                        val vignetteRadius = maxOf(w, h) * 0.88f
                        drawRect(
                            brush = Brush.radialGradient(
                                0.55f to Color.Transparent,
                                1.0f to colors.ambientVignette,
                                center = Offset(w * 0.50f, h * 0.42f),
                                radius = vignetteRadius
                            )
                        )
                    }
                }
            },
        content = content
    )
}

/**
 * Flat card. No border in light mode; optional hairline 6% white border when sitting
 * on Home's dark ambient background. No shadow in either mode.
 */
@Composable
fun PocketCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    containerColor: Color = PocketTheme.colors.surface,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PocketTheme.colors
    val cardShape = RoundedCornerShape(if (LocalAmbientSurface.current && !colors.isDark) 28.dp else 26.dp)
    val resolvedBorder = border ?: if (LocalAmbientSurface.current && colors.ambientCardBorder != null) {
        BorderStroke(0.75.dp, colors.ambientCardBorder)
    } else {
        null
    }
    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        Card(
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = modifier
                .fillMaxWidth()
                .pocketPressScale(interactionSource, pressedScale = PocketMotion.CardPressScale),
            shape = cardShape,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = resolvedBorder,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Card(
            modifier = modifier.fillMaxWidth(),
            shape = cardShape,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            border = resolvedBorder,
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

/** The one loud thing: slim yellow "needs you" strip with a compact pill button. */
@Composable
fun AttentionBanner(
    text: String,
    buttonLabel: String,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
    quietStyle: Boolean = false
) {
    val colors = PocketTheme.colors
    val containerColor = if (quietStyle) Color(0xFFFDF5D2) else colors.attention
    val borderStroke = if (quietStyle) BorderStroke(1.dp, Color(0xFFF0E2A8)) else null
    val textColor = if (quietStyle) Color(0xFF52440A) else colors.attentionInk
    val btnColor = if (quietStyle) Color.White.copy(alpha = 0.92f) else colors.attentionButton
    val btnBorder = if (quietStyle) BorderStroke(1.dp, Color(0xFFE7D89E)) else null
    val shape = RoundedCornerShape(if (quietStyle) 14.dp else 18.dp)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
        border = borderStroke
    ) {
        Row(
            modifier = Modifier.padding(
                start = if (quietStyle) 12.dp else 16.dp,
                end = if (quietStyle) 4.dp else 6.dp,
                top = if (quietStyle) 0.dp else 2.dp,
                bottom = if (quietStyle) 0.dp else 2.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = if (quietStyle) 6.dp else 8.dp),
                style = if (quietStyle) {
                    MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal
                    )
                } else {
                    MaterialTheme.typography.labelMedium
                },
                color = textColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onButtonClick),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = btnColor,
                    border = btnBorder
                ) {
                    Text(
                        text = buttonLabel,
                        style = if (quietStyle) {
                            MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                letterSpacing = 0.sp,
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                        },
                        color = colors.attentionButtonInk,
                        maxLines = 1,
                        modifier = Modifier.padding(
                            horizontal = if (quietStyle) 10.dp else 14.dp,
                            vertical = if (quietStyle) 4.dp else 6.dp
                        )
                    )
                }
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
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val colorSpec = if (reducedMotion) {
        tween<Color>(0)
    } else {
        tween<Color>(durationMillis = PocketMotion.CrossfadeMs, easing = PocketMotion.EaseOut)
    }
    val containerColor by animateColorAsState(
        targetValue = if (enabled) colors.primary else colors.surfaceMuted,
        animationSpec = colorSpec,
        label = "primary_pill_container"
    )
    val contentColor by animateColorAsState(
        targetValue = if (enabled) colors.onPrimary else colors.faint,
        animationSpec = colorSpec,
        label = "primary_pill_content"
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .pocketPressScale(interactionSource, enabled = enabled),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor,
            disabledContentColor = contentColor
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

/** Budget progress: muted track, blue fill, red when over. Animated width, no stop-indicator dots. */
@Composable
fun BudgetProgress(
    fraction: Float,
    modifier: Modifier = Modifier,
    fillColor: Color? = null,
    height: Dp = 8.dp
) {
    val colors = PocketTheme.colors
    val reducedMotion = rememberReducedMotion()
    var started by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { started = true }
    val target = if (started) fraction.coerceIn(0f, 1f) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = target,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            tween(durationMillis = 650, easing = PocketMotion.EaseOut)
        },
        label = "budget_progress"
    )
    val resolvedFill = fillColor ?: if (fraction > 1f) colors.negative else colors.primary
    LinearProgressIndicator(
        progress = { animatedFraction },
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
    lighterWeight: Boolean = false,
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
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (lighterWeight) FontWeight.Normal else FontWeight.Medium
                ),
                color = colors.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Normal),
                color = colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = amount,
                style = if (lighterWeight) {
                    MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium)
                } else {
                    MaterialTheme.typography.labelLarge
                },
                color = amountColor,
                maxLines = 1
            )
            if (!secondaryMeta.isNullOrBlank()) {
                Text(
                    text = secondaryMeta,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Normal),
                    color = colors.muted,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Balance hero card — dual-mood:
 *  - Light mode: Zenvest frosted iridescent pearl surface with a soft pink-peach-blue
 *    aurora sweep in one corner and crisp dark ink text. (ONLY glass/aurora in the app.)
 *  - Dark mode: Approved Vaulto deep navy-to-blue diagonal gradient with crisp white text.
 * Zero banking-card chrome (no chip, card number, account number, or network logos).
 */
@Composable
fun HeroGradientCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = PocketTheme.colors
    val shape = RoundedCornerShape(if (colors.isDark) 26.dp else 28.dp)
    if (!colors.isDark) {
        val reducedMotion = rememberReducedMotion()
        val isResumed = rememberIsResumed()
        val auroraShift: Float
        if (!reducedMotion && isResumed) {
            val aurora = rememberInfiniteTransition(label = "hero_aurora")
            val shift by aurora.animateFloat(
                initialValue = -0.05f,
                targetValue = 0.05f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 26_000, easing = PocketMotion.EaseOut),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "hero_aurora_shift"
            )
            auroraShift = shift
        } else {
            auroraShift = 0f
        }

        // Layered Zenvest frosted stack: subtle second card edge peeking up/right behind the hero
        Box(modifier = modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.White.copy(alpha = 0.36f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.60f)),
                modifier = Modifier
                    .matchParentSize()
                    .padding(start = 26.dp, end = 2.dp, bottom = 18.dp)
            ) {}

            Box(
                modifier = Modifier
                    .padding(top = 10.dp, end = 12.dp)
                    .fillMaxWidth()
                    .shadow(
                        elevation = 14.dp,
                        shape = shape,
                        ambientColor = Color(0xFF7CA8C9).copy(alpha = 0.16f),
                        spotColor = Color(0xFF7CA8C9).copy(alpha = 0.20f),
                        clip = false
                    )
                    .clip(shape)
                    .drawBehind {
                        // Frosted translucent white (55-68%) so sky and clouds visibly show through
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.68f),
                                    Color.White.copy(alpha = 0.55f),
                                    Color(0xFFF3F8FC).copy(alpha = 0.66f)
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(size.width, size.height)
                            )
                        )
                        // Very faint pink-peach-blue aurora sweep shifting slowly in the right corner
                        drawRect(
                            brush = Brush.radialGradient(
                                0.0f to Color(0xFFF5BBD4).copy(alpha = 0.18f),
                                0.60f to Color(0xFFF7CEE0).copy(alpha = 0.07f),
                                1.0f to Color.Transparent,
                                center = Offset(size.width * (0.90f + auroraShift), size.height * (0.44f - auroraShift * 0.8f)),
                                radius = size.minDimension * 0.88f
                            )
                        )
                        drawRect(
                            brush = Brush.radialGradient(
                                0.0f to Color(0xFFFFD3B8).copy(alpha = 0.15f),
                                0.65f to Color(0xFFFFE5D4).copy(alpha = 0.06f),
                                1.0f to Color.Transparent,
                                center = Offset(size.width * (0.72f - auroraShift * 0.8f), size.height * (0.78f + auroraShift * 0.6f)),
                                radius = size.minDimension * 0.74f
                            )
                        )
                        drawRect(
                            brush = Brush.radialGradient(
                                0.0f to Color(0xFFB3D9F9).copy(alpha = 0.16f),
                                1.0f to Color.Transparent,
                                center = Offset(size.width * (0.86f + auroraShift * 0.6f), size.height * (0.12f + auroraShift * 0.5f)),
                                radius = size.minDimension * 0.70f
                            )
                        )
                    }
                    .then(
                        Modifier.clip(shape)
                    )
            ) {
                Surface(
                    shape = shape,
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.90f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(contentPadding),
                        content = content
                    )
                }
            }
        }
    } else {
        // Dark mode: Approved Vaulto deep navy-to-Pocketwise-blue diagonal gradient (untouched)
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .drawBehind {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                colors.heroGradientStart,
                                colors.heroGradientMid,
                                colors.heroGradientEnd
                            ),
                            start = Offset(0f, size.height),
                            end = Offset(size.width, 0f)
                        )
                    )
                    val accentPath = Path().apply {
                        moveTo(size.width * 0.62f, 0f)
                        lineTo(size.width, 0f)
                        lineTo(size.width, size.height * 0.62f)
                        lineTo(size.width * 0.72f, size.height * 0.36f)
                        close()
                    }
                    drawPath(
                        path = accentPath,
                        color = colors.heroAccent.copy(alpha = 0.11f)
                    )
                    drawCircle(
                        color = colors.heroAccent.copy(alpha = 0.08f),
                        radius = size.minDimension * 0.38f,
                        center = Offset(size.width * 0.96f, size.height * 0.08f)
                    )
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content
            )
        }
    }
}

/**
 * Data item for the shared stacked horizontal category bar used in Activity and Insights.
 */
@Immutable
data class CategoryBarSegment(
    val name: String,
    val amount: Double,
    val percentage: Float,
    val color: Color
)

/**
 * Calm stacked horizontal category bar with a wrapping dot + label + amount/percent legend.
 * Tapping a legend item triggers onSegmentClick (used to filter Activity or highlight Insights).
 */
@androidx.compose.foundation.layout.ExperimentalLayoutApi
@Composable
fun StackedCategoryBar(
    segments: List<CategoryBarSegment>,
    selectedName: String? = null,
    onSegmentClick: ((String) -> Unit)? = null,
    valueFormatter: (Double) -> String = { "LKR ${String.format(Locale.US, "%,.2f", it)}" },
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    if (segments.isEmpty()) return
    val reducedMotion = rememberReducedMotion()
    var revealed by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { revealed = true }

    val total = segments.sumOf { it.amount }.coerceAtLeast(0.01)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Horizontal stacked bar with sequential width entrance and subtle gaps
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(CircleShape)
                .background(colors.surfaceMuted),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            segments.forEachIndexed { idx, segment ->
                val rawWeight = (segment.amount / total).toFloat().coerceAtLeast(0.02f)
                val targetWeight = if (revealed) rawWeight else 0.001f
                val animWeight by animateFloatAsState(
                    targetValue = targetWeight,
                    animationSpec = if (reducedMotion) {
                        tween(0)
                    } else {
                        tween(
                            durationMillis = 480,
                            delayMillis = idx * 55,
                            easing = PocketMotion.EaseOut
                        )
                    },
                    label = "stacked_seg_$idx"
                )
                val isActive = selectedName == null || selectedName.equals(segment.name, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .weight(animWeight.coerceAtLeast(0.001f))
                        .height(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(segment.color.copy(alpha = if (isActive) 1f else 0.25f))
                        .then(
                            if (onSegmentClick != null) {
                                Modifier.clickable { onSegmentClick(segment.name) }
                            } else {
                                Modifier
                            }
                        )
                )
            }
        }

        // Wrapping legend with 48dp-accessible tap targets when interactive
        androidx.compose.foundation.layout.FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            segments.forEach { segment ->
                val isSelected = selectedName != null && selectedName.equals(segment.name, ignoreCase = true)
                val isDimmed = selectedName != null && !isSelected
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isSelected) colors.surfaceMuted else Color.Transparent)
                        .then(
                            if (onSegmentClick != null) {
                                Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 36.dp)
                                    .clickable { onSegmentClick(segment.name) }
                            } else {
                                Modifier
                            }
                        )
                        .padding(horizontal = if (onSegmentClick != null) 8.dp else 0.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(segment.color.copy(alpha = if (isDimmed) 0.35f else 1f))
                    )
                    Text(
                        text = segment.name,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isDimmed) colors.faint else colors.ink,
                        maxLines = 1
                    )
                    Text(
                        text = "${segment.percentage.toInt()}% · ${valueFormatter(segment.amount)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = if (isDimmed) colors.faint else colors.muted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Composer-style add bar: flat surface pill with hairline divider, placeholder
 * text, and a round primary "+" button. No drop shadow.
 */
@Composable
fun AddExpenseBar(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Add an expense…",
    actionContentDescription: String = "Add transaction"
) {
    val colors = PocketTheme.colors
    val barBorder = if (LocalAmbientSurface.current && colors.ambientCardBorder != null) {
        BorderStroke(0.75.dp, colors.ambientCardBorder)
    } else {
        BorderStroke(1.dp, colors.divider)
    }
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .semantics { contentDescription = actionContentDescription },
        shape = CircleShape,
        color = colors.surface,
        border = barBorder,
        shadowElevation = 0.dp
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
