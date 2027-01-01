package com.otokutuk.app.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.otokutuk.app.data.Record
import com.otokutuk.app.domain.distanceSincePreviousFill
import com.otokutuk.app.domain.fillConsumption
import com.otokutuk.app.domain.formatDate
import com.otokutuk.app.domain.formatNumber

val Shape = RoundedCornerShape(10.dp)

@Composable
fun Label(
    text: String,
    size: Int = 12,
    weight: FontWeight = FontWeight.Normal,
    color: Color = Color.Unspecified,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    align: TextAlign? = null,
    family: androidx.compose.ui.text.font.FontFamily? = null,
) = Text(
    text, modifier, color = color, fontSize = size.sp, fontWeight = weight, maxLines = maxLines, fontFamily = family,
    overflow = TextOverflow.Ellipsis, textAlign = align, lineHeight = (size * 1.35f).sp,
)

@Composable
fun Muted(text: String, size: Int = 11, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE, weight: FontWeight = FontWeight.Normal) =
    Label(text, size, weight, LocalPalette.current.muted, modifier, maxLines)

@Composable
fun Lucide(@DrawableRes id: Int, size: Dp = 16.dp, tint: Color = LocalPalette.current.text, description: String? = null) =
    Icon(painterResource(id), description, Modifier.size(size), tint)

fun Modifier.box(color: Color, border: Color? = null, shape: androidx.compose.ui.graphics.Shape = Shape) =
    clip(shape).background(color).then(if (border != null) Modifier.border(1.dp, border, shape) else Modifier)

@Composable
fun Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 14.dp,
    spacing: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPalette.current
    Column(
        modifier.box(p.surface, p.border)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

@Composable
fun IconTile(@DrawableRes icon: Int, tint: Color, background: Color, size: Dp = 40.dp) =
    Box(Modifier.size(size).box(background), Alignment.Center) { Lucide(icon, size / 2, tint) }

@Composable
fun SquareButton(@DrawableRes icon: Int, description: String, tint: Color = LocalPalette.current.text, size: Dp = 40.dp, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.size(size).box(p.surface2, p.border).clickable(onClick = onClick), Alignment.Center) {
        Lucide(icon, 16.dp, tint, description)
    }
}

@Composable
fun Button(
    text: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    background: Color = LocalPalette.current.fill,
    content: Color = LocalPalette.current.onAccent,
    border: Color? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier.heightIn(min = 44.dp).box(background.copy(alpha = if (enabled) background.alpha else 0.5f), border)
            .clickable(enabled, onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        if (icon != null) Lucide(icon, 16.dp, content)
        Label(text, 13, FontWeight.Bold, content, align = TextAlign.Center)
    }
}

/** Destructive actions are outlined, so they never look like the screen's main button. */
@Composable
fun DangerButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    Button(text, modifier, background = p.dangerSoft, content = p.danger, border = p.danger, onClick = onClick)
}

@Composable
fun SecondaryButton(text: String, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null, content: Color = LocalPalette.current.text, onClick: () -> Unit) {
    val p = LocalPalette.current
    Button(text, modifier, icon, p.surface2, content, p.border, onClick = onClick)
}

@Composable
fun Chip(text: String, color: Color, background: Color, modifier: Modifier = Modifier) =
    Label(text, 11, FontWeight.Bold, color, modifier.box(background, shape = CircleShape).padding(horizontal = 8.dp, vertical = 2.dp))

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    val display = LocalPalette.current.display
    Label(text, if (display != null) 18 else 14, FontWeight.Bold, modifier = modifier, family = display)
}

@Composable
fun TextLink(text: String, color: Color = LocalPalette.current.accent, onClick: () -> Unit) =
    Label(text, 12, FontWeight.Bold, color, Modifier.clip(Shape).clickable(onClick = onClick).padding(8.dp))

@Composable
fun Progress(fraction: Float, color: Color, height: Dp = 6.dp, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(height).box(LocalPalette.current.surface2, shape = CircleShape)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().box(color, shape = CircleShape))
    }
}

/** Turkish licence plate: a "TR" strip followed by the number. */
@Composable
fun Plate(plate: String) {
    val p = LocalPalette.current
    Row(
        Modifier.heightIn(min = 24.dp).height(IntrinsicSize.Min).box(p.surface, p.border, RoundedCornerShape(5.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.fillMaxHeight().background(Color(0xFF1D4ED8)).padding(horizontal = 4.dp), Alignment.Center) {
            Label("TR", 8, FontWeight.ExtraBold, Color.White)
        }
        Label(plate, 12, FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 7.dp))
    }
}

