package mihon.feature.migration.list.components

import androidx.compose.runtime.Composable
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.CouiAlertDialog
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun MigrationExitDialog(
    onDismissRequest: () -> Unit,
    exitMigration: () -> Unit,
) {
    CouiAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(MR.strings.migrationListScreen_exitDialogTitle),
        dismissButton = DialogButtonBarAction(
            text = stringResource(MR.strings.migrationListScreen_exitDialog_cancelLabel),
            onClick = onDismissRequest,
        ),
        confirmButton = DialogButtonBarAction(
            text = stringResource(MR.strings.migrationListScreen_exitDialog_stopLabel),
            recommended = true,
            onClick = exitMigration,
        ),
    )
}
