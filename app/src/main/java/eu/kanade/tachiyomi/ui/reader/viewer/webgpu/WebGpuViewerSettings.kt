package eu.kanade.tachiyomi.ui.reader.viewer.webgpu

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.theme.COUITheme
import tachiyomi.presentation.core.components.CouiSheetGroupCard
import tachiyomi.presentation.core.components.CouiSheetInsetDivider
import tachiyomi.presentation.core.components.material.CouiAlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ca.mpreg.webgpuviewer.renderer.ImageFilterWgsl
import ca.mpreg.webgpuviewer.renderer.Sampler
import dev.icerock.moko.resources.StringResource
import eu.kanade.domain.manga.model.readerOrientation
import eu.kanade.domain.manga.model.readingMode
import eu.kanade.presentation.reader.settings.ReaderSheetDropdownRow
import eu.kanade.presentation.reader.settings.TapZonesItems
import eu.kanade.tachiyomi.ui.reader.setting.ReaderOrientation
import eu.kanade.tachiyomi.ui.reader.setting.ReaderPreferences
import eu.kanade.tachiyomi.ui.reader.setting.ReaderSettingsViewModel
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
import eu.kanade.tachiyomi.util.system.launchOrToast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import logcat.LogPriority
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Add
import mihon.icons.materialsymbols.rounded.Delete
import mihon.icons.materialsymbols.rounded.DragHandle
import mihon.icons.materialsymbols.rounded.KeyboardArrowDown
import mihon.icons.materialsymbols.rounded.KeyboardArrowUp
import mihon.icons.materialsymbols.rounded.Refresh
import sh.calvin.reorderable.ReorderableColumn
import tachiyomi.core.common.preference.Preference
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.BaseSliderItem
import tachiyomi.presentation.core.components.CheckboxItem
import tachiyomi.presentation.core.components.HeadingItem
import tachiyomi.presentation.core.components.SettingsItemsPaddings
import tachiyomi.presentation.core.components.SliderItem
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import java.text.NumberFormat
import kotlin.math.roundToInt

