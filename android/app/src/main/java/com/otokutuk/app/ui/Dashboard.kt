package com.otokutuk.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import com.otokutuk.app.R
import com.otokutuk.app.domain.*
import java.time.YearMonth

fun AppViewModel.openNewRecord(category: Category) {
    sheet = Sheet.Form(com.otokutuk.app.ui.sheets.RecordDraft.new(vehicle, category, today))
}

@Composable
fun ScreenColumn(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp), content = content,
)

@Composable
fun DashboardScreen(model: AppViewModel) {
    val p = LocalPalette.current
    val v = model.vehicle
    val records = model.records
    val m = computeMetrics(records, model.period, model.today)
    val periodLabel = when (model.period) {
        Period.MONTH -> YearMonth.from(model.today).let { "${monthName(it)} ${it.year} Gideri" }
        Period.QUARTER -> "Son 3 Ay Gideri"
        Period.ALL -> "Tüm Zamanlar Toplamı"
    }

    ScreenColumn {
        Hero(model, m, periodLabel)

        Column {
            Muted("HIZLI KAYIT EKLE", 11, Modifier.padding(bottom = 8.dp), weight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Category.entries.forEach { c ->
                    Column(
                        Modifier.weight(1f).box(p.surface, p.border).clickable { model.openNewRecord(c) }.padding(vertical = 10.dp, horizontal = 2.dp),
                        Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally,
                    ) {
                        IconTile(c.icon, c.color(p), c.soft(p), 32.dp)
                        Label(c.short, 11, FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }

        Row(Modifier.height(IntrinsicSize.Max), Arrangement.spacedBy(10.dp)) {
            fun date(name: String, iso: String, color: Color): CardRow {
                val days = daysUntil(iso, model.today)
                return when {
                    days == null -> CardRow(name, "Girin", p.muted, missing = true)
                    days <= DATE_ALERT_DAYS -> CardRow(name, if (days > 0) "$days gün" else "Doldu", p.danger, urgent = true)
                    else -> CardRow(name, "$days gün", color)
                }
            }
            val km = kmToService(v)
            val soon = v.nextServiceKm > 0 && km <= SERVICE_ALERT_KM
            val service = when {
                v.nextServiceKm <= 0 -> CardRow("Bakım", "Girin", p.muted, missing = true)
                else -> CardRow("Bakım", "${formatNumber(km.coerceAtLeast(0))} km", if (soon) p.danger else p.text, urgent = soon)
            }
            StatusCard(
                Modifier.weight(1f), R.drawable.ic_calendar_check, p.warning, p.warningSoft, "Bakım & Muayene", "Planlı",
                listOf(service, date("Muayene", v.inspectionDate, p.success)),
            ) { model.sheet = Sheet.Alerts }
            StatusCard(
                Modifier.weight(1f), R.drawable.ic_shield_check, p.info, p.infoSoft, "Sigorta & Poliçe", "Aktif",
                listOf(date("Trafik", v.insuranceDate, p.info), date("Kasko", v.kaskoDate, p.success)),
            ) { model.sheet = Sheet.Alerts }
        }

        val slices = Category.entries.mapNotNull { c ->
            val value = m.byCategory[c.id] ?: 0.0
            if (value > 0) Triple(c, value, c.color(p)) else null
        }
        Card(Modifier.fillMaxWidth(), spacing = 12.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SectionTitle("Gider Dağılımı")
                    Muted("$periodLabel içindeki oranlar")
                }
                Label("${m.periodCount} kayıt", 12, FontWeight.Bold, p.accent)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Donut(slices.map { it.second to it.third }, Modifier.size(128.dp)) {
                    Muted("TOPLAM", 10, weight = FontWeight.SemiBold)
                    Label(model.money(m.periodTotal), 12, FontWeight.ExtraBold)
                }
                Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
                    if (slices.isEmpty()) Muted("Bu dönemde gider verisi yok.", 12)
                    slices.forEach { (c, value, color) ->
                        val share = (value / m.periodTotal).toFloat()
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(Modifier.size(10.dp).box(color, shape = CircleShape))
                                Label(c.label, 12, FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1)
                                Label("%${Math.round(share * 100)}", 12, FontWeight.Bold)
                            }
                            Progress(share, color, 4.dp)
                        }
                    }
                }
            }
        }

        Card(Modifier.fillMaxWidth(), spacing = 10.dp) {
            Column {
                SectionTitle("6 Aylık Harcama Trendi")
                val first = m.trend.first().month
                val last = m.trend.last().month
                Muted("${monthName(first)}${if (first.year != last.year) " ${first.year}" else ""} – ${monthName(last)} ${last.year} toplamları")
            }
            TrendChart(m.trend, model::money)
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Son Kayıtlar", Modifier.weight(1f))
                TextLink("Tümünü Gör ›") { model.tab = Tab.RECORDS }
            }
            if (records.isEmpty()) EmptyCard("Henüz kayıt yok. + butonuyla ilk giderinizi ekleyin.")
            records.take(3).forEach { r -> RecordCard(r, model::money) { model.sheet = Sheet.Detail(r.id) } }
        }
    }
}

