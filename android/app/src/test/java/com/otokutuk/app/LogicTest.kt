package com.otokutuk.app

import com.otokutuk.app.data.AppState
import com.otokutuk.app.data.Backup
import com.otokutuk.app.data.Catalog
import com.otokutuk.app.data.DemoData
import com.otokutuk.app.data.Extra
import com.otokutuk.app.data.Record
import com.otokutuk.app.domain.*
import com.otokutuk.app.scan.ReceiptParser
import com.otokutuk.app.ui.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class LogicTest {
    private val today = LocalDate.of(2026, 12, 18)
    private val state = DemoData.state()
    private val golf = state.recordsOf("v1")

    @Test fun periodTotals() {
        assertEquals(6806.0, computeMetrics(golf, Period.MONTH, today).periodTotal, 0.001)
        assertEquals(22091.0, computeMetrics(golf, Period.QUARTER, today).periodTotal, 0.001)
        assertEquals(37991.0, computeMetrics(golf, Period.ALL, today).periodTotal, 0.001)
    }

    @Test fun quarterCrossesYearBoundary() {
        val r = Record("x", "v1", "fuel", "t", "2026-11-30", amount = 1.0)
        assertEquals(1, filterByPeriod(listOf(r), Period.QUARTER, LocalDate.of(2027, 1, 5)).size)
    }

    @Test fun consumptionCountsPartialFills() {
        fun fill(km: Int, l: Double, full: Boolean) = Record("$km", "v", "fuel", "t", "2026-01-01", km, extra = Extra(liters = l, fullTank = full))
        val list = listOf(fill(1000, 50.0, true), fill(1300, 10.0, false), fill(1500, 20.0, true), fill(1600, 5.0, false))
        assertEquals(6.0, averageConsumption(list)!!, 0.001)
        assertNull(averageConsumption(list.take(1)))
    }

    @Test fun faultIsEnteredAsPartCauseAndTireIsNew() {
        assertFalse(Category.FAULT in Category.choosable)
        assertTrue(Category.TIRE in Category.choosable && Category.PART in Category.choosable)
        assertEquals(Category.FAULT, Category.of("fault")) // old records stay readable
    }

    @Test fun perFillDistanceAndCost() {
        fun fill(km: Int, l: Double, cost: Double, full: Boolean) = Record("$km", "v", "fuel", "t", "2026-01-01", km, cost, extra = Extra(liters = l, fullTank = full))
        val list = listOf(fill(1000, 50.0, 2500.0, true), fill(1300, 10.0, 500.0, false), fill(1500, 20.0, 1100.0, true))
        assertNull(distanceSincePreviousFill(list, "1000"))
        assertEquals(300, distanceSincePreviousFill(list, "1300"))
        val c = fillConsumption(list, "1500")!!
        assertEquals(500, c.distanceKm)
        assertEquals(6.0, c.litersPer100, 0.001)
        assertEquals(3.2, c.costPerKm, 0.001)
        assertNull(fillConsumption(list, "1300"))
    }

    @Test fun consumptionNeedsLitresOfEveryFill() {
        fun fill(km: Int, l: Double?) = Record("$km", "v", "fuel", "t", "2026-01-01", km, extra = Extra(liters = l, fullTank = true))
        assertNull(averageConsumption(listOf(fill(1000, 50.0), fill(1500, null), fill(2000, 30.0))))
        assertNull(averageConsumption(listOf(fill(1000, 50.0), fill(1500, null))))
        // The first full tank only marks the starting point, so its litres are not needed.
        assertEquals(6.0, averageConsumption(listOf(fill(1000, null), fill(1500, 30.0)))!!, 0.001)
    }

    @Test fun distanceSpansRecordedReadings() {
        fun at(km: Int) = Record("$km", "v", "fuel", "t", "2026-01-01", km)
        val today = java.time.LocalDate.of(2026, 1, 15)
        assertEquals(10187, computeMetrics(listOf(at(30360), at(0), at(40547)), Period.ALL, today).distanceKm)
        assertEquals(0, computeMetrics(listOf(at(30360)), Period.ALL, today).distanceKm)
    }

    @Test fun periodFiguresStartFromTheLastReadingBeforeIt() {
        fun fill(km: Int, date: String, l: Double) =
            Record("$km", "v", "fuel", "t", date, km, amount = l * 10, extra = Extra(liters = l, fullTank = true))
        val list = listOf(fill(1000, "2025-09-01", 40.0), fill(1500, "2025-11-20", 45.0), fill(2000, "2026-01-05", 30.0))
        val today = java.time.LocalDate.of(2026, 1, 15)
        val month = computeMetrics(list, Period.MONTH, today)
        assertEquals(500, month.distanceKm)
        assertEquals(6.0, month.avgFuel!!, 0.001)
        assertEquals(0.6, month.costPerKm!!, 0.001)
        val quarter = computeMetrics(list, Period.QUARTER, today)
        assertEquals(1000, quarter.distanceKm)
        assertEquals(7.5, quarter.avgFuel!!, 0.001)
        assertEquals(0, computeMetrics(list.take(2), Period.MONTH, today).distanceKm)
    }

    @Test fun dateRangesOfTheRecordList() {
        val list = listOf("2025-12-31", "2026-01-01", "2026-07-31", "2026-08-01", "2026-10-01", "2026-12-20")
            .map { Record(it, "v", "fuel", "t", it, 0) }
        val today = java.time.LocalDate.of(2026, 12, 20)
        fun count(r: DateRange, a: String = "", b: String = "") = filterByRange(list, r, today, a, b).size
        assertEquals(1, count(DateRange.MONTH))
        assertEquals(2, count(DateRange.LAST_3))
        assertEquals(4, count(DateRange.LAST_6))
        assertEquals(5, count(DateRange.YEAR))
        assertEquals(6, count(DateRange.ALL))
        assertEquals(6, count(DateRange.CUSTOM))
        assertEquals(3, count(DateRange.CUSTOM, "2026-07-31", "2026-10-01"))
        assertEquals(3, count(DateRange.CUSTOM, "2026-10-01", "2026-07-31"))
        assertEquals(2, count(DateRange.CUSTOM, "2026-10-01"))
    }

    @Test fun odometerMayNotRunBackwards() {
        fun entry(km: Int, date: String = "2026-12-18", category: String = "fuel", id: String = "new") =
            Record(id, "v1", category, "t", date, km)
        assertEquals("r1", odometerConflict(golf, entry(68419))?.id)
        assertNull(odometerConflict(golf, entry(68420)))
        for (c in listOf("maintenance", "repair", "fault", "part")) assertNotNull(odometerConflict(golf, entry(1, category = c)))
        assertNull(odometerConflict(golf, entry(1, category = "accident")))
        // A back-dated receipt only has to respect what came before its own date.
        assertNull(odometerConflict(golf, entry(60500, "2026-10-10")))
        assertNotNull(odometerConflict(golf, entry(60000, "2026-10-10")))
        // Editing the latest record does not compare it with itself.
        assertNull(odometerConflict(golf, entry(68000, "2026-12-14", id = "r1")))
    }

    @Test fun emptyStateLoadsButIsNotABackup() {
        val text = Backup.encode(AppState())
        assertTrue(Backup.decode(text, allowEmpty = true).vehicles.isEmpty())
        assertThrows(IllegalArgumentException::class.java) { Backup.decode(text) }
    }

    @Test fun keptDataComesBackWithoutUndoingLaterWork() {
        val left = state.copy(vehicles = state.vehicles.drop(1), records = state.records.filter { it.vehicleId != "v1" })
        val lost = lostBetween(state, left, 0)!!
        assertEquals(listOf("v1"), lost.vehicles.map { it.id })
        val later = left.copy(records = left.records + Record("new", "v2", "fuel", "t", "2026-12-18"))
        val back = restoreTrash(later, listOf(lost))
        assertEquals(state.records.size + 1, back.records.size)
        assertEquals(2, back.vehicles.size)
        assertNull(lostBetween(state, state, 0))
        // Restoring after everything was wiped picks an active vehicle again.
        assertEquals("v1", restoreTrash(AppState(), listOf(lostBetween(state, AppState(), 0)!!)).activeVehicleId)
    }

    @Test fun keptDataExpiresAfterSevenDays() {
        val entry = TrashEntry(1_000)
        val week = 7 * 24 * 60 * 60 * 1000L
        assertEquals(1, listOf(entry).unexpired(1_000 + week - 1).size)
        assertTrue(listOf(entry).unexpired(1_000 + week).isEmpty())
    }

    @Test fun vehicleCatalogue() {
        val catalog = Catalog.parse(java.io.File("src/main/assets/arac_listesi.txt").readLines())
        assertEquals(listOf("T10F", "T10X"), catalog["Togg"])
        assertEquals("Alfa Romeo", catalog.keys.first())
        val peugeot = catalog.getValue("Peugeot")
        assertTrue(peugeot.indexOf("208") < peugeot.indexOf("2008"))
        val makes = catalog.keys.toList()
        assertTrue(makes.indexOf("Seat") < makes.indexOf("Skoda"))
        assertTrue("Egea Sedan" in catalog.getValue("Fiat"))
        assertTrue("e:Ny1" in catalog.getValue("Honda"))
        assertEquals(listOf("Şahin"), Catalog.search(catalog.getValue("Tofaş"), "sahin"))
        assertEquals("Citroen", Catalog.canonical(catalog.keys.toList(), " citroën "))
        assertEquals("Yeni Marka", Catalog.canonical(catalog.keys.toList(), "Yeni Marka"))
        catalog.forEach { (make, models) -> assertEquals(make, models.size, models.toSet().size) }
    }

    @Test fun everyCategoryHasItsOwnColourInEveryTheme() {
        PALETTES.forEach { p -> assertEquals(p.id, Category.entries.size, Category.entries.map { it.color(p) }.toSet().size) }
    }

    @Test fun mainButtonsUseTheThemesOwnColour() {
        // These two set a main-button fill that differs from the accent on purpose.
        PALETTES.filter { it.id !in setOf("crimson-sport", "service-ledger") }.forEach { assertEquals(it.id, it.accent, it.fill) }
        assertNotEquals(PALETTES.first { it.id == "service-ledger" }.accent, PALETTES.first { it.id == "service-ledger" }.fill)
    }

    @Test fun systemThemeFollowsThePhone() {
        assertFalse(paletteOf(SYSTEM_THEME, systemDark = false).dark)
        assertTrue(paletteOf(SYSTEM_THEME, systemDark = true).dark)
        assertEquals("ocean-navy", paletteOf("ocean-navy", systemDark = false).id)
    }

    @Test fun highestDamageRankWins() {
        fun hit(status: String) = Record(status, "v", "accident", "t", "2026-01-01", extra = Extra(zoneStatuses = mapOf("hood" to status)))
        assertEquals(DamageStatus.REPLACED, mergeZones(listOf(hit("painted"), hit("replaced"), hit("local-paint")))["hood"])
    }

    @Test fun alertThresholds() {
        val v = state.vehicles[0]
        assertTrue(hasAlert(v, today))
        assertFalse(hasAlert(v.copy(nextServiceKm = v.odometer + 2501), today.minusDays(10)))
        assertTrue(hasAlert(v.copy(nextServiceKm = v.odometer + 9000), LocalDate.of(2026, 12, 15)))
    }

    @Test fun backupRoundTripAndWebCompatibility() {
        assertEquals(state, Backup.decode(Backup.encode(state)))
        val web = """{"app":"OtoKütük","version":2,"data":{"theme":"ocean-navy","dashboardPeriod":"month","activeVehicleId":"v1",
            "vehicles":[{"id":"v1","plate":"34 A 1","brand":"B","model":"M","year":2020,"odometer":10}],
            "records":[{"id":"r","vehicleId":"v1","category":"maintenance","title":"t","date":"2026-01-02","amount":5,"extra":{"nextKm":null}}]}}"""
        assertEquals("ocean-navy", Backup.decode(web).theme)
        assertThrows(Exception::class.java) { Backup.decode("""{"foo":1}""") }
    }

    @Test fun csvNeutralisesFormulas() {
        val csv = Backup.csv(listOf(Record("r", "v", "fuel", "=1+1", "2026-01-01", 5, 10.5))) { "Yakıt" }
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.endsWith("2026-01-01;Yakıt;\"'=1+1\";5;10,5;\"\";\"\""))
    }

    @Test fun decimalInput() {
        assertEquals(2056.56, parseDecimal("2.056,56")!!, 0.001)
        assertEquals(49.2, parseDecimal("49.2")!!, 0.001)
        assertNull(parseDecimal("abc"))
    }

    @Test fun parsesReceipt() {
        val r = ReceiptParser.parse(
            listOf("OPET ÇEKMEKÖY", "TARİH: 14.12.2026  SAAT 18:22", "KURŞUNSUZ 95", "41,80 LT X 49,20", "TOPKDV *342,76", "TOPLAM *2.056,56"),
        )
        assertEquals("Opet", r.station)
        assertEquals(LocalDate.of(2026, 12, 14), r.date)
        assertEquals(41.80, r.liters!!, 0.001)
        assertEquals(49.20, r.unitPrice!!, 0.001)
        assertEquals(2056.56, r.amount!!, 0.001)
    }

    @Test fun derivesMissingUnitPrice() {
        val r = ReceiptParser.parse(listOf("SHELL", "MİKTAR: 40,00 LİTRE", "TOPLAM TUTAR 2.000,00 TL"))
        assertEquals(50.0, r.unitPrice!!, 0.001)
    }

    @Test fun unreadableReceiptIsEmpty() = assertTrue(ReceiptParser.parse(listOf("MERHABA")).isEmpty)
}
