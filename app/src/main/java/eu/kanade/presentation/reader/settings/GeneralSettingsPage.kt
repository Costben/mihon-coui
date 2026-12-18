package eu.kanade.presentation.reader.settings

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import eu.kanade.tachiyomi.ui.reader.setting.ReaderSettingsViewModel
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import eu.kanade.tachiyomi.util.system.hasDisplayCutout
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.CheckboxItem
import tachiyomi.presentation.core.components.CouiFilterPill
import tachiyomi.presentation.core.components.CouiSheetGroupCard
import tachiyomi.presentation.core.components.CouiSheetInsetDivider
import tachiyomi.presentation.core.components.SettingsItemsPaddings
import tachiyomi.presentation.core.components.SliderItem
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

private val themes = listOf(
    MR.strings.black_background to 1,
    MR.strings.gray_background to 2,
    MR.strings.white_background to 0,
    MR.strings.automatic_background to 3,
)

private val flashColors = listOf(
    MR.strings.pref_flash_style_black to ReaderPreferences.FlashColor.BLACK,
    MR.strings.pref_flash_style_white to ReaderPreferences.FlashColor.WHITE,
    MR.strings.pref_flash_style_white_black to ReaderPreferences.FlashColor.WHITE_BLACK,
)

@Composable
internal fun ColumnScope.GeneralPage(viewModel: ReaderSettingsViewModel) {
    val readerTheme by viewModel.preferences.readerTheme.collectAsState()
    val flashPageState by viewModel.preferences.flashOnPageChange.collectAsState()
    val flashMillisPref = viewModel.preferences.flashDurationMillis
    val flashMillis by flashMillisPref.collectAsState()
    val flashIntervalPref = viewModel.preferences.flashPageInterval
    val flashInterval by flashIntervalPref.collectAsState()
    val flashColorPref = viewModel.preferences.flashColor
    val flashColor by flashColorPref.collectAsState()
    val verticalNavigatorModes by viewModel.preferences.verticalNavigator.collectAsState()

    val themeOptions = themes.map { (res, value) -> stringResource(res) to value }
    val flashColorOptions = flashColors.map { (res, value) -> stringResource(res) to value }

    CouiSheetGroupCard {
        ReaderSheetDropdownRow(
            title = stringResource(MR.strings.pref_reader_theme),
            options = themeOptions,
            selected = readerTheme,
            groupKey = "reader_general_theme",
            onSelect = viewModel.preferences.readerTheme::set,
        )
        CouiSheetInsetDivider()
        CheckboxItem(
            label = stringResource(MR.strings.pref_show_page_number),
            pref = viewModel.preferences.showPageNumber,
        )
        CouiSheetInsetDivider()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = SettingsItemsPaddings.Horizontal,
                    vertical = SettingsItemsPaddings.Vertical,
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(MR.strings.pref_vertical_navigator),
                color = COUITheme.colorScheme.onSurface,
                style = COUITheme.textStyles.headline1,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReadingMode.entries.filter { it != ReadingMode.DEFAULT }.forEach { mode ->
                    CouiFilterPill(
                        label = stringResource(mode.stringRes),
                        selected = verticalNavigatorModes.contains(mode),
                        onClick = {
                            val newModes = if (verticalNavigatorModes.contains(mode)) {
                                verticalNavigatorModes - mode
                            } else {
                                verticalNavigatorModes + mode
                            }
                            viewModel.preferences.verticalNavigator.set(newModes)
                        },
                    )
                }
            }
        }
        if (verticalNavigatorModes.isNotEmpty()) {
            val verticalNavigatorHeightPref = viewModel.preferences.verticalNavigatorHeight
            val verticalNavigatorHeight by verticalNavigatorHeightPref.collectAsState()

            CouiSheetInsetDivider()
            CheckboxItem(
                label = stringResource(MR.strings.pref_webtoon_vertical_navigator_on_left),
                pref = viewModel.preferences.verticalNavigatorOnLeft,
            )
            CouiSheetInsetDivider()
            SliderItem(
                label = stringResource(MR.strings.pref_vertical_navigator_height),
                value = verticalNavigatorHeight,
                valueRange = 65..100,
                steps = 6,
                onChange = { verticalNavigatorHeightPref.set(it) },
                pillColor = COUITheme.colorScheme.surfaceContainerHigh,
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    CouiSheetGroupCard {
        CheckboxItem(
            label = stringResource(MR.strings.pref_fullscreen),
            pref = viewModel.preferences.fullscreen,
        )
        val isFullscreen by viewModel.preferences.fullscreen.collectAsState()
        if (LocalActivity.current?.hasDisplayCutout() == true && isFullscreen) {
            CouiSheetInsetDivider()
            CheckboxItem(
                label = stringResource(MR.strings.pref_cutout_short),
                pref = viewModel.preferences.drawUnderCutout,
            )
        }
        CouiSheetInsetDivider()
        CheckboxItem(
            label = stringResource(MR.strings.pref_keep_screen_on),
            pref = viewModel.preferences.keepScreenOn,
        )
        CouiSheetInsetDivider()
        CheckboxItem(
            label = stringResource(MR.strings.pref_read_with_long_tap),
            pref = viewModel.preferences.readWithLongTap,
        )
        CouiSheetInsetDivider()
        CheckboxItem(
            label = stringResource(MR.strings.pref_always_show_chapter_transition),
            pref = viewModel.preferences.alwaysShowChapterTransition,
        )
        CouiSheetInsetDivider()
        CheckboxItem(
            label = stringResource(MR.strings.pref_page_transitions),
            pref = viewModel.preferences.pageTransitions,
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    CouiSheetGroupCard {
        CheckboxItem(
            label = stringResource(MR.strings.pref_flash_page),
            pref = viewModel.preferences.flashOnPageChange,
        )
        if (flashPageState) {
            CouiSheetInsetDivider()
            SliderItem(
                value = flashMillis / ReaderPreferences.MILLI_CONVERSION,
                valueRange = 1..15,
                label = stringResource(MR.strings.pref_flash_duration),
                valueString = stringResource(MR.strings.pref_flash_duration_summary, flashMillis),
                onChange = { flashMillisPref.set(it * ReaderPreferences.MILLI_CONVERSION) },
                pillColor = COUITheme.colorScheme.surfaceContainerHigh,
            )
            CouiSheetInsetDivider()
            SliderItem(
                value = flashInterval,
                valueRange = 1..10,
                label = stringResource(MR.strings.pref_flash_page_interval),
                valueString = pluralStringResource(MR.plurals.pref_pages, flashInterval, flashInterval),
                onChange = { flashIntervalPref.set(it) },
                pillColor = COUITheme.colorScheme.surfaceContainerHigh,
            )
            CouiSheetInsetDivider()
            ReaderSheetDropdownRow(
                title = stringResource(MR.strings.pref_flash_with),
                options = flashColorOptions,
                selected = flashColor,
                groupKey = "reader_general_flash_color",
                onSelect = flashColorPref::set,
            )
        }
    }
}
