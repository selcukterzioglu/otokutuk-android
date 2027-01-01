package com.otokutuk.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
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
    val records = model.records
    val m = computeMetrics(records, model.period, model.today)
    val periodLabel = when (model.period) {
        Period.MONTH -> YearMonth.from(model.today).let { "${monthName(it)} ${it.year} Gideri" }
        Period.QUARTER -> "Son 3 Ay Gideri"
        Period.ALL -> "Tüm Zamanlar Toplamı"
    }

    ScreenColumn {
        VehicleSummary(model)
        Hero(model, m, periodLabel)
        PeriodStats(m, model.state.prefs.currency)
        UpcomingDates(model)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DashboardSection("Son kayıtlar", "Tümünü gör") { model.tab = Tab.RECORDS }
            if (records.isEmpty()) EmptyCard("Henüz kayıt yok. + butonuyla ilk giderinizi ekleyin.")
            records.take(3).forEach { r ->
                RecordCard(r, model::money, tripLine(records, r, model.state.prefs.currency), wrapText = true) {
                    model.sheet = Sheet.Detail(r.id)
                }
            }
        }

        Column {
            Muted("HIZLI KAYIT EKLE", 11, Modifier.padding(bottom = 8.dp), weight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                Category.choosable.forEach { c ->
                    Column(
                        Modifier.weight(1f).heightIn(min = 48.dp).box(p.surface, p.border).clickable { model.openNewRecord(c) }.padding(vertical = 10.dp, horizontal = 2.dp),
                        Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally,
                    ) {
                        IconTile(c.icon, c.color(p), c.soft(p), 32.dp)
                        Label(c.short, 11, FontWeight.Bold)
                    }
                }
            }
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
                                Label(c.label, 12, FontWeight.SemiBold, modifier = Modifier.weight(1f))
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
    }
}

@Composable
fun VehicleSummary(model: AppViewModel) {
    val p = LocalPalette.current
    val v = model.vehicle
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).box(p.surface, p.border, RoundedCornerShape(p.heroRadius))
            .clickable(onClickLabel = "Araç seç veya yönet", role = Role.Button) { model.sheet = Sheet.Vehicles }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
    ) {
        Box(Modifier.widthIn(max = 120.dp)) { Plate(v.plate) }
        Column(Modifier.weight(1f), Arrangement.Center) {
            Label("${v.brand} ${v.model}", 15, FontWeight.Bold)
            Box(
                Modifier.clip(Shape)
                    .clickable(onClickLabel = "Kilometreyi güncelle", role = Role.Button) { model.sheet = Sheet.Odometer },
                Alignment.CenterStart,
            ) {
                Muted("${v.year} · ${formatNumber(v.odometer)} km", 13, Modifier.padding(vertical = 4.dp))
            }
        }
        Lucide(R.drawable.ic_chevron_right, 18.dp)
        AlertsButton(model, 48.dp)
    }
}

@Composable
private fun Hero(model: AppViewModel, m: Metrics, periodLabel: String) {
    val p = LocalPalette.current
    val on = p.onHero
    val fuel = m.byCategory[Category.FUEL.id] ?: 0.0
    val fuelShare = if (m.periodTotal > 0) (fuel / m.periodTotal).toFloat() else 0f
    val fuelPercent = Math.round(fuelShare * 100)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(p.heroRadius))
            .background(Brush.linearGradient(listOf(p.hero, p.heroEdge))).padding(16.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Label(periodLabel.uppercase(TR), 12, FontWeight.Bold, on, Modifier.weight(1f))
            PeriodSelector(model)
        }
        Label(
            model.money(m.periodTotal), if (p.display != null) 44 else 32, FontWeight.Bold, on,
            family = p.display,
        )
        Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(10.dp).clip(CircleShape).background(on.copy(alpha = 0.45f))) {
            Box(Modifier.fillMaxWidth(fuelShare.coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(p.heroAccent))
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroShare(Modifier.weight(1f), "Yakıt %$fuelPercent", model.money(fuel), R.drawable.ic_fuel)
            HeroShare(
                Modifier.weight(1f), "Diğer giderler %${if (m.periodTotal > 0) 100 - fuelPercent else 0}",
                model.money(m.periodTotal - fuel),
            )
        }
    }
}

