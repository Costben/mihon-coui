package eu.kanade.presentation.reader.settings

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import eu.kanade.presentation.components.TabbedDialog
import eu.kanade.presentation.components.TabbedDialogPaddings
import eu.kanade.tachiyomi.ui.reader.setting.ReaderSettingsViewModel
import io.github.suqi8.coui.kmp.basic.DropdownImpl
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.ListPopupColumn
import io.github.suqi8.coui.kmp.basic.PopupPositionProvider
import io.github.suqi8.coui.kmp.overlay.OverlayListPopup
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.CouiSheetDropdownRow
import tachiyomi.presentation.core.components.couiPopupPositionProvider
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun ReaderSettingsDialog(
    onDismissRequest: () -> Unit,
    onShowMenus: () -> Unit,
    onHideMenus: () -> Unit,
    viewModel: ReaderSettingsViewModel,
) {
    val tabTitles = listOf(
        stringResource(MR.strings.pref_category_reading_mode),
        stringResource(MR.strings.pref_category_general),
        stringResource(MR.strings.custom_filter),
    )
    val pagerState = rememberPagerState { tabTitles.size }

    BoxWithConstraints {
        TabbedDialog(
            modifier = Modifier.heightIn(max = maxHeight * 0.75f),
            enableWindowDim = pagerState.currentPage != 2,
            onDismissRequest = {
                onDismissRequest()
                onShowMenus()
            },
            tabTitles = tabTitles,
            pagerState = pagerState,
        ) { page ->
            LaunchedEffect(pagerState.currentPage) {
                if (pagerState.currentPage == 2) {
                    onHideMenus()
                } else {
                    onShowMenus()
                }
            }

            Column(
                modifier = Modifier
                    .padding(vertical = TabbedDialogPaddings.Vertical)
                    .verticalScroll(rememberScrollState()),
            ) {
                when (page) {
                    0 -> ReadingModePage(viewModel)
                    1 -> GeneralPage(viewModel)
                    2 -> ColorFilterPage(viewModel)
                }
            }
        }
    }
}

@Composable
internal fun <T> ReaderSheetDropdownRow(
    title: String,
    options: List<Pair<String, T>>,
    selected: T,
    groupKey: String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.second == selected }?.first.orEmpty()

    CouiSheetDropdownRow(
        title = title,
        valueLabel = selectedLabel,
        onClick = { expanded = true },
        modifier = modifier,
        holdDownState = expanded,
    ) {
        OverlayListPopup(
            show = expanded,
            popupPositionProvider = couiPopupPositionProvider(PopupPositionProvider.Align.End),
            alignment = PopupPositionProvider.Align.End,
            onDismissRequest = { expanded = false },
        ) {
            ListPopupColumn {
                options.forEachIndexed { index, (label, value) ->
                    DropdownImpl(
                        item = DropdownItem(text = label),
                        optionSize = options.size,
                        isSelected = value == selected,
                        index = index,
                        groupKey = groupKey,
                        role = Role.Button,
                        onSelectedIndexChange = {
                            expanded = false
                            onSelect(value)
                        },
                    )
                }
            }
        }
    }
}
