package com.otokutuk.app.domain

import com.otokutuk.app.data.AppState
import com.otokutuk.app.data.Record
import com.otokutuk.app.data.Vehicle
import kotlinx.serialization.Serializable

/** What one destructive action removed or overwritten, kept so that it can be brought back. */
@Serializable
data class TrashEntry(val deletedAt: Long, val vehicles: List<Vehicle> = emptyList(), val records: List<Record> = emptyList())

const val TRASH_DAYS = 7
private const val DAY_MS = 24L * 60 * 60 * 1000

fun TrashEntry.expiresAt() = deletedAt + TRASH_DAYS * DAY_MS

fun List<TrashEntry>.unexpired(now: Long) = filter { it.expiresAt() > now }

/** Vehicles and records of [old] that are missing from, or different in, [new]. Null if nothing is lost. */
fun lostBetween(old: AppState, new: AppState, now: Long): TrashEntry? {
    val vehicles = old.vehicles - new.vehicles.toSet()
    val records = old.records - new.records.toSet()
    return TrashEntry(now, vehicles, records).takeIf { vehicles.isNotEmpty() || records.isNotEmpty() }
}

/** Puts the kept items back. Anything added since is left alone; a later entry wins over an earlier one. */
fun restoreTrash(current: AppState, trash: List<TrashEntry>): AppState {
    val vehicles = LinkedHashMap<String, Vehicle>()
    current.vehicles.forEach { vehicles[it.id] = it }
    val records = LinkedHashMap<String, Record>()
    current.records.forEach { records[it.id] = it }
    trash.sortedBy { it.deletedAt }.forEach { entry ->
        entry.vehicles.forEach { vehicles[it.id] = it }
        entry.records.forEach { records[it.id] = it }
    }
    return current.copy(
        activeVehicleId = current.activeVehicleId.takeIf { it in vehicles } ?: vehicles.keys.firstOrNull().orEmpty(),
        vehicles = vehicles.values.toList(),
        records = records.values.filter { it.vehicleId in vehicles },
    )
}
