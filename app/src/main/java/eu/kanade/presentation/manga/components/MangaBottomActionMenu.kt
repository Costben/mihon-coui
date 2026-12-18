package eu.kanade.presentation.manga.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import eu.kanade.presentation.manga.DownloadAction
import io.github.suqi8.coui.kmp.basic.BottomFloatingNavigationBar
import io.github.suqi8.coui.kmp.basic.BottomFloatingNavigationBarDefaults
import io.github.suqi8.coui.kmp.basic.BottomFloatingNavigationBarItem
import io.github.suqi8.coui.kmp.basic.DropdownImpl
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.ListPopupColumn
import io.github.suqi8.coui.kmp.basic.PopupPositionProvider
import io.github.suqi8.coui.kmp.overlay.OverlayListPopup
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.rememberGalleryDensity
import mihon.icons.custommaterialsymbols.CustomMaterialSymbols
import mihon.icons.custommaterialsymbols.rounded.DonePrevious
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.automirroredrounded.Label
import mihon.icons.materialsymbols.rounded.BookmarkAdd
import mihon.icons.materialsymbols.rounded.BookmarkRemove
import mihon.icons.materialsymbols.rounded.Delete
import mihon.icons.materialsymbols.rounded.DoneAll
import mihon.icons.materialsymbols.rounded.Download
import mihon.icons.materialsymbols.rounded.MoreVert
import mihon.icons.materialsymbols.rounded.RemoveDone
import mihon.icons.materialsymbols.rounded.SwapCalls
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.couiPopupPositionProvider
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

