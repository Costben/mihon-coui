package eu.kanade.presentation.more.settings.widget

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.settings.LocalPreferenceCardListPosition
import eu.kanade.presentation.more.settings.LocalPreferenceHighlighted
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Preview

@Composable
fun TextPreferenceWidget(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = COUITheme.colorScheme.primary,
    widget: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    onPreferenceClick: (() -> Unit)? = null,
) {
    val highlighted = LocalPreferenceHighlighted.current
    val cardListPosition = LocalPreferenceCardListPosition.current
    val startIcon: (@Composable () -> Unit)? = icon?.let {
        {
            Icon(
                imageVector = it,
                tint = iconTint,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
        }
    }

    if (widget == null && onPreferenceClick != null && !title.isNullOrBlank()) {
        ArrowPreference(
            title = title,
            summary = subtitle?.takeIf { it.isNotBlank() },
            startAction = startIcon,
            cardListPosition = cardListPosition,
            onClick = onPreferenceClick,
            enabled = enabled,
            modifier = modifier.highlightBackground(highlighted),
        )
    } else {
        BasicComponent(
            title = title?.takeIf { it.isNotBlank() },
            summary = subtitle?.takeIf { it.isNotBlank() },
            startAction = startIcon,
            endActions = widget?.let { w -> { w() } },
            cardListPosition = cardListPosition,
            onClick = onPreferenceClick,
            enabled = enabled,
            modifier = modifier.highlightBackground(highlighted),
        )
    }
}

@PreviewLightDark
@Composable
private fun TextPreferenceWidgetPreview() {
    TachiyomiPreviewTheme {
        Surface {
            Column {
                TextPreferenceWidget(
                    title = "Text preference with icon",
                    subtitle = "Text preference summary",
                    icon = MaterialSymbols.Rounded.Preview,
                    onPreferenceClick = {},
                )
                TextPreferenceWidget(
                    title = "Text preference",
                    subtitle = "Text preference summary",
                    onPreferenceClick = {},
                )
            }
        }
    }
}
