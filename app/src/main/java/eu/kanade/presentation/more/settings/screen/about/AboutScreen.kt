package eu.kanade.presentation.more.settings.screen.about

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import io.github.suqi8.coui.kmp.basic.Button
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.CircularProgressIndicator
import io.github.suqi8.coui.kmp.basic.Text as CouiText
import io.github.suqi8.coui.kmp.overlay.OverlayBottomSheet
import io.github.suqi8.coui.kmp.theme.COUITheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.more.LogoHeader
import eu.kanade.presentation.more.settings.widget.TextPreferenceWidget
import eu.kanade.presentation.util.rememberIs24HourSystem
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.util.lang.toDateTimestampString
import eu.kanade.tachiyomi.util.system.copyToClipboard
import eu.kanade.tachiyomi.util.system.isFossBuildType
import eu.kanade.tachiyomi.util.system.isNightlyBuildType
import eu.kanade.tachiyomi.util.system.toast
import eu.kanade.tachiyomi.util.system.updaterEnabled
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import logcat.LogPriority
import mihon.app.di.appGraph
import mihon.core.navigation.LocalBackButtonVisibility
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.NewUpdateRoute
import mihon.core.navigation.OpenSourceLicensesRoute
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Public
import mihon.icons.simpleicons.Discord
import mihon.icons.simpleicons.Facebook
import mihon.icons.simpleicons.Github
import mihon.icons.simpleicons.Reddit
import mihon.icons.simpleicons.SimpleIcons
import mihon.icons.simpleicons.X
import tachiyomi.core.common.Constants
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.release.interactor.GetApplicationRelease
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.LinkIcon
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import java.util.Locale
import kotlin.time.Instant

@Composable
fun AboutScreen() {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val backVisibility = LocalBackButtonVisibility.current
    val navigator = LocalNavigator.current
    var isCheckingUpdates by remember { mutableStateOf(false) }
    var showChangelogSheet by remember { mutableStateOf(false) }
    val crashLogUtil = remember { context.appGraph.crashLogUtil }
    val is24HourSystem = rememberIs24HourSystem()

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.pref_category_about),
                navigateUp = {
                    navigator.pop()
                    Unit
                }.takeIf { backVisibility },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        ScrollbarLazyColumn(
            contentPadding = contentPadding,
        ) {
            item {
                LogoHeader(
                    iconPadding = PaddingValues(vertical = 56.dp),
                )
            }

            item {
                TextPreferenceWidget(
                    title = stringResource(MR.strings.version),
                    // Keyed on the system 12/24h setting, which can change while the app is backgrounded.
                    // Date/time prefs only change in Appearance, which recreates this screen on return.
                    subtitle = remember(is24HourSystem) {
                        getVersionName(buildTime = getFormattedBuildTime(context))
                    },
                    onPreferenceClick = {
                        val deviceInfo = crashLogUtil.getDebugInfo()
                        context.copyToClipboard("Debug information", deviceInfo)
                    },
                )
            }

            if (updaterEnabled) {
                item {
                    TextPreferenceWidget(
                        title = stringResource(MR.strings.check_for_updates),
                        widget = {
                            AnimatedVisibility(visible = isCheckingUpdates) {
                                CircularProgressIndicator(
                                    size = 24.dp,
                                )
                            }
                        },
                        onPreferenceClick = {
                            if (!isCheckingUpdates) {
                                scope.launch {
                                    isCheckingUpdates = true

                                    checkVersion(
                                        context = context,
                                        onAvailableUpdate = { result ->
                                            val updateRoute = NewUpdateRoute(
                                                versionName = result.release.version,
                                                changelogInfo = result.release.info,
                                                releaseLink = result.release.releaseLink,
                                                downloadLink = result.release.downloadLink,
                                            )
                                            navigator.push(updateRoute)
                                        },
                                        onFinish = {
                                            isCheckingUpdates = false
                                        },
                                    )
                                }
                            }
                        },
                    )
                }
            }

            item {
                TextPreferenceWidget(
                    title = stringResource(MR.strings.whats_new),
                    subtitle = "Mihon COUI 17 · ${getVersionName(buildTime = null)}",
                    onPreferenceClick = { showChangelogSheet = true },
                )
            }

            item {
                TextPreferenceWidget(
                    title = stringResource(MR.strings.licenses),
                    onPreferenceClick = { navigator.push(OpenSourceLicensesRoute) },
                )
            }

            item {
                TextPreferenceWidget(
                    title = stringResource(MR.strings.privacy_policy),
                    onPreferenceClick = { uriHandler.openUri("https://mihon.app/privacy/") },
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    LinkIcon(
                        label = stringResource(MR.strings.website),
                        icon = MaterialSymbols.Rounded.Public,
                        url = "https://mihon.app",
                    )
                    LinkIcon(
                        label = "Discord",
                        icon = SimpleIcons.Discord,
                        url = Constants.URL_DISCORD,
                    )
                    LinkIcon(
                        label = "X",
                        icon = SimpleIcons.X,
                        url = "https://x.com/mihonapp",
                    )
                    LinkIcon(
                        label = "Facebook",
                        icon = SimpleIcons.Facebook,
                        url = "https://facebook.com/mihonapp",
                    )
                    LinkIcon(
                        label = "Reddit",
                        icon = SimpleIcons.Reddit,
                        url = "https://www.reddit.com/r/mihonapp",
                    )
                    LinkIcon(
                        label = "GitHub",
                        icon = SimpleIcons.Github,
                        url = "https://github.com/Costben/mihon-coui",
                    )
                }
            }
        }
    }

    OverlayBottomSheet(
        show = showChangelogSheet,
        onDismissRequest = { showChangelogSheet = false },
        title = stringResource(MR.strings.whats_new),
        subtitle = "Mihon COUI 17 · ${getVersionName(buildTime = null)}",
    ) {
        CouiChangelogSheetContent(
            versionLabel = getVersionName(buildTime = getFormattedBuildTime(context)),
            onOpenCouiRepo = { uriHandler.openUri("https://github.com/Costben/coui17") },
        )
    }
}

