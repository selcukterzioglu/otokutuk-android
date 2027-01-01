package com.otokutuk.app.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import com.otokutuk.app.R

data class Palette(
    val id: String, val name: String, val tag: String, val desc: String, val dark: Boolean,
    val bg: Color, val surface: Color, val surface2: Color, val border: Color, val text: Color, val muted: Color,
    val accent: Color, val accentHover: Color, val accentSoft: Color, val onAccent: Color,
    val success: Color, val successSoft: Color, val warning: Color, val warningSoft: Color,
    val danger: Color, val dangerSoft: Color, val info: Color, val infoSoft: Color,
    val purple: Color, val purpleSoft: Color,
    /** Background of main buttons; [accent] stays the brighter shade used for text and icons. */
    val fill: Color = accent, val fillHover: Color = accentHover,
    /** The summary card on the home screen: its two gradient ends, the text on it and its highlight colour. */
    val hero: Color = fill, val heroEdge: Color = fillHover, val onHero: Color = onAccent, val heroAccent: Color = Color(0xFF22E3F5),
    val heroRadius: androidx.compose.ui.unit.Dp = 10.dp,
    /** Face for large figures and headings; null keeps the body face. */
    val display: FontFamily? = null,
) {
    /** A neutral for accidents, so they are not confused with faults, which are red. */
    val accident: Color get() = if (dark) c(0xCBD5E1) else c(0x475569)
    val accidentSoft: Color get() = if (dark) accident.soft() else c(0xE2E8F0)
}

private fun c(v: Long) = Color(0xFF000000 or v)
private fun Color.soft() = copy(alpha = 0.16f)

/** Barlow Condensed (SIL OFL 1.1, see assets/licenses/fonts.txt). */
val BarlowCondensed = FontFamily(
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold), Font(R.font.barlow_condensed_bold, FontWeight.Bold),
)

private val PureLight = Palette(
    "pure-light", "Saf Beyaz", "Açık Tema", "Günlük kullanım için ferah ve net arayüz.", false,
    c(0xF5F7FB), c(0xFFFFFF), c(0xEEF2F7), c(0xE2E8F0), c(0x0F172A), c(0x475569),
    c(0x1D4ED8), c(0x1E40AF), c(0xDBEAFE), c(0xFFFFFF),
    c(0x047857), c(0xD1FAE5), c(0xB45309), c(0xFEF3C7), c(0xB91C1C), c(0xFEE2E2), c(0x0369A1), c(0xE0F2FE), c(0x6D28D9), c(0xEDE9FE),
)

