package com.otokutuk.app.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.otokutuk.app.R
import com.otokutuk.app.domain.formatNumber
import com.otokutuk.app.domain.hasAlert
import com.otokutuk.app.ui.sheets.SheetHost

@Composable
fun AppRoot(model: AppViewModel) {
    val p = LocalPalette.current
    BackHandler(model.sheet == null && model.tab != Tab.DASHBOARD) { model.tab = Tab.DASHBOARD }

    if (Build.VERSION.SDK_INT >= 33) {
        val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
        LaunchedEffect(model.state.prefs.notifications) {
            if (model.state.prefs.notifications) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Every other screen assumes there is an active vehicle.
    if (model.state.vehicles.isEmpty()) {
        Box(Modifier.fillMaxSize().background(p.bg)) {
            WelcomeScreen(model)
            SheetHost(model)
            ToastHost(model)
        }
        return
    }

    Box(Modifier.fillMaxSize().background(p.bg)) {
        Column(Modifier.fillMaxSize()) {
            Header(model)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (model.tab) {
                    Tab.DASHBOARD -> DashboardScreen(model)
                    Tab.RECORDS -> RecordsScreen(model)
                    Tab.VEHICLE -> VehicleScreen(model)
                    Tab.SETTINGS -> SettingsScreen(model)
                }
            }
            BottomBar(model)
        }
        SheetHost(model)
        ToastHost(model)
    }
}

@Composable
private fun Header(model: AppViewModel) {
    val p = LocalPalette.current
    // Every tab opens with the same vehicle card; on the home screen it scrolls with the content.
    Column(Modifier.fillMaxWidth().background(p.bg).statusBarsPadding().padding(top = 4.dp)) {
        if (model.tab != Tab.DASHBOARD) Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { VehicleSummary(model) }
    }
}

@Composable
fun AlertsButton(model: AppViewModel, size: androidx.compose.ui.unit.Dp) {
    val p = LocalPalette.current
    Box {
        SquareButton(R.drawable.ic_bell, "Hatırlatmalar", size = size) { model.sheet = Sheet.Alerts }
        if (hasAlert(model.vehicle, model.today)) {
            Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(8.dp).box(p.danger, shape = CircleShape))
        }
    }
}

@Composable
private fun BottomBar(model: AppViewModel) {
    val p = LocalPalette.current
    @Composable
    fun RowScope.item(tab: Tab) {
        val on = model.tab == tab
        Column(
            Modifier.weight(1f).heightIn(min = 52.dp).clip(Shape).clickable { model.tab = tab }.padding(vertical = 4.dp),
            Arrangement.spacedBy(2.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
        ) {
            Box(Modifier.box(if (on) p.accentSoft else p.surface, shape = CircleShape).padding(horizontal = 14.dp, vertical = 4.dp)) {
                Lucide(tab.icon, 18.dp, if (on) p.accent else p.muted)
            }
            Label(tab.label, 11, FontWeight.Bold, if (on) p.accent else p.muted)
        }
    }
    Column(Modifier.fillMaxWidth().background(p.surface)) {
        HorizontalDivider(color = p.border)
        Row(Modifier.navigationBarsPadding().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            item(Tab.DASHBOARD)
            item(Tab.RECORDS)
            Box(Modifier.weight(1f), Alignment.Center) {
                val shape = RoundedCornerShape(12.dp)
                Box(
                    Modifier.size(56.dp).shadow(8.dp, shape, ambientColor = p.accent, spotColor = p.accent).clip(shape)
                        .background(Brush.linearGradient(listOf(p.fill, p.fillHover)))
                        .clickable { model.sheet = Sheet.NewRecord },
                    Alignment.Center,
                ) { Lucide(R.drawable.ic_plus, 28.dp, p.onAccent, "Yeni gider veya kayıt ekle") }
            }
            item(Tab.VEHICLE)
            item(Tab.SETTINGS)
        }
    }
}

@Composable
private fun BoxScope.ToastHost(model: AppViewModel) {
    val p = LocalPalette.current
    var last by remember { mutableStateOf<Toast?>(null) }
    model.toast?.let { last = it }
    AnimatedVisibility(
        model.toast != null,
        Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 96.dp, start = 16.dp, end = 16.dp),
        enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut(),
    ) {
        val toast = last ?: return@AnimatedVisibility
        Row(
            Modifier.shadow(10.dp, CircleShape).box(p.text, shape = CircleShape).padding(horizontal = 16.dp, vertical = 10.dp),
            Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
        ) {
            Lucide(toast.icon, 16.dp, p.bg)
            Label(toast.message, 12, FontWeight.SemiBold, p.bg)
        }
    }
}
