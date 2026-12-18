package eu.kanade.presentation.library

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.TabbedDialog
import eu.kanade.presentation.components.TabbedDialogPaddings
import eu.kanade.tachiyomi.ui.library.LibrarySettingsViewModel
import eu.kanade.tachiyomi.util.system.isReleaseBuildType
import io.github.suqi8.coui.kmp.basic.DropdownImpl
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.ListPopupColumn
import io.github.suqi8.coui.kmp.basic.PopupPositionProvider
import io.github.suqi8.coui.kmp.overlay.OverlayListPopup
import io.github.suqi8.coui.kmp.theme.COUITheme
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.ArrowDownward
import mihon.icons.materialsymbols.rounded.ArrowUpward
import tachiyomi.core.common.preference.TriState
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.library.model.LibraryDisplayMode
import tachiyomi.domain.library.model.LibrarySort
import tachiyomi.domain.library.model.sort
import tachiyomi.domain.library.service.LibraryPreferences
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.CheckboxItem
import tachiyomi.presentation.core.components.CouiSheetDropdownRow
import tachiyomi.presentation.core.components.CouiSheetGroupCard
import tachiyomi.presentation.core.components.CouiSheetInsetDivider
import tachiyomi.presentation.core.components.HeadingItem
import tachiyomi.presentation.core.components.SliderItem
import tachiyomi.presentation.core.components.TriStateItem
import tachiyomi.presentation.core.components.couiPopupPositionProvider
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Composable
fun LibrarySettingsDialog(
    onDismissRequest: () -> Unit,
    viewModel: LibrarySettingsViewModel,
    category: Category?,
) {
    TabbedDialog(
        onDismissRequest = onDismissRequest,
        tabTitles = listOf(
            "筛选与排序",
            stringResource(MR.strings.action_display),
        ),
    ) { page ->
        Column(
            modifier = Modifier
                .padding(vertical = TabbedDialogPaddings.Vertical)
                .verticalScroll(rememberScrollState()),
        ) {
            when (page) {
                0 -> SortAndFilterPage(
                    category = category,
                    viewModel = viewModel,
                )
                1 -> DisplayPage(
                    viewModel = viewModel,
                )
            }
        }
    }
}

