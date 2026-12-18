package com.otokutuk.app.ui.sheets

import android.app.Activity
import android.app.KeyguardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.otokutuk.app.domain.TRASH_DAYS
import com.otokutuk.app.domain.TR
import com.otokutuk.app.ui.*

/**
 * Last step before anything that destroys data: the user chooses whether to keep a copy, then proves
 * who they are with the device's screen lock. A device without one asks for the word SİL instead.
 */
@Suppress("DEPRECATION")
@Composable
fun ConfirmDangerSheet(model: AppViewModel, action: Danger) {
    val p = LocalPalette.current
    val keyguard = LocalContext.current.getSystemService(KeyguardManager::class.java)
    val secure = keyguard.isDeviceSecure
    var keep by rememberSaveable { mutableStateOf(true) }
    var word by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    val auth = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) model.perform(action, keep)
        else error = "Kimlik doğrulanmadı, hiçbir veri silinmedi."
    }

    val (title, message, confirm) = when (action) {
        Danger.Reset -> Triple("Tüm Verileri Sil", "Tüm araç ve gider kayıtlarınız silinecek.", "Evet, Sil")
        is Danger.DeleteVehicle -> {
            val plate = model.state.vehicles.firstOrNull { it.id == action.id }?.plate.orEmpty()
            val count = model.state.recordsOf(action.id).size
            Triple("Aracı Sil", "$plate ve $count kaydı silinecek.", "Evet, Sil")
        }
        is Danger.Import -> Triple("Yedekten Yükle", "Mevcut araç ve kayıtlarınızın yerine yedekteki veriler yüklenecek.", "Evet, Yükle")
    }

    BottomSheet(title, { model.sheet = null }, footer = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton("Vazgeç", Modifier.weight(1f)) { model.sheet = null }
            DangerButton(confirm, Modifier.weight(1f)) {
                error = null
                if (secure) {
                    val intent = keyguard.createConfirmDeviceCredentialIntent("Kimliğinizi doğrulayın", message)
                    if (intent != null) auth.launch(intent) else error = "Kimlik doğrulama ekranı açılamadı."
                } else if (word.trim().uppercase(TR).replace('I', 'İ') == "SİL") {
                    model.perform(action, keep)
                } else {
                    error = "Onaylamak için SİL yazın."
                }
            }
        }
    }) {
        Label(message, 13, FontWeight.SemiBold)
        Row(
            Modifier.fillMaxWidth().box(p.surface2, p.border).clickable { keep = !keep }.padding(end = 12.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(keep, { keep = it }, colors = CheckboxDefaults.colors(checkedColor = p.fill, checkmarkColor = p.onAccent, uncheckedColor = p.muted))
            Column {
                Label("Verileri $TRASH_DAYS gün sakla", 13, FontWeight.Bold)
                Muted("Hatalı silme işlemlerinde geri getirebilirsiniz.", 12)
            }
        }
        if (!keep) {
            val extra = if (action == Danger.Reset) " Daha önce saklanan kopyalar da silinir." else ""
            Label("Veriler kalıcı olarak silinecek ve geri getirilemeyecek.$extra", 12, FontWeight.SemiBold, p.danger)
        }
        Muted("Saklama tercihi size aittir; bu seçimden doğacak veri kaybının sorumluluğu kullanıcıdadır.", 12)
        if (!secure) Input(word, { word = it; error = null }, Modifier.fillMaxWidth(), "Telefonda ekran kilidi yok. Onaylamak için SİL yazın")
        if (error != null) Label(error!!, 12, FontWeight.SemiBold, p.danger)
    }
}
