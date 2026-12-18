package eu.kanade.presentation.more.settings.widget

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.HorizontalDivider
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.squircle.SquircleShape
import io.github.suqi8.coui.kmp.theme.COUITheme
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.CheckBoxOutlineBlank
import mihon.icons.materialsymbols.roundedfilled.CheckBox
import mihon.icons.materialsymbols.roundedfilled.DisabledByDefault
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.CouiAlertDialog
import tachiyomi.presentation.core.components.material.CouiDialogSectionLabel
import tachiyomi.presentation.core.i18n.stringResource

private enum class State {
    CHECKED,
    INVERSED,
    UNCHECKED,
}

@Composable
fun <T> TriStateListDialog(
    title: String,
    message: String? = null,
    items: List<T>,
    initialChecked: List<T>,
    initialInversed: List<T>,
    itemLabel: @Composable (T) -> String,
    onDismissRequest: () -> Unit,
    onValueChanged: (newIncluded: List<T>, newExcluded: List<T>) -> Unit,
) {
    val selected = remember {
        items
            .map {
                when (it) {
                    in initialChecked -> State.CHECKED
                    in initialInversed -> State.INVERSED
                    else -> State.UNCHECKED
                }
            }
            .toMutableStateList()
    }
    CouiAlertDialog(
        onDismissRequest = onDismissRequest,
        title = title,
        dismissButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_cancel),
            onClick = onDismissRequest,
        ),
        confirmButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_ok),
            recommended = true,
            onClick = {
                val included = items.mapIndexedNotNull { index, category ->
                    if (selected[index] == State.CHECKED) category else null
                }
                val excluded = items.mapIndexedNotNull { index, category ->
                    if (selected[index] == State.INVERSED) category else null
                }
                onValueChanged(included, excluded)
            },
        ),
    ) {
        Column {
            if (message != null) {
                CouiDialogSectionLabel(
                    text = message,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }

            Box(modifier = Modifier.heightIn(max = 360.dp)) {
                val listState = rememberLazyListState()
                LazyColumn(state = listState) {
                    itemsIndexed(items = items) { index, item ->
                        val state = selected[index]
                        Row(
                            modifier = Modifier
                                .clip(SquircleShape(14.dp))
                                .clickable {
                                    selected[index] = when (state) {
                                        State.UNCHECKED -> State.CHECKED
                                        State.CHECKED -> State.INVERSED
                                        State.INVERSED -> State.UNCHECKED
                                    }
                                }
                                .defaultMinSize(minHeight = 48.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                modifier = Modifier.padding(end = 18.dp),
                                imageVector = when (state) {
                                    State.UNCHECKED -> MaterialSymbols.Rounded.CheckBoxOutlineBlank
                                    State.CHECKED -> MaterialSymbols.RoundedFilled.CheckBox
                                    State.INVERSED -> MaterialSymbols.RoundedFilled.DisabledByDefault
                                },
                                tint = if (state == State.UNCHECKED) {
                                    COUITheme.colorScheme.onSurfaceVariantSummary
                                } else {
                                    COUITheme.colorScheme.primary
                                },
                                contentDescription = stringResource(
                                    when (state) {
                                        State.UNCHECKED -> MR.strings.not_selected
                                        State.CHECKED -> MR.strings.selected
                                        State.INVERSED -> MR.strings.disabled
                                    },
                                ),
                            )
                            Text(
                                text = itemLabel(item),
                                color = COUITheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                if (listState.canScrollBackward) HorizontalDivider(modifier = Modifier.align(Alignment.TopCenter))
                if (listState.canScrollForward) HorizontalDivider(modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}