private data class CouiChangelogSection(
    val title: String,
    val items: List<String>,
)

@Composable
private fun CouiChangelogSheetContent(
    versionLabel: String,
    onOpenCouiRepo: () -> Unit,
) {
    val sections = remember {
        listOf(
            CouiChangelogSection(
                title = "ColorOS 17 全链路 UI 迁移",
                items = listOf(
                    "接入 COUI 17 悬浮液态玻璃底栏、多选悬浮工具栏、24dp 超椭圆分组卡片与 0.33dp 内嵌分割线。",
                    "将弹窗、底部面板与右上角菜单统一迁移至 OverlayDialog / OverlayBottomSheet / OverlayListPopup。",
                    "「更多」页面图标升级为 COUI 17 双色面性分级透明风格，搭配语义色板与 COUI 悬浮球按钮。",
                ),
            ),
            CouiChangelogSection(
                title = "漫画详情页与交互细节",
                items = listOf(
                    "重做主次分离胶囊坞（「在书架中」高亮胶囊 +「即将更新 / 进度记录 / WebView」三联操作卡片）。",
                    "集成「一镜到底」封面展开动画与 320ms ColorOS 17 预测性返回手势（平滑回退圆角渐变）。",
                    "顶部下拉刷新反馈微胶囊抬升至悬浮底栏上方，避免遮挡导航操作。",
                ),
            ),
            CouiChangelogSection(
                title = "前端库与上游基线",
                items = listOf(
                    "前端 UI 库：Costben/coui17（基于 suqi8/coui 并借鉴 ItosEO/COUI-Kit）。",
                    "应用核心基线：Mihon v${BuildConfig.VERSION_NAME}。",
                ),
            ),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CouiText(
                text = "当前版本：$versionLabel",
                fontSize = 13.sp,
                color = COUITheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            sections.forEach { section ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = CardDefaults.GroupCornerRadius,
                    weight = CardDefaults.GroupWeight,
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CouiText(
                            text = section.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = COUITheme.colorScheme.onSurface,
                        )
                        section.items.forEach { line ->
                            CouiText(
                                text = "• $line",
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = COUITheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
            }
        }

        Button(
            onClick = onOpenCouiRepo,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                color = COUITheme.colorScheme.primary,
            ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                CouiText(
                    text = "查看 COUI 17 前端库 (Costben/coui17)",
                    color = COUITheme.colorScheme.onPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

/**
 * Checks version and shows a user prompt if an update is available.
 */
private suspend fun checkVersion(
    context: Context,
    onAvailableUpdate: (GetApplicationRelease.Result.NewUpdate) -> Unit,
    onFinish: () -> Unit,
) {
    val updateChecker = context.appGraph.updateChecker
    withContext(Dispatchers.Main) {
        try {
            when (val result = updateChecker.checkForUpdate(forceCheck = true)) {
                is GetApplicationRelease.Result.NewUpdate -> {
                    onAvailableUpdate(result)
                }
                is GetApplicationRelease.Result.NoNewUpdate -> {
                    context.toast(MR.strings.update_check_no_new_updates)
                }
                is GetApplicationRelease.Result.OsTooOld -> {
                    context.toast(MR.strings.update_check_eol)
                }
            }
        } catch (e: Exception) {
            context.toast(e.message)
            logcat(LogPriority.ERROR, e)
        } finally {
            onFinish()
        }
    }
}

fun getVersionName(buildTime: String?): String {
    return when {
        BuildConfig.DEBUG -> {
            "Debug ${BuildConfig.COMMIT_SHA}".let {
                if (buildTime != null) {
                    "$it ($buildTime)"
                } else {
                    it
                }
            }
        }
        isNightlyBuildType -> {
            "Nightly r${BuildConfig.COMMIT_COUNT}".let {
                if (buildTime != null) {
                    "$it (${BuildConfig.COMMIT_SHA}, $buildTime)"
                } else {
                    "$it (${BuildConfig.COMMIT_SHA})"
                }
            }
        }
        else -> {
            val channel = if (isFossBuildType) "FOSS" else "Stable"
            "$channel v${BuildConfig.VERSION_NAME}".let {
                if (buildTime != null) {
                    "$it ($buildTime)"
                } else {
                    it
                }
            }
        }
    }
}

internal fun getFormattedBuildTime(context: Context): String {
    return try {
        val uiPreferences = context.appGraph.uiPreferences
        Instant.parse(BuildConfig.BUILD_TIME)
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .toDateTimestampString(
                UiPreferences.dateTimeFormat(
                    uiPreferences.dateFormat.get(),
                    uiPreferences.timeFormat.get(),
                    Locale.getDefault(),
                    DateFormat.is24HourFormat(context),
                ),
            )
    } catch (_: Exception) {
        BuildConfig.BUILD_TIME
    }
}
