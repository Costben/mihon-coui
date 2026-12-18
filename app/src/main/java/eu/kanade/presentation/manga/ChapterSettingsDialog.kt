package eu.kanade.presentation.manga

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import eu.kanade.domain.manga.model.downloadedFilter
import eu.kanade.presentation.components.AdaptiveSheet
import eu.kanade.presentation.components.CouiMenuAction
import eu.kanade.presentation.components.CouiSheetMoreMenu
import eu.kanade.presentation.components.TabbedDialogPaddings
import io.github.suqi8.coui.kmp.basic.Checkbox
import io.github.suqi8.coui.kmp.basic.DropdownImpl
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.ListPopupColumn
import io.github.suqi8.coui.kmp.basic.PopupPositionProvider
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.overlay.OverlayListPopup
import io.github.suqi8.coui.kmp.theme.COUITheme
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.ArrowDownward
import mihon.icons.materialsymbols.rounded.ArrowUpward
import mihon.icons.materialsymbols.rounded.KeyboardArrowRight
import tachiyomi.core.common.preference.TriState
import tachiyomi.domain.manga.model.Manga
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.CouiSheetDropdownRow
import tachiyomi.presentation.core.components.CouiSheetGroupCard
import tachiyomi.presentation.core.components.CouiSheetInsetDivider
import tachiyomi.presentation.core.components.LabeledCheckbox
import tachiyomi.presentation.core.components.SettingsItemsPaddings
import tachiyomi.presentation.core.components.TriStateItem
import tachiyomi.presentation.core.components.couiPopupPositionProvider
import tachiyomi.presentation.core.components.material.CouiAlertDialog
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun ChapterSettingsDialog(
    onDismissRequest: () -> Unit,
    manga: Manga? = null,
    downloadedOnly: Boolean,
    onDownloadFilterChanged: (TriState) -> Unit,
    onUnreadFilterChanged: (TriState) -> Unit,
    onBookmarkedFilterChanged: (TriState) -> Unit,
    scanlatorFilterActive: Boolean,
    onScanlatorFilterClicked: (() -> Unit),
    onSortModeChanged: (Long) -> Unit,
    onDisplayModeChanged: (Long) -> Unit,
    onChapterThumbnailChanged: (Boolean) -> Unit,
    onSetAsDefault: (applyToExistingManga: Boolean) -> Unit,
    onResetToDefault: () -> Unit,
) {
    var showSetAsDefaultDialog by rememberSaveable { mutableStateOf(false) }
    if (showSetAsDefaultDialog) {
        SetAsDefaultDialog(
            onDismissRequest = { showSetAsDefaultDialog = false },
            onConfirmed = onSetAsDefault,
        )
    }

    val sortingMode = manga?.sorting ?: Manga.CHAPTER_SORTING_SOURCE
    val sortDescending = manga?.sortDescending() ?: false
    val displayMode = manga?.displayMode ?: Manga.CHAPTER_DISPLAY_NAME
    val showChapterThumbnail = manga?.showChapterThumbnail == true

    val sortOptions = remember {
        listOf(
            MR.strings.sort_by_source to Manga.CHAPTER_SORTING_SOURCE,
            MR.strings.sort_by_number to Manga.CHAPTER_SORTING_NUMBER,
            MR.strings.sort_by_upload_date to Manga.CHAPTER_SORTING_UPLOAD_DATE,
            MR.strings.action_sort_alpha to Manga.CHAPTER_SORTING_ALPHABET,
        )
    }
    val displayOptions = remember {
        listOf(
            MR.strings.show_title to Manga.CHAPTER_DISPLAY_NAME,
            MR.strings.show_chapter_number to Manga.CHAPTER_DISPLAY_NUMBER,
        )
    }

    val currentSortLabel = stringResource(
        sortOptions.firstOrNull { it.second == sortingMode }?.first ?: MR.strings.sort_by_source,
    )
    val currentDisplayLabel = stringResource(
        displayOptions.firstOrNull { it.second == displayMode }?.first ?: MR.strings.show_title,
    )

    var sortMenuExpanded by remember { mutableStateOf(false) }
    var displayMenuExpanded by remember { mutableStateOf(false) }

    AdaptiveSheet(
        onDismissRequest = onDismissRequest,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(MR.strings.action_filter),
                    color = COUITheme.colorScheme.onSurface,
                    style = COUITheme.textStyles.title4,
                    modifier = Modifier.align(Alignment.Center),
                )
                CouiSheetMoreMenu(
                    actions = listOf(
                        CouiMenuAction(
                            title = stringResource(MR.strings.set_chapter_settings_as_default),
                            onClick = { showSetAsDefaultDialog = true },
                        ),
                        CouiMenuAction(
                            title = stringResource(MR.strings.action_reset),
                            onClick = onResetToDefault,
                        ),
                    ),
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }

            Column(
                modifier = Modifier
                    .padding(vertical = TabbedDialogPaddings.Vertical)
                    .verticalScroll(rememberScrollState()),
            ) {
                // Card 1: Sort + Display combined into a single unified COUI component
                CouiSheetGroupCard {
                    CouiSheetDropdownRow(
                        title = stringResource(MR.strings.action_sort),
                        valueLabel = "$currentSortLabel ${if (sortDescending) "↓" else "↑"}",
                        onClick = { sortMenuExpanded = true },
                        holdDownState = sortMenuExpanded,
                    ) {
                        OverlayListPopup(
                            show = sortMenuExpanded,
                            popupPositionProvider = couiPopupPositionProvider(PopupPositionProvider.Align.End),
                            alignment = PopupPositionProvider.Align.End,
                            onDismissRequest = { sortMenuExpanded = false },
                        ) {
                            ListPopupColumn {
                                sortOptions.forEachIndexed { index, (titleRes, mode) ->
                                    val isSelected = sortingMode == mode
                                    DropdownImpl(
                                        item = DropdownItem(
                                            text = stringResource(titleRes),
                                            hint = if (isSelected) {
                                                {
                                                    Icon(
                                                        imageVector = if (sortDescending) {
                                                            MaterialSymbols.Rounded.ArrowDownward
                                                        } else {
                                                            MaterialSymbols.Rounded.ArrowUpward
                                                        },
                                                        contentDescription = null,
                                                        tint = COUITheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            } else {
                                                // Reserve arrow slot width on unselected rows for fixed popup width.
                                                { Spacer(modifier = Modifier.size(18.dp)) }
                                            },
                                        ),
                                        optionSize = sortOptions.size,
                                        isSelected = isSelected,
                                        index = index,
                                        groupKey = "chapter_sort",
                                        role = Role.Button,
                                        onSelectedIndexChange = { onSortModeChanged(mode) },
                                    )
                                }
                            }
                        }
                    }

                    CouiSheetInsetDivider()

                    val displayValueSummary = if (showChapterThumbnail) {
                        "$currentDisplayLabel · 缩略图"
                    } else {
                        currentDisplayLabel
                    }
                    CouiSheetDropdownRow(
                        title = stringResource(MR.strings.action_display),
                        valueLabel = displayValueSummary,
                        onClick = { displayMenuExpanded = true },
                        holdDownState = displayMenuExpanded,
                    ) {
                        OverlayListPopup(
                            show = displayMenuExpanded,
                            popupPositionProvider = couiPopupPositionProvider(PopupPositionProvider.Align.End),
                            alignment = PopupPositionProvider.Align.End,
                            onDismissRequest = { displayMenuExpanded = false },
                        ) {
                            ListPopupColumn {
                                displayOptions.forEachIndexed { index, (titleRes, mode) ->
                                    DropdownImpl(
                                        item = DropdownItem(text = stringResource(titleRes)),
                                        optionSize = displayOptions.size,
                                        isSelected = displayMode == mode,
                                        index = index,
                                        groupKey = "chapter_display_mode",
                                        role = Role.RadioButton,
                                        onSelectedIndexChange = {
                                            onDisplayModeChanged(mode)
                                            displayMenuExpanded = false
                                        },
                                    )
                                }
                                DropdownImpl(
                                    item = DropdownItem(
                                        text = stringResource(MR.strings.show_chapter_thumbnail),
                                        hint = {
                                            Checkbox(
                                                state = ToggleableState(showChapterThumbnail),
                                                onClick = null,
                                            )
                                        },
                                    ),
                                    optionSize = 1,
                                    isSelected = showChapterThumbnail,
                                    index = 0,
                                    groupKey = "chapter_display_thumbnail",
                                    role = Role.Checkbox,
                                    onSelectedIndexChange = {
                                        onChapterThumbnailChanged(!showChapterThumbnail)
                                    },
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Card 2: Chapter filters
                CouiSheetGroupCard {
                    TriStateItem(
                        label = stringResource(MR.strings.label_downloaded),
                        state = manga?.downloadedFilter(downloadedOnly) ?: TriState.DISABLED,
                        onClick = onDownloadFilterChanged.takeUnless { downloadedOnly },
                    )
                    CouiSheetInsetDivider()
                    TriStateItem(
                        label = stringResource(MR.strings.action_filter_unread),
                        state = manga?.unreadFilter ?: TriState.DISABLED,
                        onClick = onUnreadFilterChanged,
                    )
                    CouiSheetInsetDivider()
                    TriStateItem(
                        label = stringResource(MR.strings.action_filter_bookmarked),
                        state = manga?.bookmarkedFilter ?: TriState.DISABLED,
                        onClick = onBookmarkedFilterChanged,
                    )
                    CouiSheetInsetDivider()
                    ScanlatorFilterItem(
                        active = scanlatorFilterActive,
                        onClick = onScanlatorFilterClicked,
                    )
                }
            }
        }
    }
}

@Composable
fun ScanlatorFilterItem(
    active: Boolean,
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
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(MR.strings.scanlator),
            color = COUITheme.colorScheme.onSurface,
            style = COUITheme.textStyles.headline1,
            modifier = Modifier.weight(1f),
        )
        if (active) {
            Text(
                text = "已筛选",
                color = COUITheme.colorScheme.primary,
                style = COUITheme.textStyles.body2,
            )
        }
        Icon(
            imageVector = MaterialSymbols.Rounded.KeyboardArrowRight,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = if (active) {
                COUITheme.colorScheme.primary
            } else {
                COUITheme.colorScheme.onSurfaceVariantSummary
            },
        )
    }
}

@Composable
private fun SetAsDefaultDialog(
    onDismissRequest: () -> Unit,
    onConfirmed: (optionalChecked: Boolean) -> Unit,
) {
    var optionalChecked by rememberSaveable { mutableStateOf(false) }

    CouiAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(MR.strings.chapter_settings),
        summary = stringResource(MR.strings.confirm_set_chapter_settings),
        dismissButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_cancel),
            onClick = onDismissRequest,
        ),
        confirmButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_ok),
            recommended = true,
            onClick = {
                onConfirmed(optionalChecked)
                onDismissRequest()
            },
        ),
    ) {
        LabeledCheckbox(
            label = stringResource(MR.strings.also_set_chapter_settings_for_library),
            checked = optionalChecked,
            onCheckedChange = { optionalChecked = it },
        )
    }
}
