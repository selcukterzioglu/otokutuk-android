package com.otokutuk.app.ui

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.otokutuk.app.data.*
import com.otokutuk.app.domain.*
import com.otokutuk.app.ui.sheets.RecordDraft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

enum class Tab(val label: String, val icon: Int) {
    DASHBOARD("Özet", com.otokutuk.app.R.drawable.ic_layout_dashboard),
    RECORDS("Kayıtlar", com.otokutuk.app.R.drawable.ic_receipt_text),
    VEHICLE("Araç", com.otokutuk.app.R.drawable.ic_wrench),
    SETTINGS("Ayarlar", com.otokutuk.app.R.drawable.ic_settings),
}

sealed interface Sheet {
    data object NewRecord : Sheet
    data object Terms : Sheet
    data object FontLicenses : Sheet
    data object Filters : Sheet
    data object Odometer : Sheet
    data object Alerts : Sheet
    data object Vehicles : Sheet
    data class VehicleEdit(val id: String?) : Sheet
    data class Confirm(val action: Danger) : Sheet
    data class Detail(val recordId: String) : Sheet
    data class Form(val draft: RecordDraft) : Sheet
}

/** Actions that destroy data and so need confirmation and the screen lock. */
sealed interface Danger {
    data object Reset : Danger
    data class DeleteVehicle(val id: String) : Danger
    data class Import(val state: AppState) : Danger
}