val PALETTES = listOf(
    PureLight,
    Palette(
        "midnight-carbon", "Gece Karbon", "AMOLED Koyu", "Düşük ışık ve OLED ekranlar için derin siyah.", true,
        c(0x09090B), c(0x131317), c(0x1D1D23), c(0x272730), c(0xF4F4F5), c(0xA1A1AA),
        c(0x10B981), c(0x059669), c(0x10B981).soft(), c(0x032616),
        c(0x34D399), c(0x34D399).soft(), c(0xFBBF24), c(0xFBBF24).soft(), c(0xF87171), c(0xF87171).soft(),
        c(0x38BDF8), c(0x38BDF8).soft(), c(0xA78BFA), c(0xA78BFA).soft(),
    ),
    Palette(
        "ocean-navy", "Çelik Lacivert", "Koyu Tema", "Gece sürüşlerinde göz yormayan lacivert ton.", true,
        c(0x0B1220), c(0x131D31), c(0x1B2842), c(0x253758), c(0xF1F5F9), c(0x94A3B8),
        c(0x38BDF8), c(0x0EA5E9), c(0x38BDF8).soft(), c(0x06253A),
        c(0x34D399), c(0x34D399).soft(), c(0xFBBF24), c(0xFBBF24).soft(), c(0xFB7185), c(0xFB7185).soft(),
        c(0x60A5FA), c(0x60A5FA).soft(), c(0xC084FC), c(0xC084FC).soft(),
    ),
    PureLight.copy(
        id = "titanium-amber", name = "Titanyum Bakır", desc = "Sıcak nötr zemin ve otomotiv bakır vurguları.",
        bg = c(0xF5F2EC), surface2 = c(0xECE7DF), border = c(0xDFD8CC), text = c(0x1C1917), muted = c(0x57534E),
        accent = c(0xB45309), accentHover = c(0x92400E), accentSoft = c(0xFFEDD5),
        // copy() does not re-derive these from the new accent.
        fill = c(0xB45309), fillHover = c(0x92400E),
        hero = c(0x7C2D12), heroEdge = c(0xB45309), heroAccent = c(0xFCD34D),
        success = c(0x166534), successSoft = c(0xDCFCE7), warning = c(0x92400E),
    ),
    // Dark dashboard green with a reflector-yellow fill; the yellow is never used as text on a light surface.
    PureLight.copy(
        id = "service-ledger", name = "Servis Defteri", desc = "Koyu petrol yeşili gösterge ve reflektör sarısı vurgular.",
        bg = c(0xEAF5DE), surface = c(0xF4F9EC), surface2 = c(0xD5E3CF), border = c(0xC3D3C0), text = c(0x14261F), muted = c(0x4F6157),
        accent = c(0x2D5E3E), accentHover = c(0x1F4A30), accentSoft = c(0xEAF6B8), onAccent = c(0x14261F),
        fill = c(0xD7F860), fillHover = c(0xC6E84A),
        danger = c(0x983D35), dangerSoft = c(0xF6DEDB), warning = c(0x8A4B0F),
        hero = c(0x14261F), heroEdge = c(0x233A30), onHero = c(0xF3F7EE), heroAccent = c(0xD7F860),
        heroRadius = 20.dp, display = BarlowCondensed,
        info = c(0x0F766E), infoSoft = c(0xDDF0EA),
    ),
    Palette(
        "crimson-sport", "Kızıl Yarış", "Koyu Tema", "Koyu grafit yüzeyler üzerinde dinamik kırmızı.", true,
        c(0x111011), c(0x1A1819), c(0x252224), c(0x342F32), c(0xFAF9F9), c(0xA8A29E),
        c(0xEF4444), c(0xDC2626), c(0xEF4444).soft(), c(0xFFFFFF),
        c(0x22C55E), c(0x22C55E).soft(), c(0xF59E0B), c(0xF59E0B).soft(), c(0xF87171), c(0xF87171).soft(),
        c(0x38BDF8), c(0x38BDF8).soft(), c(0xA78BFA), c(0xA78BFA).soft(),
        // Deeper than the accent, so that a main button does not read as a warning.
        fill = c(0xB4232C), fillHover = c(0x8C1C24),
    ),
    PureLight.copy(
        id = "dusty-rose", name = "Gül Kurusu", desc = "Yumuşak pudra zemin ve derin gül vurgular.",
        bg = c(0xFAF5F6), surface2 = c(0xF3E8EB), border = c(0xE8D5DA), text = c(0x2A1519), muted = c(0x6B4A53),
        accent = c(0xBE185D), accentHover = c(0x9D174D), accentSoft = c(0xFCE7F3),
        // copy() does not re-derive these from the new accent.
        fill = c(0xBE185D), fillHover = c(0x9D174D),
        hero = c(0x831843), heroEdge = c(0xBE185D), heroAccent = c(0xF9A8D4),
    ),
    Palette(
        "night-teal", "Gece Turkuazı", "Koyu Tema", "Derin yeşilimsi siyah üzerinde canlı turkuaz.", true,
        c(0x0A1211), c(0x101C1B), c(0x182A28), c(0x223836), c(0xF0FDFA), c(0x94B5B0),
        c(0x2DD4BF), c(0x14B8A6), c(0x2DD4BF).soft(), c(0x04201D),
        c(0x4ADE80), c(0x4ADE80).soft(), c(0xFBBF24), c(0xFBBF24).soft(), c(0xF87171), c(0xF87171).soft(),
        c(0x38BDF8), c(0x38BDF8).soft(), c(0xA78BFA), c(0xA78BFA).soft(),
    ),
)

/** Theme id that follows the phone's light or dark setting. */
const val SYSTEM_THEME = "system"

fun paletteOf(id: String, systemDark: Boolean = false) = when (id) {
    SYSTEM_THEME -> PALETTES[if (systemDark) 1 else 0]
    else -> PALETTES.firstOrNull { it.id == id } ?: PALETTES[0]
}

val LocalPalette = staticCompositionLocalOf { PureLight }

@OptIn(ExperimentalTextApi::class)
val Inter = FontFamily(
    listOf(400, 500, 600, 700, 800).map { w ->
        Font(R.font.inter, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    },
)

@Composable
fun OtoTheme(palette: Palette, content: @Composable () -> Unit) {
    val base = if (palette.dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = palette.accent, onPrimary = palette.onAccent,
        primaryContainer = palette.accentSoft, onPrimaryContainer = palette.accent,
        background = palette.bg, onBackground = palette.text,
        surface = palette.surface, onSurface = palette.text,
        surfaceVariant = palette.surface2, onSurfaceVariant = palette.muted,
        surfaceContainer = palette.surface, surfaceContainerHigh = palette.surface,
        surfaceContainerHighest = palette.surface2, surfaceContainerLow = palette.surface,
        outline = palette.border, outlineVariant = palette.border, error = palette.danger,
    )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalPalette provides palette,
            LocalContentColor provides palette.text,
            LocalTextStyle provides TextStyle(fontFamily = Inter, color = Color.Unspecified, fontFeatureSettings = "tnum"),
            content = content,
        )
    }
}