@Composable
private fun Hero(model: AppViewModel, m: Metrics, periodLabel: String) {
    val p = LocalPalette.current
    val on = p.onAccent
    val fuel = m.byCategory[Category.FUEL.id] ?: 0.0
    val fuelShare = if (m.periodTotal > 0) (fuel / m.periodTotal).toFloat() else 0f
    val fuelPercent = Math.round(fuelShare * 100)
    Column(
        Modifier.fillMaxWidth().clip(Shape).background(Brush.linearGradient(listOf(p.fill, p.fillHover))).padding(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Label(periodLabel.uppercase(TR), 11, FontWeight.Bold, on.copy(alpha = 0.85f))
                Text(model.money(m.periodTotal), color = on, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            }
            Row(Modifier.box(Color.Black.copy(alpha = 0.18f)).padding(2.dp)) {
                listOf(Period.MONTH to "Bu Ay", Period.QUARTER to "3 Ay", Period.ALL to "Tümü").forEach { (period, text) ->
                    val selected = model.period == period
                    Label(
                        text, 11, FontWeight.Bold, on.copy(alpha = if (selected) 1f else 0.75f),
                        Modifier.box(if (selected) Color.White.copy(alpha = 0.24f) else Color.Transparent)
                            .clickable { model.period = period }.padding(horizontal = 9.dp, vertical = 7.dp),
                    )
                }
            }
        }
        // Share of fuel in the selected period's spending.
        Box(Modifier.padding(top = 14.dp).fillMaxWidth().height(8.dp).clip(CircleShape).background(on.copy(alpha = 0.45f))) {
            Box(Modifier.fillMaxWidth(fuelShare).fillMaxHeight().clip(CircleShape).background(FuelBar))
        }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroShare(Modifier.weight(1f), R.drawable.ic_fuel, "Yakıt", "${model.money(fuel)} (%$fuelPercent)", on)
            HeroShare(
                Modifier.weight(1f), R.drawable.ic_wrench, "Diğer Giderler",
                "${model.money(m.periodTotal - fuel)} (%${if (m.periodTotal > 0) 100 - fuelPercent else 0})", on,
            )
        }
        HorizontalDivider(Modifier.padding(vertical = 12.dp), color = on.copy(alpha = 0.22f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "Ort. Tüketim" to (m.avgFuel?.let { "${formatNumber(it, 1)} L/100" } ?: "Veri yok"),
                "KM Maliyeti" to (m.costPerKm?.let { "${model.state.prefs.currency}${formatNumber(it, 2)}/km" } ?: "-"),
                "Mesafe" to if (m.distanceKm > 0) "${formatNumber(m.distanceKm)} km" else "-",
            ).forEach { (label, value) ->
                Column(Modifier.weight(1f)) {
                    Label(label, 11, color = on.copy(alpha = 0.8f))
                    Label(value, 13, FontWeight.ExtraBold, on)
                }
            }
        }
    }
}

private val FuelBar = Color(0xFF22E3F5)

@Composable
private fun HeroShare(modifier: Modifier, icon: Int, title: String, value: String, on: Color) {
    Row(modifier, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        Lucide(icon, 20.dp, on)
        Column {
            Label(title, 11, color = on.copy(alpha = 0.8f))
            Label(value, 12, FontWeight.ExtraBold, on)
        }
    }
}

private data class CardRow(
    val name: String, val value: String, val color: Color, val urgent: Boolean = false, val missing: Boolean = false,
)

/** A titled card with one line per item; the badge sums up the lines. */
@Composable
private fun StatusCard(
    modifier: Modifier, icon: Int, tint: Color, soft: Color, title: String, okBadge: String,
    rows: List<CardRow>, onClick: () -> Unit,
) {
    val p = LocalPalette.current
    val urgent = rows.any { it.urgent }
    val missing = rows.any { it.missing }
    Card(modifier.fillMaxHeight(), onClick, 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, tint, soft, 28.dp)
            Spacer(Modifier.weight(1f))
            Chip(
                if (urgent) "Acil" else if (missing) "Eksik" else okBadge,
                if (urgent) p.danger else p.muted, if (urgent) p.dangerSoft else p.surface2,
            )
        }
        Label(title, 12, FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
        rows.forEachIndexed { i, row ->
            if (i > 0) HorizontalDivider(color = p.border)
            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Muted(row.name, 12, Modifier.weight(1f))
                Label(row.value, 12, FontWeight.Bold, row.color)
            }
        }
    }
}
