package com.otokutuk.app.ui.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.otokutuk.app.R
import com.otokutuk.app.data.*
import com.otokutuk.app.domain.*
import com.otokutuk.app.scan.Receipt
import com.otokutuk.app.scan.ReceiptScanner
import com.otokutuk.app.station.Station
import com.otokutuk.app.station.StationPicker
import com.otokutuk.app.ui.*
import java.time.LocalDate
import java.util.Locale

val TIRE_SEASONS = listOf("Yaz", "Kış", "4 Mevsim")
val FAULT_RATIOS = listOf("Karşı Taraf %100", "Kendi Kusurum", "Paylaşımlı %50", "Tek Taraflı")

private fun plain(d: Double?): String = when {
    d == null || d == 0.0 -> ""
    d % 1.0 == 0.0 -> d.toLong().toString()
    else -> "%.2f".format(Locale.US, d).replace('.', ',')
}

/** Editable form contents. Held by the view model so it survives configuration changes. */
@Stable
class RecordDraft private constructor(val original: Record?, val vehicleId: String, category: Category, today: LocalDate, vehicle: Vehicle) {
    private val ex = original?.extra ?: Extra()

    var category by mutableStateOf(category)
    var title by mutableStateOf(original?.title ?: "")
    var amount by mutableStateOf(plain(original?.amount))
    var odometer by mutableStateOf((original?.odometer ?: vehicle.odometer).toString())
    var date by mutableStateOf(original?.date ?: today.toString())
    var place by mutableStateOf(original?.place ?: "")
    var notes by mutableStateOf(original?.notes ?: "")
    var liters by mutableStateOf(plain(ex.liters))
    var unitPrice by mutableStateOf(plain(ex.unitPrice))
    var fullTank by mutableStateOf(ex.fullTank != false)
    var location by mutableStateOf(ex.location)
    var partBrand by mutableStateOf(ex.partBrand ?: "")
    var warranty by mutableStateOf((ex.warrantyMonths ?: 12).toString())
    var action by mutableStateOf(ex.action ?: ex.symptom ?: "")
    var tireSize by mutableStateOf(ex.tireSize ?: "")
    var tireSeason by mutableStateOf(ex.tireSeason ?: TIRE_SEASONS[0])
    var tireQty by mutableStateOf((ex.qty ?: 4).toString())
    var faultRatio by mutableStateOf(ex.faultRatio ?: FAULT_RATIOS[0])
    var insurance by mutableStateOf(ex.insurance ?: "")
    var nextKm by mutableStateOf((ex.nextKm ?: (vehicle.odometer + 10000)).toString())
    var zones by mutableStateOf(original?.let(::zoneStatusesOf) ?: emptyMap())
    var brush by mutableStateOf(DamageStatus.PAINTED)
    var amountError by mutableStateOf<String?>(null)
    var odometerError by mutableStateOf<String?>(null)
    var scanning by mutableStateOf(false)
    var picking by mutableStateOf(false)

    fun setFuel(l: String = liters, u: String = unitPrice) {
        liters = l
        unitPrice = u
        val a = parseDecimal(l) ?: return
        val b = parseDecimal(u) ?: return
        if (a > 0 && b > 0) {
            amount = plain(Math.round(a * b * 100) / 100.0)
            amountError = null
        }
    }

    fun apply(r: Receipt) {
        r.title?.let { title = it }
        r.station?.let { place = it }
        r.date?.let { date = it.toString(); odometerError = null }
        r.liters?.let { liters = plain(it) }
        r.unitPrice?.let { unitPrice = plain(it) }
        r.amount?.let { amount = plain(it); amountError = null }
    }

    fun apply(s: Station) {
        location = GeoLocation(s.name, s.lat, s.lng)
        place = s.name
        if (title.isBlank()) title = "${s.brand} Akaryakıt"
    }

