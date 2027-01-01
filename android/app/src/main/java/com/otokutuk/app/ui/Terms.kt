package com.otokutuk.app.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

/** Raise this when the text changes materially, so that everyone is asked to accept it again. */
private const val TERMS_VERSION = 1

/** Kept outside the app state: restoring a backup must not count as accepting the terms. */
private fun Context.consent() = getSharedPreferences("consent", Context.MODE_PRIVATE)

fun Context.termsAccepted() = consent().getInt("terms", 0) >= TERMS_VERSION

fun Context.acceptTerms() = consent().edit().putInt("terms", TERMS_VERSION).apply()

/** The agreement itself; lines starting with "# " are headings. */
@Composable
fun TermsText() {
    val p = LocalPalette.current
    val context = LocalContext.current
    val lines = remember { context.assets.open("kullanim_sartlari.txt").bufferedReader().readLines().filter { it.isNotBlank() } }
    lines.forEach {
        val heading = it.startsWith("# ")
        Text(
            it.removePrefix("# "),
            color = if (heading) p.text else p.muted,
            fontSize = if (heading) 15.sp else 13.sp,
            lineHeight = 20.sp,
            fontWeight = if (heading) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

/** Shown on first launch; the app cannot be used until the terms are accepted. */
@Composable
fun TermsScreen(onAccept: () -> Unit, onDecline: () -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize().background(p.bg).safeDrawingPadding().padding(horizontal = 16.dp)) {
        Text("Kullanım Şartları", Modifier.padding(vertical = 16.dp), color = p.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Column(
            Modifier.weight(1f).fillMaxWidth().box(p.surface, p.border).verticalScroll(rememberScrollState()).padding(16.dp),
            Arrangement.spacedBy(12.dp),
        ) { TermsText() }
        Text(
            "“Kabul Ediyorum” düğmesine dokunarak Son Kullanıcı Lisans Sözleşmesi’ni okuduğunuzu ve kabul ettiğinizi onaylarsınız.",
            Modifier.padding(vertical = 12.dp), color = p.muted, fontSize = 12.sp,
        )
        Text(
            "Kabul Ediyorum",
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.info).clickable(onClick = onAccept).padding(vertical = 15.dp),
            color = p.surface, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
        )
        Text(
            "Kabul Etmiyorum",
            Modifier.align(Alignment.CenterHorizontally).clickable(onClick = onDecline).padding(14.dp),
            color = p.muted, fontSize = 13.sp, fontWeight = FontWeight.Bold,
        )
    }
}

/** Licence notice of the bundled fonts. */
@Composable
fun FontLicenseText() {
    val p = LocalPalette.current
    val context = LocalContext.current
    val text = remember { context.assets.open("licenses/fonts.txt").bufferedReader().readText() }
    Text(text, color = p.muted, fontSize = 12.sp, lineHeight = 17.sp)
}
