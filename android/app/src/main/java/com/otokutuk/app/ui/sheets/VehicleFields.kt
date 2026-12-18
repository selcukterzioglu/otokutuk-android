package com.otokutuk.app.ui.sheets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.otokutuk.app.R
import com.otokutuk.app.data.Catalog
import com.otokutuk.app.data.Photo
import com.otokutuk.app.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The vehicle's photo, filling the given width. */
@Composable
fun VehiclePhoto(data: String, modifier: Modifier = Modifier) {
    val image = remember(data) { Photo.decode(data)?.asImageBitmap() } ?: return
    Image(image, "Araç fotoğrafı", modifier.clip(Shape), contentScale = ContentScale.Crop)
}

/** Optional photo: pick, replace or remove. The system picker needs no storage permission. */
@Composable
fun PhotoField(photo: String, onChange: (String) -> Unit, onError: (String) -> Unit) {
    val p = LocalPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val data = withContext(Dispatchers.IO) { Photo.encode(context, uri) }
            if (data != null) onChange(data) else onError("Fotoğraf okunamadı.")
        }
    }
    val choose = { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Muted("Araç Fotoğrafı (isteğe bağlı)", 12, weight = FontWeight.SemiBold)
        if (photo.isNotEmpty()) VehiclePhoto(photo, Modifier.fillMaxWidth().height(160.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton(if (photo.isEmpty()) "Fotoğraf Ekle" else "Değiştir", Modifier.weight(1f), R.drawable.ic_camera) { choose() }
            if (photo.isNotEmpty()) SecondaryButton("Kaldır", Modifier.weight(1f), content = p.danger) { onChange("") }
        }
    }
}

/** A field that opens a searchable list. With [custom], text not on the list can be used as it is. */
@Composable
fun ChoiceField(
    label: String, value: String, placeholder: String, options: List<String>, modifier: Modifier,
    custom: Boolean = true, keyboard: KeyboardType = KeyboardType.Text, onPick: (String) -> Unit,
) {
    val p = LocalPalette.current
    var open by rememberSaveable { mutableStateOf(false) }
    Column(modifier) {
        Muted(label, 12, Modifier.padding(bottom = 4.dp), weight = FontWeight.SemiBold)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 44.dp).box(p.surface2, p.border).clickable { open = true }.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Label(value.ifEmpty { placeholder }, 13, FontWeight.Normal, if (value.isEmpty()) p.muted else p.text, Modifier.weight(1f), 1)
            Lucide(R.drawable.ic_chevron_down, 16.dp, p.muted)
        }
    }
    if (!open) return

    var query by rememberSaveable { mutableStateOf("") }
    fun choose(choice: String) {
        onPick(choice)
        query = ""
        open = false
    }
    Dialog({ query = ""; open = false }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        DialogSystemBars(p.dark)
        Column(Modifier.fillMaxSize().background(p.bg).safeDrawingPadding().padding(16.dp), Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Label(label.removeSuffix(" *") + " Seç", 16, FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                SquareButton(R.drawable.ic_x, "Kapat") { query = ""; open = false }
            }
            Input(query, { query = it }, Modifier.fillMaxWidth(), placeholder = if (custom) "Ara veya listede yoksa yazın" else "Ara", keyboard = keyboard)
            val found = Catalog.search(options, query)
            val typed = Catalog.canonical(options, query)
            if (custom && typed.isNotEmpty() && typed !in options) {
                Button("“$typed” olarak ekle", Modifier.fillMaxWidth(), R.drawable.ic_plus) { choose(typed) }
            }
            LazyColumn(Modifier.weight(1f)) {
                items(found) {
                    Label(it, 14, FontWeight.SemiBold, modifier = Modifier.fillMaxWidth().clickable { choose(it) }.padding(vertical = 14.dp, horizontal = 4.dp))
                    HorizontalDivider(color = p.border)
                }
            }
        }
    }
}
