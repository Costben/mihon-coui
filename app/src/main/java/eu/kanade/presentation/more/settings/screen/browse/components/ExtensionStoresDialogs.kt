package eu.kanade.presentation.more.settings.screen.browse.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.CouiAlertDialog
import tachiyomi.presentation.core.components.material.CouiDialogSectionLabel
import tachiyomi.presentation.core.components.material.CouiDialogTextField
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun ExtensionStoreCreateDialog(
    onDismissRequest: () -> Unit,
    onCreate: (String) -> Unit,
    storeIndexUrls: Set<String>,
    processing: Boolean,
    errorMessage: String?,
) {
    val state = rememberTextFieldState()
    val storeAlreadyExists by remember(storeIndexUrls) {
        derivedStateOf {
            val indexUrl = state.text.toString()
            storeIndexUrls.contains(indexUrl)
        }
    }

    val focusRequester = remember { FocusRequester() }

    CouiAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(MR.strings.extensionStoresScreen_addStore_title),
        dismissButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_cancel),
            onClick = onDismissRequest,
        ),
        confirmButton = DialogButtonBarAction(
            text = stringResource(
                resource = if (processing) {
                    MR.strings.extensionStoresScreen_addStore_processing
                } else {
                    MR.strings.action_add
                },
            ),
            enabled = !processing && state.text.isNotEmpty() && !storeAlreadyExists,
            recommended = true,
            onClick = { onCreate(state.text.toString()) },
        ),
    ) {
        val msgRes = if (storeAlreadyExists) {
            MR.strings.extensionStoresScreen_addStore_alreadyExists
        } else {
            MR.strings.information_required_plain
        }
        CouiDialogTextField(
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            state = state,
            label = stringResource(MR.strings.extensionStoresScreen_addStoreInput_inputLabel),
            supportingText = errorMessage ?: stringResource(msgRes),
            isError = errorMessage != null || storeAlreadyExists,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            lineLimits = TextFieldLineLimits.SingleLine,
        )
    }

    LaunchedEffect(focusRequester) {
        focusRequester.requestFocus()
    }
}

@Composable
fun ExtensionStoreDeleteDialog(
    onDismissRequest: () -> Unit,
    onDelete: () -> Unit,
    storeName: String,
    storeIndexUrl: String,
) {
    CouiAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(MR.strings.extensionStoresScreen_deleteStore_title),
        summary = stringResource(MR.strings.extensionStoresScreen_deleteStore_body, storeName, storeIndexUrl),
        dismissButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_cancel),
            onClick = onDismissRequest,
        ),
        confirmButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_ok),
            recommended = true,
            onClick = {
                onDelete()
                onDismissRequest()
            },
        ),
    )
}

@Composable
fun ExtensionStoreConfirmDialog(
    onDismissRequest: () -> Unit,
    onCreate: () -> Unit,
    storeIndexUrl: String,
    storeAlreadyExists: Boolean,
    processing: Boolean,
    errorMessage: String?,
) {
    val state = rememberTextFieldState(initialText = storeIndexUrl)
    CouiAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(MR.strings.extensionStoresScreen_addStore_title),
        dismissButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_cancel),
            onClick = onDismissRequest,
        ),
        confirmButton = DialogButtonBarAction(
            text = stringResource(
                resource = if (processing) {
                    MR.strings.extensionStoresScreen_addStore_processing
                } else {
                    MR.strings.action_add
                },
            ),
            enabled = !storeAlreadyExists && !processing,
            recommended = true,
            onClick = onCreate,
        ),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CouiDialogSectionLabel(
                text = stringResource(MR.strings.extensionStoresScreen_addStoreDeeplink_bodyText),
            )
            CouiDialogTextField(
                modifier = Modifier.fillMaxWidth(),
                state = state,
                label = "",
                readOnly = true,
                supportingText = when {
                    storeAlreadyExists -> stringResource(MR.strings.extensionStoresScreen_addStore_alreadyExists)
                    errorMessage != null -> errorMessage
                    else -> null
                },
                isError = errorMessage != null || storeAlreadyExists,
            )
        }
    }
}
