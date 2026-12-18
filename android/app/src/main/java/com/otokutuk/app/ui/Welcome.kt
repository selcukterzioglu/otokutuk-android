package com.otokutuk.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.otokutuk.app.R

/** Shown while no vehicle exists: add the first one, or bring data over from a backup. */
@Composable
fun WelcomeScreen(model: AppViewModel) {
    val p = LocalPalette.current
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(model::importBackup) }
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        Arrangement.spacedBy(16.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
    ) {
        IconTile(R.drawable.ic_car_front, p.accent, p.accentSoft, 72.dp)
        Text("OtoKütük’e hoş geldiniz", color = p.text, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
        Text(
            "Yakıt, bakım ve hasar kayıtlarınızı tutmaya başlamak için aracınızı ekleyin.",
            color = p.muted, fontSize = 14.sp, textAlign = TextAlign.Center,
        )
        Button("Araç Ekle", Modifier.fillMaxWidth(), R.drawable.ic_plus) { model.sheet = Sheet.VehicleEdit(null) }
        SecondaryButton("Yedekten Yükle", Modifier.fillMaxWidth()) {
            restore.launch(arrayOf("application/json", "application/octet-stream", "text/plain"))
        }
        RestoreTrash(model)
    }
}
