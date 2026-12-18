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
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Preview

@Composable
fun SwitchPreferenceWidget(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = COUITheme.colorScheme.primary,
    checked: Boolean = false,
    enabled: Boolean = true,
    onCheckedChanged: (Boolean) -> Unit,
) {
    val highlighted = LocalPreferenceHighlighted.current
    val cardListPosition = LocalPreferenceCardListPosition.current

    SwitchPreference(
        checked = checked,
        onCheckedChange = onCheckedChanged,
        title = title,
        summary = subtitle?.takeIf { it.isNotBlank() },
        startAction = icon?.let {
            {
                Icon(
                    imageVector = it,
                    tint = iconTint,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
            }
        },
        cardListPosition = cardListPosition,
        enabled = enabled,
        modifier = modifier.highlightBackground(highlighted),
    )
}

@PreviewLightDark
@Composable
private fun SwitchPreferenceWidgetPreview() {
    TachiyomiPreviewTheme {
        Surface {
            Column {
                SwitchPreferenceWidget(
                    title = "Text preference with icon",
                    subtitle = "Text preference summary",
                    icon = MaterialSymbols.Rounded.Preview,
                    checked = true,
                    onCheckedChanged = {},
                )
                SwitchPreferenceWidget(
                    title = "Text preference",
                    subtitle = "Text preference summary",
                    checked = false,
                    onCheckedChanged = {},
                )
            }
        }
    }
}
