package eu.kanade.presentation.more.settings.widget

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.settings.LocalPreferenceCardListPosition
import eu.kanade.presentation.more.settings.LocalPreferenceHighlighted
import io.github.suqi8.coui.kmp.preference.CheckboxPreference
import io.github.suqi8.coui.kmp.theme.COUITheme

@Composable
fun CheckboxPreferenceWidget(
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

    CheckboxPreference(
        title = title,
        checked = checked,
        onCheckedChange = onCheckedChanged,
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
