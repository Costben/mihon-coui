package eu.kanade.presentation.reader.settings

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.domain.manga.model.readerOrientation
import eu.kanade.domain.manga.model.readingMode
import eu.kanade.tachiyomi.ui.reader.setting.ReaderOrientation
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import eu.kanade.tachiyomi.ui.reader.setting.ReaderSettingsViewModel
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import eu.kanade.tachiyomi.ui.reader.viewer.webgpu.WebGpuViewerSettings
import io.github.suqi8.coui.kmp.theme.COUITheme
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.CheckboxItem
import tachiyomi.presentation.core.components.CouiSheetGroupCard
import tachiyomi.presentation.core.components.CouiSheetInsetDivider
import tachiyomi.presentation.core.components.HeadingItem
import tachiyomi.presentation.core.components.SliderItem
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import java.text.NumberFormat

@Composable
internal fun ColumnScope.ReadingModePage(viewModel: ReaderSettingsViewModel) {
    val isWebGpu by viewModel.isWebGpu.collectAsState()
    if (isWebGpu) {
        WebGpuViewerSettings(viewModel)
        return
    }

    HeadingItem(MR.strings.pref_category_for_this_series)
    val manga by viewModel.mangaFlow.collectAsState()
    val readingMode = remember(manga) { ReadingMode.fromPreference(manga?.readingMode?.toInt()) }
    val orientation = remember(manga) { ReaderOrientation.fromPreference(manga?.readerOrientation?.toInt()) }

    val readingModeOptions = ReadingMode.entries.map { stringResource(it.stringRes) to it }
    val orientationOptions = ReaderOrientation.entries.map { stringResource(it.stringRes) to it }

    CouiSheetGroupCard {
        ReaderSheetDropdownRow(
            title = stringResource(MR.strings.pref_category_reading_mode),
            options = readingModeOptions,
            selected = readingMode,
            groupKey = "reader_reading_mode",
            onSelect = viewModel::setReadingMode,
        )
        CouiSheetInsetDivider()
        ReaderSheetDropdownRow(
            title = stringResource(MR.strings.rotation_type),
            options = orientationOptions,
            selected = orientation,
            groupKey = "reader_orientation",
            onSelect = viewModel::setOrientation,
        )
    }

    val resolvedReadingMode by viewModel.readingMode.collectAsState()
    if (resolvedReadingMode.type is ReadingMode.ViewerType.Webtoon) {
        WebtoonViewerSettings(viewModel)
    } else {
        PagerViewerSettings(viewModel)
    }
}