@Composable
internal fun WebGpuViewerSettings(viewModel: ReaderSettingsViewModel) {
    HeadingItem(MR.strings.pref_category_for_this_series)
    val manga by viewModel.mangaFlow.collectAsState()

    val readingMode = remember(manga) { ReadingMode.fromPreference(manga?.readingMode?.toInt()) }
    val orientation = remember(manga) { ReaderOrientation.fromPreference(manga?.readerOrientation?.toInt()) }
    val readingModeOptions = ReadingMode.entries.map { stringResource(it.stringRes) to it }
    val orientationOptions = ReaderOrientation.entries.map { stringResource(it.stringRes) to it }

    val resolved by viewModel.readingMode.collectAsState()
    val isPaged = resolved.type is ReadingMode.ViewerType.Pager

    val dualPageView by viewModel.preferences.dualPageView.collectAsState()
    val windowSize = LocalWindowInfo.current.containerSize
    val isDual = isPaged && when (dualPageView) {
        ReaderPreferences.DualPageView.NEVER -> false
        ReaderPreferences.DualPageView.ALWAYS -> true
        ReaderPreferences.DualPageView.WIDE -> windowSize.width > windowSize.height
    }
    val isSingle = isPaged && !isDual

    CouiSheetGroupCard {
        ReaderSheetDropdownRow(
            title = stringResource(MR.strings.pref_category_reading_mode),
            options = readingModeOptions,
            selected = readingMode,
            groupKey = "webgpu_reading_mode",
            onSelect = viewModel::setReadingMode,
        )
        CouiSheetInsetDivider()
        ReaderSheetDropdownRow(
            title = stringResource(MR.strings.rotation_type),
            options = orientationOptions,
            selected = orientation,
            groupKey = "webgpu_orientation",
            onSelect = viewModel::setOrientation,
        )
        if (isPaged) {
            CouiSheetInsetDivider()
            val dualPageOptions = ReaderPreferences.DualPageView.entries.map { stringResource(it.titleRes) to it }
            ReaderSheetDropdownRow(
                title = stringResource(MR.strings.pref_dual_page_view),
                options = dualPageOptions,
                selected = dualPageView,
                groupKey = "webgpu_dual_page",
                onSelect = viewModel.preferences.dualPageView::set,
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    if (!isPaged) {
        val numberFormat = remember { NumberFormat.getPercentInstance() }
        val continuousMinWidth by viewModel.preferences.continuousMinWidth.collectAsState()
        CouiSheetGroupCard {
            SliderItem(
                value = continuousMinWidth,
                valueRange = ReaderPreferences.let { 1..100 },
                label = stringResource(MR.strings.pref_continuous_minwidth),
                valueString = numberFormat.format(continuousMinWidth / 100f),
                onChange = {
                    viewModel.preferences.continuousMinWidth.set(it)
                },
                pillColor = COUITheme.colorScheme.surfaceContainerHigh,
            )

            if (resolved == ReadingMode.CONTINUOUS_VERTICAL) {
                val continuousGap by viewModel.preferences.continuousGap.collectAsState()
                CouiSheetInsetDivider()
                SliderItem(
                    value = continuousGap,
                    valueRange = ReaderPreferences.let { 1..100 },
                    label = stringResource(MR.strings.pref_continuous_gap),
                    valueString = numberFormat.format(continuousGap / 100f),
                    onChange = {
                        viewModel.preferences.continuousGap.set(it)
                    },
                    pillColor = COUITheme.colorScheme.surfaceContainerHigh,
                )
            }

            CouiSheetInsetDivider()
            CheckboxItem(
                label = stringResource(MR.strings.pref_webtoon_disable_zoom_out),
                pref = viewModel.preferences.webtoonDisableZoomOut,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
    }

    val navigationModePager by viewModel.preferences.navigationModePager.collectAsState()
    val pagerNavInverted by viewModel.preferences.pagerNavInverted.collectAsState()
    CouiSheetGroupCard {
        TapZonesItems(
            selected = navigationModePager,
            onSelect = viewModel.preferences.navigationModePager::set,
            invertMode = pagerNavInverted,
            onSelectInvertMode = viewModel.preferences.pagerNavInverted::set,
        )

        if (isSingle) {
            val imageScaleType by viewModel.preferences.imageScaleType.collectAsState()
            val scaleOptions = ReaderPreferences.ImageScaleTypeWebGpuViewer.map { res ->
                stringResource(res) to (ReaderPreferences.ImageScaleType.indexOf(res) + 1)
            }
            val zoomStart by viewModel.preferences.zoomStart.collectAsState()
            val zoomOptions = ReaderPreferences.ZoomStart.mapIndexed { index, res -> stringResource(res) to (index + 1) }

            CouiSheetInsetDivider()
            ReaderSheetDropdownRow(
                title = stringResource(MR.strings.pref_image_scale_type),
                options = scaleOptions,
                selected = imageScaleType,
                groupKey = "webgpu_scale_type",
                onSelect = viewModel.preferences.imageScaleType::set,
            )
            CouiSheetInsetDivider()
            ReaderSheetDropdownRow(
                title = stringResource(MR.strings.pref_zoom_start),
                options = zoomOptions,
                selected = zoomStart,
                groupKey = "webgpu_zoom_start",
                onSelect = viewModel.preferences.zoomStart::set,
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    CouiSheetGroupCard {
        var hasRow = false
        if (!isPaged || isSingle) {
            hasRow = true
            CheckboxItem(
                label = stringResource(MR.strings.pref_crop_borders),
                pref = viewModel.preferences.cropBorders,
            )
        }

        if (isSingle) {
            val cropBorders by viewModel.preferences.cropBorders.collectAsState()
            if (cropBorders) {
                if (hasRow) CouiSheetInsetDivider()
                hasRow = true
                CheckboxItem(
                    label = stringResource(MR.strings.pref_crop_instead_of_zoom),
                    pref = viewModel.preferences.cropInsteadOfZoom,
                )
            }

            if (hasRow) CouiSheetInsetDivider()
            hasRow = true
            CheckboxItem(
                label = stringResource(MR.strings.pref_landscape_zoom),
                pref = viewModel.preferences.landscapeZoom,
            )

            CouiSheetInsetDivider()
            CheckboxItem(
                label = stringResource(MR.strings.pref_navigate_pan),
                pref = viewModel.preferences.navigateToPan,
            )
        }

        if (hasRow) CouiSheetInsetDivider()
        CheckboxItem(
            label = stringResource(MR.strings.pref_disable_double_tap_gestures),
            pref = viewModel.preferences.disableDoubleTapGestures,
        )

        if (isSingle) {
            val cutoutMode by viewModel.preferences.cutoutMode.collectAsState()
            val cutoutOptions = ReaderPreferences.CutoutMode.entries.map { stringResource(it.titleRes) to it }
            val transitionAnimation by viewModel.preferences.transitionAnimation.collectAsState()
            val transitionOptions = ReaderPreferences.TransitionAnimation.entries.map {
                stringResource(it.titleRes) to it
            }

            CouiSheetInsetDivider()
            ReaderSheetDropdownRow(
                title = stringResource(MR.strings.pref_cutout_mode),
                options = cutoutOptions,
                selected = cutoutMode,
                groupKey = "webgpu_cutout_single",
                onSelect = viewModel.preferences.cutoutMode::set,
            )
            CouiSheetInsetDivider()
            ReaderSheetDropdownRow(
                title = stringResource(MR.strings.pref_transition_animation),
                options = transitionOptions,
                selected = transitionAnimation,
                groupKey = "webgpu_transition_single",
                onSelect = viewModel.preferences.transitionAnimation::set,
            )
        }

        if (isDual) {
            val cutoutMode by viewModel.preferences.cutoutModeDual.collectAsState()
            val cutoutOptions = ReaderPreferences.CutoutMode.entries.map { stringResource(it.titleRes) to it }
            val transitionAnimation by viewModel.preferences.transitionAnimationDual.collectAsState()
            val dualTransitions = (
                ReaderPreferences.TransitionAnimation.entries - ReaderPreferences.TransitionAnimation.FLIP_LEFT -
                    ReaderPreferences.TransitionAnimation.FLIP_RIGHT
                ).map { stringResource(it.titleRes) to it }

            CouiSheetInsetDivider()
            ReaderSheetDropdownRow(
                title = stringResource(MR.strings.pref_cutout_mode_dual),
                options = cutoutOptions,
                selected = cutoutMode,
                groupKey = "webgpu_cutout_dual",
                onSelect = viewModel.preferences.cutoutModeDual::set,
            )
            CouiSheetInsetDivider()
            ReaderSheetDropdownRow(
                title = stringResource(MR.strings.pref_transition_animation_dual),
                options = dualTransitions,
                selected = transitionAnimation,
                groupKey = "webgpu_transition_dual",
                onSelect = viewModel.preferences.transitionAnimationDual::set,
            )
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    val context = LocalContext.current
    LaunchedEffect(Unit) {
        WebGpuShaders.prune(
            context,
            listOf(
                viewModel.preferences.imageFilters,
                viewModel.preferences.tileFilters,
                viewModel.preferences.upscaler,
                viewModel.preferences.downscaler,
            ),
        )
    }

    val fastRenderingOnly by viewModel.preferences.fastRenderingOnly.collectAsState()
    CouiSheetGroupCard {
        CheckboxItem(
            label = stringResource(MR.strings.pref_fast_rendering_only),
            pref = viewModel.preferences.fastRenderingOnly,
        )
        if (!fastRenderingOnly) {
            CouiSheetInsetDivider()
            CheckboxItem(
                label = stringResource(MR.strings.pref_hold_until_final),
                pref = viewModel.preferences.holdUntilFinal,
            )
        }
    }
    if (!fastRenderingOnly) {
        ShaderList(MR.strings.pref_image_filters, viewModel.preferences.imageFilters)
        ShaderList(MR.strings.pref_tile_filters, viewModel.preferences.tileFilters)
        SamplerItem(MR.strings.pref_upscaler, Sampler.CATMULL_ROM_FILE, viewModel.preferences.upscaler)
        SamplerItem(MR.strings.pref_downscaler, Sampler.BOX_FILE, viewModel.preferences.downscaler)
    }
}

/** Imports into [pref] - see [WebGpuShaders.import]. Shows its own errors. */
@Composable
private fun rememberShaderPicker(pref: Preference<List<WebGpuShader>>, sampler: Boolean): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }

    val pickShader = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                WebGpuShaders.import(context, uri, pref, sampler)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logcat(LogPriority.WARN, e)
                error = e.message ?: e.toString()
            }
        }
    }

    error?.let { message ->
        CouiAlertDialog(
            onDismissRequest = { error = null },
            title = stringResource(MR.strings.image_filter_invalid),
            confirmButton = DialogButtonBarAction(
                text = stringResource(MR.strings.action_ok),
                recommended = true,
                onClick = { error = null },
            ),
        ) {
            SelectionContainer(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = message,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }

    return { pickShader.launchOrToast(context, arrayOf("*/*")) }
}

@Composable
private fun SamplerItem(labelRes: StringResource, defaultName: String, pref: Preference<List<WebGpuShader>>) {
    val context = LocalContext.current
    val shader = pref.collectAsState().value.firstOrNull()
    val pick = rememberShaderPicker(pref, sampler = true)
    val params by produceState(emptyList<ImageFilterWgsl.Param>(), shader?.file) {
        value = shader?.let { WebGpuShaders.params(context, it, sampler = true) }.orEmpty()
    }
    var expanded by rememberSaveable(shader?.file) { mutableStateOf(false) }

    HeadingItem(labelRes)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = SettingsItemsPaddings.Horizontal, end = MaterialTheme.padding.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = shader?.name ?: defaultName,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        TextButton(onClick = pick) {
            Text(stringResource(MR.strings.action_choose_shader))
        }
        if (params.isNotEmpty()) {
            IconButton(onClick = { expanded = !expanded }) {
                Icon(
                    imageVector = if (expanded) {
                        MaterialSymbols.Rounded.KeyboardArrowUp
                    } else {
                        MaterialSymbols.Rounded.KeyboardArrowDown
                    },
                    contentDescription = stringResource(MR.strings.shader_parameters),
                )
            }
        }
        shader?.let {
            IconButton(onClick = { WebGpuShaders.remove(context, pref, it) }) {
                Icon(
                    imageVector = MaterialSymbols.Rounded.Delete,
                    contentDescription = stringResource(MR.strings.action_remove),
                )
            }
        }
    }
    if (shader != null && expanded) ShaderParams(pref, shader, params)
}

@Composable
private fun ShaderList(labelRes: StringResource, pref: Preference<List<WebGpuShader>>) {
    val context = LocalContext.current
    val filters by pref.collectAsState()
    val pick = rememberShaderPicker(pref, sampler = false)

    HeadingItem(labelRes)
    ReorderableColumn(
        list = filters,
        onSettle = { from, to ->
            // The indices are into the list as drawn, which the preference may have moved past.
            val moved = filters.toMutableList().apply { add(to, removeAt(from)) }
            val current = pref.get()
            val files = current.mapTo(HashSet()) { it.file }
            val kept = moved.filter { it.file in files }
            val keptFiles = kept.mapTo(HashSet()) { it.file }
            pref.set(kept + current.filter { it.file !in keptFiles })
        },
    ) { _, shader, _ ->
        key(shader.file) {
            val params by produceState(emptyList<ImageFilterWgsl.Param>(), shader.file) {
                value = WebGpuShaders.params(context, shader)
            }
            var expanded by rememberSaveable { mutableStateOf(false) }
            ReorderableItem {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = SettingsItemsPaddings.Horizontal, end = MaterialTheme.padding.small),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.DragHandle,
                            contentDescription = null,
                            modifier = Modifier.draggableHandle(),
                        )
                        Text(
                            text = shader.name,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = MaterialTheme.padding.medium),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (params.isNotEmpty()) {
                            IconButton(onClick = { expanded = !expanded }) {
                                Icon(
                                    imageVector = if (expanded) {
                                        MaterialSymbols.Rounded.KeyboardArrowUp
                                    } else {
                                        MaterialSymbols.Rounded.KeyboardArrowDown
                                    },
                                    contentDescription = stringResource(MR.strings.shader_parameters),
                                )
                            }
                        }
                        IconButton(
                            onClick = { WebGpuShaders.remove(context, pref, shader) },
                        ) {
                            Icon(
                                imageVector = MaterialSymbols.Rounded.Delete,
                                contentDescription = stringResource(MR.strings.action_delete),
                            )
                        }
                    }
                    if (expanded) ShaderParams(pref, shader, params)
                }
            }
        }
    }
    TextButton(
        onClick = pick,
        modifier = Modifier.padding(horizontal = SettingsItemsPaddings.Horizontal - MaterialTheme.padding.small),
    ) {
        Icon(imageVector = MaterialSymbols.Rounded.Add, contentDescription = null)
        Text(
            text = stringResource(MR.strings.action_add_shader),
            modifier = Modifier.padding(start = MaterialTheme.padding.small),
        )
    }
}

private const val SLIDER_POSITIONS = 100

@Composable
private fun ShaderParams(
    pref: Preference<List<WebGpuShader>>,
    shader: WebGpuShader,
    params: List<ImageFilterWgsl.Param>,
) {
    val format = remember { NumberFormat.getNumberInstance().apply { maximumFractionDigits = 3 } }
    params.forEach { param ->
        key(param.name) {
            val value = shader.values[param.name] ?: param.default
            val integer = param.type != ImageFilterWgsl.ParamType.Float

            // The default is stored as no value, so a later default in the file takes over.
            fun set(new: Float?) = WebGpuShaders.setValue(pref, shader, param.name, new?.takeIf { it != param.default })

            val min = param.minimum
            val max = param.maximum
            val title = param.name
            val meta = if (min != null && max != null) {
                stringResource(
                    MR.strings.shader_param_range,
                    format.format(min),
                    format.format(max),
                    format.format(param.default),
                )
            } else {
                stringResource(MR.strings.shader_param_default, format.format(param.default))
            }
            val subtitle = listOf(param.description, meta).filter { it.isNotEmpty() }.joinToString("\n")

            Row(verticalAlignment = Alignment.CenterVertically) {
                val itemModifier = Modifier
                    .weight(1f)
                    .padding(start = SettingsItemsPaddings.Horizontal, top = SettingsItemsPaddings.Vertical)
                if (param.type == ImageFilterWgsl.ParamType.Bool) {
                    val checked = value != 0f
                    Row(
                        modifier = itemModifier.toggleable(
                            value = checked,
                            role = Role.Checkbox,
                            onValueChange = { set(if (it) 1f else 0f) },
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(text = title, style = MaterialTheme.typography.bodyMedium)
                            if (param.description.isNotEmpty()) {
                                Text(text = param.description, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Checkbox(checked = checked, onCheckedChange = null)
                    }
                } else if (param.type == ImageFilterWgsl.ParamType.Enum) {
                    val enumOptions = param.options.mapIndexed { i, option -> option to i }
                    ReaderSheetDropdownRow(
                        title = title,
                        options = enumOptions,
                        selected = value.roundToInt().coerceIn(0, (param.options.size - 1).coerceAtLeast(0)),
                        groupKey = "shader_enum_${param.name}",
                        onSelect = { set(it.toFloat()) },
                        modifier = Modifier.weight(1f),
                    )
                } else if (min != null && max != null && max > min) {
                    val span = max - min
                    val positions = if (integer && span <= SLIDER_POSITIONS) span.toInt() else SLIDER_POSITIONS
                    val position = ((value - min) / span * positions).roundToInt().coerceIn(0, positions)
                    BaseSliderItem(
                        value = position,
                        valueRange = 0..positions,
                        title = title,
                        subtitle = subtitle,
                        valueString = format.format(value),
                        onChange = {
                            val new = min + span * it / positions
                            set(if (integer) new.roundToInt().toFloat() else new)
                        },
                        titleStyle = MaterialTheme.typography.bodyMedium,
                        pillColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = itemModifier,
                    )
                } else {
                    var text by remember(value) { mutableStateOf(format.format(value)) }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { new ->
                            text = new
                            val parsed = runCatching { format.parse(new)?.toFloat() }.getOrNull()
                            if (parsed != null && parsed.isFinite()) {
                                set(if (integer) parsed.roundToInt().toFloat() else parsed)
                            }
                        },
                        label = { Text(title) },
                        supportingText = { Text(subtitle) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = itemModifier,
                    )
                }
                IconButton(
                    onClick = { set(null) },
                    enabled = param.name in shader.values,
                    modifier = Modifier.padding(end = MaterialTheme.padding.small),
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Refresh,
                        contentDescription = stringResource(MR.strings.action_reset),
                    )
                }
            }
        }
    }
}
