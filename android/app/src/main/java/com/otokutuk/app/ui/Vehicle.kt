package com.otokutuk.app.ui

import com.otokutuk.app.ui.sheets.VehiclePhoto
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.otokutuk.app.R
import com.otokutuk.app.data.Record
import com.otokutuk.app.domain.*

@Composable
fun VehicleScreen(model: AppViewModel) {
    val records = model.records
    val parts = records.filter { it.category == "part" || it.category == "tire" }
    val accidents = records.filter { it.category == "accident" }
    val zones = mergeZones(accidents)
    ScreenColumn {
        Segmented(
            listOf("Genel", "Parça (${parts.size})", "Hasar (${zones.size})"),
            model.vehicleTab, Modifier.fillMaxWidth(),
        ) { model.vehicleTab = it }
        when (model.vehicleTab) {
            0 -> Overview(model, records.filter { it.category == "fault" || it.category == "repair" })
            1 -> Parts(model, parts)
            else -> Damage(model, accidents, zones)
        }
    }
}

@Composable
private fun ColumnScope.Overview(model: AppViewModel, faults: List<Record>) {
    val p = LocalPalette.current
    val v = model.vehicle
    Card(Modifier.fillMaxWidth(), spacing = 12.dp) {
        if (v.photo.isNotEmpty()) VehiclePhoto(v.photo, Modifier.fillMaxWidth().height(180.dp))
        Row {
            Column(Modifier.weight(1f)) {
                Plate(v.plate)
                Label("${v.brand} ${v.model}", 16, FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp))
                Muted("${v.year} • ${v.fuelType}", 12)
            }
            Column(horizontalAlignment = Alignment.End) {
                TextLink("Değiştir") { model.sheet = Sheet.Vehicles }
                TextLink("Düzenle") { model.sheet = Sheet.VehicleEdit(v.id) }
            }
        }
        HorizontalDivider(color = p.border)
        Row(Modifier.height(IntrinsicSize.Max), Arrangement.spacedBy(8.dp)) {
            Row(Modifier.weight(1f).fillMaxHeight().box(p.surface2, p.border).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Muted("Kilometre")
                    Label("${formatNumber(v.odometer)} km", 12, FontWeight.ExtraBold)
                }
                SquareButton(R.drawable.ic_pencil, "Kilometreyi güncelle", p.accent, 36.dp) { model.sheet = Sheet.Odometer }
            }
            Column(Modifier.weight(1f).fillMaxHeight().box(p.surface2, p.border).padding(10.dp)) {
                Muted("Şasi (VIN)")
                Label(v.vin.ifBlank { "-" }, 12, FontWeight.SemiBold, maxLines = 1)
            }
        }
    }

    Card(Modifier.fillMaxWidth(), spacing = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("Bakım & Yasal Tarihler", Modifier.weight(1f))
            Chip("Takipte", p.accent, p.accentSoft)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Label("Periyodik Bakım (${formatNumber(v.nextServiceKm)} km)", 12, FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Label("${formatNumber(kmToService(v).coerceAtLeast(0))} km kaldı", 12, FontWeight.Bold)
        }
        Progress(serviceProgress(v), if (kmToService(v) <= SERVICE_ALERT_KM) p.warning else p.accent, 10.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DateBox(Modifier.weight(1f), "Trafik Sigortası", v.insuranceDate, p.info, model)
            DateBox(Modifier.weight(1f), "Kasko", v.kaskoDate, p.info, model)
        }
        DateBox(Modifier.fillMaxWidth(), "TÜVTÜRK Muayene", v.inspectionDate, p.success, model)
    }

    Card(Modifier.fillMaxWidth(), spacing = 8.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("Arıza & Tamir Geçmişi", Modifier.weight(1f))
            TextLink("+ Ekle") { model.openNewRecord(Category.REPAIR) }
        }
        if (faults.isEmpty()) Muted("Kayıtlı arıza veya tamir yok.", 12)
        faults.forEach { r -> RecordCard(r, model::money) { model.sheet = Sheet.Detail(r.id) } }
    }
}

@Composable
private fun DateBox(modifier: Modifier, title: String, date: String, color: Color, model: AppViewModel) {
    val p = LocalPalette.current
    val days = daysUntil(date, model.today)
    val edit = { model.sheet = Sheet.VehicleEdit(model.vehicle.id) }
    Column(modifier.box(p.surface2, p.border).clickable(onClickLabel = "$title tarihini düzenle", onClick = edit).padding(12.dp)) {
        Muted(title)
        Label(formatDate(date), 12, FontWeight.Bold)
        Label(
            when { days == null -> "Tarih girin"; days > 0 -> "$days gün kaldı"; else -> "Süresi doldu" },
            11, FontWeight.SemiBold, if (days == null || days <= DATE_ALERT_DAYS) p.danger else color,
        )
    }
}

