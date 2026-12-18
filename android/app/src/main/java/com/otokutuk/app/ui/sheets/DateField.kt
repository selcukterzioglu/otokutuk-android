package com.otokutuk.app.ui.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.otokutuk.app.domain.formatDate
import com.otokutuk.app.domain.parseDate
import com.otokutuk.app.ui.*
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(label: String, value: String, modifier: Modifier = Modifier, onChange: (String) -> Unit) {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    Column(modifier) {
        Muted(label, 12, Modifier.padding(bottom = 4.dp), weight = FontWeight.SemiBold)
        Box(
            Modifier.fillMaxWidth().heightIn(min = 44.dp).box(p.surface2, p.border)
                .clickable(onClickLabel = "$label seç") { open = true }.padding(horizontal = 12.dp, vertical = 10.dp),
            Alignment.CenterStart,
        ) { Label(if (value.isBlank()) "Seçin" else formatDate(value), 15) }
    }
    if (open) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = parseDate(value)?.atStartOfDay()?.toInstant(ZoneOffset.UTC)?.toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    picker.selectedDateMillis?.let { onChange(LocalDate.ofEpochDay(it / 86_400_000).toString()) }
                    open = false
                }) { Text("Tamam") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Vazgeç") } },
        ) { DatePicker(picker) }
    }
}
