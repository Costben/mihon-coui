package eu.kanade.presentation.updates

import androidx.compose.runtime.Composable
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.CouiAlertDialog
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun UpdatesDeleteConfirmationDialog(
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
) {
    CouiAlertDialog(
        onDismissRequest = onDismissRequest,
        summary = stringResource(MR.strings.confirm_delete_chapters),
        dismissButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_cancel),
            onClick = onDismissRequest,
        ),
        confirmButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_ok),
            recommended = true,
            onClick = {
                onConfirm()
                onDismissRequest()
            },
        ),
    )
}