data class Toast(val message: String, val icon: Int)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)

    var state by mutableStateOf(store.load())
        private set
    var today: LocalDate by mutableStateOf(LocalDate.now())
    var trash by mutableStateOf(store.loadTrash(System.currentTimeMillis()))
        private set

    var tab by mutableStateOf(Tab.DASHBOARD)
    var sheet by mutableStateOf<Sheet?>(null)
    var toast by mutableStateOf<Toast?>(null)
        private set

    var period by mutableStateOf(Period.MONTH)
    var vehicleTab by mutableIntStateOf(0)
    var selectedZone by mutableStateOf<String?>(null)
    var filter by mutableStateOf<String?>(null)
    var range by mutableStateOf(DateRange.ALL)
    var rangeStart by mutableStateOf("")
    var rangeEnd by mutableStateOf("")
    var sort by mutableStateOf(Sort.DATE)
    var search by mutableStateOf("")

    private var toastJob: Job? = null

    val vehicle: Vehicle get() = state.activeVehicle
    val records: List<Record> get() = state.recordsOf(vehicle.id)

    fun money(value: Double): String = state.prefs.currency + formatNumber(value)

    fun update(transform: (AppState) -> AppState) {
        Snapshot.withMutableSnapshot { state = transform(state) }
        store.save(state)
    }

    fun show(message: String, icon: Int = com.otokutuk.app.R.drawable.ic_check_circle_2) {
        toast = Toast(message, icon)
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            delay(2400)
            toast = null
        }
    }

    private fun updateVehicle(id: String, transform: (Vehicle) -> Vehicle) =
        update { s -> s.copy(vehicles = s.vehicles.map { if (it.id == id) transform(it) else it }) }

    fun setOdometer(km: Int) {
        updateVehicle(vehicle.id) { it.copy(odometer = km) }
        sheet = null
        show("Kilometre ${formatNumber(km)} km yapıldı", com.otokutuk.app.R.drawable.ic_gauge)
    }

    fun saveRecord(record: Record, isEdit: Boolean) {
        update { s ->
            val records = if (isEdit) s.records.map { if (it.id == record.id) record else it } else listOf(record) + s.records
            val vehicles = s.vehicles.map { v ->
                if (v.id != record.vehicleId) return@map v
                val odometer = maxOf(v.odometer, record.odometer)
                val next = record.extra.nextKm?.takeIf { record.category == "maintenance" && it > odometer }
                v.copy(odometer = odometer, nextServiceKm = next ?: v.nextServiceKm)
            }
            s.copy(records = records, vehicles = vehicles)
        }
        sheet = null
        show(if (isEdit) "Kayıt güncellendi" else "Kayıt başarıyla eklendi")
    }

    fun deleteRecord(id: String) {
        update { s -> s.copy(records = s.records.filterNot { it.id == id }) }
        sheet = null
        show("Kayıt silindi", com.otokutuk.app.R.drawable.ic_trash_2)
    }

    fun selectVehicle(id: String) {
        update { it.copy(activeVehicleId = id) }
        selectedZone = null
        sheet = null
        show("Aktif araç değiştirildi", com.otokutuk.app.R.drawable.ic_car_front)
    }

    fun saveVehicle(v: Vehicle) {
        val exists = state.vehicles.any { it.id == v.id }
        update { s ->
            s.copy(
                vehicles = if (exists) s.vehicles.map { if (it.id == v.id) v else it } else s.vehicles + v,
                activeVehicleId = v.id,
            )
        }
        selectedZone = null
        sheet = null
        show(if (exists) "${v.plate} güncellendi" else "${v.plate} eklendi")
    }

    fun purgeTrash() {
        trash = store.loadTrash(System.currentTimeMillis())
    }

    /** Runs a confirmed destructive action, first keeping what it destroys if [keep] is set. */
    fun perform(action: Danger, keep: Boolean) {
        val old = state
        val new = when (action) {
            Danger.Reset -> AppState(theme = old.theme)
            is Danger.Import -> action.state
            is Danger.DeleteVehicle -> {
                val left = old.vehicles.filterNot { it.id == action.id }
                if (left.isEmpty()) return
                old.copy(
                    vehicles = left,
                    records = old.records.filterNot { it.vehicleId == action.id },
                    activeVehicleId = if (old.activeVehicleId == action.id) left.first().id else old.activeVehicleId,
                )
            }
        }
        val lost = if (keep) lostBetween(old, new, System.currentTimeMillis()) else null
        val kept = when {
            lost != null -> trash + lost
            !keep && action == Danger.Reset -> emptyList()
            else -> trash
        }
        // The copy is written before the data goes, so an interruption cannot lose both.
        store.saveTrash(kept)
        trash = kept
        update { new }
        selectedZone = null
        when (action) {
            Danger.Reset -> {
                sheet = null
                tab = Tab.DASHBOARD
                show("Tüm veriler silindi", com.otokutuk.app.R.drawable.ic_trash_2)
            }
            is Danger.DeleteVehicle -> {
                sheet = Sheet.Vehicles
                show("Araç silindi", com.otokutuk.app.R.drawable.ic_trash_2)
            }
            is Danger.Import -> {
                sheet = null
                show("Yedek başarıyla yüklendi")
            }
        }
    }

    fun restoreDeleted() {
        purgeTrash()
        if (trash.isEmpty()) return
        update { restoreTrash(it, trash) }
        store.saveTrash(emptyList())
        trash = emptyList()
        show("Silinen veriler geri getirildi", com.otokutuk.app.R.drawable.ic_rotate_ccw)
    }

    private fun write(uri: Uri, text: () -> String, done: String, icon: Int) = viewModelScope.launch {
        val content = text()
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use { it.write(content.encodeToByteArray()) }
            }.isSuccess
        }
        if (ok) show(done, icon) else show("Dosya yazılamadı", com.otokutuk.app.R.drawable.ic_triangle_alert)
    }

    fun exportCsv(uri: Uri) = write(uri, { Backup.csv(records) { Category.of(it).label } }, "CSV raporu kaydedildi", com.otokutuk.app.R.drawable.ic_download)

    fun exportBackup(uri: Uri) = write(uri, { Backup.encode(state) }, "JSON yedeği kaydedildi", com.otokutuk.app.R.drawable.ic_file_code)

    fun importBackup(uri: Uri) = viewModelScope.launch {
        val restored = withContext(Dispatchers.IO) {
            runCatching {
                Backup.decode(getApplication<Application>().contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() })
            }.getOrNull()
        }
        if (restored == null) {
            show("Geçersiz yedek dosyası", com.otokutuk.app.R.drawable.ic_triangle_alert)
        } else if (state.vehicles.isEmpty()) {
            // Nothing to overwrite, so nothing to confirm.
            update { restored }
            show("Yedek başarıyla yüklendi")
        } else {
            sheet = Sheet.Confirm(Danger.Import(restored))
        }
    }
}
