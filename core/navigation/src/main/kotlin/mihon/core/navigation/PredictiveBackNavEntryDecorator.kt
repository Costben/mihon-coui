package mihon.core.navigation

import android.os.Build
import android.view.RoundedCorner
import android.view.View
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import kotlin.math.roundToInt

private const val COUI_PAGE_DURATION_MILLIS = 320
private val CouiPageEasing = CubicBezierEasing(0.3f, 0f, 0.1f, 1.0f)
private const val PARALLAX_FACTOR = 0.25f

private const val MAX_SCRIM_ALPHA_LIGHT = 0.20f
private const val MAX_SCRIM_ALPHA_DARK = 0.45f

/**
 * ColorOS 17 two-page push transition: entering page slides in from +100% width over the
 * previous page, which parallaxes -25% toward the leading edge.
 */
fun AnimatedContentTransitionScope<Scene<NavKey>>.couiPagePushTransition(): ContentTransform {
    val depth = (targetState.previousEntries.size + targetState.entries.size).toFloat()
    val spec = tween<IntOffset>(durationMillis = COUI_PAGE_DURATION_MILLIS, easing = CouiPageEasing)
    val enter = slideInHorizontally(animationSpec = spec) { fullWidth -> fullWidth }
    val exit = slideOutHorizontally(animationSpec = spec) { fullWidth -> -(fullWidth * PARALLAX_FACTOR).roundToInt() }
    return ContentTransform(
        targetContentEnter = enter,
        initialContentExit = exit,
        targetContentZIndex = depth,
    )
}

/**
 * ColorOS 17 two-page pop transition: leaving top page slides out to +100% width while the
 * underlying previous page parallaxes from -25% back to 0.
 */
fun AnimatedContentTransitionScope<Scene<NavKey>>.couiPagePopTransition(): ContentTransform {
    val depth = (targetState.previousEntries.size + targetState.entries.size).toFloat()
    val spec = tween<IntOffset>(durationMillis = COUI_PAGE_DURATION_MILLIS, easing = CouiPageEasing)
    val enter = slideInHorizontally(animationSpec = spec) { fullWidth -> -(fullWidth * PARALLAX_FACTOR).roundToInt() }
    val exit = slideOutHorizontally(animationSpec = spec) { fullWidth -> fullWidth }
    return ContentTransform(
        targetContentEnter = enter,
        initialContentExit = exit,
        targetContentZIndex = depth,
    )
}

/**
 * ColorOS 17 two-page predictive back transition driven 1:1 by NavDisplay's SeekableTransitionState:
 * leaving top page slides right following the gesture while the previous page parallaxes in from -25%.
 */
fun AnimatedContentTransitionScope<Scene<NavKey>>.couiPagePredictivePopTransition(): ContentTransform {
    val depth = (targetState.previousEntries.size + targetState.entries.size).toFloat()
    val spec = tween<IntOffset>(durationMillis = COUI_PAGE_DURATION_MILLIS, easing = LinearEasing)
    val enter = slideInHorizontally(animationSpec = spec) { fullWidth -> -(fullWidth * PARALLAX_FACTOR).roundToInt() }
    val exit = slideOutHorizontally(animationSpec = spec) { fullWidth -> fullWidth }
    return ContentTransform(
        targetContentEnter = enter,
        initialContentExit = exit,
        targetContentZIndex = depth,
    )
}

/**
 * Legacy helper kept for compatibility; delegates to [couiPagePredictivePopTransition].
 */
fun AnimatedContentTransitionScope<Scene<NavKey>>.predictiveBackPop(): ContentTransform =
    couiPagePredictivePopTransition()

private class StackDirectionTracker(initialSize: Int) {
    var lastSize by mutableIntStateOf(initialSize)
    var lastPush by mutableStateOf(true)
}

/**
 * Adds ColorOS 17 rounded screen-corner clipping on the sliding top page and a progressive
 * dimming scrim on the underlying page during push, pop, and predictive back transitions.
 */
@Composable
fun <T : Any> rememberPredictiveBackNavEntryDecorator(
    navigator: Navigator,
    enabled: Boolean = true,
): NavEntryDecorator<T> {
    val tracker = remember(navigator) { StackDirectionTracker(navigator.routes.size) }
    val currentSize = navigator.routes.size
    SideEffect {
        if (currentSize != tracker.lastSize) {
            tracker.lastPush = currentSize > tracker.lastSize
            tracker.lastSize = currentSize
        }
    }
    return remember(navigator, tracker) {
        NavEntryDecorator { entry ->
            CouiPageTransitionChrome(
                navigator = navigator,
                tracker = tracker,
                contentKey = entry.contentKey,
            ) {
                entry.Content()
            }
        }
    }
}

@Composable
private fun CouiPageTransitionChrome(
    navigator: Navigator,
    tracker: StackDirectionTracker,
    contentKey: Any,
    content: @Composable () -> Unit,
) {
    val transition = LocalNavAnimatedContentScope.current.transition
    val isTransitioning = transition.currentState != transition.targetState
    val visibilityFraction by transition.animateFloat(
        transitionSpec = { tween(durationMillis = COUI_PAGE_DURATION_MILLIS, easing = LinearEasing) },
        label = "couiPageVisibility",
    ) { state ->
        when (state) {
            EnterExitState.PreEnter -> 0f
            EnterExitState.Visible -> 1f
            EnterExitState.PostExit -> 0f
        }
    }

    val currentKey = navigator.current
    val matchesCurrent = contentKey == currentKey || contentKey.toString().substringBefore('#') == currentKey.toString()
    val inStack = navigator.routes.any { route ->
        contentKey == route || contentKey.toString().substringBefore('#') == route.toString()
    }

    val isTopSlidingPage = when {
        !isTransitioning -> false
        transition.targetState == EnterExitState.PostExit -> !inStack || matchesCurrent
        transition.currentState == EnterExitState.PreEnter && transition.targetState == EnterExitState.Visible -> {
            matchesCurrent && tracker.lastPush
        }
        else -> false
    }

    val isUnderlyingPage = isTransitioning && !isTopSlidingPage
    val view = LocalView.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val maxScrimAlpha = if (dark) MAX_SCRIM_ALPHA_DARK else MAX_SCRIM_ALPHA_LIGHT
    val cornerRadiusPx = remember(view) { displayCornerRadius(view) }

    Box(
        modifier = Modifier
            .graphicsLayer {
                if (isTopSlidingPage && cornerRadiusPx > 0f) {
                    shape = RoundedCornerShape(cornerRadiusPx)
                    clip = true
                    compositingStrategy = CompositingStrategy.Offscreen
                } else {
                    clip = false
                }
            }
            .drawWithContent {
                drawContent()
                if (isUnderlyingPage) {
                    val scrimAlpha = (maxScrimAlpha * (1f - visibilityFraction)).coerceIn(0f, maxScrimAlpha)
                    if (scrimAlpha > 0.002f) {
                        drawRect(Color.Black, alpha = scrimAlpha)
                    }
                }
            },
        propagateMinConstraints = true,
    ) {
        content()
    }
}

private fun displayCornerRadius(view: View): Float {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return 0f
    val corner = view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT) ?: return 0f
    return corner.radius.toFloat()
}
