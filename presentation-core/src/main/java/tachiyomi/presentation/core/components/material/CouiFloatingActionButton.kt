package tachiyomi.presentation.core.components.material

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.FloatingActionButton as RawCouiFloatingActionButton
import io.github.suqi8.coui.kmp.basic.FloatingActionButtonDefaults
import io.github.suqi8.coui.kmp.blur.LocalBackdrop
import io.github.suqi8.coui.kmp.blur.isBlurEnabled
import io.github.suqi8.coui.kmp.theme.COUITheme

/**
 * Pure ColorOS 17 luminous circular floating orb button matching [MangaStartFloatingOrb].
 */
@Composable
fun CouiFloatingOrb(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = COUITheme.colorScheme.primary,
    contentColor: Color = FloatingActionButtonDefaults.ContentColor,
    content: @Composable () -> Unit,
) {
    RawCouiFloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        containerColor = containerColor,
        backdrop = if (isBlurEnabled()) LocalBackdrop.current else null,
        touchMotionEnabled = true,
        spotLightEnabled = true,
        edgeStroke = FloatingActionButtonDefaults.EdgeStroke,
        causticShadowEnabled = true,
        contentColor = contentColor,
        content = content,
    )
}

/**
 * ColorOS 17 luminous pill/orb FAB that renders with COUI edge stroke, spotlight, and caustic
 * shadow, and smoothly collapses into a circular orb when [expanded] is false.
 */
@Composable
fun CouiExtendedFloatingOrb(
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    text: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = true,
    containerColor: Color = COUITheme.colorScheme.primary,
    contentColor: Color = FloatingActionButtonDefaults.ContentColor,
) {
    RawCouiFloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        containerColor = containerColor,
        backdrop = if (isBlurEnabled()) LocalBackdrop.current else null,
        touchMotionEnabled = true,
        spotLightEnabled = true,
        edgeStroke = FloatingActionButtonDefaults.EdgeStroke,
        causticShadowEnabled = true,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (expanded) 18.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            icon()
            AnimatedVisibility(
                visible = expanded,
                enter = expandHorizontally(expandFrom = Alignment.Start) + fadeIn(),
                exit = shrinkHorizontally(shrinkTowards = Alignment.Start) + fadeOut(),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(8.dp))
                    text()
                }
            }
        }
    }
}
