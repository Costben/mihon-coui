package tachiyomi.presentation.core.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.draw.clip
import androidx.compose.ui.state.ToggleableState
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.Checkbox
import io.github.suqi8.coui.kmp.basic.ClickSelectMenuAlignment
import io.github.suqi8.coui.kmp.basic.ClickSelectMenuDefaults
import io.github.suqi8.coui.kmp.basic.ClickSelectMenuSide
import io.github.suqi8.coui.kmp.basic.DropdownImpl
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.HorizontalDivider
import io.github.suqi8.coui.kmp.basic.InputView
import io.github.suqi8.coui.kmp.basic.ListPopupColumn
import io.github.suqi8.coui.kmp.basic.PopupPositionProvider
import io.github.suqi8.coui.kmp.basic.RadioButton
import io.github.suqi8.coui.kmp.basic.SmallTitle
import io.github.suqi8.coui.kmp.basic.clickSelectMenuPositionProvider
import io.github.suqi8.coui.kmp.interfaces.HoldDownInteraction
import io.github.suqi8.coui.kmp.overlay.OverlayListPopup
import io.github.suqi8.coui.kmp.squircle.SquircleShape
import io.github.suqi8.coui.kmp.squircle.isSquircleEnabled
import io.github.suqi8.coui.kmp.theme.COUITheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import kotlinx.coroutines.flow.drop
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.ArrowDownward
import mihon.icons.materialsymbols.rounded.ArrowUpward
import mihon.icons.materialsymbols.rounded.Check
import mihon.icons.materialsymbols.rounded.KeyboardArrowDown
import mihon.icons.materialsymbols.rounded.Remove
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.preference.TriState
import tachiyomi.core.common.preference.toggle
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import tachiyomi.presentation.core.components.material.Slider
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.header
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.presentation.core.util.secondaryItemAlpha

object SettingsItemsPaddings {
    val Horizontal = 20.dp
    val Vertical = 12.dp
}

/**
 * ColorOS 17 squircle group card container used inside bottom sheets and option lists.
 */
@Composable
fun CouiSheetGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Match Card's squircle fill contour so child press/hold-down indication overlays
    // cannot extend past Card's Android hardware rounded-rect approximation.
    val squircleEnabled = isSquircleEnabled()
    val groupShape = remember(squircleEnabled) {
        SquircleShape(
            cornerRadius = CardDefaults.GroupCornerRadius,
            squircleEnabled = squircleEnabled,
            weight = CardDefaults.GroupWeight,
        )
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        cornerRadius = CardDefaults.GroupCornerRadius,
        weight = CardDefaults.GroupWeight,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(groupShape),
            content = content,
        )
    }
}

@Composable
fun CouiSheetInsetDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = SettingsItemsPaddings.Horizontal),
        thickness = 0.33.dp,
        color = COUITheme.colorScheme.dividerLine,
    )
}

/**
 * Alignment-aware COUI [PopupPositionProvider] that honors [alignment] instead of centering
 * unconditionally on the anchor bounds like [ListPopupDefaults.DropdownPositionProvider].
 */
fun couiPopupPositionProvider(alignment: PopupPositionProvider.Align): PopupPositionProvider {
    val side = when (alignment) {
        PopupPositionProvider.Align.BottomStart,
        PopupPositionProvider.Align.BottomEnd,
        -> ClickSelectMenuSide.Above
        else -> ClickSelectMenuSide.Auto
    }
    val crossAxis = when (alignment) {
        PopupPositionProvider.Align.End,
        PopupPositionProvider.Align.TopEnd,
        PopupPositionProvider.Align.BottomEnd,
        -> ClickSelectMenuAlignment.End
        else -> ClickSelectMenuAlignment.Start
    }
    return clickSelectMenuPositionProvider(
        placement = ClickSelectMenuDefaults.placementOf(side = side, alignment = crossAxis),
    )
}

