package eu.kanade.presentation.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.model.AppTheme
import eu.kanade.presentation.theme.colorscheme.BaseColorScheme
import eu.kanade.presentation.theme.colorscheme.CatppuccinColorScheme
import eu.kanade.presentation.theme.colorscheme.GreenAppleColorScheme
import eu.kanade.presentation.theme.colorscheme.LavenderColorScheme
import eu.kanade.presentation.theme.colorscheme.MidnightDuskColorScheme
import eu.kanade.presentation.theme.colorscheme.MonetColorScheme
import eu.kanade.presentation.theme.colorscheme.MonochromeColorScheme
import eu.kanade.presentation.theme.colorscheme.NordColorScheme
import eu.kanade.presentation.theme.colorscheme.StrawberryColorScheme
import eu.kanade.presentation.theme.colorscheme.TachiyomiColorScheme
import eu.kanade.presentation.theme.colorscheme.TakoColorScheme
import eu.kanade.presentation.theme.colorscheme.TealTurqoiseColorScheme
import eu.kanade.presentation.theme.colorscheme.TidalWaveColorScheme
import eu.kanade.presentation.theme.colorscheme.TokyoNightColorScheme
import eu.kanade.presentation.theme.colorscheme.YinYangColorScheme
import eu.kanade.presentation.theme.colorscheme.YotsubaColorScheme
import io.github.suqi8.coui.kmp.blur.LocalBlurEnabled
import io.github.suqi8.coui.kmp.squircle.LocalSquircleEnabled
import io.github.suqi8.coui.kmp.squircle.SquircleShape
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.ColorSchemeMode
import io.github.suqi8.coui.kmp.theme.Colors
import io.github.suqi8.coui.kmp.theme.ThemeColorSpec
import io.github.suqi8.coui.kmp.theme.ThemeController
import io.github.suqi8.coui.kmp.theme.ThemePaletteStyle
import mihon.app.di.appGraph

@Composable
fun TachiyomiTheme(
    appTheme: AppTheme? = null,
    amoled: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val uiPreferences = remember { context.appGraph.uiPreferences }
    BaseTachiyomiTheme(
        appTheme = appTheme ?: uiPreferences.appTheme.get(),
        isAmoled = amoled ?: uiPreferences.themeDarkAmoled.get(),
        content = content,
    )
}

@Composable
fun TachiyomiPreviewTheme(
    appTheme: AppTheme = AppTheme.DEFAULT,
    isAmoled: Boolean = false,
    content: @Composable () -> Unit,
) = BaseTachiyomiTheme(appTheme, isAmoled, content)

@Composable
private fun BaseTachiyomiTheme(
    appTheme: AppTheme,
    isAmoled: Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val baseColorScheme = remember(appTheme, isDark, isAmoled) {
        getThemeColorScheme(
            context = context,
            appTheme = appTheme,
            isDark = isDark,
            isAmoled = isAmoled,
        )
    }
    val systemMonetSeed = if (appTheme == AppTheme.MONET && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        colorResource(id = android.R.color.system_accent1_500)
    } else {
        null
    }
    val controller = remember(appTheme, isDark, baseColorScheme.primary, systemMonetSeed) {
        when (appTheme) {
            AppTheme.DEFAULT -> ThemeController(
                colorSchemeMode = if (isDark) ColorSchemeMode.Dark else ColorSchemeMode.Light,
                isDark = isDark,
            )
            AppTheme.MONET -> ThemeController(
                colorSchemeMode = if (isDark) ColorSchemeMode.MonetDark else ColorSchemeMode.MonetLight,
                keyColor = systemMonetSeed ?: baseColorScheme.primary,
                paletteStyle = ThemePaletteStyle.TonalSpot,
                colorSpec = ThemeColorSpec.Spec2025,
                isDark = isDark,
            )
            AppTheme.MONOCHROME -> ThemeController(
                colorSchemeMode = if (isDark) ColorSchemeMode.MonetDark else ColorSchemeMode.MonetLight,
                keyColor = baseColorScheme.primary,
                paletteStyle = ThemePaletteStyle.Monochrome,
                colorSpec = ThemeColorSpec.Spec2021,
                isDark = isDark,
            )
            else -> ThemeController(
                colorSchemeMode = if (isDark) ColorSchemeMode.MonetDark else ColorSchemeMode.MonetLight,
                keyColor = baseColorScheme.primary,
                paletteStyle = ThemePaletteStyle.TonalSpot,
                colorSpec = ThemeColorSpec.Spec2025,
                isDark = isDark,
            )
        }
    }

    val useBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    COUITheme(controller = controller) {
        val rawCouiColors = COUITheme.colorScheme
        val resolvedCouiColors = when {
            isDark && isAmoled -> rawCouiColors.copy(
                background = Color(0xFF1E1E1E),
                surface = Color.Black,
                surfaceVariant = Color(0x1AFFFFFF),
                surfaceContainer = Color(0x1AFFFFFF),
                surfaceContainerHigh = Color(0x33FFFFFF),
                surfaceContainerHighest = Color(0xFF1E1E1E),
                bar = Color(0xFF1E1E1E),
            )
            isDark -> rawCouiColors.copy(
                // ColorOS 17 soft-grey dark hierarchy matching Cobo COUI / BiliCO / c001apk-coui
                background = Color(0xFF303030),
                surface = Color(0xFF303030),
                surfaceVariant = Color(0xFF454545),
                surfaceContainer = Color(0xFF454545),
                surfaceContainerHigh = Color(0xFF595959),
                surfaceContainerHighest = Color(0xFF454545),
                bar = Color(0xFF303030),
            )
            else -> rawCouiColors.copy(
                // ColorOS 17 light hierarchy: #F0F1F2 canvas behind pure-white cards
                background = Color.White,
                surface = Color(0xFFF0F1F2),
                surfaceVariant = Color.White,
                surfaceContainer = Color.White,
                surfaceContainerHigh = Color(0xFFE6E6E6),
                surfaceContainerHighest = Color.White,
                bar = Color(0xFFFAFAFA),
            )
        }
        val bridgedM3Scheme = remember(baseColorScheme, resolvedCouiColors, isDark) {
            bridgeCouiToMaterialColorScheme(
                base = baseColorScheme,
                coui = resolvedCouiColors,
            )
        }

        CompositionLocalProvider(
            LocalBlurEnabled provides useBlur,
            LocalSquircleEnabled provides true,
        ) {
            COUITheme(colors = resolvedCouiColors) {
                val couiIndication = LocalIndication.current
                MaterialExpressiveTheme(
                    colorScheme = bridgedM3Scheme,
                    shapes = CouiShapes,
                ) {
                    // MaterialExpressiveTheme resets LocalIndication to Material ripple, which
                    // drops COUI press-tint overlays and ignores HoldDownInteraction.HoldDown.
                    CompositionLocalProvider(LocalIndication provides couiIndication) {
                        content()
                    }
                }
            }
        }
    }
}

