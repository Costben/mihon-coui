package mihon.feature.migration.list.components

import androidx.compose.runtime.Composable
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.CouiAlertDialog
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun MigrationMangaDialog(
    onDismissRequest: () -> Unit,
    copy: Boolean,
    totalCount: Int,
    skippedCount: Int,
    onMigrate: () -> Unit,
) {
    CouiAlertDialog(
        onDismissRequest = onDismissRequest,
        title = pluralStringResource(
            resource = if (copy) {
                MR.plurals.migrationListScreen_migrateDialog_copyTitle
            } else {
                MR.plurals.migrationListScreen_migrateDialog_migrateTitle
            },
            count = totalCount,
            totalCount,
        ),
        summary = if (skippedCount > 0) {
            pluralStringResource(
                resource = MR.plurals.migrationListScreen_migrateDialog_skipText,
                count = skippedCount,
                skippedCount,
            )
        } else {
            null
        },
        dismissButton = DialogButtonBarAction(
            text = stringResource(MR.strings.migrationListScreen_migrateDialog_cancelLabel),
            onClick = onDismissRequest,
        ),
        confirmButton = DialogButtonBarAction(
            text = stringResource(
                resource = if (copy) {
                    MR.strings.migrationListScreen_migrateDialog_copyLabel
                } else {
                    MR.strings.migrationListScreen_migrateDialog_migrateLabel
                },
            ),
            recommended = true,
            onClick = onMigrate,
        ),
    )
}