    /** Builds the record to save, or sets the field errors and returns null. */
    fun toRecord(currentOdometer: Int, records: List<Record>): Record? {
        val value = parseDecimal(amount)?.takeIf { it > 0 }
        amountError = if (value == null) "0’dan büyük bir tutar girin." else null
        val name = title.trim().ifBlank { category.label }
        // Start from the old details when the category is unchanged, so fields without an input are kept.
        val base = original?.takeIf { it.category == category.id }?.extra ?: Extra()
        val extra = when (category) {
            Category.FUEL -> base.copy(
                liters = parseDecimal(liters), unitPrice = parseDecimal(unitPrice), fullTank = fullTank, location = location,
            )
            Category.PART -> base.copy(
                partName = base.partName?.takeIf { name == original?.title } ?: name,
                partBrand = partBrand.trim().ifBlank { "Belirtilmedi" },
                warrantyMonths = warranty.trim().toIntOrNull() ?: 0,
                action = action.trim().ifBlank { null },
            )
            Category.TIRE -> base.copy(
                partBrand = partBrand.trim().ifBlank { "Belirtilmedi" }, tireSize = tireSize.trim().ifBlank { null },
                tireSeason = tireSeason, qty = tireQty.trim().toIntOrNull()?.coerceIn(1, 8) ?: 4,
            )
            Category.FAULT, Category.REPAIR -> base.copy(action = action.trim(), status = "Tamamlandı")
            Category.ACCIDENT -> base.copy(
                faultRatio = faultRatio, insurance = insurance.trim().ifBlank { "-" },
                zoneStatuses = zones.mapValues { it.value.id }, zones = zones.keys.toList(),
            )
            Category.MAINTENANCE -> base.copy(nextKm = nextKm.trim().toIntOrNull())
        }
        val record = Record(
            original?.id ?: "r_${System.currentTimeMillis()}", vehicleId, category.id, name, date,
            odometer.trim().toIntOrNull() ?: currentOdometer, value ?: 0.0, place.trim(), notes.trim(), extra,
        )
        // An edit that leaves reading, date and category alone is not blocked by older inconsistent data.
        val unchanged = original != null && original.odometer == record.odometer &&
            original.date == record.date && original.category == record.category
        val conflict = if (unchanged) null else odometerConflict(records, record)
        odometerError = conflict?.let {
            "En az ${formatNumber(it.odometer)} km olmalı (${formatDate(it.date)}: ${it.title})."
        }
        return record.takeIf { value != null && conflict == null }
    }

    companion object {
        fun new(vehicle: Vehicle, category: Category, today: LocalDate) = RecordDraft(null, vehicle.id, category, today, vehicle)
        fun edit(vehicle: Vehicle, record: Record, today: LocalDate) =
            RecordDraft(record, record.vehicleId, Category.of(record.category), today, vehicle)
    }
}

