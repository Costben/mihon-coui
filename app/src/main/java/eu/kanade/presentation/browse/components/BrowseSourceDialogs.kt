package eu.kanade.presentation.browse.components

import androidx.compose.runtime.Composable
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import tachiyomi.domain.manga.model.Manga
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.CouiAlertDialog
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun RemoveMangaDialog(
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    mangaToRemove: Manga,
) {
    CouiAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(MR.strings.are_you_sure),
        summary = stringResource(MR.strings.remove_manga, mangaToRemove.title),
        dismissButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_cancel),
            onClick = onDismissRequest,
        ),
        confirmButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_remove),
            recommended = true,
            onClick = {
                onDismissRequest()
                onConfirm()
            },
        ),
    )
}
