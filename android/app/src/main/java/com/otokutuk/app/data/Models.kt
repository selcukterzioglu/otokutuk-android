package com.otokutuk.app.data

import kotlinx.serialization.Serializable

/** Field names match the web prototype's JSON so that its backups can be restored here. */
@Serializable
data class Vehicle(
    val id: String,
    val plate: String,
    val brand: String,
    val model: String,
    val year: Int = 2024,
    val fuelType: String = "Benzin",
    val odometer: Int = 0,
    val nextServiceKm: Int = 0,
    val insuranceDate: String = "",
    val inspectionDate: String = "",
    val kaskoDate: String = "",
    val vin: String = "",
    /** Base64 JPEG, empty when there is no photo. */
    val photo: String = "",
)

@Serializable
data class GeoLocation(val label: String = "", val lat: Double? = null, val lng: Double? = null)

@Serializable
data class Extra(
    val liters: Double? = null,
    val unitPrice: Double? = null,
    val fullTank: Boolean? = null,
    val location: GeoLocation? = null,
    val partName: String? = null,
    val partBrand: String? = null,
    val qty: Int? = null,
    val labor: Double? = null,
    val warrantyMonths: Int? = null,
    val symptom: String? = null,
    val action: String? = null,
    val status: String? = null,
    val serviceType: String? = null,
    val nextKm: Int? = null,
    val faultRatio: String? = null,
    val insurance: String? = null,
    val zones: List<String>? = null,
    val zoneStatuses: Map<String, String>? = null,
    val reportNo: String? = null,
    val tireSize: String? = null,
    val tireSeason: String? = null,
)

@Serializable
data class Record(
    val id: String,
    val vehicleId: String,
    val category: String,
    val title: String,
    val date: String,
    val odometer: Int = 0,
    val amount: Double = 0.0,
    val place: String = "",
    val notes: String = "",
    val extra: Extra = Extra(),
)

@Serializable
data class Prefs(
    val currency: String = "₺",
    val distanceUnit: String = "km",
    val fuelUnit: String = "L/100km",
    val notifications: Boolean = true,
)

@Serializable
data class AppState(
    val theme: String = "pure-light",
    val activeVehicleId: String = "",
    val prefs: Prefs = Prefs(),
    val vehicles: List<Vehicle> = emptyList(),
    val records: List<Record> = emptyList(),
) {
    val activeVehicle: Vehicle get() = vehicles.firstOrNull { it.id == activeVehicleId } ?: vehicles.first()

    fun recordsOf(vehicleId: String): List<Record> = records
        .filter { it.vehicleId == vehicleId }
        .sortedWith(compareByDescending<Record> { it.date }.thenByDescending { it.odometer })
}
