package eu.kanade.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.DpOffset
import eu.kanade.presentation.manga.DownloadAction
import io.github.suqi8.coui.kmp.basic.DropdownImpl
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.ListPopupColumn
import io.github.suqi8.coui.kmp.basic.PopupPositionProvider
import io.github.suqi8.coui.kmp.overlay.OverlayListPopup
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.couiPopupPositionProvider
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun DownloadDropdownMenu(
    modifier: Modifier = Modifier,
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onDownloadClicked: (DownloadAction) -> Unit,
    @Suppress("UNUSED_PARAMETER")
    offset: DpOffset? = null,
) {
    val options = listOf(
        DownloadAction.NEXT_1_CHAPTER to pluralStringResource(MR.plurals.download_amount, 1, 1),
        DownloadAction.NEXT_5_CHAPTERS to pluralStringResource(MR.plurals.download_amount, 5, 5),
        DownloadAction.NEXT_10_CHAPTERS to pluralStringResource(MR.plurals.download_amount, 10, 10),
        DownloadAction.NEXT_25_CHAPTERS to pluralStringResource(MR.plurals.download_amount, 25, 25),
        DownloadAction.UNREAD_CHAPTERS to stringResource(MR.strings.download_unread),
        DownloadAction.BOOKMARKED_CHAPTERS to stringResource(MR.strings.download_bookmarked),
    )

    OverlayListPopup(
        show = expanded,
        popupPositionProvider = couiPopupPositionProvider(PopupPositionProvider.Align.End),
        alignment = PopupPositionProvider.Align.End,
        onDismissRequest = onDismissRequest,
    ) {
        ListPopupColumn {
            options.forEachIndexed { index, (downloadAction, label) ->
                DropdownImpl(
                    item = DropdownItem(text = label),
                    optionSize = options.size,
                    isSelected = false,
                    index = index,
                    groupKey = "download",
                    role = Role.Button,
                    onSelectedIndexChange = {
                        onDownloadClicked(downloadAction)
                        onDismissRequest()
                    },
                )
            }
        }
    }
}
