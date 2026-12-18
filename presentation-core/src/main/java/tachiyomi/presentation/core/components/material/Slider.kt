package tachiyomi.presentation.core.components.material

import androidx.annotation.IntRange
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.github.suqi8.coui.kmp.basic.Slider as CouiSlider
import kotlin.math.roundToInt

@Composable
fun Slider(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: IntProgression = 0..1,
    @IntRange(from = 0) steps: Int = with(valueRange) { (last - first) - 1 },
    onValueChangeFinished: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER")
    colors: SliderColors = SliderDefaults.colors(),
    @Suppress("UNUSED_PARAMETER")
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    @Suppress("UNUSED_PARAMETER")
    thumb: @Composable (SliderState) -> Unit = {},
    @Suppress("UNUSED_PARAMETER")
    track: @Composable (SliderState) -> Unit = {},
) {
    val minVal = valueRange.first.toFloat()
    val maxVal = valueRange.last.toFloat().coerceAtLeast(minVal + 1f)
    CouiSlider(
        value = value.toFloat().coerceIn(minVal, maxVal),
        onValueChange = { onValueChange(it.roundToInt()) },
        modifier = modifier,
        enabled = enabled,
        valueRange = minVal..maxVal,
        steps = steps.coerceAtLeast(0),
        onValueChangeFinished = onValueChangeFinished,
    )
}
