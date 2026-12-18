package com.otokutuk.app.scan

import com.otokutuk.app.domain.TR
import java.time.LocalDate
import kotlin.math.abs

data class Receipt(
    val station: String? = null,
    val date: LocalDate? = null,
    val liters: Double? = null,
    val unitPrice: Double? = null,
    val amount: Double? = null,
) {
    val isEmpty get() = liters == null && unitPrice == null && amount == null
    val title get() = station?.let { "$it Akaryakıt" }
}

/** Extracts the fuel purchase from the text lines of a Turkish fuel station receipt. */
object ReceiptParser {
    private val NUMBER = Regex("""\d{1,3}(?:[.\s]\d{3})+,\d{1,3}|\d+[.,]\d{1,3}|\d+""")
    private val DATE = Regex("""\b(\d{1,2})[./-](\d{1,2})[./-](20\d{2}|\d{2})\b""")
    private val LITERS = Regex("""(\d+[.,]\d{1,3})\s*(?:LT|L[İI]TRE|LITRE|L)\b""")
    private val UNIT = Regex("""(?:B[İI]R[İI]M\s*F[İI]YAT[Iİ]?|F[İI]YAT|TL\s*/\s*L[T]?|\bX)\s*[:=]?\s*[*₺]?\s*(\d+[.,]\d{1,3})""")
    private val BRANDS = listOf(
        "OPET" to "Opet", "SHELL" to "Shell", "PETROL OF" to "Petrol Ofisi", "PETROLOF" to "Petrol Ofisi",
        "TOTAL" to "TotalEnergies", "AYTEM" to "Aytemiz", "LUKOIL" to "Lukoil", "ALPET" to "Alpet",
        "KADOOIL" to "Kadoil", "KADOIL" to "Kadoil", "SUNPET" to "Sunpet", "MOIL" to "Moil",
    )

    private fun number(s: String): Double? {
        var t = s.replace(" ", "")
        t = if (',' in t) t.replace(".", "").replace(',', '.') else t
        return t.toDoubleOrNull()
    }

    fun parse(lines: List<String>): Receipt {
        // Dotted capital İ is folded to I so that one spelling of each keyword is enough.
        val up = lines.map { it.uppercase(TR).replace('İ', 'I') }
        val all = up.joinToString("\n")

        val station = BRANDS.firstOrNull { it.first in all }?.second
            ?: if (Regex("""\b(BP|PO)\b""").containsMatchIn(all)) (if (Regex("""\bBP\b""").containsMatchIn(all)) "BP" else "Petrol Ofisi") else null

        val date = DATE.findAll(all).firstNotNullOfOrNull { m ->
            val (d, mo, y) = m.destructured
            runCatching { LocalDate.of(if (y.length == 2) 2000 + y.toInt() else y.toInt(), mo.toInt(), d.toInt()) }.getOrNull()
        }

        var liters = up.firstNotNullOfOrNull { LITERS.find(it.replace(Regex("""TL\s*/\s*LT?"""), " "))?.groupValues?.get(1)?.let(::number) }
        var unit = up.firstNotNullOfOrNull { UNIT.find(it)?.groupValues?.get(1)?.let(::number) }

        val totals = up.filter { ("TOPLAM" in it || "TUTAR" in it) && "KDV" !in it }
        var amount = totals.flatMap { line -> NUMBER.findAll(line).mapNotNull { number(it.value) }.toList() }.maxOrNull()

        // Fill in whichever of the three values is missing.
        val l = liters
        val u = unit
        val a = amount
        if (l == null && u != null && u > 0 && a != null) liters = round2(a / u)
        if (unit == null && l != null && l > 0 && a != null) unit = round2(a / l)
        if (amount == null && l != null && u != null) amount = round2(l * u)
        // A total that disagrees wildly with litres x price is a misread line.
        if (liters != null && unit != null && amount != null && abs(liters * unit - amount) > amount * 0.05) {
            amount = round2(liters * unit)
        }
        return Receipt(station, date, liters, unit, amount)
    }

    private fun round2(d: Double) = Math.round(d * 100) / 100.0
}
