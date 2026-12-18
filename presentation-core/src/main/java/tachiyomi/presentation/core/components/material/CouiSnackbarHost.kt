package tachiyomi.presentation.core.components.material

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.suqi8.coui.kmp.blur.BlendColorEntry
import io.github.suqi8.coui.kmp.blur.BlurColors
import io.github.suqi8.coui.kmp.blur.LocalBackdrop
import io.github.suqi8.coui.kmp.blur.isBlurEnabled
import io.github.suqi8.coui.kmp.blur.textureBlur
import io.github.suqi8.coui.kmp.theme.COUITheme
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Close

/**
 * ColorOS 17 centered floating liquid-glass capsule snackbar/toast.
 * Automatically clears the floating bottom navigation bar via [Scaffold]'s `homeBottomBarPadding`.
 */
@Composable
fun CouiSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) { data ->
        val isDark = COUITheme.colorScheme.surface.luminance() < 0.5f
        val backdrop = if (isBlurEnabled()) LocalBackdrop.current else null
        val pillBg = if (isDark) {
            Color(0xFF3A3C42).copy(alpha = if (backdrop != null) 0.78f else 0.94f)
        } else {
            Color(0xFFFFFFFF).copy(alpha = if (backdrop != null) 0.84f else 0.96f)
        }
        val borderColor = if (isDark) {
            Color.White.copy(alpha = 0.18f)
        } else {
            Color.Black.copy(alpha = 0.08f)
        }
        val textColor = if (isDark) Color(0xFFF5F6F8) else Color(0xFF141517)
        val message = data.visuals.message
        val isUpdatingToast = message.contains("…") ||
            message.contains("...") ||
            message.contains("更新") ||
            message.contains("Updating", ignoreCase = true)

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            val pillModifier = Modifier
                .widthIn(min = 120.dp, max = 336.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.16f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.16f),
                )
                .clip(CircleShape)
                .then(
                    if (backdrop != null) {
                        Modifier.textureBlur(
                            backdrop = backdrop,
                            shape = CircleShape,
                            blurRadius = 20f,
                            colors = BlurColors(blendColors = listOf(BlendColorEntry(color = pillBg))),
                        )
                    } else {
                        Modifier.background(pillBg, CircleShape)
                    },
                )
                .border(width = 1.dp, color = borderColor, shape = CircleShape)
                .padding(horizontal = 16.dp, vertical = 10.dp)

            Row(
                modifier = pillModifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                if (isUpdatingToast) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = COUITheme.colorScheme.primary,
                        trackColor = textColor.copy(alpha = 0.16f),
                    )
                }

                Text(
                    text = message,
                    color = textColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )

                val actionLabel = data.visuals.actionLabel
                if (!actionLabel.isNullOrBlank()) {
                    Text(
                        text = actionLabel,
                        color = COUITheme.colorScheme.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { data.performAction() }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }

                if (data.visuals.withDismissAction) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Close,
                        contentDescription = null,
                        tint = textColor.copy(alpha = 0.65f),
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .clickable { data.dismiss() },
                    )
                }
            }
        }
    }
}