@Composable
private fun ColumnScope.Parts(model: AppViewModel, parts: List<Record>) {
    val p = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            SectionTitle("Parça ve Lastik Sicili")
            Muted("Marka, garanti ve değişim nedeni")
        }
        Button("+ Parça") { model.openNewRecord(Category.PART) }
    }
    if (parts.isEmpty()) EmptyCard("Henüz parça veya lastik kaydı yok.")
    parts.forEach { r ->
        val months = r.extra.warrantyMonths ?: 0
        val left = warrantyMonthsLeft(r, model.today)
        Card(Modifier.fillMaxWidth(), { model.sheet = Sheet.Detail(r.id) }, spacing = 8.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Label(r.extra.partName ?: r.title, 13, FontWeight.ExtraBold)
                    Muted(listOfNotNull(r.extra.partBrand ?: "Belirtilmedi", r.extra.tireSize, r.extra.tireSeason, r.place.takeIf { it.isNotBlank() }).joinToString(" • "), 12)
                    r.extra.action?.takeIf { it.isNotBlank() && r.category == "part" }?.let { Muted("Neden: $it", 12) }
                }
                Label(model.money(r.amount), 13, FontWeight.ExtraBold)
            }
            HorizontalDivider(color = p.border)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Muted("${formatDate(r.date)} • ${formatNumber(r.odometer)} km", 11, Modifier.weight(1f))
                Chip(
                    when { months == 0 -> "Garantisiz"; left > 0 -> "Garantili • $left ay"; else -> "Garanti Doldu" },
                    if (left > 0) p.success else p.muted, if (left > 0) p.successSoft else p.surface2,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.Damage(model: AppViewModel, accidents: List<Record>, zones: Map<String, DamageStatus>) {
    val p = LocalPalette.current
    Card(Modifier.fillMaxWidth(), spacing = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                SectionTitle("Ekspertiz & Hasar Haritası")
                Muted("Detay görmek için parçalara dokunun")
            }
            Button("+ Kaza", background = p.dangerSoft, content = p.danger) { model.openNewRecord(Category.ACCIDENT) }
        }
        DamageLegend()
        DamageMap(zones, model.selectedZone) { model.selectedZone = if (model.selectedZone == it) null else it }

        val selected = model.selectedZone
        if (selected != null) {
            val status = zones[selected] ?: DamageStatus.ORIGINAL
            val history = accidents.filter { selected in zoneStatusesOf(it) }
            Row(Modifier.fillMaxWidth().box(p.surface2, p.border).padding(12.dp), Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Label(DAMAGE_ZONES[selected] ?: selected, 12, FontWeight.ExtraBold)
                        val color = if (status == DamageStatus.ORIGINAL) p.muted else Color(status.argb)
                        Chip(status.label, color, color.copy(alpha = 0.14f))
                    }
                    Muted(
                        if (history.isEmpty()) "Bu parçada kayıtlı boya veya değişen işlemi bulunmuyor."
                        else history.joinToString(" • ") { "${it.title} (${formatDate(it.date)})" },
                    )
                }
                SquareButton(R.drawable.ic_x, "Bölge seçimini kapat", p.muted, 32.dp) { model.selectedZone = null }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(DamageStatus.LOCAL_PAINT, DamageStatus.PAINTED, DamageStatus.REPLACED).forEach { s ->
                    Column(Modifier.weight(1f).box(p.surface2, p.border).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Label("${zones.values.count { it == s }}", 12, FontWeight.ExtraBold, Color(s.argb))
                        Muted(s.label)
                    }
                }
            }
        }
    }

    if (accidents.isEmpty()) EmptyCard("Bu araçta kayıtlı kaza veya hasar yok.")
    accidents.forEach { r ->
        Card(Modifier.fillMaxWidth(), { model.sheet = Sheet.Detail(r.id) }, spacing = 6.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Label(r.title, 13, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                Label(model.money(r.amount), 13, FontWeight.ExtraBold, p.danger)
            }
            Muted("${formatDate(r.date)} • ${formatNumber(r.odometer)} km • ${r.extra.faultRatio ?: "Belirtilmedi"}", 12)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                zoneStatusesOf(r).forEach { (zone, s) ->
                    Chip("${DAMAGE_ZONES[zone] ?: zone} (${s.label})", Color(s.argb), Color(s.argb).copy(alpha = 0.13f))
                }
            }
        }
    }
}