@Composable
private fun ColumnScope.PagerViewerSettings(viewModel: ReaderSettingsViewModel) {
    HeadingItem(MR.strings.pager_viewer)

    val navigationModePager by viewModel.preferences.navigationModePager.collectAsState()
    val pagerNavInverted by viewModel.preferences.pagerNavInverted.collectAsState()
    val imageScaleType by viewModel.preferences.imageScaleType.collectAsState()
    val zoomStart by viewModel.preferences.zoomStart.collectAsState()

    val scaleOptions = ReaderPreferences.ImageScaleType.mapIndexed { index, res -> stringResource(res) to (index + 1) }
    val zoomStartOptions = ReaderPreferences.ZoomStart.mapIndexed { index, res -> stringResource(res) to (index + 1) }

    CouiSheetGroupCard {
        TapZonesItems(
            selected = navigationModePager,
            onSelect = viewModel.preferences.navigationModePager::set,
            invertMode = pagerNavInverted,
            onSelectInvertMode = viewModel.preferences.pagerNavInverted::set,
        )
        CouiSheetInsetDivider()
        ReaderSheetDropdownRow(
            title = stringResource(MR.strings.pref_image_scale_type),
            options = scaleOptions,
            selected = imageScaleType,
            groupKey = "reader_pager_scale",
            onSelect = viewModel.preferences.imageScaleType::set,
        )
        CouiSheetInsetDivider()
        ReaderSheetDropdownRow(
            title = stringResource(MR.strings.pref_zoom_start),
            options = zoomStartOptions,
            selected = zoomStart,
            groupKey = "reader_pager_zoom_start",
            onSelect = viewModel.preferences.zoomStart::set,
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    CouiSheetGroupCard {
        CheckboxItem(
            label = stringResource(MR.strings.pref_crop_borders),
            pref = viewModel.preferences.cropBorders,
        )
        CouiSheetInsetDivider()
        CheckboxItem(
            label = stringResource(MR.strings.pref_landscape_zoom),
            pref = viewModel.preferences.landscapeZoom,
        )
        CouiSheetInsetDivider()
        CheckboxItem(
            label = stringResource(MR.strings.pref_navigate_pan),
            pref = viewModel.preferences.navigateToPan,
        )
        CouiSheetInsetDivider()
        val dualPageSplitPaged by viewModel.preferences.dualPageSplitPaged.collectAsState()
        CheckboxItem(
            label = stringResource(MR.strings.pref_dual_page_split),
            pref = viewModel.preferences.dualPageSplitPaged,
        )
        if (dualPageSplitPaged) {
            CouiSheetInsetDivider()
            CheckboxItem(
                label = stringResource(MR.strings.pref_dual_page_invert),
                pref = viewModel.preferences.dualPageInvertPaged,
            )
        }
        CouiSheetInsetDivider()
        val dualPageRotateToFit by viewModel.preferences.dualPageRotateToFit.collectAsState()
        CheckboxItem(
            label = stringResource(MR.strings.pref_page_rotate),
            pref = viewModel.preferences.dualPageRotateToFit,
        )
        if (dualPageRotateToFit) {
            CouiSheetInsetDivider()
            CheckboxItem(
                label = stringResource(MR.strings.pref_page_rotate_invert),
                pref = viewModel.preferences.dualPageRotateToFitInvert,
            )
        }
    }
}

@Composable
private fun ColumnScope.WebtoonViewerSettings(viewModel: ReaderSettingsViewModel) {
    val numberFormat = remember { NumberFormat.getPercentInstance() }

    HeadingItem(MR.strings.webtoon_viewer)

    val navigationModeWebtoon by viewModel.preferences.navigationModeWebtoon.collectAsState()
    val webtoonNavInverted by viewModel.preferences.webtoonNavInverted.collectAsState()
    val webtoonSidePadding by viewModel.preferences.webtoonSidePadding.collectAsState()

    CouiSheetGroupCard {
        TapZonesItems(
            selected = navigationModeWebtoon,
            onSelect = viewModel.preferences.navigationModeWebtoon::set,
            invertMode = webtoonNavInverted,
            onSelectInvertMode = viewModel.preferences.webtoonNavInverted::set,
        )
        CouiSheetInsetDivider()
        SliderItem(
            value = webtoonSidePadding,
            valueRange = ReaderPreferences.let { it.WEBTOON_PADDING_MIN..it.WEBTOON_PADDING_MAX },
            label = stringResource(MR.strings.pref_webtoon_side_padding),
            valueString = numberFormat.format(webtoonSidePadding / 100f),
            onChange = {
                viewModel.preferences.webtoonSidePadding.set(it)
            },
            pillColor = COUITheme.colorScheme.surfaceContainerHigh,
        )
    }

    Spacer(modifier = Modifier.height(12.dp))

    CouiSheetGroupCard {
        CheckboxItem(
            label = stringResource(MR.strings.pref_crop_borders),
            pref = viewModel.preferences.cropBordersWebtoon,
        )
        CouiSheetInsetDivider()
        val dualPageSplitWebtoon by viewModel.preferences.dualPageSplitWebtoon.collectAsState()
        CheckboxItem(
            label = stringResource(MR.strings.pref_dual_page_split),
            pref = viewModel.preferences.dualPageSplitWebtoon,
        )
        if (dualPageSplitWebtoon) {
            CouiSheetInsetDivider()
            CheckboxItem(
                label = stringResource(MR.strings.pref_dual_page_invert),
                pref = viewModel.preferences.dualPageInvertWebtoon,
            )
        }
        CouiSheetInsetDivider()
        val dualPageRotateToFitWebtoon by viewModel.preferences.dualPageRotateToFitWebtoon.collectAsState()
        CheckboxItem(
            label = stringResource(MR.strings.pref_page_rotate),
            pref = viewModel.preferences.dualPageRotateToFitWebtoon,
        )
        if (dualPageRotateToFitWebtoon) {
            CouiSheetInsetDivider()
            CheckboxItem(
                label = stringResource(MR.strings.pref_page_rotate_invert),
                pref = viewModel.preferences.dualPageRotateToFitInvertWebtoon,
            )
        }
        CouiSheetInsetDivider()
        CheckboxItem(
            label = stringResource(MR.strings.pref_double_tap_zoom),
            pref = viewModel.preferences.webtoonDoubleTapZoomEnabled,
        )
        CouiSheetInsetDivider()
        CheckboxItem(
            label = stringResource(MR.strings.pref_webtoon_disable_zoom_out),
            pref = viewModel.preferences.webtoonDisableZoomOut,
        )
    }
}

@Composable
internal fun TapZonesItems(
    selected: Int,
    onSelect: (Int) -> Unit,
    invertMode: ReaderPreferences.TappingInvertMode,
    onSelectInvertMode: (ReaderPreferences.TappingInvertMode) -> Unit,
) {
    val tapZoneOptions = ReaderPreferences.TapZones.mapIndexed { index, res -> stringResource(res) to index }
    ReaderSheetDropdownRow(
        title = stringResource(MR.strings.pref_viewer_nav),
        options = tapZoneOptions,
        selected = selected,
        groupKey = "reader_tap_zones",
        onSelect = onSelect,
    )

    if (selected != 5) {
        CouiSheetInsetDivider()
        val invertOptions = ReaderPreferences.TappingInvertMode.entries.map { stringResource(it.titleRes) to it }
        ReaderSheetDropdownRow(
            title = stringResource(MR.strings.pref_read_with_tapping_inverted),
            options = invertOptions,
            selected = invertMode,
            groupKey = "reader_tap_invert",
            onSelect = onSelectInvertMode,
        )
    }
}
