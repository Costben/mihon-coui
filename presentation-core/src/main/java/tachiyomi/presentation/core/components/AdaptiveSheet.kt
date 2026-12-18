package tachiyomi.presentation.core.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.overlay.OverlayBottomSheet

@Composable
fun AdaptiveSheet(
    isTabletUi: Boolean,
    enableImplicitDismiss: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    enableWindowDim: Boolean = true,
    content: @Composable () -> Unit,
) {
    var show by remember { mutableStateOf(false) }
    var dismissed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { show = true }

    if (!enableImplicitDismiss) {
        BackHandler(enabled = show) {}
    }

    OverlayBottomSheet(
        show = show,
        enableWindowDim = enableWindowDim,
        allowDismiss = enableImplicitDismiss,
        dismissOnClickOutside = enableImplicitDismiss,
        draggable = true,
        insideMargin = DpSize(0.dp, 0.dp),
        outsideMargin = DpSize(0.dp, 0.dp),
        sheetMaxWidth = if (isTabletUi) 520.dp else 460.dp,
        showDragHandle = true,
        onDismissRequest = {
            if (enableImplicitDismiss) {
                show = false
            }
        },
        onDismissFinished = {
            if (!dismissed) {
                dismissed = true
                onDismissRequest()
            }
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
                .then(modifier),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}
