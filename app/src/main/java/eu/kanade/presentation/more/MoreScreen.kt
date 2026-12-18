package eu.kanade.presentation.more

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.more.DownloadQueueState
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.CardListPosition
import io.github.suqi8.coui.kmp.icon.COUIIcons
import io.github.suqi8.coui.kmp.icon.COUISemanticIconTint
import io.github.suqi8.coui.kmp.icon.dualtone.About
import io.github.suqi8.coui.kmp.icon.dualtone.Downloads
import io.github.suqi8.coui.kmp.icon.dualtone.SettingsGear
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import tachiyomi.core.common.Constants
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun MoreScreen(
    downloadQueueStateProvider: () -> DownloadQueueState,
    downloadedOnly: Boolean,
    onDownloadedOnlyChange: (Boolean) -> Unit,
    incognitoMode: Boolean,
    onIncognitoModeChange: (Boolean) -> Unit,
    onClickDownloadQueue: () -> Unit,
    onClickCategories: () -> Unit,
    onClickStats: () -> Unit,
    onClickDataAndStorage: () -> Unit,
    onClickSettings: () -> Unit,
    onClickSupport: () -> Unit,
    onClickAbout: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current
    val isDark = isSystemInDarkTheme()
    val blue = COUISemanticIconTint.Blue.resolve(isDark)
    val orange = COUISemanticIconTint.Orange.resolve(isDark)
    val yellow = COUISemanticIconTint.Yellow.resolve(isDark)
    val green = COUISemanticIconTint.Green.resolve(isDark)
    val red = COUISemanticIconTint.Red.resolve(isDark)
    val neutral = COUISemanticIconTint.Neutral.resolve(isDark)

    Scaffold { contentPadding ->
        ScrollbarLazyColumn(contentPadding = contentPadding) {
            item {
                LogoHeader(
                    iconPadding = PaddingValues(top = 28.dp, bottom = 20.dp),
                )
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    cornerRadius = CardDefaults.GroupCornerRadius,
                    weight = CardDefaults.GroupWeight,
                    insideMargin = PaddingValues(0.dp),
                ) {
                    SwitchPreference(
                        checked = downloadedOnly,
                        onCheckedChange = onDownloadedOnlyChange,
                        title = stringResource(MR.strings.label_downloaded_only),
                        summary = stringResource(MR.strings.downloaded_only_summary),
                        startAction = {
                            Icon(
                                imageVector = CouiMoreIcons.DownloadedOnly,
                                contentDescription = null,
                                tint = blue,
                                modifier = Modifier.size(24.dp),
                            )
                        },
                        cardListPosition = CardListPosition.Head,
                    )
                    SwitchPreference(
                        checked = incognitoMode,
                        onCheckedChange = onIncognitoModeChange,
                        title = stringResource(MR.strings.pref_incognito_mode),
                        summary = stringResource(MR.strings.pref_incognito_mode_summary),
                        startAction = {
                            Icon(
                                imageVector = CouiMoreIcons.Incognito,
                                contentDescription = null,
                                tint = blue,
                                modifier = Modifier.size(24.dp),
                            )
                        },
                        cardListPosition = CardListPosition.Tail,
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    cornerRadius = CardDefaults.GroupCornerRadius,
                    weight = CardDefaults.GroupWeight,
                    insideMargin = PaddingValues(0.dp),
                ) {
                    val downloadQueueState = downloadQueueStateProvider()
                    ArrowPreference(
                        title = stringResource(MR.strings.label_download_queue),
                        summary = when (downloadQueueState) {
                            DownloadQueueState.Stopped -> null
                            is DownloadQueueState.Paused -> {
                                val pending = downloadQueueState.pending
                                if (pending == 0) {
                                    stringResource(MR.strings.paused)
                                } else {
                                    "${stringResource(MR.strings.paused)} • ${
                                        pluralStringResource(
                                            MR.plurals.download_queue_summary,
                                            count = pending,
                                            pending,
                                        )
                                    }"
                                }
                            }
                            is DownloadQueueState.Downloading -> {
                                val pending = downloadQueueState.pending
                                pluralStringResource(MR.plurals.download_queue_summary, count = pending, pending)
                            }
                        },
                        startAction = {
                            Icon(
                                imageVector = COUIIcons.DualTone.Downloads,
                                contentDescription = null,
                                tint = green,
                                modifier = Modifier.size(24.dp),
                            )
                        },
                        cardListPosition = CardListPosition.Head,
                        onClick = onClickDownloadQueue,
                    )
                    ArrowPreference(
                        title = stringResource(MR.strings.categories),
                        startAction = {
                            Icon(
                                imageVector = CouiMoreIcons.Categories,
                                contentDescription = null,
                                tint = yellow,
                                modifier = Modifier.size(24.dp),
                            )
                        },
                        cardListPosition = CardListPosition.Middle,
                        onClick = onClickCategories,
                    )
                    ArrowPreference(
                        title = stringResource(MR.strings.label_stats),
                        startAction = {
                            Icon(
                                imageVector = CouiMoreIcons.Stats,
                                contentDescription = null,
                                tint = blue,
                                modifier = Modifier.size(24.dp),
                            )
                        },
                        cardListPosition = CardListPosition.Middle,
                        onClick = onClickStats,
                    )
                    ArrowPreference(
                        title = stringResource(MR.strings.label_data_storage),
                        startAction = {
                            Icon(
                                imageVector = CouiMoreIcons.Storage,
                                contentDescription = null,
                                tint = green,
                                modifier = Modifier.size(24.dp),
                            )
                        },
                        cardListPosition = CardListPosition.Tail,
                        onClick = onClickDataAndStorage,
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    cornerRadius = CardDefaults.GroupCornerRadius,
                    weight = CardDefaults.GroupWeight,
                    insideMargin = PaddingValues(0.dp),
                ) {
                    ArrowPreference(
                        title = stringResource(MR.strings.label_settings),
                        startAction = {
                            Icon(
                                imageVector = COUIIcons.DualTone.SettingsGear,
                                contentDescription = null,
                                tint = orange,
                                modifier = Modifier.size(24.dp),
                            )
                        },
                        cardListPosition = CardListPosition.Head,
                        onClick = onClickSettings,
                    )
                    ArrowPreference(
                        title = stringResource(MR.strings.label_support_us),
                        startAction = {
                            Icon(
                                imageVector = CouiMoreIcons.Support,
                                contentDescription = null,
                                tint = red,
                                modifier = Modifier.size(24.dp),
                            )
                        },
                        cardListPosition = CardListPosition.Middle,
                        onClick = onClickSupport,
                    )
                    ArrowPreference(
                        title = stringResource(MR.strings.pref_category_about),
                        startAction = {
                            Icon(
                                imageVector = COUIIcons.DualTone.About,
                                contentDescription = null,
                                tint = neutral,
                                modifier = Modifier.size(24.dp),
                            )
                        },
                        cardListPosition = CardListPosition.Middle,
                        onClick = onClickAbout,
                    )
                    ArrowPreference(
                        title = stringResource(MR.strings.label_help),
                        startAction = {
                            Icon(
                                imageVector = CouiMoreIcons.Help,
                                contentDescription = null,
                                tint = orange,
                                modifier = Modifier.size(24.dp),
                            )
                        },
                        cardListPosition = CardListPosition.Tail,
                        onClick = { uriHandler.openUri(Constants.URL_HELP) },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
