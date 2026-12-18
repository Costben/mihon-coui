package eu.kanade.presentation.library

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.icerock.moko.resources.StringResource
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import tachiyomi.core.common.preference.CheckboxState
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.LabeledCheckbox
import tachiyomi.presentation.core.components.material.CouiAlertDialog
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun DeleteLibraryMangaDialog(
    containsLocalManga: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: (Boolean, Boolean) -> Unit,
) {
    var list by remember {
        mutableStateOf(
            buildList<CheckboxState.State<StringResource>> {
                add(CheckboxState.State.None(MR.strings.manga_from_library))
                if (!containsLocalManga) {
                    add(CheckboxState.State.None(MR.strings.downloaded_chapters))
                }
            },
        )
    }
    CouiAlertDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(MR.strings.action_remove),
        dismissButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_cancel),
            onClick = onDismissRequest,
        ),
        confirmButton = DialogButtonBarAction(
            text = stringResource(MR.strings.action_ok),
            enabled = list.any { it.isChecked },
            recommended = true,
            onClick = {
                onDismissRequest()
                onConfirm(
                    list[0].isChecked,
                    list.getOrElse(1) { CheckboxState.State.None(0) }.isChecked,
                )
            },
        ),
    ) {
        Column {
            list.forEach { state ->
                LabeledCheckbox(
                    label = stringResource(state.value),
                    checked = state.isChecked,
                    onCheckedChange = {
                        val index = list.indexOf(state)
                        if (index != -1) {
                            val mutableList = list.toMutableList()
                            mutableList[index] = state.next() as CheckboxState.State<StringResource>
                            list = mutableList.toList()
                        }
                    },
                )
            }
        }
    }
}
