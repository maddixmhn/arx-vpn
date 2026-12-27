package app.msx.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.ktx.animateColorScheme
import app.msx.domain.model.AppDesign
import app.msx.domain.model.BentoPrefs
import app.msx.domain.model.GlassPrefs
import app.msx.ui.glass.GlassLook
import app.msx.ui.glass.GlassPalette
import app.msx.ui.glass.LocalGlassLook
import app.msx.ui.glass.glassColorScheme
import app.msx.ui.bento.BentoPalettes
import app.msx.ui.bento.BentoStyle
import app.msx.ui.bento.LocalBentoStyle
import app.msx.ui.bento.bentoColorScheme
import app.msx.domain.model.ColorContrast
import app.msx.domain.model.ColorStyle

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MsxTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,

    accentColor: Int = 0,
    amoledBlack: Boolean = false,

    colorStyle: ColorStyle = ColorStyle.Msx,
    colorContrast: ColorContrast = ColorContrast.Standard,
    animateColors: Boolean = true,

    design: AppDesign = AppDesign.Bento,

    bento: BentoPrefs = BentoPrefs(),

    glass: GlassPrefs = GlassPrefs(),

    noir: app.msx.domain.model.NoirPrefs = app.msx.domain.model.NoirPrefs(),

    reduceMotion: Boolean = false,

    languageTag: String = "en",

    fontScale: Float = 1f,

    font: app.msx.domain.model.UiFont = app.msx.domain.model.UiFont.Auto,

    uiScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    app.msx.ui.format.isolateForRightToLeft(languageTag == "fa")
    val system = if (dynamicColor) dynamicColorSchemeOrNull(darkTheme) else null
    val bentoSeed = system?.primary ?: accentSeed(accentColor)
    val bentoColors = remember(bento.palette, darkTheme, bentoSeed, amoledBlack) {
        BentoPalettes.of(bento.palette, darkTheme, bentoSeed, amoledBlack)
    }
    val glassColors = remember(glass, darkTheme) { GlassPalette.of(darkTheme, glass) }
    val noirColors = remember(noir) { app.msx.ui.noir.NoirPalette.of(noir) }
    val scheme = when (design) {
        AppDesign.Bento -> remember(bentoColors) { bentoColorScheme(bentoColors) }
        AppDesign.Glass -> remember(glassColors) { glassColorScheme(glassColors) }
        AppDesign.Noir -> remember(noirColors) { app.msx.ui.noir.noirColorScheme(noirColors) }
        else -> (system ?: rememberMsxColorScheme(darkTheme, accentColor, colorStyle, colorContrast))
            .let { if (amoledBlack) it.amoled(darkTheme) else it }
    }
    val bentoStyle = remember(bentoColors, bento, languageTag) { BentoStyle(bentoColors, bento, latin = languageTag != "fa") }
    val glassLook = remember(glassColors, glass, languageTag) { GlassLook(glassColors, glass, latin = languageTag != "fa") }
    val noirFonts = if (design == AppDesign.Noir) {
        app.msx.ui.noir.rememberNoirFonts(noir.font, noir.numbers, languageTag)
    } else {
        app.msx.ui.noir.NoirFonts.Fallback
    }
    val noirLook = remember(noirColors, noir, languageTag, noirFonts, reduceMotion) {
        app.msx.ui.noir.NoirLook(
            colors = noirColors,
            prefs = noir,
            latin = languageTag != "fa",
            fonts = noirFonts,
            motion = app.msx.ui.noir.NoirMotion(noir.speed, reduceMotion),
        )
    }
    val colorScheme = if (animateColors) {
        animateColorScheme(scheme, animationSpec = { spring(stiffness = Spring.StiffnessMediumLow) })
    } else {
        scheme
    }

    val density = LocalDensity.current
    val scale = app.msx.domain.model.UiScale.clamp(uiScale)
    val scaled = remember(density, fontScale, scale) {
        if (fontScale == 1f && scale == 1f) density else Density(density.density * scale, density.fontScale * fontScale)
    }
    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = MsxShapes,
        typography = typographyFor(languageTag, design, font, noir.font),
    ) {
        CompositionLocalProvider(
            LocalDensity provides scaled,
            LocalAppDesign provides design,
            LocalBentoStyle provides bentoStyle,
            LocalGlassLook provides glassLook,
            app.msx.ui.noir.LocalNoirLook provides noirLook,
            content = content,
        )
    }
}

@Composable
fun rememberMsxColorScheme(
    dark: Boolean,
    accent: Int,
    style: ColorStyle,
    contrast: ColorContrast,
): ColorScheme = remember(dark, accent, style, contrast) { msxColorScheme(dark, accent, style, contrast) }

fun msxColorScheme(dark: Boolean, accent: Int, style: ColorStyle, contrast: ColorContrast): ColorScheme {
    val seed = accentSeed(accent)
    return if (style == ColorStyle.Msx) {
        dynamicColorScheme(
            seedColor = seed,
            isDark = dark,
            primary = seed,
            secondary = BrandTeal,
            tertiary = BrandRose,
            style = PaletteStyle.TonalSpot,
            contrastLevel = contrast.level,
            specVersion = ColorSpec.SpecVersion.SPEC_2025,
        )
    } else {
        dynamicColorScheme(
            seedColor = seed,
            isDark = dark,
            style = style.palette,
            contrastLevel = contrast.level,
            specVersion = ColorSpec.SpecVersion.SPEC_2025,
        )
    }
}

fun accentSeed(index: Int): Color = AccentPresets.getOrNull(index)?.light ?: BrandIris

val ColorStyle.palette: PaletteStyle
    get() = when (this) {
        ColorStyle.Msx, ColorStyle.TonalSpot -> PaletteStyle.TonalSpot
        ColorStyle.Vibrant -> PaletteStyle.Vibrant
        ColorStyle.Expressive -> PaletteStyle.Expressive
        ColorStyle.Rainbow -> PaletteStyle.Rainbow
        ColorStyle.FruitSalad -> PaletteStyle.FruitSalad
        ColorStyle.Fidelity -> PaletteStyle.Fidelity
        ColorStyle.Neutral -> PaletteStyle.Neutral
        ColorStyle.Monochrome -> PaletteStyle.Monochrome
    }

val LocalAppDesign = staticCompositionLocalOf { AppDesign.Bento }

@Composable
expect fun dynamicColorSchemeOrNull(darkTheme: Boolean): ColorScheme?
