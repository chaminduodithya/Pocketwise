package com.example.ui.auth

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.PocketwiseLogoTile
import com.example.ui.theme.PocketMotion
import com.example.ui.theme.PocketTheme
import com.example.ui.theme.pocketPressScale
import com.example.ui.theme.rememberReducedMotion

/**
 * Calm Welcome screen shown to signed-out users after the system splash resolves.
 * Designed to sit directly inside PocketAmbientBackground so transitions to Login/Sign Up
 * keep the sky/Vaulto backdrop steady without flashing.
 */
@Composable
fun WelcomeContent(
    onGetStarted: () -> Unit,
    onAlreadyHaveAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PocketTheme.colors
    val reducedMotion = rememberReducedMotion()

    var entered by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { entered = true }

    val animDuration = if (reducedMotion) 0 else 380

    val logoAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = animDuration, easing = PocketMotion.EaseOut),
        label = "welcome_logo_alpha"
    )
    val logoScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.96f,
        animationSpec = tween(durationMillis = animDuration, easing = PocketMotion.EaseOut),
        label = "welcome_logo_scale"
    )
    val copyAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(
            durationMillis = animDuration,
            delayMillis = if (reducedMotion) 0 else 90,
            easing = PocketMotion.EaseOut
        ),
        label = "welcome_copy_alpha"
    )
    val copyOffsetY by animateDpAsState(
        targetValue = if (entered) 0.dp else 12.dp,
        animationSpec = tween(
            durationMillis = animDuration,
            delayMillis = if (reducedMotion) 0 else 90,
            easing = PocketMotion.EaseOut
        ),
        label = "welcome_copy_offset"
    )
    val primaryBtnAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(
            durationMillis = animDuration,
            delayMillis = if (reducedMotion) 0 else 170,
            easing = PocketMotion.EaseOut
        ),
        label = "welcome_primary_alpha"
    )
    val primaryBtnOffsetY by animateDpAsState(
        targetValue = if (entered) 0.dp else 14.dp,
        animationSpec = tween(
            durationMillis = animDuration,
            delayMillis = if (reducedMotion) 0 else 170,
            easing = PocketMotion.EaseOut
        ),
        label = "welcome_primary_offset"
    )
    val secondaryBtnAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(
            durationMillis = animDuration,
            delayMillis = if (reducedMotion) 0 else 230,
            easing = PocketMotion.EaseOut
        ),
        label = "welcome_secondary_alpha"
    )
    val secondaryBtnOffsetY by animateDpAsState(
        targetValue = if (entered) 0.dp else 14.dp,
        animationSpec = tween(
            durationMillis = animDuration,
            delayMillis = if (reducedMotion) 0 else 230,
            easing = PocketMotion.EaseOut
        ),
        label = "welcome_secondary_offset"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("welcome_screen"),
        contentAlignment = Alignment.Center
    ) {
        val minContentHeight = maxHeight
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = minContentHeight)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(1f))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                PocketwiseLogoTile(
                    size = 88.dp,
                    cornerRadius = 25.dp,
                    elevation = if (colors.isDark) 0.dp else 14.dp,
                    modifier = Modifier.graphicsLayer {
                        alpha = logoAlpha
                        scaleX = logoScale
                        scaleY = logoScale
                    }
                )

                Spacer(modifier = Modifier.height(24.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.graphicsLayer {
                        alpha = copyAlpha
                        translationY = copyOffsetY.toPx()
                    }
                ) {
                    Text(
                        text = "Pocketwise",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.6).sp
                        ),
                        color = colors.ink,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Your money, clearly.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.ink.copy(alpha = 0.84f),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Track spending, budgets and goals in one calm place.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .widthIn(max = 290.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Spacer(modifier = Modifier.height(32.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val getStartedInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = onGetStarted,
                    interactionSource = getStartedInteraction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .graphicsLayer {
                            alpha = primaryBtnAlpha
                            translationY = primaryBtnOffsetY.toPx()
                        }
                        .pocketPressScale(getStartedInteraction, pressedScale = 0.98f)
                        .testTag("welcome_get_started_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Get started",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                val loginInteraction = remember { MutableInteractionSource() }
                OutlinedButton(
                    onClick = onAlreadyHaveAccount,
                    interactionSource = loginInteraction,
                    shape = CircleShape,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (colors.isDark) {
                            Color.White.copy(alpha = 0.04f)
                        } else {
                            Color.White.copy(alpha = 0.58f)
                        },
                        contentColor = colors.ink
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (colors.isDark) {
                            Color.White.copy(alpha = 0.12f)
                        } else {
                            Color(0xFF0A2A7A).copy(alpha = 0.12f)
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .graphicsLayer {
                            alpha = secondaryBtnAlpha
                            translationY = secondaryBtnOffsetY.toPx()
                        }
                        .pocketPressScale(loginInteraction, pressedScale = 0.98f)
                        .testTag("welcome_login_button")
                ) {
                    Text(
                        text = "I already have an account",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.ink
                    )
                }
            }
        }
    }
}