@Composable
private fun PeriodSelector(model: AppViewModel) {
    val p = LocalPalette.current
    val periods = listOf(Period.MONTH to "Bu Ay", Period.QUARTER to "3 Ay", Period.ALL to "Tümü")
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .box(Color.Transparent, p.onHero.copy(alpha = 0.48f))
                .clickable(onClickLabel = "Dönemi seç", role = Role.Button) { expanded = true }.padding(horizontal = 10.dp),
            Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
        ) {
            Label(periods.first { it.first == model.period }.second, 13, FontWeight.Bold, p.onHero)
            Lucide(R.drawable.ic_chevron_down, 14.dp, p.onHero)
        }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            periods.forEach { (period, title) ->
                val selected = model.period == period
                DropdownMenuItem(
                    text = { Label(title, 13, if (selected) FontWeight.Bold else FontWeight.Normal) },
                    trailingIcon = if (selected) ({ Lucide(R.drawable.ic_check, 16.dp, p.accent, "Seçili") }) else null,
                    onClick = {
                        model.period = period
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun HeroShare(modifier: Modifier, title: String, value: String, icon: Int? = null) {
    val on = LocalPalette.current.onHero
    val align = if (icon != null) TextAlign.Start else TextAlign.End
    Row(modifier, Arrangement.spacedBy(6.dp)) {
        if (icon != null) Lucide(icon, 18.dp, on)
        Column(Modifier.weight(1f)) {
            Label(title, 12, FontWeight.Bold, on, Modifier.fillMaxWidth(), align = align)
            Label(value, 11, color = on, modifier = Modifier.fillMaxWidth(), align = align)
        }
    }
}

@Composable
private fun PeriodStats(m: Metrics, currency: String) {
    val p = LocalPalette.current
    val stats = listOf(
        "Ort. tüketim" to (m.avgFuel?.let { "${formatNumber(it, 1)} L/100 km" } ?: "Veri yok"),
        "Yakıt maliyeti" to (m.avgFuelCost?.let { "$currency${formatNumber(it, 2)} /km" } ?: "Veri yok"),
        "Toplam km maliyeti" to (m.costPerKm?.let { "$currency${formatNumber(it, 2)} /km" } ?: "-"),
        "Mesafe" to if (m.distanceKm > 0) "${formatNumber(m.distanceKm)} km" else "-",
    )
    SummaryGrid(stats) { (label, value) ->
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Muted(label, 12, weight = FontWeight.SemiBold)
            Label(value, if (p.display != null) 20 else 15, FontWeight.Bold, family = p.display)
        }
    }
}

@Composable
private fun UpcomingDates(model: AppViewModel) {
    val p = LocalPalette.current
    val v = model.vehicle

    fun date(name: String, iso: String, icon: Int, okBadge: String): ReminderCell {
        val days = daysUntil(iso, model.today)
        val value = when {
            days == null -> "Girin"
            days <= 0 -> "Doldu"
            else -> "$days gün kaldı"
        }
        return ReminderCell(name, value, icon, okBadge, urgent = days != null && days <= DATE_ALERT_DAYS, missing = days == null)
    }

    val km = kmToService(v)
    val hasService = v.nextServiceKm > 0
    val reminders = listOf(
        ReminderCell(
            "Periyodik bakım", if (hasService) "${formatNumber(km.coerceAtLeast(0))} km kaldı" else "Girin",
            R.drawable.ic_wrench, "Planlı", urgent = hasService && km <= SERVICE_ALERT_KM, missing = !hasService,
        ),
        date("TÜVTÜRK muayene", v.inspectionDate, R.drawable.ic_clipboard_check, "Planlı"),
        date("Trafik sigortası", v.insuranceDate, R.drawable.ic_shield_check, "Aktif"),
        date("Kasko", v.kaskoDate, R.drawable.ic_shield_check, "Aktif"),
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        DashboardSection("Yaklaşan tarihler", "Araç profili") { model.tab = Tab.VEHICLE }
        SummaryGrid(reminders) { cell ->
            Row(
                Modifier.fillMaxSize().heightIn(min = 48.dp)
                    .clickable(onClickLabel = "Hatırlatmaları aç", role = Role.Button) { model.sheet = Sheet.Alerts }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                Arrangement.spacedBy(6.dp),
            ) {
                Lucide(cell.icon, 16.dp, p.muted)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Muted(cell.name, 12, weight = FontWeight.SemiBold)
                    val color = if (cell.urgent) p.danger else if (cell.missing) p.muted else p.text
                    Label(cell.value, 14, FontWeight.Bold, color)
                    Chip(
                        if (cell.urgent) "Acil" else if (cell.missing) "Eksik" else cell.okBadge,
                        if (cell.urgent) p.danger else p.muted, if (cell.urgent) p.dangerSoft else p.surface2,
                    )
                }
            }
        }
    }
}

private data class ReminderCell(
    val name: String, val value: String, val icon: Int, val okBadge: String, val urgent: Boolean, val missing: Boolean,
)

@Composable
private fun <T> SummaryGrid(items: List<T>, content: @Composable (T) -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().box(p.surface, p.border, RoundedCornerShape(p.heroRadius))) {
        items.chunked(2).forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider(color = p.border)
            Row(Modifier.height(IntrinsicSize.Min)) {
                row.forEachIndexed { column, item ->
                    if (column > 0) VerticalDivider(Modifier.fillMaxHeight(), color = p.border)
                    Box(Modifier.weight(1f).fillMaxHeight()) { content(item) }
                }
            }
        }
    }
}

@Composable
private fun DashboardSection(title: String, link: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Label(title, if (p.display != null) 23 else 16, FontWeight.Bold, modifier = Modifier.weight(1f), family = p.display)
        Row(
            Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clip(Shape)
                .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 4.dp),
            Arrangement.spacedBy(4.dp), Alignment.CenterVertically,
        ) {
            Label(link, 12, FontWeight.Bold, p.text)
            Lucide(R.drawable.ic_chevron_right, 14.dp)
        }
    }
}
