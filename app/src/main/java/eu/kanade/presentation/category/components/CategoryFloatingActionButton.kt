package eu.kanade.presentation.category.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.FloatingActionButtonDefaults
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Add
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.CouiFloatingOrb
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun CategoryFloatingActionButton(
    @Suppress("UNUSED_PARAMETER")
    lazyListState: LazyListState,
    onCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CouiFloatingOrb(
        onClick = onCreate,
        modifier = modifier,
    ) {
        Icon(
            imageVector = MaterialSymbols.Rounded.Add,
            contentDescription = stringResource(MR.strings.action_add),
            tint = FloatingActionButtonDefaults.ContentColor,
            modifier = Modifier.size(26.dp),
        )
    }
}
