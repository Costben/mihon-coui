package eu.kanade.presentation.reader.appbars

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.ui.reader.setting.ReaderOrientation
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import io.github.suqi8.coui.kmp.basic.BottomFloatingNavigationBar
import io.github.suqi8.coui.kmp.basic.BottomFloatingNavigationBarDefaults
import io.github.suqi8.coui.kmp.basic.BottomFloatingNavigationBarItem
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.rememberGalleryDensity
import mihon.icons.custommaterialsymbols.CustomMaterialSymbols
import mihon.icons.custommaterialsymbols.rounded.CropOff
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Crop
import mihon.icons.materialsymbols.rounded.Settings
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun ReaderBottomBar(
    readingMode: ReadingMode,
    onClickReadingMode: () -> Unit,
    orientation: ReaderOrientation,
    onClickOrientation: () -> Unit,
    cropEnabled: Boolean,
    onClickCropBorder: () -> Unit,
    onClickSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = COUITheme.colorScheme
    val unselectedTint = colorScheme.labelPrimaryVariant
    val selectedTint = colorScheme.onSurface
    val activeTint = colorScheme.primary

    val readingModeLabel = stringResource(readingModeShortRes(readingMode))
    val orientationLabel = stringResource(MR.strings.rotation_type)
    val cropLabel = stringResource(MR.strings.pref_crop_borders)
    val settingsLabel = stringResource(MR.strings.action_settings)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {},
    ) {
        CompositionLocalProvider(
            LocalDensity provides rememberGalleryDensity(),
        ) {
            BottomFloatingNavigationBar {
                BottomFloatingNavigationBarItem(
                    selected = true,
                    onClick = onClickReadingMode,
                    label = readingModeLabel,
                ) { _, selectedAlpha, _ ->
                    Icon(
                        imageVector = readingMode.icon,
                        contentDescription = readingModeLabel,
                        modifier = Modifier.size(BottomFloatingNavigationBarDefaults.IconSize),
                        tint = lerp(unselectedTint, selectedTint, selectedAlpha),
                    )
                }

                BottomFloatingNavigationBarItem(
                    selected = false,
                    onClick = onClickOrientation,
                    label = orientationLabel,
                ) { _, selectedAlpha, _ ->
                    Icon(
                        imageVector = orientation.icon,
                        contentDescription = orientationLabel,
                        modifier = Modifier.size(BottomFloatingNavigationBarDefaults.IconSize),
                        tint = lerp(unselectedTint, selectedTint, selectedAlpha),
                    )
                }

                BottomFloatingNavigationBarItem(
                    selected = false,
                    onClick = onClickCropBorder,
                    label = cropLabel,
                ) { _, selectedAlpha, _ ->
                    val baseTint = if (cropEnabled) activeTint else unselectedTint
                    Icon(
                        imageVector = if (cropEnabled) {
                            MaterialSymbols.Rounded.Crop
                        } else {
                            CustomMaterialSymbols.Rounded.CropOff
                        },
                        contentDescription = cropLabel,
                        modifier = Modifier.size(BottomFloatingNavigationBarDefaults.IconSize),
                        tint = lerp(baseTint, selectedTint, selectedAlpha),
                    )
                }

                BottomFloatingNavigationBarItem(
                    selected = false,
                    onClick = onClickSettings,
                    label = settingsLabel,
                ) { _, selectedAlpha, _ ->
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Settings,
                        contentDescription = settingsLabel,
                        modifier = Modifier.size(BottomFloatingNavigationBarDefaults.IconSize),
                        tint = lerp(unselectedTint, selectedTint, selectedAlpha),
                    )
                }
            }
        }
    }
}

private fun readingModeShortRes(readingMode: ReadingMode): StringResource = when (readingMode) {
    ReadingMode.DEFAULT -> MR.strings.label_default
    ReadingMode.LEFT_TO_RIGHT,
    ReadingMode.RIGHT_TO_LEFT,
    ReadingMode.VERTICAL, -> MR.strings.pager_viewer
    ReadingMode.WEBTOON,
    ReadingMode.CONTINUOUS_VERTICAL, -> MR.strings.webtoon_viewer
}