@Composable
internal fun CouiHoldDownEffect(
    holdDownState: Boolean,
    interactionSource: MutableInteractionSource,
) {
    val holdDown = remember { mutableStateOf<HoldDownInteraction.HoldDown?>(null) }
    LaunchedEffect(holdDownState, interactionSource) {
        if (holdDownState) {
            if (holdDown.value == null) {
                val interaction = HoldDownInteraction.HoldDown()
                holdDown.value = interaction
                interactionSource.emit(interaction)
            }
        } else {
            holdDown.value?.let { prev ->
                holdDown.value = null
                interactionSource.emit(HoldDownInteraction.Release(prev))
            }
        }
    }
    DisposableEffect(interactionSource) {
        onDispose {
            holdDown.value?.let { prev ->
                holdDown.value = null
                interactionSource.tryEmit(HoldDownInteraction.Release(prev))
            }
        }
    }
}

@Composable
fun CouiSheetDropdownRow(
    title: String,
    valueLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    holdDownState: Boolean = false,
    trailingPrefix: (@Composable RowScope.() -> Unit)? = null,
    menuContent: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    CouiHoldDownEffect(holdDownState = holdDownState, interactionSource = interactionSource)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            )
            .padding(
                horizontal = SettingsItemsPaddings.Horizontal,
                vertical = SettingsItemsPaddings.Vertical,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            color = COUITheme.colorScheme.onSurface,
            style = COUITheme.textStyles.headline1,
            modifier = Modifier.weight(1f),
        )
        trailingPrefix?.invoke(this)
        // Anchor menuContent tightly to the trailing value trigger so popups open end-aligned
        // underneath the control instead of floating in the middle of the full-width row.
        Box {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = valueLabel,
                    color = COUITheme.colorScheme.onSurfaceVariantSummary,
                    style = COUITheme.textStyles.body2,
                )
                Icon(
                    imageVector = MaterialSymbols.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = COUITheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(18.dp),
                )
            }
            menuContent()
        }
    }
}

/**
 * ColorOS 17 filter pill replacing Material 3 FilterChip inside bottom sheets.
 */
@Composable
fun CouiFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = SquircleShape(18.dp, weight = CardDefaults.GroupWeight)
    val bgColor = if (selected) {
        COUITheme.colorScheme.primary
    } else {
        COUITheme.colorScheme.surfaceContainerHigh
    }
    val textColor = if (selected) {
        COUITheme.colorScheme.onPrimary
    } else {
        COUITheme.colorScheme.onSurface
    }
    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
fun HeadingItem(labelRes: StringResource) {
    HeadingItem(stringResource(labelRes))
}

@Composable
fun HeadingItem(text: String) {
    SmallTitle(
        text = text,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun SortItem(label: String, sortDescending: Boolean?, onClick: () -> Unit) {
    val arrowIcon = when (sortDescending) {
        true -> MaterialSymbols.Rounded.ArrowDownward
        false -> MaterialSymbols.Rounded.ArrowUpward
        null -> null
    }

    BaseSortItem(
        label = label,
        icon = arrowIcon,
        onClick = onClick,
    )
}

@Composable
fun BaseSortItem(label: String, icon: ImageVector?, onClick: () -> Unit) {
    BaseSettingsItem(
        label = label,
        widget = {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = COUITheme.colorScheme.primary,
                )
            } else {
                Spacer(modifier = Modifier.size(24.dp))
            }
        },
        onClick = onClick,
    )
}

@Composable
fun CheckboxItem(label: String, pref: Preference<Boolean>) {
    val checked by pref.collectAsState()
    CheckboxItem(
        label = label,
        checked = checked,
        onClick = { pref.toggle() },
    )
}

@Composable
fun CheckboxItem(label: String, checked: Boolean, onClick: () -> Unit) {
    BaseSettingsItem(
        label = label,
        widget = {
            Checkbox(
                state = ToggleableState(checked),
                onClick = null,
            )
        },
        onClick = onClick,
    )
}

