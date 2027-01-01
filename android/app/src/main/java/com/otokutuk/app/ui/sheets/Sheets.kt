package com.otokutuk.app.ui.sheets

import com.otokutuk.app.data.Catalog
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.otokutuk.app.R
import com.otokutuk.app.data.Vehicle
import com.otokutuk.app.domain.*
import com.otokutuk.app.ui.*

/** First step of the + button: only asks what is being added, then opens that category's form. */
@Composable
fun NewRecordSheet(model: AppViewModel) {
    val p = LocalPalette.current
    BottomSheet("Ne eklemek istiyorsunuz?", { model.sheet = null }, container = p.bg) {
        Category.choosable.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { c ->
                    Column(
                        Modifier.weight(1f).box(p.surface, p.border).clickable { model.openNewRecord(c) }.padding(vertical = 18.dp),
                        Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally,
                    ) {
                        IconTile(c.icon, c.color(p), c.soft(p), 48.dp)
                        Label(c.label, 13, FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun OdometerSheet(model: AppViewModel) {
    val p = LocalPalette.current
    var text by rememberSaveable { mutableStateOf(model.vehicle.odometer.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    BottomSheet("Kilometre Güncelle", { model.sheet = null }, footer = {
        Button("Güncelle", Modifier.fillMaxWidth()) {
            val km = text.trim().toIntOrNull()
            if (km == null || km < 0) error = "Geçerli bir kilometre değeri girin." else model.setOdometer(km)
        }
    }) {
        Row(Modifier.fillMaxWidth().box(p.surface2, p.border).padding(12.dp)) {
            Muted("Mevcut Kilometre", 12, Modifier.weight(1f))
            Label("${formatNumber(model.vehicle.odometer)} km", 12, FontWeight.ExtraBold)
        }
        Input(text, { text = it; error = null }, label = "Yeni Kilometre (km)", keyboard = KeyboardType.Number, error = error)
    }
}

@Composable
fun AlertsSheet(model: AppViewModel) {
    val p = LocalPalette.current
    val v = model.vehicle
    BottomSheet("Araç Hatırlatmaları", { model.sheet = null }) {
        @Composable
        fun item(icon: Int, tint: Color, soft: Color, title: String, text: String) {
            Row(
                Modifier.fillMaxWidth().box(p.surface2, p.border).clickable { model.sheet = Sheet.VehicleEdit(v.id) }.padding(12.dp),
                Arrangement.spacedBy(12.dp),
            ) {
                IconTile(icon, tint, soft, 32.dp)
                Column {
                    Label(title, 12, FontWeight.Bold)
                    Muted(text, 12)
                }
            }
        }

        fun dateText(prefix: String, date: String): String {
            val days = daysUntil(date, model.today) ?: return "Tarih girilmedi. Araç bilgilerini düzenleyin."
            return "$prefix: ${formatDate(date)} (${if (days > 0) "$days gün kaldı" else "süresi doldu"})."
        }
        val km = kmToService(v)
        item(
            R.drawable.ic_wrench, p.warning, p.warningSoft,
            if (km <= 0) "Periyodik Bakım Zamanı Geçti" else if (km <= SERVICE_ALERT_KM) "Periyodik Bakım Yaklaşıyor" else "Periyodik Bakım",
            "${formatNumber(v.nextServiceKm)} km bakımı için ${formatNumber(km.coerceAtLeast(0))} km kaldı.",
        )
        item(R.drawable.ic_shield_check, p.info, p.infoSoft, "Trafik Sigortası", dateText("Bitiş", v.insuranceDate))
        item(R.drawable.ic_shield_check, p.info, p.infoSoft, "Kasko", dateText("Bitiş", v.kaskoDate))
        item(R.drawable.ic_clipboard_check, p.success, p.successSoft, "TÜVTÜRK Muayene", dateText("Son tarih", v.inspectionDate))
        SecondaryButton("Araç Bilgilerini Düzenle", Modifier.fillMaxWidth(), R.drawable.ic_pencil) { model.sheet = Sheet.VehicleEdit(v.id) }
    }
}

@Composable
fun VehiclesSheet(model: AppViewModel) {
    val p = LocalPalette.current
    BottomSheet("Araç Seç & Yönet", { model.sheet = null }, footer = {
        Button("Yeni Araç Ekle", Modifier.fillMaxWidth(), R.drawable.ic_plus) { model.sheet = Sheet.VehicleEdit(null) }
    }) {
        model.state.vehicles.forEach { v ->
            val active = v.id == model.vehicle.id
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).box(if (active) p.accentSoft else p.surface2, if (active) p.accent else p.border)
                        .clickable { model.selectVehicle(v.id) }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (v.photo.isNotEmpty()) VehiclePhoto(v.photo, Modifier.padding(end = 10.dp).size(44.dp))
                    Column(Modifier.weight(1f)) {
                        Label("${v.plate} — ${v.brand} ${v.model}", 12, FontWeight.ExtraBold)
                        Muted("${v.year} • ${formatNumber(v.odometer)} km")
                    }
                    if (active) Lucide(R.drawable.ic_check_circle_2, 20.dp, p.accent, "Aktif araç")
                }
                SquareButton(R.drawable.ic_pencil, "${v.plate} aracını düzenle", p.accent) { model.sheet = Sheet.VehicleEdit(v.id) }
                if (model.state.vehicles.size > 1) {
                    SquareButton(R.drawable.ic_trash_2, "${v.plate} aracını sil", p.danger) {
                        model.sheet = Sheet.Confirm(Danger.DeleteVehicle(v.id))
                    }
                }
            }
        }
    }
}

private val FUEL_TYPES = listOf("Benzin", "Dizel", "Hibrit", "Elektrik", "LPG")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VehicleEditSheet(model: AppViewModel, id: String?) {
    val p = LocalPalette.current
    val old = model.state.vehicles.firstOrNull { it.id == id }
    var plate by rememberSaveable { mutableStateOf(old?.plate ?: "") }
    var brand by rememberSaveable { mutableStateOf(old?.brand ?: "") }
    var name by rememberSaveable { mutableStateOf(old?.model ?: "") }
    var year by rememberSaveable { mutableStateOf((old?.year ?: model.today.year).toString()) }
    var odometer by rememberSaveable { mutableStateOf(old?.odometer?.toString() ?: "") }
    var nextService by rememberSaveable { mutableStateOf(old?.nextServiceKm?.toString() ?: "") }
    var fuel by rememberSaveable { mutableStateOf(old?.fuelType ?: "Benzin") }
    var insurance by rememberSaveable { mutableStateOf(old?.insuranceDate ?: "") }
    var kasko by rememberSaveable { mutableStateOf(old?.kaskoDate ?: "") }
    var inspection by rememberSaveable { mutableStateOf(old?.inspectionDate ?: "") }
    var vin by rememberSaveable { mutableStateOf(old?.vin ?: "") }
    var photo by rememberSaveable { mutableStateOf(old?.photo ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val catalog = remember { Catalog.parse(context.assets.open("arac_listesi.txt").bufferedReader().readLines()) }

    BottomSheet(if (old == null) "Yeni Araç Ekle" else "Aracı Düzenle", { model.sheet = null }, footer = {
        Button(if (old == null) "Yeni Aracı Kaydet" else "Değişiklikleri Kaydet", Modifier.fillMaxWidth()) {
            if (plate.isBlank() || brand.isBlank() || name.isBlank()) {
                error = "Lütfen plaka, marka ve model alanlarını doldurun."
                return@Button
            }
            val km = odometer.trim().toIntOrNull() ?: 0
            model.saveVehicle(
                Vehicle(
                    old?.id ?: "v_${System.currentTimeMillis()}", plate.trim().uppercase(TR), brand.trim(), name.trim(),
                    year.trim().toIntOrNull() ?: model.today.year, fuel, km,
                    nextService.trim().toIntOrNull() ?: (km + 10000), insurance, inspection, kasko, vin.trim(), photo,
                ),
            )
        }
    }) {
        if (error != null) Label(error!!, 12, FontWeight.SemiBold, p.danger)
        @Composable
        fun pair(content: @Composable RowScope.() -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)
        pair {
            Input(plate, { plate = it }, Modifier.weight(1f), "Plaka *", "34 XYZ 12")
            ChoiceField("Marka *", brand, "Seçin", catalog.keys.toList(), Modifier.weight(1f)) {
                // The old model belongs to the old make.
                if (it != brand) name = ""
                brand = it
            }
        }
        pair {
            ChoiceField("Model *", name, "Seçin", catalog[brand].orEmpty(), Modifier.weight(1f)) { name = it }
            // Newest first; next year's models are sold before the year starts.
            val years = remember(model.today.year) { (model.today.year + 1 downTo 1950).map { it.toString() } }
            ChoiceField("Yıl", year, "Seçin", years, Modifier.weight(1f), custom = false, keyboard = KeyboardType.Number) { year = it }
        }
        pair {
            Input(odometer, { odometer = it }, Modifier.weight(1f), "Kilometre (km)", "12500", KeyboardType.Number)
            Input(nextService, { nextService = it }, Modifier.weight(1f), "Sonraki Bakım (km)", "22500", KeyboardType.Number)
        }
        Column {
            Muted("Yakıt Tipi", 12, Modifier.padding(bottom = 4.dp), weight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                (FUEL_TYPES + listOfNotNull(fuel.takeIf { it !in FUEL_TYPES })).forEach {
                    val on = fuel == it
                    Label(
                        it, 12, FontWeight.Bold, if (on) p.onAccent else p.muted,
                        Modifier.box(if (on) p.fill else p.surface2, if (on) null else p.border)
                            .clickable { fuel = it }.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
        }
        pair {
            DateField("Trafik Sigortası Bitişi", insurance, Modifier.weight(1f)) { insurance = it }
            DateField("Kasko Bitişi", kasko, Modifier.weight(1f)) { kasko = it }
        }
        pair {
            DateField("Muayene Tarihi", inspection, Modifier.weight(1f)) { inspection = it }
            Spacer(Modifier.weight(1f))
        }
        PhotoField(photo, { photo = it; error = null }) { error = it }
        Input(vin, { vin = it }, label = "Şasi (VIN)")
    }
}

@Composable
fun DetailSheet(model: AppViewModel, id: String) {
    val p = LocalPalette.current
    val r = model.state.records.firstOrNull { it.id == id } ?: return
    val cat = Category.of(r.category)
    val currency = model.state.prefs.currency
    val ex = r.extra
    var confirm by remember { mutableStateOf(false) }

    val rows = buildList {
        add("Tarih" to formatDate(r.date))
        add("Kilometre" to "${formatNumber(r.odometer)} km")
        if (cat == Category.FUEL) {
            val mine = model.state.records.filter { it.vehicleId == r.vehicleId }
            distanceSincePreviousFill(mine, r.id)?.let { add("Önceki Alımdan Beri" to "${formatNumber(it)} km") }
            fillConsumption(mine, r.id)?.let {
                add("Tüketim" to "${formatNumber(it.litersPer100, 1)} L / 100 km")
                add("Yakıt Maliyeti" to "$currency${formatNumber(it.costPerKm, 2)} / km")
            }
        }
        add("İstasyon / Servis" to r.place.ifBlank { "-" })
        ex.liters?.takeIf { it > 0 }?.let { add("Litre" to "${formatNumber(it, 2)} L") }
        ex.unitPrice?.takeIf { it > 0 }?.let { add("Birim Fiyat" to "$currency${formatNumber(it, 2)} / L") }
        if (cat == Category.FUEL) add("Depo" to if (ex.fullTank != false) "Tam dolduruldu" else "Kısmi alım")
        ex.location?.let { loc ->
            val at = if (loc.lat != null && loc.lng != null) " (%.4f, %.4f)".format(java.util.Locale.US, loc.lat, loc.lng) else ""
            add("Alım Konumu" to loc.label.ifBlank { "Kaydedilen Konum" } + at)
        }
        ex.partBrand?.let { add((if (cat == Category.TIRE) "Lastik Markası" else "Parça Markası") to it) }
        ex.tireSize?.let { add("Ebat" to it) }
        ex.tireSeason?.let { add("Mevsim" to it) }
        if (cat == Category.TIRE) ex.qty?.let { add("Adet" to "$it") }
        ex.warrantyMonths?.takeIf { it > 0 }?.let { add("Garanti Süresi" to "$it Ay") }
        ex.symptom?.takeIf { it.isNotBlank() }?.let { add("Belirti" to it) }
        ex.action?.takeIf { it.isNotBlank() }?.let { add((if (cat == Category.PART) "Arıza / Neden" else "Yapılan İşlem") to it) }
        ex.nextKm?.let { add("Sonraki Bakım" to "${formatNumber(it)} km") }
        ex.faultRatio?.let { add("Kusur Durumu" to it) }
        ex.insurance?.let { add("Sigorta / Kasko" to it) }
        zoneStatusesOf(r).takeIf { it.isNotEmpty() }?.let { zones ->
            add("İşaretlenen Parçalar" to zones.entries.joinToString { "${DAMAGE_ZONES[it.key] ?: it.key} (${it.value.label})" })
        }
    }

    BottomSheet("Kayıt Detayı", { model.sheet = null }, footer = {
        if (confirm) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton("Vazgeç", Modifier.weight(1f)) { confirm = false }
                DangerButton("Kaydı Sil", Modifier.weight(1f)) { model.deleteRecord(r.id) }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button("Sil", Modifier.weight(1f), background = p.dangerSoft, content = p.danger) { confirm = true }
                SecondaryButton("Düzenle", Modifier.weight(1f)) { model.sheet = Sheet.Form(RecordDraft.edit(model.vehicle, r, model.today)) }
                Button("Tamam", Modifier.weight(1f)) { model.sheet = null }
            }
        }
    }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(cat.icon, cat.color(p), cat.soft(p), 48.dp)
            Column(Modifier.weight(1f)) {
                Muted(cat.label, 12, weight = FontWeight.Bold)
                Label(r.title, 16, FontWeight.ExtraBold)
            }
            Label(model.money(r.amount), 18, FontWeight.ExtraBold, p.accent)
        }
        Column(Modifier.fillMaxWidth().box(p.surface2, p.border).padding(14.dp), Arrangement.spacedBy(8.dp)) {
            rows.forEachIndexed { i, (label, value) ->
                if (i >= 3) HorizontalDivider(color = p.border)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Muted(label, 12)
                    Label(value, 12, FontWeight.Bold, modifier = Modifier.weight(1f), align = TextAlign.End)
                }
            }
        }
        if (r.notes.isNotBlank()) {
            Column {
                Muted("Notlar", 12, Modifier.padding(bottom = 4.dp), weight = FontWeight.SemiBold)
                Label(r.notes, 12, modifier = Modifier.fillMaxWidth().box(p.surface2, p.border).padding(12.dp))
            }
        }
    }
}