@Composable
fun RecordFormSheet(model: AppViewModel, d: RecordDraft) {
    val p = LocalPalette.current
    val currency = model.state.prefs.currency
    val isEdit = d.original != null

    BottomSheet(if (isEdit) "Kaydı Düzenle" else "Yeni ${d.category.label} Kaydı", { model.sheet = null }, footer = {
        Button(if (isEdit) "Değişiklikleri Kaydet" else "Kaydı Kaydet", Modifier.fillMaxWidth()) {
            d.toRecord(model.vehicle.odometer, model.records)?.let { model.saveRecord(it, isEdit) }
                ?: model.show(
                    if (d.odometerError != null) "Kilometre alanını kontrol edin" else "Tutar alanını kontrol edin",
                    R.drawable.ic_triangle_alert,
                )
        }
    }) {
        // A new record already has its category; only editing offers to change it.
        if (isEdit) {
            Category.entries.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { c ->
                        val on = d.category == c
                        val color = if (on) p.onAccent else p.muted
                        Column(
                            Modifier.weight(1f).box(if (on) p.fill else p.surface2, if (on) null else p.border)
                                .clickable { d.category = c }.padding(vertical = 8.dp),
                            Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally,
                        ) {
                            Lucide(c.icon, 16.dp, color)
                            Label(c.short, 11, FontWeight.Bold, color)
                        }
                    }
                }
            }
        }

        Input(
            d.title, { d.title = it }, label = "Başlık / Açıklama",
            placeholder = "Örn: " + when (d.category) {
                Category.FUEL -> "Opet 95 Oktan"
                Category.PART -> "Arka Fren Diski"
                Category.TIRE -> "Kışlık lastik takımı"
                Category.ACCIDENT -> "Sol Ön Çamurluk Boya"
                Category.FAULT -> "Ateşleme Bobini Arızası"
                Category.REPAIR -> "Klima Onarımı"
                Category.MAINTENANCE -> "Periyodik Bakım"
            },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Input(d.amount, { d.amount = it; d.amountError = null }, Modifier.weight(1f), "Tutar ($currency) *", "1500", KeyboardType.Decimal, d.amountError)
            Input(d.odometer, { d.odometer = it; d.odometerError = null }, Modifier.weight(1f), "Kilometre (km)", keyboard = KeyboardType.Number, error = d.odometerError)
        }

        when (d.category) {
            Category.FUEL -> FuelFields(d, currency)
            Category.PART -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Input(d.partBrand, { d.partBrand = it }, Modifier.weight(1f), "Parça Markası / OEM", "Bosch, Valeo")
                    Input(d.warranty, { d.warranty = it }, Modifier.weight(1f), "Garanti (Ay)", keyboard = KeyboardType.Number)
                }
                Input(d.action, { d.action = it }, label = "Arıza / Neden (isteğe bağlı)", placeholder = "Örn: Fren sesi, ateşleme arızası")
            }
            Category.TIRE -> TireFields(d)
            Category.FAULT, Category.REPAIR -> Input(d.action, { d.action = it }, label = "Belirti / Yapılan İşlem", placeholder = "Örn: Sensör değişimi")
            Category.ACCIDENT -> AccidentFields(d)
            Category.MAINTENANCE -> Input(d.nextKm, { d.nextKm = it }, label = "Sonraki Bakım Kilometresi", keyboard = KeyboardType.Number)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateField("Tarih", d.date, Modifier.weight(1f)) { d.date = it; d.odometerError = null }
            Input(d.place, { d.place = it }, Modifier.weight(1f), "İstasyon / Servis", "Örn: Yetkili Servis")
        }
        Input(d.notes, { d.notes = it }, label = "Notlar", placeholder = "Ek detay veya fatura notu...", singleLine = false)
    }

    if (d.scanning) {
        ReceiptScanner(currency, model.today, onClose = { d.scanning = false }) {
            d.apply(it)
            d.scanning = false
            model.show("Fiş bilgileri forma aktarıldı", R.drawable.ic_scan_line)
        }
    }
    if (d.picking) {
        StationPicker(d.location, onClose = { d.picking = false }) {
            d.apply(it)
            d.picking = false
            model.show("${it.name} seçildi", R.drawable.ic_map_pin)
        }
    }
}

