package tachiyomi.presentation.core.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp

/**
 * Extra bottom clearance reserved by the top-level floating COUI navigation bar so that
 * tab content scrolls smoothly behind the frosted capsule while remaining fully reachable.
 */
val LocalHomeBottomBarPadding = compositionLocalOf { 0.dp }
