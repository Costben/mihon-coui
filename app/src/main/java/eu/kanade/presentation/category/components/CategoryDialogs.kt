package eu.kanade.presentation.category.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import eu.kanade.core.preference.asToggleableState
import eu.kanade.presentation.category.visualName
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.squircle.SquircleShape
import io.github.suqi8.coui.kmp.theme.COUITheme
import tachiyomi.core.common.preference.CheckboxState
import tachiyomi.domain.category.model.Category
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.CouiAlertDialog
import tachiyomi.presentation.core.components.material.CouiDialogTextField
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun CategoryCreateDialog(
    onDismissRequest: () -> Unit,
    onCreate: (String) -> Unit,
    categories: List<String>,
) {
    val nameState = rememberTextFieldState()
    val name = nameState.text.toString()

    val focusRequester = remember { FocusRequester() }
    val nameAlreadyExists = remember(name) { categories.contains(name) }

    CouiAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(MR.strings.action_add_category),
        dismissButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_cancel),
            onClick = onDismissRequest,
        ),
        confirmButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_add),
            enabled = name.isNotEmpty() && !nameAlreadyExists,
            recommended = true,
            onClick = {
                onCreate(name)
                onDismissRequest()
            },
        ),
    ) {
        val msgRes = if (name.isNotEmpty() && nameAlreadyExists) {
            MR.strings.error_category_exists
        } else {
            MR.strings.information_required_plain
        }
        CouiDialogTextField(
            modifier = Modifier.focusRequester(focusRequester),
            state = nameState,
            label = stringResource(MR.strings.name),
            supportingText = stringResource(msgRes),
            isError = name.isNotEmpty() && nameAlreadyExists,
            lineLimits = TextFieldLineLimits.SingleLine,
        )
    }

    LaunchedEffect(focusRequester) {
        focusRequester.requestFocus()
    }
}

@Composable
fun CategoryRenameDialog(
    onDismissRequest: () -> Unit,
    onRename: (String) -> Unit,
    categories: List<String>,
    category: String,
) {
    val nameState = rememberTextFieldState(category)
    val name = nameState.text.toString()
    val valueHasChanged = name != category

    val focusRequester = remember { FocusRequester() }
    val nameAlreadyExists = remember(name) { categories.contains(name) }

    CouiAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(MR.strings.action_rename_category),
        dismissButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_cancel),
            onClick = onDismissRequest,
        ),
        confirmButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_ok),
            enabled = valueHasChanged && name.isNotEmpty() && !nameAlreadyExists,
            recommended = true,
            onClick = {
                onRename(name)
                onDismissRequest()
            },
        ),
    ) {
        val msgRes = if (valueHasChanged && nameAlreadyExists) {
            MR.strings.error_category_exists
        } else {
            MR.strings.information_required_plain
        }
        CouiDialogTextField(
            modifier = Modifier.focusRequester(focusRequester),
            state = nameState,
            label = stringResource(MR.strings.name),
            supportingText = stringResource(msgRes),
            isError = valueHasChanged && nameAlreadyExists,
            lineLimits = TextFieldLineLimits.SingleLine,
        )
    }

    LaunchedEffect(focusRequester) {
        focusRequester.requestFocus()
    }
}

@Composable
fun CategoryDeleteDialog(
    onDismissRequest: () -> Unit,
    onDelete: () -> Unit,
    category: String,
) {
    CouiAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(MR.strings.delete_category),
        summary = stringResource(MR.strings.delete_category_confirmation, category),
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
fun ChangeCategoryDialog(
    initialSelection: List<CheckboxState<Category>>,
    onDismissRequest: () -> Unit,
    onEditCategories: () -> Unit,
    onConfirm: (List<Long>, List<Long>) -> Unit,
) {
    if (initialSelection.isEmpty()) {
        CouiAlertDialog(
            onDismissRequest = onDismissRequest,
            title = stringResource(MR.strings.action_move_category),
            summary = stringResource(MR.strings.information_empty_category_dialog),
            confirmButton = DialogButtonBarAction(
                text = stringResource(MR.strings.action_edit_categories),
                recommended = true,
                onClick = {
                    onDismissRequest()
                    onEditCategories()
                },
            ),
        )
        return
    }
    var selection by remember { mutableStateOf(initialSelection) }
    CouiAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(MR.strings.action_move_category),
        neutralButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_edit),
            onClick = {
                onDismissRequest()
                onEditCategories()
            },
        ),
        dismissButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_cancel),
            onClick = onDismissRequest,
        ),
        confirmButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_ok),
            recommended = true,
            onClick = {
                onDismissRequest()
                onConfirm(
                    selection
                        .filter { it is CheckboxState.State.Checked || it is CheckboxState.TriState.Include }
                        .map { it.value.id },
                    selection
                        .filter { it is CheckboxState.State.None || it is CheckboxState.TriState.None }
                        .map { it.value.id },
                )
            },
        ),
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 360.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            selection.forEach { checkbox ->
                val onChange: (CheckboxState<Category>) -> Unit = {
                    val index = selection.indexOf(it)
                    if (index != -1) {
                        val mutableList = selection.toMutableList()
                        mutableList[index] = it.next()
                        selection = mutableList.toList()
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(SquircleShape(14.dp))
                        .clickable { onChange(checkbox) }
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    when (checkbox) {
                        is CheckboxState.TriState -> {
                            TriStateCheckbox(
                                state = checkbox.asToggleableState(),
                                onClick = { onChange(checkbox) },
                            )
                        }
                        is CheckboxState.State -> {
                            Checkbox(
                                checked = checkbox.isChecked,
                                onCheckedChange = { onChange(checkbox) },
                            )
                        }
                    }

                    Text(
                        text = checkbox.value.visualName,
                        color = COUITheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = MaterialTheme.padding.medium),
                    )
                }
            }
        }
    }
}
