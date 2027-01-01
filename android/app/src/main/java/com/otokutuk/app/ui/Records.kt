package com.otokutuk.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.otokutuk.app.R
import com.otokutuk.app.data.Record
import com.otokutuk.app.domain.*
import com.otokutuk.app.ui.sheets.BottomSheet
import com.otokutuk.app.ui.sheets.DateField
import java.time.YearMonth

@Composable
fun RecordsScreen(model: AppViewModel) {
    val p = LocalPalette.current
    val query = model.search.trim().lowercase(TR)
    val inRange = filterByRange(model.records, model.range, model.today, model.rangeStart, model.rangeEnd)
    val filtered = inRange.filter { r ->
        (model.filter == null || r.category == model.filter || (model.filter == Category.PART.id && r.category == Category.FAULT.id)) &&
            (query.isEmpty() || listOf(r.title, r.place, r.notes, Category.of(r.category).label).any { query in it.lowercase(TR) })
    }.let { list ->
        when (model.sort) {
            Sort.DATE -> list
            Sort.AMOUNT_DESC -> list.sortedByDescending { it.amount }
            Sort.AMOUNT_ASC -> list.sortedBy { it.amount }
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).padding(top = 14.dp), Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Input(
                model.search, { model.search = it }, Modifier.weight(1f), placeholder = "Yakıt, parça, servis ara...",
                leading = { Lucide(R.drawable.ic_search, 16.dp, p.muted) },
                trailing = if (model.search.isEmpty()) null else {
                    { Box(Modifier.clip(CircleShape).clickable { model.search = "" }) { Lucide(R.drawable.ic_x, 18.dp, p.muted, "Aramayı temizle") } }
                },
            )
            Row(
                Modifier.height(44.dp).box(p.surface, p.border).clickable(onClickLabel = "Sıralamayı değiştir") {
                    model.sort = Sort.entries[(model.sort.ordinal + 1) % Sort.entries.size]
                }.padding(horizontal = 12.dp),
                Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
            ) {
                Lucide(R.drawable.ic_arrow_up_down, 14.dp, p.accent)
                Label(model.sort.label, 12, FontWeight.Bold)
            }
        }

        val active = listOfNotNull(
            model.filter?.let { Category.of(it).short },
            model.range.takeIf { it != DateRange.ALL }?.label,
        )
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).box(if (active.isEmpty()) p.surface else p.accentSoft, if (active.isEmpty()) p.border else p.accent)
                .clickable(onClickLabel = "Filtreleri aç") { model.sheet = Sheet.Filters }.padding(horizontal = 12.dp),
            Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
        ) {
            Lucide(R.drawable.ic_list_filter, 16.dp, p.accent)
            Label("Filtrele", 12, FontWeight.Bold, p.accent)
            Muted(if (active.isEmpty()) "Tüm kayıtlar" else active.joinToString(" • "), 12, Modifier.weight(1f), maxLines = 1)
            Lucide(R.drawable.ic_chevron_down, 16.dp, p.muted)
        }

        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                val total = filtered.sumOf { it.amount }
                val fuel = filtered.filter { it.category == Category.FUEL.id }
                val fuelTotal = fuel.sumOf { it.amount }
                Column(Modifier.fillMaxWidth().box(p.surface, p.border).padding(horizontal = 14.dp, vertical = 10.dp), Arrangement.spacedBy(4.dp)) {
                    Row {
                        Muted("${filtered.size} kayıt listeleniyor", 12, Modifier.weight(1f), weight = FontWeight.Medium)
                        Label("Toplam: ${model.money(total)}", 12, FontWeight.ExtraBold, p.accent)
                    }
                    if (fuel.isNotEmpty()) {
                        val litres = fuel.sumOf { it.extra.liters ?: 0.0 }
                        Muted("Yakıt: ${model.money(fuelTotal)}" + if (litres > 0) " • ${formatNumber(litres, 2)} L" else "", 12)
                        if (fuel.size < filtered.size) Muted("Diğer giderler: ${model.money(total - fuelTotal)}", 12)
                    }
                }
            }
            if (filtered.isEmpty()) {
                item { EmptyCard("Sonuç bulunamadı. Arama kelimesini, kategoriyi veya tarih aralığını değiştirin.") }
            } else if (model.sort == Sort.DATE) {
                filtered.groupBy { r -> parseDate(r.date)?.let(YearMonth::from) }.forEach { (month, group) ->
                    item(key = "m-$month") {
                        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 6.dp)) {
                            Muted(month?.let { "${monthName(it)} ${it.year}".uppercase(TR) } ?: "DİĞER", 11, Modifier.weight(1f), weight = FontWeight.Bold)
                            Muted(model.money(group.sumOf { it.amount }), 11, weight = FontWeight.Bold)
                        }
                    }
                    items(group, key = Record::id) { r -> RecordCard(r, model::money, tripLine(model.records, r, model.state.prefs.currency)) { model.sheet = Sheet.Detail(r.id) } }
                }
            } else {
                items(filtered, key = Record::id) { r -> RecordCard(r, model::money, tripLine(model.records, r, model.state.prefs.currency)) { model.sheet = Sheet.Detail(r.id) } }
            }
        }
    }
}

/** Category and date range filters, opened from the records list. Changes apply at once. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FilterSheet(model: AppViewModel) {
    val p = LocalPalette.current
    val count = filterByRange(model.records, model.range, model.today, model.rangeStart, model.rangeEnd)
        .count { r -> model.filter == null || r.category == model.filter || (model.filter == Category.PART.id && r.category == Category.FAULT.id) }
    BottomSheet("Filtrele", { model.sheet = null }, footer = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton("Temizle", Modifier.weight(1f)) { model.filter = null; model.range = DateRange.ALL }
            Button("$count kaydı göster", Modifier.weight(2f)) { model.sheet = null }
        }
    }) {
        Muted("Kategori", 12, weight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            (listOf<Category?>(null) + Category.choosable).forEach { c ->
                val on = model.filter == c?.id
                Box(
                    Modifier.heightIn(min = 48.dp).box(if (on) p.fill else p.surface, if (on) null else p.border, CircleShape)
                        .clickable { model.filter = c?.id }.padding(horizontal = 16.dp),
                    Alignment.Center,
                ) { Label(c?.short ?: "Tümü", 12, FontWeight.SemiBold, if (on) p.onAccent else p.muted) }
            }
        }
        Muted("Tarih aralığı", 12, Modifier.padding(top = 4.dp), weight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DateRange.entries.forEach { range ->
                val on = model.range == range
                Box(
                    Modifier.heightIn(min = 48.dp).box(if (on) p.accentSoft else p.surface, if (on) p.accent else p.border, CircleShape)
                        .clickable { model.range = range }.padding(horizontal = 16.dp),
                    Alignment.Center,
                ) { Label(range.label, 12, FontWeight.SemiBold, if (on) p.accent else p.muted) }
            }
        }
        if (model.range == DateRange.CUSTOM) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateField("Başlangıç", model.rangeStart, Modifier.weight(1f)) { model.rangeStart = it }
                DateField("Bitiş", model.rangeEnd, Modifier.weight(1f)) { model.rangeEnd = it }
            }
        }
    }
}