private val CouiShapes = Shapes(
    extraSmall = SquircleShape(8.dp),
    small = SquircleShape(12.dp),
    medium = SquircleShape(16.dp),
    large = SquircleShape(20.dp),
    extraLarge = SquircleShape(28.dp),
)

private fun bridgeCouiToMaterialColorScheme(
    base: ColorScheme,
    coui: Colors,
): ColorScheme = base.copy(
    primary = coui.primary,
    onPrimary = coui.onPrimary,
    primaryContainer = coui.primaryContainer,
    onPrimaryContainer = coui.onPrimaryContainer,
    secondary = coui.primary,
    onSecondary = coui.onPrimary,
    secondaryContainer = coui.secondaryContainer,
    onSecondaryContainer = coui.onSecondaryContainer,
    tertiaryContainer = coui.tertiaryContainer,
    onTertiaryContainer = coui.onTertiaryContainer,
    background = coui.surface,
    onBackground = coui.onSurface,
    surface = coui.surface,
    onSurface = coui.onSurface,
    surfaceVariant = coui.surfaceVariant,
    onSurfaceVariant = coui.onSurfaceVariantSummary,
    surfaceContainerLowest = coui.surface,
    surfaceContainerLow = coui.surfaceContainer,
    surfaceContainer = coui.surfaceContainer,
    surfaceContainerHigh = coui.surfaceContainerHigh,
    surfaceContainerHighest = coui.surfaceContainerHighest,
    surfaceTint = coui.primary,
    outline = coui.outline,
    outlineVariant = coui.dividerLine,
    error = coui.error,
    onError = coui.onError,
    errorContainer = coui.errorContainer,
    onErrorContainer = coui.onErrorContainer,
)

private fun getThemeColorScheme(
    context: Context,
    appTheme: AppTheme,
    isDark: Boolean,
    isAmoled: Boolean,
): ColorScheme {
    val colorScheme = if (appTheme == AppTheme.MONET) {
        MonetColorScheme(context)
    } else {
        colorSchemes.getOrDefault(appTheme, TachiyomiColorScheme)
    }
    return colorScheme.getColorScheme(
        isDark = isDark,
        isAmoled = isAmoled,
        overrideDarkSurfaceContainers = appTheme != AppTheme.MONET,
    )
}

private val colorSchemes: Map<AppTheme, BaseColorScheme> = mapOf(
    AppTheme.DEFAULT to TachiyomiColorScheme,
    AppTheme.CATPPUCCIN to CatppuccinColorScheme,
    AppTheme.TOKYONIGHT to TokyoNightColorScheme,
    AppTheme.GREEN_APPLE to GreenAppleColorScheme,
    AppTheme.LAVENDER to LavenderColorScheme,
    AppTheme.MIDNIGHT_DUSK to MidnightDuskColorScheme,
    AppTheme.MONOCHROME to MonochromeColorScheme,
    AppTheme.NORD to NordColorScheme,
    AppTheme.STRAWBERRY_DAIQUIRI to StrawberryColorScheme,
    AppTheme.TAKO to TakoColorScheme,
    AppTheme.TEALTURQUOISE to TealTurqoiseColorScheme,
    AppTheme.TIDAL_WAVE to TidalWaveColorScheme,
    AppTheme.YINYANG to YinYangColorScheme,
    AppTheme.YOTSUBA to YotsubaColorScheme,
)
