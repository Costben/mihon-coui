package eu.kanade.presentation.manga.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.HorizontalDivider
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.squircle.SquircleShape
import io.github.suqi8.coui.kmp.theme.COUITheme
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.CheckBoxOutlineBlank
import mihon.icons.materialsymbols.roundedfilled.DisabledByDefault
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.CouiAlertDialog
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun ScanlatorFilterDialog(
    availableScanlators: Set<String>,
    excludedScanlators: Set<String>,
    onDismissRequest: () -> Unit,
    onConfirm: (Set<String>) -> Unit,
) {
    val sortedAvailableScanlators = remember(availableScanlators, excludedScanlators) {
        (availableScanlators + excludedScanlators).sortedWith(
            compareBy<String> { it.isEmpty() }.thenComparing(String.CASE_INSENSITIVE_ORDER),
        )
    }
    val mutableExcludedScanlators = remember(excludedScanlators) { excludedScanlators.toMutableStateList() }

    if (sortedAvailableScanlators.isEmpty()) {
        CouiAlertDialog(
            onDismissRequest = onDismissRequest,
            title = stringResource(MR.strings.exclude_scanlators),
            summary = stringResource(MR.strings.no_scanlators_found),
            confirmButton = DialogButtonBarAction(
                text = stringResource(MR.strings.action_cancel),
                onClick = onDismissRequest,
            ),
        )
        return
    }

    CouiAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(MR.strings.exclude_scanlators),
        neutralButton = if (mutableExcludedScanlators.isEmpty()) {
            DialogButtonBarAction(
                text = stringResource(MR.strings.action_select_all),
                onClick = { mutableExcludedScanlators.addAll(availableScanlators) },
            )
        } else {
            DialogButtonBarAction(
                text = stringResource(MR.strings.action_reset),
                onClick = { mutableExcludedScanlators.clear() },
            )
        },
        dismissButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_cancel),
            onClick = onDismissRequest,
        ),
        confirmButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_ok),
            recommended = true,
            onClick = {
                onConfirm(mutableExcludedScanlators.toSet())
                onDismissRequest()
            },
        ),
    ) {
        Box(modifier = Modifier.heightIn(max = 360.dp)) {
            val state = rememberLazyListState()
            LazyColumn(state = state) {
                sortedAvailableScanlators.forEach { scanlator ->
                    item {
                        val isExcluded = mutableExcludedScanlators.contains(scanlator)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(SquircleShape(14.dp))
                                .clickable {
                                    if (isExcluded) {
                                        mutableExcludedScanlators.remove(scanlator)
                                    } else {
                                        mutableExcludedScanlators.add(scanlator)
                                    }
                                }
                                .minimumInteractiveComponentSize()
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                        ) {
                            Icon(
                                imageVector = if (isExcluded) {
                                    MaterialSymbols.RoundedFilled.DisabledByDefault
                                } else {
                                    MaterialSymbols.Rounded.CheckBoxOutlineBlank
                                },
                                tint = if (isExcluded) {
                                    COUITheme.colorScheme.primary
                                } else {
                                    COUITheme.colorScheme.onSurfaceVariantSummary
                                },
                                contentDescription = null,
                            )
                            if (scanlator.isEmpty()) {
                                Column(modifier = Modifier.padding(start = 18.dp)) {
                                    Text(
                                        text = stringResource(MR.strings.unknown),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = COUITheme.colorScheme.onSurface,
                                        fontStyle = FontStyle.Italic,
                                    )
                                    Text(
                                        text = stringResource(MR.strings.scanlator_unknown_summary),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = COUITheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                            } else {
                                Text(
                                    text = scanlator,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = COUITheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(start = 18.dp),
                                )
                            }
                        }
                    }
                }
            }
            if (state.canScrollBackward) HorizontalDivider(modifier = Modifier.align(Alignment.TopCenter))
            if (state.canScrollForward) HorizontalDivider(modifier = Modifier.align(Alignment.BottomCenter))
        }
    }
}
