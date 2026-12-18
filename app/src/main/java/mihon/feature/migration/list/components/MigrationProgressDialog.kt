package mihon.feature.migration.list.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.CouiAlertDialog
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun MigrationProgressDialog(
    progress: Float,
    exitMigration: () -> Unit,
) {
    CouiAlertDialog(
        onDismissRequest = {},
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        confirmButton = DialogButtonBarAction(
            text = stringResource(MR.strings.migrationListScreen_progressDialog_cancelLabel),
            onClick = exitMigration,
        ),
    ) {
        if (!progress.isNaN()) {
            val progressAnimated by animateFloatAsState(
                targetValue = progress,
                animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
                label = "migration_progress",
            )
            LinearProgressIndicator(
                progress = { progressAnimated },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            )
        }
    }
}