@Composable
private fun ColumnScope.SortAndFilterPage(
    category: Category?,
    viewModel: LibrarySettingsViewModel,
) {
    val trackers by viewModel.trackersFlow.collectAsState()
    val sortingMode = category.sort.type
    val sortDescending = !category.sort.isAscending

    val sortOptions = remember(trackers.isEmpty()) {
        val trackerMeanPair = if (trackers.isNotEmpty()) {
            MR.strings.action_sort_tracker_score to LibrarySort.Type.TrackerMean
        } else {
            null
        }
        listOfNotNull(
            MR.strings.action_sort_alpha to LibrarySort.Type.Alphabetical,
            MR.strings.action_sort_total to LibrarySort.Type.TotalChapters,
            MR.strings.action_sort_last_read to LibrarySort.Type.LastRead,
            MR.strings.action_sort_last_manga_update to LibrarySort.Type.LastUpdate,
            MR.strings.action_sort_unread_count to LibrarySort.Type.UnreadCount,
            MR.strings.action_sort_latest_chapter to LibrarySort.Type.LatestChapter,
            MR.strings.action_sort_chapter_fetch_date to LibrarySort.Type.ChapterFetchDate,
            MR.strings.action_sort_date_added to LibrarySort.Type.DateAdded,
            trackerMeanPair,
            MR.strings.action_sort_random to LibrarySort.Type.Random,
        )
    }

    val currentSortTitleRes = sortOptions.firstOrNull { it.second == sortingMode }?.first ?: MR.strings.action_sort_alpha
    val currentSortLabel = stringResource(currentSortTitleRes)
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val filterDownloaded by viewModel.libraryPreferences.filterDownloaded.collectAsState()
    val downloadedOnly by viewModel.preferences.downloadedOnly.collectAsState()
    val autoUpdateMangaRestrictions by viewModel.libraryPreferences.autoUpdateMangaRestrictions.collectAsState()

    // Combined Sort row: direction arrow and asc/desc toggling live inside the dropdown menu
    val sortValueLabel = if (sortingMode != LibrarySort.Type.Random) {
        "$currentSortLabel ${if (sortDescending) "↓" else "↑"}"
    } else {
        currentSortLabel
    }
    CouiSheetGroupCard {
        CouiSheetDropdownRow(
            title = stringResource(MR.strings.action_sort),
            valueLabel = sortValueLabel,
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
                        val label = stringResource(titleRes)
                        DropdownImpl(
                            item = DropdownItem(
                                text = label,
                                hint = when {
                                    mode == LibrarySort.Type.Random -> null
                                    isSelected -> {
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
                                    }
                                    else -> {
                                        // Reserve the arrow slot on unselected rows so selecting a wide
                                        // label like 检查更新时间 never resizes the popup or shifts the arrow.
                                        { Spacer(modifier = Modifier.size(18.dp)) }
                                    }
                                },
                            ),
                            optionSize = sortOptions.size,
                            isSelected = isSelected,
                            index = index,
                            groupKey = "library_sort",
                            role = Role.Button,
                            onSelectedIndexChange = {
                                if (mode == LibrarySort.Type.Random) {
                                    viewModel.setSort(category, mode, LibrarySort.Direction.Ascending)
                                    sortMenuExpanded = false
                                } else {
                                    val isTogglingDirection = sortingMode == mode
                                    val direction = when {
                                        isTogglingDirection -> if (sortDescending) {
                                            LibrarySort.Direction.Ascending
                                        } else {
                                            LibrarySort.Direction.Descending
                                        }
                                        else -> if (sortDescending) {
                                            LibrarySort.Direction.Descending
                                        } else {
                                            LibrarySort.Direction.Ascending
                                        }
                                    }
                                    viewModel.setSort(category, mode, direction)
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    CouiSheetGroupCard {
        TriStateItem(
            label = stringResource(MR.strings.label_downloaded),
            state = if (downloadedOnly) {
                TriState.ENABLED_IS
            } else {
                filterDownloaded
            },
            enabled = !downloadedOnly,
            onClick = { viewModel.toggleFilter(LibraryPreferences::filterDownloaded) },
        )
        CouiSheetInsetDivider()
        val filterUnread by viewModel.libraryPreferences.filterUnread.collectAsState()
        TriStateItem(
            label = stringResource(MR.strings.action_filter_unread),
            state = filterUnread,
            onClick = { viewModel.toggleFilter(LibraryPreferences::filterUnread) },
        )
        CouiSheetInsetDivider()
        val filterStarted by viewModel.libraryPreferences.filterStarted.collectAsState()
        TriStateItem(
            label = stringResource(MR.strings.label_started),
            state = filterStarted,
            onClick = { viewModel.toggleFilter(LibraryPreferences::filterStarted) },
        )
        CouiSheetInsetDivider()
        val filterBookmarked by viewModel.libraryPreferences.filterBookmarked.collectAsState()
        TriStateItem(
            label = stringResource(MR.strings.action_filter_bookmarked),
            state = filterBookmarked,
            onClick = { viewModel.toggleFilter(LibraryPreferences::filterBookmarked) },
        )
        CouiSheetInsetDivider()
        val filterCompleted by viewModel.libraryPreferences.filterCompleted.collectAsState()
        TriStateItem(
            label = stringResource(MR.strings.completed),
            state = filterCompleted,
            onClick = { viewModel.toggleFilter(LibraryPreferences::filterCompleted) },
        )
        // TODO: re-enable when custom intervals are ready for stable
        if ((!isReleaseBuildType) && LibraryPreferences.MANGA_OUTSIDE_RELEASE_PERIOD in autoUpdateMangaRestrictions) {
            CouiSheetInsetDivider()
            val filterIntervalCustom by viewModel.libraryPreferences.filterIntervalCustom.collectAsState()
            TriStateItem(
                label = stringResource(MR.strings.action_filter_interval_custom),
                state = filterIntervalCustom,
                onClick = { viewModel.toggleFilter(LibraryPreferences::filterIntervalCustom) },
            )
        }
    }

    when (trackers.size) {
        0 -> {
            // No trackers
        }
        1 -> {
            Spacer(modifier = Modifier.height(10.dp))
            CouiSheetGroupCard {
                val service = trackers[0]
                val filterTracker by viewModel.libraryPreferences.filterTracking(service.id.toInt()).collectAsState()
                TriStateItem(
                    label = stringResource(MR.strings.action_filter_tracked),
                    state = filterTracker,
                    onClick = { viewModel.toggleTracker(service.id.toInt()) },
                )
            }
        }
        else -> {
            HeadingItem(MR.strings.action_filter_tracked)
            CouiSheetGroupCard {
                trackers.forEachIndexed { idx, service ->
                    if (idx > 0) CouiSheetInsetDivider()
                    val filterTracker by viewModel.libraryPreferences.filterTracking(service.id.toInt()).collectAsState()
                    TriStateItem(
                        label = service.name,
                        state = filterTracker,
                        onClick = { viewModel.toggleTracker(service.id.toInt()) },
                    )
                }
            }
        }
    }
}

private val displayModes = listOf(
    MR.strings.action_display_grid to LibraryDisplayMode.CompactGrid,
    MR.strings.action_display_comfortable_grid to LibraryDisplayMode.ComfortableGrid,
    MR.strings.action_display_cover_only_grid to LibraryDisplayMode.CoverOnlyGrid,
    MR.strings.action_display_list to LibraryDisplayMode.List,
)

@Composable
private fun ColumnScope.DisplayPage(
    viewModel: LibrarySettingsViewModel,
) {
    val displayMode by viewModel.libraryPreferences.displayMode.collectAsState()
    val currentDisplayTitleRes = displayModes.firstOrNull { it.second == displayMode }?.first
        ?: MR.strings.action_display_grid
    val currentDisplayLabel = stringResource(currentDisplayTitleRes)
    var displayMenuExpanded by remember { mutableStateOf(false) }

    CouiSheetGroupCard {
        CouiSheetDropdownRow(
            title = stringResource(MR.strings.action_display_mode),
            valueLabel = currentDisplayLabel,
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
                    displayModes.forEachIndexed { index, (titleRes, mode) ->
                        DropdownImpl(
                            item = DropdownItem(text = stringResource(titleRes)),
                            optionSize = displayModes.size,
                            isSelected = displayMode == mode,
                            index = index,
                            groupKey = "library_display_mode",
                            role = Role.Button,
                            onSelectedIndexChange = {
                                displayMenuExpanded = false
                                viewModel.setDisplayMode(mode)
                            },
                        )
                    }
                }
            }
        }

        if (displayMode != LibraryDisplayMode.List) {
            CouiSheetInsetDivider()
            val configuration = LocalConfiguration.current
            val columnPreference = remember {
                if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
                    viewModel.libraryPreferences.landscapeColumns
                } else {
                    viewModel.libraryPreferences.portraitColumns
                }
            }

            val columns by columnPreference.collectAsState()
            SliderItem(
                value = columns,
                valueRange = 0..10,
                label = stringResource(MR.strings.pref_library_columns),
                valueString = if (columns > 0) {
                    columns.toString()
                } else {
                    stringResource(MR.strings.label_auto)
                },
                onChange = columnPreference::set,
                pillColor = COUITheme.colorScheme.surfaceContainerHigh,
            )
        }
    }

    HeadingItem(MR.strings.overlay_header)
    CouiSheetGroupCard {
        CheckboxItem(
            label = stringResource(MR.strings.action_display_download_badge),
            pref = viewModel.libraryPreferences.downloadBadge,
        )
        CouiSheetInsetDivider()
        CheckboxItem(
            label = stringResource(MR.strings.action_display_unread_badge),
            pref = viewModel.libraryPreferences.unreadBadge,
        )
        CouiSheetInsetDivider()
        CheckboxItem(
            label = stringResource(MR.strings.action_display_local_badge),
            pref = viewModel.libraryPreferences.localBadge,
        )
        CouiSheetInsetDivider()
        CheckboxItem(
            label = stringResource(MR.strings.action_display_language_badge),
            pref = viewModel.libraryPreferences.languageBadge,
        )
        CouiSheetInsetDivider()
        CheckboxItem(
            label = stringResource(MR.strings.action_display_show_continue_reading_button),
            pref = viewModel.libraryPreferences.showContinueReadingButton,
        )
    }

    HeadingItem(MR.strings.tabs_header)
    CouiSheetGroupCard {
        CheckboxItem(
            label = stringResource(MR.strings.action_display_show_tabs),
            pref = viewModel.libraryPreferences.categoryTabs,
        )
        CouiSheetInsetDivider()
        CheckboxItem(
            label = stringResource(MR.strings.action_display_show_number_of_items),
            pref = viewModel.libraryPreferences.categoryNumberOfItems,
        )
    }
}
