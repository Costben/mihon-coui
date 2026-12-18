package eu.kanade.presentation.more.settings.widget

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import kotlinx.coroutines.launch
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.CouiAlertDialog
import tachiyomi.presentation.core.components.material.CouiDialogTextField
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun EditTextPreferenceWidget(
    title: String,
    subtitle: String?,
    icon: ImageVector?,
    value: String,
    onConfirm: suspend (String) -> Boolean,
) {
    var isDialogShown by remember { mutableStateOf(false) }

    TextPreferenceWidget(
        title = title,
        subtitle = subtitle?.format(value),
        icon = icon,
        onPreferenceClick = { isDialogShown = true },
    )

    if (isDialogShown) {
        val scope = rememberCoroutineScope()
        val onDismissRequest = { isDialogShown = false }
        val textFieldState = rememberTextFieldState(value)
        val text = textFieldState.text.toString()
        CouiAlertDialog(
            onDismissRequest = onDismissRequest,
            title = title,
            dismissButton = DialogButtonBarAction(
                text = stringResource(MR.strings.action_cancel),
                onClick = onDismissRequest,
            ),
            confirmButton = DialogButtonBarAction(
                text = stringResource(MR.strings.action_ok),
                enabled = text != value && text.isNotBlank(),
                recommended = true,
                onClick = {
                    scope.launch {
                        if (onConfirm(text)) {
                            onDismissRequest()
                        }
                    }
                },
            ),
        ) {
            CouiDialogTextField(
                state = textFieldState,
                label = title,
                isError = text.isBlank(),
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
