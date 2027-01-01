package com.example.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Shared calm, premium motion tokens for Pocketwise.
 * GPU-friendly (alpha / translation / scale via graphicsLayer only),
 * respecting system animator duration scale / reduced motion.
 */
object PocketMotion {
    val EaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    const val PressScale = 0.975f
    const val CardPressScale = 0.985f
    val PressSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 520f)
    const val EntranceMs = 400
    const val StaggerMs = 50
    const val CountUpMs = 800
    const val ValueChangeMs = 550
    const val ChartBarMs = 480
    const val ChartStaggerMs = 40
    const val TabTransitionMs = 240
    const val CrossfadeMs = 220
}

/**
 * Returns true when the user has disabled or zeroed out system animations
 * (`Settings.Global.ANIMATOR_DURATION_SCALE == 0f`), so motion snaps cleanly.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        }.getOrDefault(false)
    }
}

/**
 * Tracks whether the host Lifecycle is currently RESUMED so slow ambient
 * background drift stops automatically when the screen goes off-screen / backgrounded.
 */
@Composable
fun rememberIsResumed(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            resumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return resumed
}

/**
 * Subtle tactile press scale (0.975x) using a soft spring, GPU-only via graphicsLayer.
 */
fun Modifier.pocketPressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = PocketMotion.PressScale
): Modifier = composed {
    val reducedMotion = rememberReducedMotion()
    val pressed by interactionSource.collectIsPressedAsState()
    val target = if (enabled && pressed && !reducedMotion) pressedScale else 1f
    val scale by animateFloatAsState(
        targetValue = target,
        animationSpec = if (reducedMotion) tween(0) else PocketMotion.PressSpring,
        label = "pocket_press_scale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * One-shot calm entrance animation: fade in and rise [riseDp] with ease-out and optional stagger.
 * Uses GPU-only graphicsLayer to stay at 60fps on mid-range hardware.
 */
fun Modifier.pocketEntrance(
    visible: Boolean,
    delayMillis: Int = 0,
    durationMillis: Int = PocketMotion.EntranceMs,
    riseDp: Dp = 14.dp
): Modifier = composed {
    val reducedMotion = rememberReducedMotion()
    val risePx = with(LocalDensity.current) { riseDp.toPx() }
    val progress by animateFloatAsState(
        targetValue = if (visible || reducedMotion) 1f else 0f,
        animationSpec = if (reducedMotion) {
            tween(0)
        } else {
            tween(
                durationMillis = durationMillis,
                delayMillis = delayMillis,
                easing = PocketMotion.EaseOut
            )
        },
        label = "pocket_entrance"
    )
    graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * risePx
    }
}

/**
 * Animates a [Double] value smoothly using a Float progress lerp so large LKR amounts
 * keep exact two-decimal precision with zero rounding drift at rest.
 */
@Composable
fun rememberAnimatedDouble(
    targetValue: Double,
    durationMillis: Int = PocketMotion.ValueChangeMs,
    startFromZero: Boolean = false
): Double {
    val reducedMotion = rememberReducedMotion()
    var hasAnimated by remember { mutableStateOf(false) }
    var fromValue by remember { mutableStateOf(if (startFromZero && !reducedMotion) 0.0 else targetValue) }
    var toValue by remember { mutableStateOf(targetValue) }
    val progress = remember { androidx.compose.animation.core.Animatable(if (reducedMotion || !startFromZero) 1f else 0f) }

    androidx.compose.runtime.LaunchedEffect(targetValue, reducedMotion) {
        if (reducedMotion) {
            fromValue = targetValue
            toValue = targetValue
            progress.snapTo(1f)
            hasAnimated = true
            return@LaunchedEffect
        }
        val currentDisplayed = fromValue + (toValue - fromValue) * progress.value
        fromValue = if (!hasAnimated && startFromZero) 0.0 else currentDisplayed
        toValue = targetValue
        val duration = if (!hasAnimated && startFromZero) PocketMotion.CountUpMs else durationMillis
        hasAnimated = true
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = duration, easing = PocketMotion.EaseOut)
        )
    }

    return if (progress.value >= 0.9999f) toValue else fromValue + (toValue - fromValue) * progress.value
}
