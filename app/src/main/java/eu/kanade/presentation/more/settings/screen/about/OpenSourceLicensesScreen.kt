package eu.kanade.presentation.more.settings.screen.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import eu.kanade.presentation.components.AppBar
import eu.kanade.tachiyomi.R
import io.github.suqi8.coui.kmp.basic.Button
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.CircularProgressIndicator
import io.github.suqi8.coui.kmp.basic.SmallTitle
import io.github.suqi8.coui.kmp.basic.Text as CouiText
import io.github.suqi8.coui.kmp.basic.cardListPositionOf
import io.github.suqi8.coui.kmp.overlay.OverlayBottomSheet
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource

@Immutable
private data class LicenseEntry(
    val id: String,
    val name: String,
    val author: String?,
    val version: String?,
    val licenseBadge: String?,
    val description: String?,
    val licenseContent: String?,
    val website: String?,
)

private val CORE_UI_AND_UPSTREAM_ENTRIES = listOf(
    LicenseEntry(
        id = "core:coui17",
        name = "COUI 17 (Costben/coui17)",
        author = "Costben",
        version = "自维护前端 UI 库",
        licenseBadge = "Apache-2.0",
        description = "面向 ColorOS 17 设计语言的 Compose UI 组件库，提供超椭圆分组卡片、悬浮液态玻璃底栏、模糊顶栏与原生弹窗规范。",
        licenseContent = null,
        website = "https://github.com/Costben/coui17",
    ),
    LicenseEntry(
        id = "core:coui-kit",
        name = "COUI-Kit (ItosEO/COUI-Kit)",
        author = "ItosEO & COUI-Kit contributors",
        version = "组件与动效参考",
        licenseBadge = "MPL-2.0",
        description = "Jetpack Compose ColorOS 组件与视觉效果实现库，本前端库部分组件参考并移植自 COUI-Kit。",
        licenseContent = null,
        website = "https://github.com/ItosEO/COUI-Kit",
    ),
    LicenseEntry(
        id = "core:coui-upstream",
        name = "COUI (suqi8/coui)",
        author = "suqi8 & COUI contributors",
        version = "前端库上游",
        licenseBadge = "Apache-2.0",
        description = "Compose Multiplatform ColorOS UI 组件库上游项目（Fork 自 compose-miuix-ui/miuix）。",
        licenseContent = null,
        website = "https://github.com/suqi8/coui",
    ),
    LicenseEntry(
        id = "core:mihon-upstream",
        name = "Mihon (mihonapp/mihon)",
        author = "Mihon contributors",
        version = "应用核心上游",
        licenseBadge = "Apache-2.0",
        description = "开源免费的 Android 漫画阅读器上游项目。",
        licenseContent = null,
        website = "https://github.com/mihonapp/mihon",
    ),
)

@Composable
fun OpenSourceLicensesScreen() {
    val navigator = LocalNavigator.current
    val uriHandler = LocalUriHandler.current
    val libraries by produceLibraries(R.raw.aboutlibraries)
    var selectedEntry by remember { mutableStateOf<LicenseEntry?>(null) }

    val thirdPartyEntries = remember(libraries) {
        libraries?.libraries.orEmpty().map { lib ->
            val primaryLicense = lib.licenses.firstOrNull()
            val authors = lib.developers.mapNotNull { it.name }.joinToString(", ").takeIf { it.isNotBlank() }
                ?: lib.organization?.name?.takeIf { it.isNotBlank() }
            val badge = lib.licenses.mapNotNull { it.spdxId ?: it.name.takeIf(String::isNotBlank) }.joinToString(", ")
                .takeIf { it.isNotBlank() }
            LicenseEntry(
                id = lib.uniqueId,
                name = lib.name,
                author = authors,
                version = lib.artifactVersion?.takeIf { it.isNotBlank() },
                licenseBadge = badge,
                description = lib.description?.takeIf { it.isNotBlank() },
                licenseContent = primaryLicense?.licenseContent?.takeIf { it.isNotBlank() },
                website = lib.website?.takeIf { it.isNotBlank() } ?: lib.scm?.url?.takeIf { it.isNotBlank() },
            )
        }
    }

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.licenses),
                navigateUp = navigator::pop,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { contentPadding ->
        ScrollbarLazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
        ) {
            item(key = "core-title") {
                SmallTitle(
                    text = "核心前端与开源上游",
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "core-card") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    cornerRadius = CardDefaults.GroupCornerRadius,
                    weight = CardDefaults.GroupWeight,
                    insideMargin = PaddingValues(0.dp),
                ) {
                    CORE_UI_AND_UPSTREAM_ENTRIES.forEachIndexed { idx, entry ->
                        val summaryParts = listOfNotNull(entry.version, entry.author).joinToString(" · ")
                        ArrowPreference(
                            title = entry.name,
                            summary = summaryParts.takeIf { it.isNotBlank() },
                            statusText = entry.licenseBadge,
                            cardListPosition = cardListPositionOf(idx, CORE_UI_AND_UPSTREAM_ENTRIES.size),
                            onClick = { selectedEntry = entry },
                        )
                    }
                }
            }

            item(key = "deps-spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }

            item(key = "deps-title") {
                SmallTitle(
                    text = "第三方开源依赖",
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (libraries == null) {
                item(key = "deps-loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                item(key = "deps-card") {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        cornerRadius = CardDefaults.GroupCornerRadius,
                        weight = CardDefaults.GroupWeight,
                        insideMargin = PaddingValues(0.dp),
                    ) {
                        thirdPartyEntries.forEachIndexed { idx, entry ->
                            val summaryParts = listOfNotNull(entry.version, entry.author).joinToString(" · ")
                            ArrowPreference(
                                title = entry.name,
                                summary = summaryParts.takeIf { it.isNotBlank() },
                                statusText = entry.licenseBadge,
                                cardListPosition = cardListPositionOf(idx, thirdPartyEntries.size),
                                onClick = { selectedEntry = entry },
                            )
                        }
                    }
                }
            }

            item(key = "bottom-spacer") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    val activeEntry = selectedEntry
    OverlayBottomSheet(
        show = activeEntry != null,
        onDismissRequest = { selectedEntry = null },
        title = activeEntry?.name ?: "",
        subtitle = listOfNotNull(activeEntry?.version, activeEntry?.licenseBadge).joinToString(" · "),
    ) {
        if (activeEntry != null) {
            LicenseDetailSheetContent(
                entry = activeEntry,
                onOpenWebsite = { url -> uriHandler.openUri(url) },
            )
        }
    }
}

@Composable
private fun LicenseDetailSheetContent(
    entry: LicenseEntry,
    onOpenWebsite: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        entry.author?.let { author ->
            CouiText(
                text = "作者：$author",
                fontSize = 13.sp,
                color = COUITheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        if (!entry.description.isNullOrBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = CardDefaults.GroupCornerRadius,
                weight = CardDefaults.GroupWeight,
                insideMargin = PaddingValues(16.dp),
            ) {
                CouiText(
                    text = entry.description,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = COUITheme.colorScheme.onSurface,
                )
            }
        }

        if (!entry.licenseContent.isNullOrBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = CardDefaults.GroupCornerRadius,
                weight = CardDefaults.GroupWeight,
                insideMargin = PaddingValues(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CouiText(
                        text = entry.licenseBadge ?: "License",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = COUITheme.colorScheme.onSurface,
                    )
                    CouiText(
                        text = entry.licenseContent,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = COUITheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }

        entry.website?.let { url ->
            Button(
                onClick = { onOpenWebsite(url) },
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
                        text = "打开项目主页",
                        color = COUITheme.colorScheme.onPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}
