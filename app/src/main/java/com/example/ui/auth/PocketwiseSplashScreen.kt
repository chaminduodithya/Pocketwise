package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.PocketwiseLogoTile
import com.example.ui.theme.PocketAmbientBackground
import com.example.ui.theme.PocketMotion
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay

/**
 * Calm, theme-matched splash screen shown strictly while resolving signed-in vs
 * signed-out state (no fake delay). Progress bar only appears if the check takes >1s.
 */
@Composable
fun PocketwiseSplashScreen(
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    val reducedMotion = rememberReducedMotion()

    var entered by remember { mutableStateOf(reducedMotion) }
    var showSlowProgress by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        entered = true
    }

    LaunchedEffect(Unit) {
        delay(1000L)
        showSlowProgress = true
    }

    val logoAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 420,
            easing = PocketMotion.EaseOut
        ),
        label = "splash_logo_alpha"
    )
    val logoScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.96f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 420,
            easing = PocketMotion.EaseOut
        ),
        label = "splash_logo_scale"
    )
    val textAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 420,
            delayMillis = if (reducedMotion) 0 else 80,
            easing = PocketMotion.EaseOut
        ),
        label = "splash_text_alpha"
    )
    val textOffsetY by animateDpAsState(
        targetValue = if (entered) 0.dp else 10.dp,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 0 else 420,
            delayMillis = if (reducedMotion) 0 else 80,
            easing = PocketMotion.EaseOut
        ),
        label = "splash_text_offset_y"
    )

    PocketAmbientBackground(
        intensity = 1f,
        modifier = modifier
            .fillMaxSize()
            .testTag("pocketwise_splash_screen")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                PocketwiseLogoTile(
                    size = 84.dp,
                    cornerRadius = 24.dp,
                    elevation = if (colors.isDark) 0.dp else 14.dp,
                    modifier = Modifier.graphicsLayer {
                        alpha = logoAlpha
                        scaleX = logoScale
                        scaleY = logoScale
                    }
                )

                Spacer(modifier = Modifier.height(22.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.graphicsLayer {
                        alpha = textAlpha
                        translationY = textOffsetY.toPx()
                    }
                ) {
                    Text(
                        text = "Pocketwise",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.56).sp
                        ),
                        color = colors.ink,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Your money, clearly.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.muted,
                        textAlign = TextAlign.Center
                    )
                }

                // Reserve consistent vertical space so the wordmark never jumps if the indicator appears.
                Spacer(modifier = Modifier.height(24.dp))
                Box(
                    modifier = Modifier.height(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showSlowProgress,
                        enter = fadeIn(tween(durationMillis = if (reducedMotion) 0 else 240)),
                        exit = fadeOut(tween(durationMillis = if (reducedMotion) 0 else 160))
                    ) {
                        LinearProgressIndicator(
                            color = colors.primary,
                            trackColor = colors.primary.copy(alpha = 0.16f),
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .width(112.dp)
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .testTag("splash_slow_progress")
                        )
                    }
                }
            }
        }
    }
}