@Composable
fun Input(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    keyboard: KeyboardType = KeyboardType.Text,
    error: String? = null,
    singleLine: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val p = LocalPalette.current
    var focused by remember { mutableStateOf(false) }
    Column(modifier) {
        if (label != null) Muted(label, 12, Modifier.padding(bottom = 4.dp), weight = FontWeight.SemiBold)
        BasicTextField(
            value, onValueChange,
            Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }
                .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier),
            singleLine = singleLine, minLines = if (singleLine) 1 else 2,
            textStyle = TextStyle(color = p.text, fontSize = 15.sp, fontFamily = Inter),
            cursorBrush = SolidColor(p.accent),
            keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        ) { field ->
            val outline = when { error != null -> p.danger; focused -> p.accent; else -> p.border }
            Row(
                Modifier.heightIn(min = 44.dp).box(if (focused) p.surface else p.surface2, outline)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                leading?.invoke()
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Label(placeholder, 15, color = p.muted.copy(alpha = 0.6f), maxLines = 1)
                    field()
                }
                trailing?.invoke()
            }
        }
        if (error != null) Label(error, 12, FontWeight.SemiBold, p.danger, Modifier.padding(top = 4.dp))
    }
}

@Composable
fun Segmented(options: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val p = LocalPalette.current
    Row(modifier.box(p.surface2, p.border).padding(4.dp), Arrangement.spacedBy(4.dp)) {
        options.forEachIndexed { i, text ->
            val on = i == selected
            Box(
                Modifier.weight(1f).heightIn(min = 40.dp).box(if (on) p.surface else Color.Transparent)
                    .clickable { onSelect(i) },
                Alignment.Center,
            ) { Label(text, 12, FontWeight.Bold, if (on) p.accent else p.muted) }
        }
    }
}

@Composable
fun Toggle(checked: Boolean, description: String, onToggle: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier.size(52.dp, 44.dp).clip(Shape)
            .clickable(role = androidx.compose.ui.semantics.Role.Switch, onClick = onToggle)
            .semantics { contentDescription = "$description: ${if (checked) "açık" else "kapalı"}" },
        Alignment.Center,
    ) {
        Box(
            Modifier.size(44.dp, 24.dp).box(if (checked) p.fill else p.surface2, if (checked) null else p.border, CircleShape).padding(2.dp),
            if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        ) { Box(Modifier.size(20.dp).box(if (checked) p.onAccent else p.muted.copy(alpha = 0.45f), shape = CircleShape)) }
    }
}

@Composable
fun EmptyCard(text: String) = Card(Modifier.fillMaxWidth(), padding = 24.dp) {
    Muted(text, 12, Modifier.align(Alignment.CenterHorizontally))
}

private fun subMeta(r: Record): String = when {
    r.category == "fuel" && (r.extra.liters ?: 0.0) > 0 -> "${formatNumber(r.extra.liters!!, 1)} L"
    r.category == "part" && (r.extra.warrantyMonths ?: 0) > 0 -> "${r.extra.warrantyMonths} ay garanti"
    r.category == "accident" && !r.extra.zones.isNullOrEmpty() -> "${r.extra.zones.size} bölge"
    else -> r.place
}

/** "339 km • 10,2 L/100 km • ₺2,18/km" for a fuel fill with a known previous fill; null otherwise. */
fun tripLine(all: List<Record>, r: Record, currency: String): String? {
    if (r.category != "fuel") return null
    val km = distanceSincePreviousFill(all, r.id) ?: return null
    val c = fillConsumption(all, r.id)
    return listOfNotNull(
        "${formatNumber(km)} km",
        c?.let { "${formatNumber(it.litersPer100, 1)} L/100 km" },
        c?.let { "$currency${formatNumber(it.costPerKm, 2)}/km" },
    ).joinToString(" • ")
}

@Composable
fun RecordCard(r: Record, money: (Double) -> String, trip: String? = null, wrapText: Boolean = false, onClick: () -> Unit) {
    val p = LocalPalette.current
    val cat = Category.of(r.category)
    val maxLines = if (wrapText) Int.MAX_VALUE else 1
    Row(
        Modifier.fillMaxWidth().box(p.surface, p.border).clickable(onClick = onClick).padding(12.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        IconTile(cat.icon, cat.color(p), cat.soft(p))
        Column(Modifier.weight(1f)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Label(r.title, 13, FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = maxLines)
                Label(money(r.amount), 13, FontWeight.ExtraBold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val sub = subMeta(r)
                Muted("${cat.label}${if (sub.isNotBlank()) " • $sub" else ""} • ${formatDate(r.date)}", 11, Modifier.weight(1f), maxLines = maxLines)
                Muted("${formatNumber(r.odometer)} km", 11, weight = FontWeight.Medium)
            }
            if (trip != null) Label(trip, 11, FontWeight.SemiBold, p.accent, Modifier.padding(top = 2.dp), maxLines = maxLines)
        }
    }
}

/** Full-screen dialogs own their window, so the status bar icon colour has to be set on it. */
@Composable
fun DialogSystemBars(darkBackground: Boolean) {
    val view = androidx.compose.ui.platform.LocalView.current
    SideEffect {
        val window = (view.parent as? androidx.compose.ui.window.DialogWindowProvider)?.window ?: return@SideEffect
        androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !darkBackground
            isAppearanceLightNavigationBars = !darkBackground
        }
    }
}