@Composable
private fun FuelFields(d: RecordDraft, currency: String) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().box(p.accentSoft, p.accent).clickable { d.scanning = true }.padding(12.dp),
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        IconTile(R.drawable.ic_scan_line, p.onAccent, p.fill)
        Column(Modifier.weight(1f)) {
            Label("Fişi Kamera ile Tara", 12, FontWeight.ExtraBold, p.accent)
            Muted("Litre, birim fiyat, tarih ve tutarı otomatik doldur")
        }
        Lucide(R.drawable.ic_camera, 16.dp, p.accent)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Input(d.liters, { d.setFuel(l = it) }, Modifier.weight(1f), "Litre", "42,5", KeyboardType.Decimal)
        Input(d.unitPrice, { d.setFuel(u = it) }, Modifier.weight(1f), "Birim Fiyat ($currency/L)", "49,00", KeyboardType.Decimal)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Label("Depo tam dolduruldu", 12, FontWeight.SemiBold)
            Muted("Tüketim ortalaması tam depolar arasından hesaplanır")
        }
        Toggle(d.fullTank, "Depo tam dolduruldu") { d.fullTank = !d.fullTank }
    }
    Column(Modifier.fillMaxWidth().box(p.surface2, p.border).padding(12.dp), Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Lucide(R.drawable.ic_map_pin, 16.dp, p.accent)
            Column(Modifier.weight(1f)) {
                Label("Konumu Kaydet (Opsiyonel)", 12, FontWeight.Bold)
                Muted(d.location?.label?.ifBlank { "Konum eklendi" } ?: "İstasyon koordinatını bu kayda ekle", maxLines = 1)
            }
            Button("Harita", icon = R.drawable.ic_map, background = p.accentSoft, content = p.accent) { d.picking = true }
            Toggle(d.location != null, "Yakıt alım konumunu kaydet") {
                if (d.location != null) d.location = null else d.picking = true
            }
        }
        d.location?.let { loc ->
            Input(loc.label, { d.location = loc.copy(label = it) }, placeholder = "Örn: Çekmeköy, İstanbul")
            if (loc.lat != null && loc.lng != null) Muted("%.4f, %.4f".format(Locale.US, loc.lat, loc.lng), 10)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TireFields(d: RecordDraft) {
    val p = LocalPalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Input(d.partBrand, { d.partBrand = it }, Modifier.weight(1f), "Marka / Model", "Michelin Primacy 4")
        Input(d.tireSize, { d.tireSize = it }, Modifier.weight(1f), "Ebat", "205/55 R16")
    }
    Column {
        Muted("Mevsim", 12, Modifier.padding(bottom = 4.dp), weight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TIRE_SEASONS.forEach {
                val on = d.tireSeason == it
                Label(
                    it, 12, FontWeight.Bold, if (on) p.onAccent else p.muted,
                    Modifier.box(if (on) p.fill else p.surface2, if (on) null else p.border)
                        .clickable { d.tireSeason = it }.padding(horizontal = 12.dp, vertical = 14.dp),
                )
            }
        }
    }
    Input(d.tireQty, { d.tireQty = it }, label = "Adet", keyboard = KeyboardType.Number)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccidentFields(d: RecordDraft) {
    val p = LocalPalette.current
    Column {
        Muted("Kusur Durumu", 12, Modifier.padding(bottom = 4.dp), weight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FAULT_RATIOS.forEach {
                val on = d.faultRatio == it
                Label(
                    it, 12, FontWeight.Bold, if (on) p.onAccent else p.muted,
                    Modifier.box(if (on) p.fill else p.surface2, if (on) null else p.border)
                        .clickable { d.faultRatio = it }.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        }
    }
    Input(d.insurance, { d.insurance = it }, label = "Sigorta / Kasko", placeholder = "Kasko / Trafik")
    Column(Modifier.fillMaxWidth().box(p.surface, p.border).padding(12.dp), Arrangement.spacedBy(10.dp)) {
        Column {
            Label("Hasarlı Alanı İşaretle", 12, FontWeight.Bold)
            Muted("Önce durum seç, sonra parçaya dokun")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            DamageStatus.entries.forEach { s ->
                val on = d.brush == s
                val color = Color(s.argb)
                Column(
                    Modifier.weight(1f).box(if (on) color.copy(alpha = 0.14f) else p.surface, if (on) color else p.border)
                        .clickable { d.brush = s }.padding(vertical = 8.dp, horizontal = 2.dp),
                    Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.size(12.dp).box(color))
                    Label(s.label.replace("Lokal Boyalı", "Lokal Boya"), 10, FontWeight.Bold, if (s == DamageStatus.ORIGINAL) p.muted else color, align = TextAlign.Center)
                }
            }
        }
        DamageMap(d.zones, null) { zone ->
            d.zones = if (d.brush == DamageStatus.ORIGINAL || d.zones[zone] == d.brush) d.zones - zone else d.zones + (zone to d.brush)
        }
        if (d.zones.isEmpty()) Muted("Henüz işaretlenen parça yok (tümü orijinal).")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            d.zones.forEach { (zone, s) -> Chip("${DAMAGE_ZONES[zone] ?: zone}: ${s.label}", Color(s.argb), Color(s.argb).copy(alpha = 0.13f)) }
        }
    }
}
