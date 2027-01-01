package com.otokutuk.app.domain

import com.otokutuk.app.data.Record
import com.otokutuk.app.data.Vehicle
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.Locale

val TR: Locale = Locale.forLanguageTag("tr-TR")

const val SERVICE_ALERT_KM = 2500
const val DATE_ALERT_DAYS = 30

enum class Period { MONTH, QUARTER, ALL }
/** Date filter of the records list. */
enum class DateRange(val label: String) {
    MONTH("Bu Ay"), LAST_3("Son 3 Ay"), LAST_6("Son 6 Ay"), YEAR("Bu Yıl"), ALL("Hepsi"), CUSTOM("Özel")
}
enum class Sort(val label: String) { DATE("Yeni"), AMOUNT_DESC("Tutar ↓"), AMOUNT_ASC("Tutar ↑") }

enum class DamageStatus(val id: String, val label: String, val argb: Long) {
    ORIGINAL("original", "Orijinal", 0xFF94A3B8),
    LOCAL_PAINT("local-paint", "Lokal Boyalı", 0xFFF97316),
    PAINTED("painted", "Boyalı", 0xFF2563EB),
    REPLACED("replaced", "Değişen", 0xFFEF4444);

    companion object {
        fun of(id: String?) = entries.firstOrNull { it.id == id }
    }
}

val DAMAGE_ZONES: Map<String, String> = linkedMapOf(
    "front-bumper" to "Ön Tampon",
    "hood" to "Motor Kaputu",
    "roof" to "Tavan",
    "trunk" to "Bagaj Kapağı",
    "rear-bumper" to "Arka Tampon",
    "left-front-fender" to "Sol Ön Çamurluk",
    "left-front-door" to "Sol Ön Kapı",
    "left-rear-door" to "Sol Arka Kapı",
    "left-rear-fender" to "Sol Arka Çamurluk",
    "right-front-fender" to "Sağ Ön Çamurluk",
    "right-front-door" to "Sağ Ön Kapı",
    "right-rear-door" to "Sağ Arka Kapı",
    "right-rear-fender" to "Sağ Arka Çamurluk",
)

private val ZONE_ALIASES = mapOf(
    "left-front" to "left-front-fender",
    "right-front" to "right-front-fender",
    "left-rear" to "left-rear-fender",
    "right-rear" to "right-rear-fender",
    "left-doors" to "left-front-door",
    "right-doors" to "right-front-door",
)

fun zoneStatusesOf(record: Record): Map<String, DamageStatus> {
    val out = linkedMapOf<String, DamageStatus>()
    record.extra.zoneStatuses?.forEach { (zone, id) ->
        val status = DamageStatus.of(id)
        if (status != null && status != DamageStatus.ORIGINAL) out[ZONE_ALIASES[zone] ?: zone] = status
    }
    record.extra.zones?.forEach { out.putIfAbsent(ZONE_ALIASES[it] ?: it, DamageStatus.PAINTED) }
    return out
}

/** Cumulative expertise map: the highest ranked operation wins for every panel. */
fun mergeZones(accidents: List<Record>): Map<String, DamageStatus> {
    val out = linkedMapOf<String, DamageStatus>()
    accidents.forEach { record ->
        zoneStatusesOf(record).forEach { (zone, status) ->
            val current = out[zone]
            if (current == null || status.ordinal > current.ordinal) out[zone] = status
        }
    }
    return out
}

fun parseDate(iso: String): LocalDate? = runCatching { LocalDate.parse(iso) }.getOrNull()

fun daysUntil(iso: String, today: LocalDate): Int? =
    parseDate(iso)?.let { ChronoUnit.DAYS.between(today, it).toInt() }

/** Categories whose odometer reading may not run backwards. */
private val ODOMETER_CHECKED = setOf("fuel", "maintenance", "repair", "fault", "part", "tire")

/**
 * The earlier record that [entry] would contradict: the highest reading dated on or before it,
 * if that is above the entry's. Later-dated records are ignored so old receipts can still be added.
 */
fun odometerConflict(records: List<Record>, entry: Record): Record? {
    if (entry.category !in ODOMETER_CHECKED) return null
    val others = records.filter { it.id != entry.id && it.vehicleId == entry.vehicleId && it.date <= entry.date }
    return others.maxByOrNull { it.odometer }?.takeIf { it.odometer > entry.odometer }
}

