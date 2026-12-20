package com.otokutuk.app.ui

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import android.graphics.RectF
import android.graphics.Region
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.otokutuk.app.domain.DAMAGE_ZONES
import com.otokutuk.app.domain.DamageStatus

// Exploded top view: front of the car at the top, both sides folded outwards with the wheels on the outside.
private const val W = 360f
private const val H = 440f

private fun path(d: String) = PathParser().parsePathString(d).toPath()

/** The right-hand side of the car is the left-hand side reflected. */
private fun Path.mirrored(): Path {
    val matrix = android.graphics.Matrix().apply {
        setScale(-1f, 1f)
        postTranslate(W, 0f)
    }
    return android.graphics.Path(asAndroidPath()).apply { transform(matrix) }.asComposePath()
}

private val LEFT_PANELS: Map<String, Path> = mapOf(
    "front-fender" to "M40 49 Q56 46 68 54 Q82 92 86 150 L34 150 L34 143 A35 35 0 0 0 34 73 L34 58 Q34 51 40 49 Z",
    "front-door" to "M34 153 L86 153 L111 191 Q114 198 114 208 L114 229 L34 229 Z",
    "rear-door" to "M34 233 L114 233 L114 266 L87 306 L64.3 300.5 A35 35 0 0 0 34 283 Z",
    "rear-fender" to "M34 353 A35 35 0 0 0 64.3 300.5 L88 310 L114 272 Q112 322 88 352 L72 392 Q68 400 58 400 L42 398 Q34 395 34 387 Z",
).mapValues { path(it.value) }

private val ZONES: Map<String, Path> = mapOf(
    "front-bumper" to "M130 50 L132 34 Q136 20 156 18 Q180 13 204 18 Q224 20 228 34 L230 50 Q180 40 130 50 Z",
    "hood" to "M133 56 Q180 46 227 56 L232 134 Q180 123 128 134 Z",
    "roof" to "M140 188 Q180 181 220 188 L222 270 Q180 277 138 270 Z",
    "trunk" to "M130 322 Q180 335 230 322 L228 380 Q180 392 132 380 Z",
    "rear-bumper" to "M130 386 Q180 398 230 386 L228 406 Q222 420 204 421 Q180 425 156 421 Q138 420 132 406 Z",
).mapValues { path(it.value) } +
    LEFT_PANELS.mapKeys { "left-${it.key}" } +
    LEFT_PANELS.entries.associate { "right-${it.key}" to it.value.mirrored() }

/** Where the status letter of a damaged panel is written. */
private val MARKS: Map<String, Offset> = mapOf(
    "front-bumper" to Offset(180f, 37f), "hood" to Offset(180f, 90f), "roof" to Offset(180f, 229f),
    "trunk" to Offset(180f, 355f), "rear-bumper" to Offset(180f, 398f),
) + listOf("front-fender" to Offset(73f, 134f), "front-door" to Offset(60f, 191f), "rear-door" to Offset(70f, 258f), "rear-fender" to Offset(76f, 345f))
    .flatMap { (id, at) -> listOf("left-$id" to at, "right-$id" to Offset(W - at.x, at.y)) }

private val GLASS: List<Path> = listOf(
    "M128 140 Q180 129 232 140 L220 182 Q180 175 140 182 Z",
    "M138 276 Q180 283 222 276 L230 316 Q180 329 130 316 Z",
).map(::path) + listOf(
    "M88 162 L108 193 Q109 197 109 202 L109 224 L88 224 Z",
    "M88 238 L109 238 L109 264 L88 295 Z",
    "M94 308 L109 286 Q107 306 96 320 Z",
).map(::path).flatMap { listOf(it, it.mirrored()) }

private val MIRRORS: List<Path> = path("M89 152 Q98 138 110 144 Q114 154 104 158 L92 160 Z").let { listOf(it, it.mirrored()) }

private val LIGHTS: List<Path> = listOf(
    "M135 33 Q142 23 157 23 L155 34 L136 41 Z",
    "M133 390 L155 394 L153 404 L135 400 Z",
).map(::path).flatMap { listOf(it, it.mirrored()) }

private val GRILLE = path("M164 22 L196 22 Q200 27 196 32 L164 32 Q160 27 164 22 Z")
private val PLATE = path("M165 408 H195 V417 H165 Z")