private data class FloatingBarAction(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@Composable
fun MangaBottomActionMenu(
    visible: Boolean,
    modifier: Modifier = Modifier,
    onBookmarkClicked: (() -> Unit)? = null,
    onRemoveBookmarkClicked: (() -> Unit)? = null,
    onMarkAsReadClicked: (() -> Unit)? = null,
    onMarkAsUnreadClicked: (() -> Unit)? = null,
    onMarkPreviousAsReadClicked: (() -> Unit)? = null,
    onDownloadClicked: (() -> Unit)? = null,
    onDeleteClicked: (() -> Unit)? = null,
) {
    val actions = buildList {
        if (onBookmarkClicked != null) {
            add(
                FloatingBarAction(
                    label = stringResource(MR.strings.action_bookmark),
                    icon = MaterialSymbols.Rounded.BookmarkAdd,
                    onClick = onBookmarkClicked,
                ),
            )
        }
        if (onRemoveBookmarkClicked != null) {
            add(
                FloatingBarAction(
                    label = stringResource(MR.strings.action_remove_bookmark),
                    icon = MaterialSymbols.Rounded.BookmarkRemove,
                    onClick = onRemoveBookmarkClicked,
                ),
            )
        }
        if (onMarkAsReadClicked != null) {
            add(
                FloatingBarAction(
                    label = stringResource(MR.strings.action_mark_as_read),
                    icon = MaterialSymbols.Rounded.DoneAll,
                    onClick = onMarkAsReadClicked,
                ),
            )
        }
        if (onMarkAsUnreadClicked != null) {
            add(
                FloatingBarAction(
                    label = stringResource(MR.strings.action_mark_as_unread),
                    icon = MaterialSymbols.Rounded.RemoveDone,
                    onClick = onMarkAsUnreadClicked,
                ),
            )
        }
        if (onDownloadClicked != null) {
            add(
                FloatingBarAction(
                    label = stringResource(MR.strings.action_download),
                    icon = MaterialSymbols.Rounded.Download,
                    onClick = onDownloadClicked,
                ),
            )
        }
        if (onMarkPreviousAsReadClicked != null) {
            add(
                FloatingBarAction(
                    label = stringResource(MR.strings.action_mark_previous_as_read),
                    icon = CustomMaterialSymbols.Rounded.DonePrevious,
                    onClick = onMarkPreviousAsReadClicked,
                ),
            )
        }
        if (onDeleteClicked != null) {
            add(
                FloatingBarAction(
                    label = stringResource(MR.strings.action_delete),
                    icon = MaterialSymbols.Rounded.Delete,
                    onClick = onDeleteClicked,
                ),
            )
        }
    }

    val navBarBottomPadding = BottomFloatingNavigationBarDefaults.navigationBarPadding()
    AnimatedVisibility(
        visible = visible && actions.isNotEmpty(),
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = navBarBottomPadding),
        // Slide strictly without fadeIn/fadeOut so platform blur stays active at alpha=1f.
        enter = slideInVertically(tween(260)) { it },
        exit = slideOutVertically(tween(220)) { it },
    ) {
        val primaryActions = if (actions.size <= 5) actions else actions.take(4)
        val overflowActions = if (actions.size <= 5) emptyList() else actions.drop(4)
        var overflowExpanded by remember { mutableStateOf(false) }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            CompositionLocalProvider(
                LocalDensity provides rememberGalleryDensity(),
            ) {
                BottomFloatingNavigationBar {
                    primaryActions.forEach { action ->
                        FloatingActionNavItem(
                            label = action.label,
                            icon = action.icon,
                            onClick = action.onClick,
                        )
                    }
                    if (overflowActions.isNotEmpty()) {
                        FloatingActionNavItem(
                            label = stringResource(MR.strings.label_more),
                            icon = MaterialSymbols.Rounded.MoreVert,
                            onClick = { overflowExpanded = true },
                            popupContent = {
                                OverlayListPopup(
                                    show = overflowExpanded,
                                    popupPositionProvider = couiPopupPositionProvider(PopupPositionProvider.Align.TopEnd),
                                    alignment = PopupPositionProvider.Align.TopEnd,
                                    onDismissRequest = { overflowExpanded = false },
                                ) {
                                    ListPopupColumn {
                                        overflowActions.forEachIndexed { index, overflow ->
                                            DropdownImpl(
                                                item = DropdownItem(text = overflow.label),
                                                optionSize = overflowActions.size,
                                                isSelected = false,
                                                index = index,
                                                groupKey = "actions",
                                                role = Role.Button,
                                                onSelectedIndexChange = {
                                                    overflowExpanded = false
                                                    overflow.onClick()
                                                },
                                            )
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryBottomActionMenu(
    visible: Boolean,
    onChangeCategoryClicked: () -> Unit,
    onMarkAsReadClicked: () -> Unit,
    onMarkAsUnreadClicked: () -> Unit,
    onDownloadClicked: ((DownloadAction) -> Unit)?,
    onDeleteClicked: () -> Unit,
    onMigrateClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navBarBottomPadding = BottomFloatingNavigationBarDefaults.navigationBarPadding()
    AnimatedVisibility(
        visible = visible,
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = navBarBottomPadding),
        // Slide strictly without fadeIn/fadeOut so platform blur stays active at alpha=1f.
        enter = slideInVertically(tween(260)) { it },
        exit = slideOutVertically(tween(220)) { it },
    ) {
        val itemOverflow = onDownloadClicked != null
        var downloadExpanded by remember { mutableStateOf(false) }
        var overflowExpanded by remember { mutableStateOf(false) }

        val downloadOptions = if (onDownloadClicked != null) {
            listOf(
                DownloadAction.NEXT_1_CHAPTER to pluralStringResource(MR.plurals.download_amount, 1, 1),
                DownloadAction.NEXT_5_CHAPTERS to pluralStringResource(MR.plurals.download_amount, 5, 5),
                DownloadAction.NEXT_10_CHAPTERS to pluralStringResource(MR.plurals.download_amount, 10, 10),
                DownloadAction.NEXT_25_CHAPTERS to pluralStringResource(MR.plurals.download_amount, 25, 25),
                DownloadAction.UNREAD_CHAPTERS to stringResource(MR.strings.download_unread),
                DownloadAction.BOOKMARKED_CHAPTERS to stringResource(MR.strings.download_bookmarked),
            )
        } else {
            emptyList()
        }
        val overflowOptions = listOf(
            stringResource(MR.strings.migrate) to onMigrateClicked,
            stringResource(MR.strings.action_delete) to onDeleteClicked,
        )

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            CompositionLocalProvider(
                LocalDensity provides rememberGalleryDensity(),
            ) {
                BottomFloatingNavigationBar {
                    FloatingActionNavItem(
                        label = stringResource(MR.strings.action_move_category),
                        icon = MaterialSymbols.AutoMirroredRounded.Label,
                        onClick = onChangeCategoryClicked,
                    )
                    FloatingActionNavItem(
                        label = stringResource(MR.strings.action_mark_as_read),
                        icon = MaterialSymbols.Rounded.DoneAll,
                        onClick = onMarkAsReadClicked,
                    )
                    FloatingActionNavItem(
                        label = stringResource(MR.strings.action_mark_as_unread),
                        icon = MaterialSymbols.Rounded.RemoveDone,
                        onClick = onMarkAsUnreadClicked,
                    )
                    if (onDownloadClicked != null) {
                        FloatingActionNavItem(
                            label = stringResource(MR.strings.action_download),
                            icon = MaterialSymbols.Rounded.Download,
                            onClick = { downloadExpanded = true },
                            popupContent = {
                                OverlayListPopup(
                                    show = downloadExpanded,
                                    popupPositionProvider = couiPopupPositionProvider(PopupPositionProvider.Align.TopEnd),
                                    alignment = PopupPositionProvider.Align.TopEnd,
                                    onDismissRequest = { downloadExpanded = false },
                                ) {
                                    ListPopupColumn {
                                        downloadOptions.forEachIndexed { index, (action, title) ->
                                            DropdownImpl(
                                                item = DropdownItem(text = title),
                                                optionSize = downloadOptions.size,
                                                isSelected = false,
                                                index = index,
                                                groupKey = "download",
                                                role = Role.Button,
                                                onSelectedIndexChange = {
                                                    downloadExpanded = false
                                                    onDownloadClicked(action)
                                                },
                                            )
                                        }
                                    }
                                }
                            },
                        )
                    }
                    if (!itemOverflow) {
                        FloatingActionNavItem(
                            label = stringResource(MR.strings.migrate),
                            icon = MaterialSymbols.Rounded.SwapCalls,
                            onClick = onMigrateClicked,
                        )
                        FloatingActionNavItem(
                            label = stringResource(MR.strings.action_delete),
                            icon = MaterialSymbols.Rounded.Delete,
                            onClick = onDeleteClicked,
                        )
                    } else {
                        FloatingActionNavItem(
                            label = stringResource(MR.strings.label_more),
                            icon = MaterialSymbols.Rounded.MoreVert,
                            onClick = { overflowExpanded = true },
                            popupContent = {
                                OverlayListPopup(
                                    show = overflowExpanded,
                                    popupPositionProvider = couiPopupPositionProvider(PopupPositionProvider.Align.TopEnd),
                                    alignment = PopupPositionProvider.Align.TopEnd,
                                    onDismissRequest = { overflowExpanded = false },
                                ) {
                                    ListPopupColumn {
                                        overflowOptions.forEachIndexed { index, (title, callback) ->
                                            DropdownImpl(
                                                item = DropdownItem(text = title),
                                                optionSize = overflowOptions.size,
                                                isSelected = false,
                                                index = index,
                                                groupKey = "overflow",
                                                role = Role.Button,
                                                onSelectedIndexChange = {
                                                    overflowExpanded = false
                                                    callback()
                                                },
                                            )
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.FloatingActionNavItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    popupContent: (@Composable androidx.compose.foundation.layout.BoxScope.() -> Unit)? = null,
) {
    val colorScheme = COUITheme.colorScheme
    val unselectedTint = colorScheme.labelPrimaryVariant
    val selectedTint = colorScheme.onSurface

    BottomFloatingNavigationBarItem(
        selected = false,
        onClick = onClick,
        label = label,
        popupContent = popupContent,
    ) { _, selectedAlpha, _ ->
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(BottomFloatingNavigationBarDefaults.IconSize),
            tint = lerp(unselectedTint, selectedTint, selectedAlpha),
        )
    }
}