fun warrantyMonthsLeft(record: Record, today: LocalDate): Int {
    val total = record.extra.warrantyMonths ?: 0
    val start = parseDate(record.date) ?: return 0
    val elapsed = ChronoUnit.MONTHS.between(YearMonth.from(start), YearMonth.from(today)).toInt()
    return (total - elapsed).coerceAtLeast(0)
}

fun kmToService(v: Vehicle) = v.nextServiceKm - v.odometer

fun serviceProgress(v: Vehicle): Float =
    (1f - kmToService(v).coerceAtLeast(0) / 10000f).coerceIn(0.06f, 1f)

fun hasAlert(v: Vehicle, today: LocalDate): Boolean =
    (v.nextServiceKm > 0 && kmToService(v) <= SERVICE_ALERT_KM) ||
        listOf(v.insuranceDate, v.kaskoDate, v.inspectionDate).any { d -> daysUntil(d, today)?.let { it <= DATE_ALERT_DAYS } == true }

fun filterByPeriod(records: List<Record>, period: Period, today: LocalDate): List<Record> {
    val thisMonth = YearMonth.from(today)
    val from = when (period) {
        Period.ALL -> return records
        Period.MONTH -> thisMonth
        Period.QUARTER -> thisMonth.minusMonths(2)
    }
    return records.filter { r ->
        val m = parseDate(r.date)?.let(YearMonth::from) ?: return@filter false
        m >= from && m <= thisMonth
    }
}

/**
 * "Last N months" counts the current month as one of them. [start] and [end] are ISO dates used only
 * by CUSTOM, both inclusive; a blank one leaves that side open.
 */
fun filterByRange(records: List<Record>, range: DateRange, today: LocalDate, start: String = "", end: String = ""): List<Record> {
    if (range == DateRange.ALL) return records
    val thisMonth = YearMonth.from(today)
    var from: LocalDate? = null
    var to: LocalDate? = thisMonth.atEndOfMonth()
    when (range) {
        DateRange.MONTH -> from = thisMonth.atDay(1)
        DateRange.LAST_3 -> from = thisMonth.minusMonths(2).atDay(1)
        DateRange.LAST_6 -> from = thisMonth.minusMonths(5).atDay(1)
        DateRange.YEAR -> { from = today.withDayOfYear(1); to = LocalDate.of(today.year, 12, 31) }
        else -> {
            from = parseDate(start)
            to = parseDate(end)
            // Dates picked the wrong way round still describe the same span.
            if (from != null && to != null && from > to) from = to.also { to = from }
        }
    }
    if (from == null && to == null) return records
    return records.filter { r ->
        val d = parseDate(r.date) ?: return@filter false
        (from == null || d >= from) && (to == null || d <= to)
    }
}

/** Fuel used over [distanceKm]: the basis of both the L/100 km and the cost per 100 km figures. */
data class Consumption(val distanceKm: Int, val liters: Double, val cost: Double) {
    val litersPer100 get() = liters / distanceKm * 100
    val costPerKm get() = cost / distanceKm
}

/**
 * Full-to-full method: litres bought after the first full tank up to the last full tank, divided by
 * the distance between them. Partial fills in between are counted.
 */
fun consumption(records: List<Record>): Consumption? {
    val fuel = records.filter { it.category == "fuel" }.sortedBy { it.odometer }
    val first = fuel.indexOfFirst { it.extra.fullTank != false }
    val last = fuel.indexOfLast { it.extra.fullTank != false }
    if (first < 0 || last <= first) return null
    val distance = fuel[last].odometer - fuel[first].odometer
    val fills = fuel.subList(first + 1, last + 1)
    // A fill with unknown litres would count its distance but not its fuel.
    if (fills.any { (it.extra.liters ?: 0.0) <= 0.0 }) return null
    val liters = fills.sumOf { it.extra.liters ?: 0.0 }
    return if (distance > 0 && liters > 0) Consumption(distance, liters, fills.sumOf { it.amount }) else null
}

fun averageConsumption(records: List<Record>): Double? = consumption(records)?.litersPer100