@Composable
fun RadioItem(label: String, selected: Boolean, onClick: () -> Unit) {
    BaseSettingsItem(
        label = label,
        widget = {
            RadioButton(
                selected = selected,
                onClick = null,
            )
        },
        onClick = onClick,
    )
}

@Composable
fun SliderItem(
    value: Int,
    valueRange: IntProgression,
    label: String,
    onChange: (Int) -> Unit,
    steps: Int = with(valueRange) { (last - first) - 1 },
    valueString: String = value.toString(),
    labelStyle: TextStyle = COUITheme.textStyles.headline1,
    pillColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
) {
    BaseSliderItem(
        value = value,
        valueRange = valueRange,
        steps = steps,
        title = label,
        valueString = valueString,
        onChange = onChange,
        titleStyle = labelStyle,
        pillColor = pillColor,
        modifier = Modifier.padding(
            horizontal = SettingsItemsPaddings.Horizontal,
            vertical = SettingsItemsPaddings.Vertical,
        ),
    )
}

@Composable
fun BaseSliderItem(
    value: Int,
    valueRange: IntProgression,
    title: String,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    steps: Int = with(valueRange) { (last - first) - 1 },
    valueString: String = value.toString(),
    titleStyle: TextStyle = MaterialTheme.typography.titleLarge,
    subtitleStyle: TextStyle = MaterialTheme.typography.bodySmall,
    pillColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
) {
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(modifier),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = titleStyle,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = subtitleStyle,
                        modifier = Modifier.secondaryItemAlpha(),
                    )
                }
            }
            Pill(
                text = valueString,
                style = COUITheme.textStyles.body2,
                color = pillColor,
            )
        }
        Slider(
            value = value,
            onValueChange = f@{
                if (it == value) return@f
                onChange(it)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            valueRange = valueRange,
            steps = steps,
        )
    }
}

@Composable
@PreviewLightDark
fun SliderItemPreview() {
    MaterialTheme(if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
        var value by remember { mutableIntStateOf(0) }
        Surface {
            BaseSliderItem(
                value = value,
                valueRange = 0..10,
                title = "Item per row",
                valueString = if (value == 0) "Auto" else value.toString(),
                onChange = { value = it },
                modifier = Modifier.padding(
                    horizontal = SettingsItemsPaddings.Horizontal,
                    vertical = SettingsItemsPaddings.Vertical,
                ),
            )
        }
    }
}

@Composable
fun SelectItem(
    label: String,
    options: Array<out Any?>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val expanded = remember { mutableStateOf(false) }
    val selectedText = options.getOrNull(selectedIndex)?.toString().orEmpty()
    val interactionSource = remember { MutableInteractionSource() }
    CouiHoldDownEffect(holdDownState = expanded.value, interactionSource = interactionSource)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = SettingsItemsPaddings.Horizontal,
                vertical = SettingsItemsPaddings.Vertical,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(COUITheme.colorScheme.surfaceContainerHigh)
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                ) { expanded.value = true }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = COUITheme.colorScheme.onSurfaceVariantSummary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = selectedText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = COUITheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = MaterialSymbols.Rounded.ArrowDownward,
                    contentDescription = null,
                    tint = COUITheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        OverlayListPopup(
            show = expanded.value,
            popupPositionProvider = couiPopupPositionProvider(PopupPositionProvider.Align.Start),
            alignment = PopupPositionProvider.Align.Start,
            onDismissRequest = { expanded.value = false },
        ) {
            ListPopupColumn {
                options.forEachIndexed { index, text ->
                    DropdownImpl(
                        item = DropdownItem(text = text.toString()),
                        optionSize = options.size,
                        isSelected = index == selectedIndex,
                        onSelectedIndexChange = {
                            onSelect(index)
                            expanded.value = false
                        },
                        index = index,
                        groupKey = "select_item",
                    )
                }
            }
        }
    }
}

