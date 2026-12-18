package eu.kanade.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import mihon.presentation.core.util.isTabletUi
import tachiyomi.presentation.core.components.AdaptiveSheet as AdaptiveSheetImpl

/**
 * Sheet powered by COUI 17 [io.github.suqi8.coui.kmp.overlay.OverlayBottomSheet], aligned to bottom
 * on phones and responsive grid width on tablets.
 */
@Composable
fun AdaptiveSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    enableImplicitDismiss: Boolean = true,
    enableWindowDim: Boolean = true,
    content: @Composable () -> Unit,
) {
    AdaptiveSheetImpl(
        isTabletUi = isTabletUi(),
        enableImplicitDismiss = enableImplicitDismiss,
        enableWindowDim = enableWindowDim,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        content()
    }
}
