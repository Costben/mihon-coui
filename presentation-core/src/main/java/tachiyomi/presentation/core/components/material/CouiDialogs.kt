package tachiyomi.presentation.core.components.material

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.InputViewDefaults
import io.github.suqi8.coui.kmp.basic.TextField
import io.github.suqi8.coui.kmp.basic.TextFieldMode
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.layout.DialogDefaults
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
import io.github.suqi8.coui.kmp.squircle.SquircleShape
import io.github.suqi8.coui.kmp.squircle.squircleBackground
import io.github.suqi8.coui.kmp.theme.COUITheme

/**
 * Pure COUI 17 dialog wrapper backed by [OverlayDialog] + [DialogButtonBar], supporting ColorOS 17
 * frosted glass, spring enter/exit transitions, and capsule buttons for conditional dialog callers.
 */
@Composable
fun CouiAlertDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    summary: String? = null,
    confirmButton: DialogButtonBarAction? = null,
    dismissButton: DialogButtonBarAction? = null,
    neutralButton: DialogButtonBarAction? = null,
    dismissOnClickOutside: Boolean = true,
    dismissOnBackPress: Boolean = true,
    centered: Boolean = false,
    bodyHorizontalPadding: Boolean = true,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    var show by remember { mutableStateOf(false) }
    var dismissed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { show = true }

    if (!dismissOnBackPress) {
        BackHandler(enabled = show) {}
    }

    val insideWidth = DialogDefaults.insideMargin.width

    OverlayDialog(
        show = show,
        modifier = modifier,
        title = title,
        summary = summary,
        outsideMargin = DpSize(16.dp, 8.dp),
        largeScreen = if (centered) true else null,
        messageBottomPadding = if (content != null && summary != null) {
            DialogDefaults.MessageBottomPaddingWithCustomContent
        } else {
            null
        },
        onDismissRequest = {
            if (dismissOnClickOutside) {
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
        Column(modifier = Modifier.fillMaxWidth()) {
            if (content != null) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (bodyHorizontalPadding) insideWidth else 0.dp,
                            vertical = 4.dp,
                        ),
                    content = content,
                )
            }
            if (dismissButton != null || confirmButton != null || neutralButton != null) {
                DialogButtonBar(
                    negative = dismissButton,
                    positive = confirmButton,
                    neutral = neutralButton,
                    hasContentAbove = title != null || summary != null || content != null,
                )
            }
        }
    }
}

/**
 * Pure COUI 17 rectangular dialog input field with optional supporting/error caption.
 */
@Composable
fun CouiDialogTextField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    showClearButton: Boolean = !readOnly,
    showPasswordToggle: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    val hasTitle = label.isNotBlank()
    val placeholderHint = if (!isError && !supportingText.isNullOrBlank()) supportingText else ""
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .squircleBackground(
                    color = COUITheme.colorScheme.surfaceContainerHigh,
                    cornerRadius = InputViewDefaults.CornerRadius,
                    weight = CardDefaults.GroupWeight,
                )
                .padding(horizontal = InputViewDefaults.ContentPadding),
        ) {
            if (hasTitle) {
                Text(
                    text = label,
                    style = InputViewDefaults.titleTextStyle(),
                    color = if (enabled) COUITheme.colorScheme.onSurface else COUITheme.colorScheme.disabledOnSurface,
                    modifier = Modifier
                        .padding(top = InputViewDefaults.TitlePaddingTop, bottom = InputViewDefaults.TitlePaddingBottom)
                        .defaultMinSize(minHeight = InputViewDefaults.TitleMinHeight),
                )
            }
            TextField(
                state = state,
                modifier = modifier
                    .fillMaxWidth()
                    .padding(
                        top = if (hasTitle) 0.dp else InputViewDefaults.FieldPaddingVertical,
                        bottom = if (hasTitle) InputViewDefaults.FieldPaddingBottomWithTitle else InputViewDefaults.FieldPaddingVertical,
                    ),
                backgroundMode = TextFieldMode.None,
                insideMargin = DpSize(0.dp, 0.dp),
                label = placeholderHint,
                enabled = enabled,
                readOnly = readOnly,
                isError = isError,
                showClearButton = showClearButton,
                showPasswordToggle = showPasswordToggle,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = onKeyboardAction,
                lineLimits = lineLimits,
                trailingIcon = trailingIcon,
            )
        }
        if (isError && !supportingText.isNullOrBlank()) {
            Text(
                text = supportingText,
                fontSize = InputViewDefaults.ErrorFontSize,
                color = COUITheme.colorScheme.error,
                modifier = Modifier.padding(
                    top = InputViewDefaults.ErrorPaddingTop,
                    start = InputViewDefaults.ContentPadding,
                    end = InputViewDefaults.ContentPadding,
                ),
            )
        }
    }
}

/**
 * Selectable option row for COUI list/multi-select dialogs.
 */
@Composable
fun CouiDialogSelectionRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(SquircleShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        leading?.invoke()
        content()
    }
}

@Composable
fun CouiDialogSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = COUITheme.colorScheme.onSurfaceVariantSummary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = modifier,
    )
}
