package com.otokutuk.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.otokutuk.app.R
import com.otokutuk.app.domain.expiresAt
import java.time.Instant
import java.time.ZoneId

/** Offered while deleted data is still being kept. */
@Composable
fun RestoreTrash(model: AppViewModel) {
    if (model.trash.isEmpty()) return
    val until = Instant.ofEpochMilli(model.trash.maxOf { it.expiresAt() }).atZone(ZoneId.systemDefault()).toLocalDate()
    Muted("Silinen veriler ${com.otokutuk.app.domain.formatDate(until.toString())} tarihine kadar saklanıyor.", 12)
    SecondaryButton("Silinen Verileri Geri Getir", Modifier.fillMaxWidth(), R.drawable.ic_rotate_ccw) { model.restoreDeleted() }
}