@Composable
fun TriStateItem(
    label: String,
    state: TriState,
    enabled: Boolean = true,
    onClick: ((TriState) -> Unit)?,
) {
    Row(
        modifier = Modifier
            .clickable(
                enabled = enabled && onClick != null,
                onClick = {
                    when (state) {
                        TriState.DISABLED -> onClick?.invoke(TriState.ENABLED_IS)
                        TriState.ENABLED_IS -> onClick?.invoke(TriState.ENABLED_NOT)
                        TriState.ENABLED_NOT -> onClick?.invoke(TriState.DISABLED)
                    }
                },
            )
            .fillMaxWidth()
            .defaultMinSize(minHeight = 50.dp)
            .padding(
                horizontal = SettingsItemsPaddings.Horizontal,
                vertical = SettingsItemsPaddings.Vertical,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val stateAlpha = if (enabled && onClick != null) 1f else DISABLED_ALPHA
        val boxShape = SquircleShape(6.dp)
        val boxColor = when (state) {
            TriState.ENABLED_IS -> COUITheme.colorScheme.primary.copy(alpha = stateAlpha)
            TriState.ENABLED_NOT -> COUITheme.colorScheme.error.copy(alpha = stateAlpha)
            TriState.DISABLED -> Color.Transparent
        }
        val boxBorder = when (state) {
            TriState.DISABLED -> COUITheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.45f * stateAlpha)
            else -> boxColor
        }

        Text(
            text = label,
            color = COUITheme.colorScheme.onSurface.copy(alpha = stateAlpha),
            style = COUITheme.textStyles.headline1,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(boxShape)
                .background(boxColor)
                .border(1.5.dp, boxBorder, boxShape),
            contentAlignment = Alignment.Center,
        ) {
            when (state) {
                TriState.ENABLED_IS -> Icon(
                    imageVector = MaterialSymbols.Rounded.Check,
                    contentDescription = null,
                    tint = COUITheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp),
                )
                TriState.ENABLED_NOT -> Icon(
                    imageVector = MaterialSymbols.Rounded.Remove,
                    contentDescription = null,
                    tint = COUITheme.colorScheme.onError,
                    modifier = Modifier.size(14.dp),
                )
                TriState.DISABLED -> Unit
            }
        }
    }
}

@Composable
fun TextItem(label: String, initialValue: String, onChange: (String) -> Unit) {
    var value by remember(initialValue) { mutableStateOf(initialValue) }
    InputView(
        value = value,
        onValueChange = {
            value = it
            onChange(it)
        },
        title = label,
        showClearButton = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SettingsItemsPaddings.Horizontal, vertical = 4.dp),
    )
}

@Composable
fun SettingsChipRow(labelRes: StringResource, content: @Composable FlowRowScope.() -> Unit) {
    Column {
        HeadingItem(labelRes)
        FlowRow(
            modifier = Modifier.padding(
                start = SettingsItemsPaddings.Horizontal,
                top = 0.dp,
                end = SettingsItemsPaddings.Horizontal,
                bottom = SettingsItemsPaddings.Vertical,
            ),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            content = content,
        )
    }
}

@Composable
fun SettingsIconGrid(labelRes: StringResource, content: LazyGridScope.() -> Unit) {
    Column {
        HeadingItem(labelRes)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(128.dp),
            modifier = Modifier.padding(
                start = SettingsItemsPaddings.Horizontal,
                end = SettingsItemsPaddings.Horizontal,
                bottom = SettingsItemsPaddings.Vertical,
            ),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
            horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            content = content,
        )
    }
}

@Composable
private fun BaseSettingsItem(
    label: String,
    widget: @Composable RowScope.() -> Unit,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clickable(onClick = onClick)
            .fillMaxWidth()
            .defaultMinSize(minHeight = 50.dp)
            .padding(
                horizontal = SettingsItemsPaddings.Horizontal,
                vertical = SettingsItemsPaddings.Vertical,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = label,
            color = COUITheme.colorScheme.onSurface,
            style = COUITheme.textStyles.headline1,
            modifier = Modifier.weight(1f),
        )
        widget(this)
    }
}
