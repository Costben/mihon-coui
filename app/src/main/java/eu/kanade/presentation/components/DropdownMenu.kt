package eu.kanade.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.Role
import io.github.suqi8.coui.kmp.basic.DropdownImpl
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.ListPopupColumn
import io.github.suqi8.coui.kmp.basic.PopupPositionProvider
import io.github.suqi8.coui.kmp.overlay.OverlayListPopup
import tachiyomi.presentation.core.components.couiPopupPositionProvider

data class CouiMenuAction(
    val title: String,
    val selected: Boolean = false,
    val groupKey: String = "menu",
    val onClick: () -> Unit,
)

/**
 * Pure COUI 17 popup menu powered by [OverlayListPopup] and [ListPopupColumn].
 * Must be placed inside a common parent Box alongside the anchor trigger.
 */
@Composable
fun CouiOverlayMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    actions: List<CouiMenuAction>,
    alignment: PopupPositionProvider.Align = PopupPositionProvider.Align.End,
) {
    OverlayListPopup(
        show = expanded,
        popupPositionProvider = couiPopupPositionProvider(alignment),
        alignment = alignment,
        onDismissRequest = onDismissRequest,
    ) {
        ListPopupColumn {
            val grouped = actions.groupBy { it.groupKey }
            actions.forEach { action ->
                val itemsInGroup = grouped[action.groupKey].orEmpty()
                val indexInGroup = itemsInGroup.indexOf(action)
                DropdownImpl(
                    item = DropdownItem(text = action.title),
                    optionSize = itemsInGroup.size,
                    isSelected = action.selected,
                    index = indexInGroup,
                    groupKey = action.groupKey,
                    role = Role.Button,
                    onSelectedIndexChange = {
                        onDismissRequest()
                        action.onClick()
                    },
                )
            }
        }
    }
}
