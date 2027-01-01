package com.otokutuk.app.ui

import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.otokutuk.app.R

private const val PRIVACY_URL = "https://selcukterzioglu.github.io/otokutuk/gizlilik/"

@Composable
fun SettingsScreen(model: AppViewModel) {
    val p = LocalPalette.current
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { it?.let(model::exportCsv) }
    val backup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(model::exportBackup) }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(model::importBackup) }

    ScreenColumn {
        Column {
            Label("Ayarlar", if (p.display != null) 24 else 18, FontWeight.Bold, family = p.display)
            Muted("Hazır temalar, uygulama tercihleri ve veri yedekleme.", 12)
        }
        SectionTitle("Görünüm & Temalar")
        ThemePicker(model)

        Card(Modifier.fillMaxWidth(), spacing = 10.dp) {
            SectionTitle("Uygulama Tercihleri")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Label("Para Birimi", 12, FontWeight.SemiBold)
                    Muted("Tüm tutarlarda kullanılan sembol")
                }
                val symbols = listOf("₺", "€", "$")
                Segmented(symbols, symbols.indexOf(model.state.prefs.currency), Modifier.width(132.dp)) { i ->
                    model.update { it.copy(prefs = it.prefs.copy(currency = symbols[i])) }
                }
            }
            HorizontalDivider(color = p.border)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Label("Hatırlatma Bildirimleri", 12, FontWeight.SemiBold)
                    Muted("Bakım, sigorta ve muayene uyarıları")
                }
                Toggle(model.state.prefs.notifications, "Hatırlatma bildirimleri") {
                    model.update { it.copy(prefs = it.prefs.copy(notifications = !it.prefs.notifications)) }
                }
            }
            HorizontalDivider(color = p.border)
            Column(Modifier.fillMaxWidth().clickable { model.sheet = Sheet.Terms }.padding(vertical = 4.dp)) {
                Label("Kullanım Şartları", 12, FontWeight.SemiBold)
                Muted("Son kullanıcı lisans sözleşmesini oku")
            }
            HorizontalDivider(color = p.border)
            Column(Modifier.fillMaxWidth().clickable { model.sheet = Sheet.Licenses }.padding(vertical = 4.dp)) {
                Label("Açık Kaynak ve Lisanslar", 12, FontWeight.SemiBold)
                Muted("MIT lisansı, kaynak kodu ve kullanılan bileşenler")
            }
            HorizontalDivider(color = p.border)
            val browser = LocalUriHandler.current
            Column(Modifier.fillMaxWidth().clickable { browser.openUri(PRIVACY_URL) }.padding(vertical = 4.dp)) {
                Label("Gizlilik Politikası", 12, FontWeight.SemiBold)
                Muted("Hangi verilerin nasıl kullanıldığını oku")
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val stamp = model.today.toString()
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DataButton("CSV Dışa Aktar", R.drawable.ic_download) { csv.launch("otokutuk_${model.vehicle.plate.replace(Regex("\\W+"), "_")}.csv") }
                DataButton("JSON Yedekle", R.drawable.ic_file_code) { backup.launch("otokutuk_yedek_$stamp.json") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DataButton("Yedekten Yükle", R.drawable.ic_upload) { restore.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) }
                DataButton("Verileri Sil", R.drawable.ic_trash_2, p.danger) { model.sheet = Sheet.Confirm(Danger.Reset) }
            }
            RestoreTrash(model)
        }
    }
}

@Composable
private fun RowScope.DataButton(text: String, icon: Int, color: Color = LocalPalette.current.text, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.weight(1f).heightIn(min = 48.dp).box(p.surface, p.border).clickable(onClick = onClick).padding(10.dp),
        Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        Lucide(icon, 16.dp, if (color == p.danger) p.danger else p.accent)
        Label(text, 12, FontWeight.Bold, color)
    }
}

/** Three small tiles per row: a preview of each theme, plus one that follows the phone. */
@Composable
private fun ThemePicker(model: AppViewModel) {
    val p = LocalPalette.current
    val choices: List<Pair<String, Palette?>> = listOf(SYSTEM_THEME to null) + PALETTES.map { it.id to it }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (id, theme) ->
                    val on = model.state.theme == id
                    val name = theme?.name ?: "Sistem"
                    Column(
                        Modifier.weight(1f).clip(Shape).box(p.surface).border(2.dp, if (on) p.accent else p.border, Shape)
                            .selectable(on, role = Role.RadioButton) {
                                model.update { it.copy(theme = id) }
                                model.show("$name teması uygulandı", R.drawable.ic_palette)
                            }.padding(8.dp),
                        Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally,
                    ) {
                        // The system choice is drawn half light, half dark.
                        Row(Modifier.fillMaxWidth().height(36.dp).box(p.surface, p.border)) {
                            (theme?.let(::listOf) ?: PALETTES.take(2)).forEach { t ->
                                Column(
                                    Modifier.weight(1f).fillMaxHeight().background(t.bg).padding(6.dp),
                                    Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
                                ) {
                                    Box(Modifier.fillMaxWidth().height(8.dp).box(t.fill, shape = CircleShape))
                                    Box(Modifier.fillMaxWidth(0.7f).height(4.dp).box(t.text.copy(alpha = 0.35f), shape = CircleShape))
                                }
                            }
                        }
                        Label(name, 11, if (on) FontWeight.ExtraBold else FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
    }
}
