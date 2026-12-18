package com.otokutuk.app.data

import java.text.Collator
import java.text.Normalizer
import java.util.Locale

/** Makes and models offered when adding a vehicle, sorted by name whatever the order in the file. */
object Catalog {
    fun parse(lines: List<String>): Map<String, List<String>> = lines
        .filter { it.isNotBlank() && !it.startsWith("#") }
        .associate { line ->
            // Split at the first ": " only: some model names contain a colon.
            line.substringBefore(": ") to line.substringAfter(": ").split(",").map { it.trim() }.filter { it.isNotEmpty() }
                .sortedWith(byName)
        }
        .toSortedMap(byName)

    /** Turkish alphabetical order, with numbers compared by value: 208 comes before 2008. */
    private val byName = Comparator<String> { a, b ->
        val collator = Collator.getInstance(Locale.forLanguageTag("tr-TR"))
        val left = CHUNK.findAll(a).map { it.value }.toList()
        val right = CHUNK.findAll(b).map { it.value }.toList()
        left.zip(right).firstNotNullOfOrNull { (x, y) ->
            val result = if (x[0].isDigit() && y[0].isDigit()) x.toBigInteger().compareTo(y.toBigInteger()) else collator.compare(x, y)
            result.takeIf { it != 0 }
        } ?: left.size.compareTo(right.size)
    }

    private val CHUNK = Regex("\\d+|\\D+")

    /** Ignores case and accents, so that "sahin" finds "Şahin" and "citroen" finds "Citroën". */
    private fun fold(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT).replace('ı', 'i')

    fun search(items: List<String>, query: String): List<String> {
        val q = fold(query.trim())
        return items.filter { q in fold(it) }
    }

    /** The listed spelling of [typed], or [typed] itself when the list does not have it. */
    fun canonical(items: List<String>, typed: String): String =
        items.firstOrNull { fold(it) == fold(typed.trim()) } ?: typed.trim()
}