// Creases and door handles that give the flat panels some shape.
private val DETAILS: List<Path> = listOf(
    "M152 57 Q150 92 155 127 M208 57 Q210 92 205 127",
    "M147 194 L146 265 M213 194 L214 265",
    "M142 368 Q180 376 218 368",
).map(::path) + listOf("M52 66 L58 140", "M76 208 L76 221", "M76 270 L76 283").map(::path).flatMap { listOf(it, it.mirrored()) }

private val regions: Map<String, Region> by lazy {
    ZONES.mapValues { (_, p) ->
        val bounds = RectF()
        val android = p.asAndroidPath()
        android.computeBounds(bounds, true)
        Region().apply {
            setPath(android, Region(bounds.left.toInt(), bounds.top.toInt(), bounds.right.toInt() + 1, bounds.bottom.toInt() + 1))
        }
    }
}

@Composable
fun DamageMap(statuses: Map<String, DamageStatus>, selected: String?, onZone: (String) -> Unit) {
    val p = LocalPalette.current
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(color = p.muted, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, fontFamily = Inter)
    val tap by rememberUpdatedState(onZone)
    Box(Modifier.fillMaxWidth(), Alignment.Center) {
        Canvas(
            Modifier.widthIn(max = 360.dp).fillMaxWidth().aspectRatio(W / H)
                .semantics {
                    contentDescription = "Etkileşimli araç ekspertiz şeması"
                    // Panels are drawn on a canvas, so expose each of them to screen readers as an action.
                    customActions = DAMAGE_ZONES.map { (id, name) ->
                        CustomAccessibilityAction("$name: ${(statuses[id] ?: DamageStatus.ORIGINAL).label}") { tap(id); true }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { at ->
                        val x = (at.x / size.width * W).toInt()
                        val y = (at.y / size.height * H).toInt()
                        regions.entries.firstOrNull { it.value.contains(x, y) }?.let { tap(it.key) }
                    }
                },
        ) {
            scale(size.width / W, size.height / H, Offset.Zero) {
                val ink = p.muted
                ZONES.forEach { (id, path) ->
                    val status = statuses[id]?.takeIf { it != DamageStatus.ORIGINAL }
                    drawPath(path, status?.let { Color(it.argb) } ?: p.surface2)
                    val on = selected == id
                    drawPath(path, if (on) p.text else ink, style = Stroke(if (on) 3f else 1.4f))
                }
                DETAILS.forEach { drawPath(it, ink.copy(alpha = 0.45f), style = Stroke(1.2f)) }
                (GLASS + MIRRORS).forEach {
                    drawPath(it, p.info.copy(alpha = 0.22f))
                    drawPath(it, ink, style = Stroke(1.1f))
                }
                (LIGHTS + GRILLE + PLATE).forEach {
                    drawPath(it, p.surface)
                    drawPath(it, ink, style = Stroke(1f))
                }
                listOf(34f, W - 34f).forEach { x ->
                    listOf(108f, 318f).forEach { y ->
                        val hub = Offset(x, y)
                        drawCircle(Color(0xFF334155), 30f, hub)
                        drawCircle(Color(0xFFCBD5E1), 19f, hub)
                        repeat(5) { i ->
                            val angle = Math.toRadians(i * 72.0 - 90)
                            val end = Offset(x + 16f * kotlin.math.cos(angle).toFloat(), y + 16f * kotlin.math.sin(angle).toFloat())
                            drawLine(Color(0xFF64748B), hub, end, 4f)
                        }
                        drawCircle(Color(0xFF475569), 6f, hub)
                    }
                }
            }
            fun write(text: String, at: Offset, style: TextStyle) {
                val layout = measurer.measure(text, style)
                drawText(layout, topLeft = Offset(at.x / W * size.width - layout.size.width / 2, at.y / H * size.height - layout.size.height / 2))
            }
            write("SOL", Offset(62f, 24f), labelStyle)
            write("SAĞ", Offset(W - 62f, 24f), labelStyle)
            // A letter as well as a colour, as on printed expertise reports.
            statuses.forEach { (id, status) ->
                val at = MARKS[id]
                if (at != null && status != DamageStatus.ORIGINAL) {
                    write(status.label.take(1), at, labelStyle.copy(color = if (status == DamageStatus.PAINTED) Color.White else Color(0xFF111827), fontSize = 13.sp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DamageLegend() {
    val p = LocalPalette.current
    // With large text the four entries do not fit on one line; wrap whole entries, not words.
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DamageStatus.entries.forEach {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.size(12.dp).box(Color(it.argb)))
                Label(it.label, 11, FontWeight.Bold, if (it == DamageStatus.ORIGINAL) p.muted else Color(it.argb))
            }
        }
    }
}