/** Kilometres since the fuel fill before [id]; null for the first fill or an unreadable odometer. */
fun distanceSincePreviousFill(records: List<Record>, id: String): Int? {
    val fuel = records.filter { it.category == "fuel" }.sortedBy { it.odometer }
    val i = fuel.indexOfFirst { it.id == id }
    if (i < 1) return null
    return (fuel[i].odometer - fuel[i - 1].odometer).takeIf { it > 0 && fuel[i - 1].odometer > 0 }
}

/** Consumption between the previous full tank and the full tank [id]; null for a partial fill or missing data. */
fun fillConsumption(records: List<Record>, id: String): Consumption? {
    val fuel = records.filter { it.category == "fuel" }.sortedBy { it.odometer }
    val i = fuel.indexOfFirst { it.id == id }
    if (i < 1 || fuel[i].extra.fullTank == false) return null
    val prev = fuel.subList(0, i).indexOfLast { it.extra.fullTank != false }
    return if (prev < 0) null else consumption(fuel.subList(prev, i + 1))
}

data class MonthTotal(val month: YearMonth, val total: Double)

data class Metrics(
    val periodTotal: Double,
    val periodCount: Int,
    val totalAll: Double,
    val avgFuel: Double?,
    /** Fuel spending per km over the same stretch as [avgFuel]. */
    val avgFuelCost: Double? = null,
    val costPerKm: Double?,
    val byCategory: Map<String, Double>,
    val trend: List<MonthTotal>,
    /** Kilometres driven in the selected period. */
    val distanceKm: Int = 0,
)

fun computeMetrics(records: List<Record>, period: Period, today: LocalDate): Metrics {
    val inPeriod = filterByPeriod(records, period, today)
    val totalAll = records.sumOf { it.amount }
    // The last reading before the period is where the period's driving starts.
    val ids = inPeriod.mapTo(HashSet()) { it.id }
    val firstDay = inPeriod.minOfOrNull { it.date }
    val earlier = if (firstDay == null) emptyList() else records.filter { it.id !in ids && it.date < firstDay }
    val readings = inPeriod.map { it.odometer }.filter { it > 0 }
    val start = earlier.map { it.odometer }.filter { it > 0 }.maxOrNull() ?: readings.minOrNull()
    val span = if (start != null && readings.isNotEmpty()) (readings.max() - start).coerceAtLeast(0) else 0
    // Full-to-full needs the last full tank before the period as its starting point.
    val anchor = earlier.filter { it.category == "fuel" && it.extra.fullTank != false }.maxByOrNull { it.odometer }
    val fuelRun = if (anchor == null) inPeriod else inPeriod + earlier.filter { it.odometer >= anchor.odometer }
    val run = consumption(fuelRun)
    val thisMonth = YearMonth.from(today)
    return Metrics(
        periodTotal = inPeriod.sumOf { it.amount },
        periodCount = inPeriod.size,
        totalAll = totalAll,
        distanceKm = span,
        avgFuel = run?.litersPer100,
        avgFuelCost = run?.costPerKm,
        costPerKm = if (span > 0) inPeriod.sumOf { it.amount } / span else null,
        byCategory = inPeriod.groupBy { it.category }.mapValues { e -> e.value.sumOf { it.amount } },
        trend = (5 downTo 0).map { back ->
            val month = thisMonth.minusMonths(back.toLong())
            MonthTotal(month, records.filter { it.date.startsWith(month.toString()) }.sumOf { it.amount })
        },
    )
}

private val MONTHS = listOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")

fun monthName(m: YearMonth) = MONTHS[m.monthValue - 1]
fun monthShort(m: YearMonth) = monthName(m).take(3)

fun formatDate(iso: String): String {
    val d = parseDate(iso) ?: return iso.ifBlank { "-" }
    return "${d.dayOfMonth} ${MONTHS[d.monthValue - 1].take(3)} ${d.year}"
}

fun formatNumber(value: Number, decimals: Int = 0): String = NumberFormat.getNumberInstance(TR).apply {
    minimumFractionDigits = decimals
    maximumFractionDigits = decimals
}.format(value)

/** Reads user input in either "49,20" or "49.20" form; "2.056,56" is understood as Turkish grouping. */
fun parseDecimal(text: String): Double? {
    var s = text.trim().replace(" ", "")
    if (',' in s) s = s.replace(".", "").replace(',', '.')
    return s.toDoubleOrNull()?.takeIf { it.isFinite() }
}
